# One C++ engine behind a C header serves Android and iOS

Follows [ADR 0001](0001-ios-with-kotlin-multiplatform.md).

## Decision

- `core:audio` is a KMP module with Android, `iosArm64`, and `iosSimulatorArm64` targets.
  `commonMain` holds the `AudioEngine` interface, `AudioEngineStats`, and `DEFAULT_VELOCITY`.
- `core/audio/engine/` holds the platform-neutral C++ engine:
  TinySoundFont, stb_vorbis, the SPSC event queue, the reverb, and the limiter.
  `engine/CMakeLists.txt` builds the static library `openpiano_engine`.
- `engine/include/openpiano_engine.h` is the only boundary into the engine.
  The header is plain C, because Kotlin/Native cinterop reads C headers, not C++ headers.
- `openpiano_engine_render` is the audio-thread entry point.
  It cuts the voices if a reset is pending, applies the queued MIDI messages, and renders.
  It obeys the hot-path rules in `AGENTS.md`.
- `engine/include/openpiano_engine_selftest.h` exposes the SPSC queue checks for instrumented tests.
  The audio path does not call these functions.
- `core:audio-android` is an Android library module.
  It holds Oboe, the JNI bridge, `OboeAudioEngine`, the native probes, and the SF3 asset.
  Its CMake build adds `core/audio/engine` as a subdirectory and links `openpiano_engine`.
- `OboeAudioEngine` and the JNI bridge include only `openpiano_engine.h` and `openpiano_engine_selftest.h`.
  `NativeSynthProbe` renders through the same C functions as the Oboe callback.
- The Kotlin package `dev.thomas_kiljanczyk.openpiano.core.audio` stays the same, so the JNI symbol names stay the same.
- Stage 2 adds a RemoteIO audio unit backend.
  CMake builds the engine and the backend into one static library for each iOS target.
  The render callback calls `openpiano_engine_render` and never calls into Kotlin.

## Reason

The `com.android.kotlin.multiplatform.library` plugin does not support `externalNativeBuild`.
The Oboe and JNI code thus needs an Android library module.
A C boundary lets the two platforms share one engine with no C++ name mangling or exceptions across the boundary.

## Consequence

- `feature:keyboard:impl` and `core:testing` depend on `core:audio` only.
  `app` depends on `core:audio-android` for the `OboeAudioEngine` binding.
- The instrumented audio tests run in `core:audio-android`.
- A new engine feature needs a C function in `openpiano_engine.h` before platform code can use it.
- The SF3 asset stays in `core:audio-android` until the iOS app needs it.
