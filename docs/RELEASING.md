# Releasing OpenPiano

[`release-android.yml`](../.github/workflows/release-android.yml) builds and signs the two flavors,
creates a draft release of the `play` bundle on a Play track, and then publishes a tagged GitHub release.
No user gets the release until you roll out the draft in Play Console.

## Release a version

1. Bump `MAJOR`, `MINOR`, or `PATCH` in
   [`AppVersion.kt`](../android/build-logic/convention/src/main/kotlin/dev/thomas_kiljanczyk/openpiano/buildlogic/AppVersion.kt).
2. Add `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt` to every locale.
   Each file has at most 500 characters.
3. Check the release notes and the build:

   ```
   python3 fastlane/validate_metadata.py --version-code <versionCode>
   cd android && ./gradlew assembleFossDebug testFossDebugUnitTest testAndroidHostTest detekt lint
   ```

4. Merge the two changes to `main` in one pull request.
5. In Actions, run **Release (Android)** on `main` with `dry_run` on.
   Alternatively, run `gh workflow run release-android.yml`.
6. Approve the `production` deployment of the `play` job.
7. When the run is green, inspect the `release-artifacts-<version>` artifact.
8. Run the workflow again with `dry_run` off, and approve the `play` job.
9. In Play Console, open the track, review the draft release, and roll it out.

`versionCode` is `MAJOR * 1000000 + MINOR * 1000 + PATCH`.
For `1.0.1`, the value is `1000001`.
`1.0.0` shipped as `10000`, under the earlier scheme `MAJOR * 10000 + MINOR * 100 + PATCH`.
The `version` job prints the version code.

## Pipeline

| Stage | Jobs | Environment |
|---|---|---|
| 1 | `version`, `changelogs`, `detekt`, `lint`, `unit-tests`, `build` | `release-build` for `build` |
| 2 | `play`: `supply` creates a draft release with the `play` bundle and the release notes | `production` |
| 3 | `github-release`: tag `v<version>` and a GitHub release with 6 files | `github-release` |

- `version` fails when the run is not on `main`, or when the tag `v<version>` exists.
- `changelogs` fails when a locale has no `changelogs/<versionCode>.txt`.
- `build` signs with the release keystore.
  It fails when an APK or AAB is unsigned or carries the debug certificate.
  It fails when the `foss` APK holds Firebase or Google Play services code (`.github/scripts/check-no-firebase.sh`).
  It uploads `OpenPiano-<version>-{foss,play}.{apk,aab}` and `OpenPiano-<version>-{foss,play}-symbols.zip`.
- `play` waits for the approval of a `production` reviewer.
  With `dry_run` on, `play` runs `supply --validate_only`: Play validates the edit, then discards it.
- With `dry_run` on, `github-release` does not run.
- The body of the GitHub release is the en-US release notes,
  followed by the notes that GitHub generates from the merged pull requests.
  The release is a prerelease only when you set the `prerelease` input.
- F-Droid builds from the `v<version>` tag.
  `github-release` runs after `play`, so a rejected Play upload leaves no tag.

`play` replaces an older draft on the same track with the new draft.
A published release stays live until you roll out the new draft.

### Inputs

| Input | Default | Effect |
|---|---|---|
| `dry_run` | on | Builds and signs, validates the Play edit, and discards the edit. No tag, no GitHub release |
| `track` | `alpha` | Play track that receives the draft: `alpha`, `internal`, `beta`, or `production` |
| `prerelease` | off | Marks the GitHub release as a prerelease |

## Workflows

| Workflow | Trigger | Effect |
|---|---|---|
| `ci-android.yml` | push to `main`, pull request | lint, detekt, metadata validation, the two flavors, unit and instrumented tests |
| `release-android.yml` | manual | quality gates, signed APK and AAB per flavor, symbols zip per flavor, draft Play release, tag, GitHub release |
| `cd-store-listing.yml` | manual | renders screenshots, uploads the title, descriptions and images to Play as a draft |
| `cd-baseline-profile.yml` | manual | regenerates the baseline profile, opens a pull request when the profile changes |
| `cd-privacy-policy.yml` | push to `main` that changes `PRIVACY.md` | publishes `PRIVACY.md` to GitHub Pages at `/privacy/` |

The store text is in `fastlane/metadata`.
`release-android.yml` and `cd-store-listing.yml` overwrite edits made in Play Console.
Change the text in the repository, not in Play Console.

`cd-store-listing.yml` uploads the title, descriptions and images when the listing changes.
It attaches the edit to the release with the highest version code on the `track` input.
`supply` needs a release even for a listing-only edit.
The repository version does not have to be on Play.
`dry_run` (default on) has Play validate the edit, then discard it.
Nothing ships until you click "Send for review" in Play Console.

`play` in `release-android.yml` and `cd-store-listing.yml` share the `play-edit` concurrency group,
because two concurrent Play edits conflict on commit.

## Failures

| Symptom | Cause | Fix |
|---|---|---|
| `Releases run from main only` | The run is on a different branch. | Run the workflow on `main`. |
| `Tag vX already exists` | The version is released. | Bump `AppVersion.kt`. |
| `<locale>: missing changelogs/<code>.txt` | A locale has no release notes. | Add the file to that locale. |
| `RELEASE_KEYSTORE_BASE64 is not set` | The `release-build` secrets are missing. | Add the secrets from [GitHub](#github). |
| `Missing variable(s): GCP_PLAY_RELEASE_SA` | The repository variable is missing. | Add the variable from [GitHub](#github). |
| `403` from Play in `play` | The service account has no release permission, or the invitation is not active yet. | Check Play Console > Users and permissions. The invitation can take up to a day. |
| `APK specifies a version code that has already been used` | Play keeps every version code it receives, also from a deleted draft. A dry run does not use a version code. | Bump `PATCH` in `AppVersion.kt` and add the new `changelogs/<code>.txt` files. |
| `play` succeeds, `github-release` fails | The draft release exists in Play, the tag does not. | Re-run the failed job only. |
| `The <track> track has no release` in `cd-store-listing.yml` | The track holds no release to attach the listing to. | Select a track that holds a release. |
| `Unable to strip` in the `build` log | A module uses an NDK that cannot strip the native libraries. | Set `ndkVersion` in every module that builds native code. |

## Deobfuscation

R8 minifies and obfuscates the release builds.
Crashlytics and Play Console deobfuscate `play` crashes,
because the AAB carries its own mapping.
`foss` has no crash reporting.
To decode a reported `foss` stack trace, use the `OpenPiano-<version>-foss-symbols.zip` file of the release:

```
unzip OpenPiano-<version>-foss-symbols.zip
$ANDROID_HOME/cmdline-tools/latest/bin/retrace mapping.txt stacktrace.txt
```

The `native-debug-symbols.zip` file in the symbols zip holds unstripped `.so.dbg` files for `ndk-stack`.

## Store graphics

| File | Source | Regenerate |
|---|---|---|
| `images/featureGraphic.png` | `android/tools/banner/banner.svg` | `android/tools/banner/render_banner.sh` |
| `docs/images/OpenPiano-banner.png`, `docs/images/OpenPiano-social-preview.png` | `android/tools/banner/banner.svg` | `android/tools/banner/render_banner.sh` |
| `images/icon.png` | `android/tools/icon/icon.svg` | `android/tools/icon/render_icon.sh` |
| `images/phoneScreenshots/` | `android/tools/gplay-screenshots` | See below. The files are gitignored, and CI renders them |
| `docs/images/google-play-badge-unavailable.png`, `docs/images/fdroid-badge-unavailable.png` | upstream store badges | `android/tools/banner/render_store_badges.sh` |

The `images/` paths are relative to `fastlane/metadata/android/<locale>/`.

The README store badges are desaturated placeholders.
When a store listing is live, replace its badge with the unmodified upstream badge, linked to the listing.

To render the phone screenshots:

```
cd android && ./gradlew :tools:gplay-screenshots:updateDebugScreenshotTest
tools/gplay-screenshots/export_to_fastlane.sh
```

## One-time setup

### Signing keystore

The keystore and `android/keystore.properties` are gitignored.
If you lose the keystore, you cannot update the GitHub and Play installs.

```
keytool -genkeypair -v -keystore openpiano-release.jks -alias openpiano \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -i openpiano-release.jks | pbcopy
```

Local signed builds read `android/keystore.properties`.
Copy `android/keystore.properties.example` to create it.
Without a keystore, release builds are unsigned.

### GitHub

Create these environments (Settings > Environments):

| Environment | Deployment branches | Reviewers | Used by |
|---|---|---|---|
| `release-build` | `main` only | none | `build` in `release-android.yml` |
| `production` | all | you | `play` in `release-android.yml`, `cd-store-listing.yml` |
| `github-release` | `main` only | none | `github-release` in `release-android.yml` |

Add these secrets to `release-build`:

| Secret | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | base64 of `openpiano-release.jks` |
| `RELEASE_KEYSTORE_PASSWORD` | keystore password |
| `RELEASE_KEY_ALIAS` | key alias |
| `RELEASE_KEY_PASSWORD` | key password |
| `PLAY_GOOGLE_SERVICES_JSON_BASE64` | base64 of the Firebase `google-services.json` |

Add these repository variables (Settings > Secrets and variables > Actions > Variables):

| Variable | Value |
|---|---|
| `GCP_WI_PROVIDER` | `projects/<number>/locations/global/workloadIdentityPools/github/providers/github` |
| `GCP_PLAY_SA` | `openpiano-play@<project>.iam.gserviceaccount.com`, the listing account |
| `GCP_PLAY_RELEASE_SA` | `openpiano-play-release@<project>.iam.gserviceaccount.com`, the release account |

`build` decodes the keystore into `RUNNER_TEMP` and deletes it in an `always()` step.

Set these repository settings:

- Settings > Pages > Source: GitHub Actions.
- Settings > Actions > General > Workflow permissions: allow GitHub Actions to create and approve pull requests.

### Firebase

1. Create a Firebase project for `dev.thomas_kiljanczyk.openpiano`.
2. Put `google-services.json` in `android/app/src/play/`. The file is gitignored.
3. Store the file as the `PLAY_GOOGLE_SERVICES_JSON_BASE64` secret.
4. Turn on Crashlytics.

### Google Cloud (Workload Identity Federation)

The workflows use no long-lived JSON key.

```
gcloud services enable iamcredentials.googleapis.com androidpublisher.googleapis.com
gcloud iam workload-identity-pools create github --location=global
gcloud iam workload-identity-pools providers create-oidc github --location=global \
  --workload-identity-pool=github --issuer-uri=https://token.actions.githubusercontent.com \
  --attribute-mapping=google.subject=assertion.sub,attribute.repository=assertion.repository \
  --attribute-condition="assertion.repository=='<owner>/<repo>'"
for sa in openpiano-play openpiano-play-release; do
  gcloud iam service-accounts create "${sa}"
  gcloud iam service-accounts add-iam-policy-binding "${sa}@<project>.iam.gserviceaccount.com" \
    --role=roles/iam.workloadIdentityUser \
    --member="principalSet://iam.googleapis.com/projects/<number>/locations/global/workloadIdentityPools/github/attribute.repository/<owner>/<repo>"
done
```

Invite the two service accounts in Play Console > Users and permissions:

| Account | Permissions |
|---|---|
| `openpiano-play` | Store presence |
| `openpiano-play-release` | Release to production, exclude devices, and use Play App Signing. Release apps to testing tracks. Manage testing tracks and edit tester lists |

The listing account has no release permission.

### Play Console

1. Create the app.
   Complete Data safety, content rating, target audience, and the privacy-policy URL.
2. In Play App Signing, select "Use my own app signing key".
   Export `openpiano-release.jks` with the PEPK tool of Play.
   The GitHub `play` APK and Play installs then have the same signature, and each can update the other.
3. Upload the first AAB manually to the internal testing track.
   Only a first upload registers the package name.

### F-Droid

`fdroid/dev.thomas_kiljanczyk.openpiano.yml` is the recipe.
Its `prebuild` removes the Firebase wiring of the `play` flavor and builds `assembleFossRelease`.
To submit the recipe:

1. Fill the placeholders.
2. Add the recipe as `metadata/dev.thomas_kiljanczyk.openpiano.yml` in a merge request to <https://gitlab.com/fdroid/fdroiddata>.

F-Droid signs with its own key.
The F-Droid APK does not update GitHub or Play installs.
