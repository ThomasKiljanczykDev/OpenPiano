# AGENTS.md: OpenPiano

## Repo layout

The Gradle build is in `android/`, not at the repo root.
Run every build command from `android/`:

```
cd android && ./gradlew <task>
```

The repo root holds these files and folders:

- `AGENTS.md`, `CLAUDE.md` (`@AGENTS.md`), `README.md`, `PLAN.md`, `LICENSE`, `NOTICE.md`, `PRIVACY.md`, `.gitignore`
- `.github/`, `android/`, `docs/`
- `fastlane/`: store metadata, readable by F-Droid
- `fdroid/`: the fdroiddata recipe

The release process is in `docs/RELEASING.md`.

The IDE project is also in `android/`.
`android/.gitignore` ignores `.idea/` and allowlists the shareable files.
The root `.gitignore` ignores a root `.idea/`.

`PLAN.md` is the v1 spec.
It is authoritative for design decisions.

## Modules

| Module | Contents |
|---|---|
| `core:model` | KMP (Android, iOS). `MidiMessage`, `Note`, `Piano`, `KeyboardLayout`, `KeyLabelMode`. Code only in `commonMain` |
| `core:common` | KMP (Android, iOS). Dispatcher qualifiers, `@ApplicationScope`, `ioDispatcher`, `logWarning`. `allowingThreadDiskReads` StrictMode helper in `androidMain` |
| `core:designsystem` | KMP with Compose Multiplatform. Theme, color, type, key-color tokens. Dynamic color in `androidMain` |
| `core:ui` | KMP with Compose Multiplatform. `LandscapeLayout`, `tutorial.TourAnchor` keys for the [Onboard](https://github.com/ThomasKiljanczykDev/Onboard) guided tour. Window and orientation helpers in `androidMain` |
| `core:datastore-proto` | KMP (Android, iOS). `user_preferences.proto`, Wire-generated Kotlin, the Okio serializer and the DataStore factory |
| `core:data` | KMP (Android, iOS). `UserPreferencesRepository` over DataStore. The Android DataStore file and `AndroidTouchAreaSupport` are in `androidMain` |
| `core:audio` | KMP (Android, iOS). `AudioEngine` interface in `commonMain`. The C++ engine (TSF, the event queue, effects) in `engine/`, behind the C header `openpiano_engine.h` |
| `core:audio-android` | Android only. Oboe, JNI, `OboeAudioEngine`, SF3 asset. Its CMake build links the engine from `core:audio` |
| `core:analytics` | KMP (Android, iOS). `AnalyticsHelper` interface. No Firebase dependency. See [Product flavors](#product-flavors) |
| `core:midi` | KMP (Android, iOS). `MidiOutputPort`, `BluetoothMidiController` and USB-first routing in `commonMain`. `UsbMidiOutputPort` and the Bluetooth LE MIDI peripheral in `androidMain` |
| `core:testing` | KMP (Android, iOS). Fakes in `commonMain`. `MainDispatcherRule` (JUnit) in `androidMain` |
| `feature:keyboard:impl` | KMP with Compose Multiplatform. Compose keyboard, `KeyboardViewModel`, navigation. Touch size and the window lock in `androidMain` |
| `feature:settings:impl` | KMP with Compose Multiplatform. Settings screen, `LocaleManager`. Strings and icons in `composeResources`. `locale_config.xml` and `SupportedLanguages` in `androidMain` |
| `app` | `OpenPianoApplication`, `MainActivity`, NavHost |
| `baselineprofile` | Baseline profile generation for startup, key tap and settings navigation |
| `tools:readme-screenshots`, `tools:gplay-screenshots`, `tools:screenshot-mocks` | Screenshot generation tools. Not shipped |

A `feature` module depends on `core`, never the reverse.
A `core` module must not reference a `feature` module.
`app` can depend on the two.

The modules move to Kotlin Multiplatform (KMP) one at a time.
[ADR 0001](docs/adr/0001-ios-with-kotlin-multiplatform.md) holds the plan and the order.
A KMP module applies `openpiano.kmp.library`, or `openpiano.kmp.compose` for Compose Multiplatform UI.
A KMP feature module applies `openpiano.kmp.feature`.
The plugin adds an Android target, `iosArm64` and `iosSimulatorArm64`.
Code in `commonMain` uses no `java.*` or `android.*` API.
Kotlin/Native rejects a test name with `,`, `.`, `:` or `/` in backticks.

## Product flavors

`app` builds two flavors on the `distribution` dimension.
The two flavors share the applicationId `dev.thomas_kiljanczyk.openpiano`.
A debug build appends `.debug` to the applicationId, has the label `OpenPiano Dev`, and a launcher icon with a DEV ribbon.
It installs next to a store release.

- `foss` has no Firebase dependency.
  It is the default for local development and most CI jobs (`assembleFossDebug`, `testFossDebugUnitTest`).
  It needs the inert stub `app/src/foss/google-services.json`.
  The Google Services Gradle plugin runs its per-variant task for every flavor, and the stub satisfies that task.
- `play` adds Firebase Analytics and Firebase Crashlytics.
  Analytics uses automatic collection only: active users, country, and city.
  It sends no custom events and no advertising ID.
  Crashlytics sends crash and NDK native-crash reports, and is off in debug builds.
  `play` needs a real `app/src/play/google-services.json` from your own Firebase project.
  The file needs a client for `dev.thomas_kiljanczyk.openpiano` and one for `dev.thomas_kiljanczyk.openpiano.debug`.
  The file is gitignored.

Flavor-specific code is in `app/src/play/kotlin/...` and `app/src/foss/kotlin/...`.
Each flavor has a Metro `di/AnalyticsProviders.kt` binding container
for the `AnalyticsHelper` interface from `core:analytics`:

- `play` binds a `FirebaseAnalyticsHelper` that wraps `FirebaseAnalytics`.
- `foss` binds a `NoOpAnalyticsHelper`.

`core:analytics` has no Firebase dependency.
Only the `play` source set of `app` uses the Firebase SDK.

## Dependency injection

[Metro](https://github.com/ZacSweers/metro) is the DI framework.
[ADR 0003](docs/adr/0003-metro-dependency-injection.md) records the rules.

- A module that contributes bindings applies `openpiano.metro`.
- An implementation class uses `@ContributesBinding(AppScope::class)`.
  A singleton also uses `@SingleIn(AppScope::class)`.
- A provider is a `@ContributesTo(AppScope::class) @BindingContainer object`.
- A ViewModel uses `@ViewModelKey @ContributesIntoMap(AppScope::class)`. A screen gets it with `metroViewModel()`.
- `AppGraph` in `app` creates the graph from the application `Context`.
  Instrumented tests use `TestAppGraph`, which excludes production bindings and adds fakes.

## Conventions

- General Kotlin, Compose and testing conventions are in `docs/guidelines/`.
  This file covers the OpenPiano rules and the hot-path rules.
- Write a comment only for a hidden constraint, a workaround, or a non-obvious invariant.
  The default is no comment.
  A comment does not restate an identifier, does not head a section,
  and has no `@param` or `@return` that repeats the parameter name.
- Write comments that describe the code.
  `style > ForbiddenComment` rejects `as requested`, `per the user` and `phase N`,
  because a comment must not narrate the conversation that produced the change.
- detekt is the only Kotlin style gate.
  ktlint runs inside detekt, as the ruleset `ktlint` in detekt 2.x.
  The build has no Spotless and no standalone ktlint plugin.
- Fix the source or tune the config for each detekt finding.
  The build has no detekt baseline, and must never get one.
- Release builds get their signing key from `android/keystore.properties` or the `RELEASE_*` environment variables.
  Never commit a keystore.
- Commit messages obey Conventional Commits v1.0.0.
  The scope is optional.
- When you turn off a quality gate, add a one-line reason.
- Never force-push `main`.
- Release only through `release-android.yml` in GitHub Actions.
  Never run `fastlane supply` against Play from a workstation.
  Start a run with `dry_run` off only after the user says to.

## Hot path: `core:audio` and `core:audio-android`

These rules are mandatory.
A violation causes latency or audio glitches that no test detects.

- Code inside `onAudioReady` must not allocate, take a lock, sleep, or do I/O.
  This rule includes everything that `onAudioReady` calls, directly or indirectly, such as `openpiano_engine_render`.
- Every `tsf_*` call runs on the audio thread, inside `openpiano_engine_render`, after the event queue is empty.
  Thus exactly one thread uses TSF, and TSF needs no mutex.
- The event queue is single-producer, single-consumer.
  The UI thread writes, and the audio thread reads.
  The capacity is fixed and a power of two.
  When the queue is full, it drops the event and increments a counter.
  It never blocks.
- `AudioEngine.noteOn` and `AudioEngine.noteOff` are synchronous JNI calls that only put an event in the queue.
  The Compose pointer handler calls them **directly**, never through a coroutine, a `Flow`, or a ViewModel.
  A dispatcher hop or a recomposition in the touch-to-sound path is a bug.
- SoundFont loading (file I/O, Vorbis decode) runs on a background thread while the stream is stopped.
- Platform code reaches the engine only through `openpiano_engine.h`.
  The diagnostics in `openpiano_engine_selftest.h` are the only other entry point.

## C++ style

detekt does not cover `core/audio/engine` and `core/audio-android/src/main/cpp`.
clang-format formats those folders with `android/.clang-format`:
LLVM base, 4-space indent, 100-column limit, left pointer alignment.

clang-format skips `core/audio/engine/third_party/`.
Files in that folder must stay byte-identical to upstream.
Record the upstream commit, and do not edit a vendored file.

## Verification

```
cd android && ./gradlew assembleFossDebug testFossDebugUnitTest testAndroidHostTest detekt lint
```

On macOS, also compile and test the iOS targets of the KMP modules:

```
cd android && ./gradlew compileKotlinIosArm64 iosSimulatorArm64Test
```

`:app` has two flavors, so the unqualified `build`, `test`, `lint` and `detekt` tasks build and check the two flavors.
The flavor-qualified command above is the fast local loop.
A change is done only when the checks pass for the two flavors.
