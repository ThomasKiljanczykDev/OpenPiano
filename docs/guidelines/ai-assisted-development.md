# AI-assisted development

OpenPiano has no backend, no user accounts, and no cloud infrastructure.
These rules cover what exists: a Gradle and Android build, signed release artifacts,
and a vendored sound bank with its own license.

## Never

- Commit a signing keystore or `android/keystore.properties`.
- Commit `local.properties`.
- Disable a quality gate (detekt, lint, or a test) without a one-line reason. `AGENTS.md` states the same rule.
- Add a detekt baseline. Tune the detekt config or fix the source.

## Ask first

- Force-push any branch.
- Change a file under `.github/`.
- Add a dependency to the version catalog.
- Change the SF3 sound bank or its license metadata.
  The bundled Salamander Grand Piano sample is CC BY 3.0 and needs attribution (`PLAN.md` §2.6).

## Always

- Write commit messages in Conventional Commits v1.0.0.
- Before you report a change as done, run the verification command in `AGENTS.md`.
- Edit an existing file in preference to a new file.
