# Testing

## Approach

Write black-box tests at the behavior level, not tests that assert implementation details.
Test what a module promises, for example inputs and outputs, emitted MIDI events, and layout geometry.
You can then change the internals without a rewrite of the tests.

## JVM unit tests

`core:model` is pure Kotlin with no Android dependency.
Its tests are JVM unit tests under `src/test`, for example `NoteTest`, `PianoTest`, `KeyboardLayoutTest`,
and `MidiMessageTest` in `core/model/src/test/kotlin/dev/thomas_kiljanczyk/openpiano/core/model/`.
Other logic that runs on the JVM uses the same pattern,
for example `MidiSenderTest` in `core:midi` and `UserPreferencesRepositoryImplTest` in `core:data`.

## Audio hot path

The code in `onAudioReady` must not allocate, take a lock, or do I/O (see the hot-path rules in `AGENTS.md`).
These limits prevent most unit-test techniques for that code.
Manual checks and instrumented smoke tests verify it,
for example `NativeQueueSelfTestTest` and `NativeSynthProbeTest` in `core/audio-android/src/androidTest`.
No unit test covers the JNI or audio-thread code directly.

## Compose UI tests

Instrumented UI tests are in the `src/androidTest` folder of a module.
They use these parts:

- `androidx.compose.ui.test.junit4.v2.createComposeRule` for the test rule.
- `Modifier.testTag` with `onNodeWithTag` and `performTouchInput` to drive the UI.
- A fake collaborator instead of the real `AudioEngine`, for example `FakeAudioEngine` from `core:testing`.
  The fake records which notes fired, without real audio hardware.

`feature/keyboard/impl/src/androidDeviceTest/kotlin/dev/thomas_kiljanczyk/openpiano/feature/keyboard/impl/PianoKeyboardTouchTest.kt`
shows the pattern.
