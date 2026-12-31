# OpenPiano — v1 Plan (piano keyboard)

This document is the design record for OpenPiano.
A citation supports each technical claim.
Do not replace a decision with an alternative that has no citation.

## 1. Decisions (locked)

| # | Decision | Choice |
|---|---|---|
| 1 | Repo layout | Full LyricCast shape, `android/` nested under the repo root |
| 2 | MIDI in signal path | No. A MIDI-shaped **in-process** bus (lock-free SPSC ring buffer). No `MidiService` IPC in the hot path |
| 3 | Synth engine | TinySoundFont (`tsf.h`), MIT, vendored |
| 4 | Sound bank | Salamander Grand Piano **SF3** + vendored `stb_vorbis.c` (§11.1) |
| 5 | External MIDI hardware | v2. The bus is MIDI 1.0 from the start. v1 has no `core:midi` (§12) |
| 6 | minSdk | **26**. `SharingMode::Exclusive` sets the floor. The Android 13 allowance is not necessary (§3.1) |
| 7 | Audio output | Oboe (§2.3), `PerformanceMode::LowLatency` + `SharingMode::Exclusive` |
| 8 | Touch | One container-level `pointerInput`, Canvas-rendered keys |
| 9 | Settings | Proto DataStore |
| 10 | Velocity | Fixed `100` in v1. Y-position velocity is deferred |

## 2. Grounding

### 2.1 Android provides no software synthesizer

`android.media.midi` does transport and routing only.
The app must supply the synth.

- <https://developer.android.com/ndk/guides/audio/midi>
- <https://midi.org/developing-midi-applications-on-android>

### 2.2 Why MIDI is not the transport

`MidiService` is a central broker process.
All virtual-device traffic goes through it by binder IPC.
The two endpoints are in one app, so the IPC adds latency and jitter for no gain.

- <https://developer.android.com/reference/android/media/midi/MidiDeviceService>
- <https://developer.android.com/reference/android/media/midi/package-summary>

For v2, AMidi is the adapter.
`AMidiOutputPort_receive` does not block, and the docs state that it is safe in an audio callback.
`AMidiInputPort_send` **blocks**. Never call it from the audio thread.

- <https://developer.android.com/ndk/guides/audio/midi>

### 2.3 Oboe

- Version: 1.11.2 (`oboe` in `android/gradle/libs.versions.toml`), Apache-2.0, `com.google.oboe:oboe`.
  It ships as an AAR with prefab.
- AAudio + MMAP on API 27+. `SharingMode::Exclusive` on API 26+.
- Oboe sets the buffer size to 2× the burst size.
- `onAudioReady()` must not allocate, do file or network I/O, take a mutex, sleep, stop or close the stream,
  or call `read()` or `write()` on the stream that calls it.
- <https://github.com/google/oboe/blob/main/docs/FullGuide.md>
- <https://github.com/google/oboe/blob/main/docs/GettingStarted.md>
- <https://github.com/google/oboe/releases>

Google measured these round-trip latencies with OboeTester.
**The sample rate is the largest term.** Do not hardcode 44100:

| Configuration | Latency |
|---|---|
| All recommendations obeyed | 20 ms |
| Shared (not exclusive) mode | 26 ms |
| 44100 Hz through AAudio | 160 ms |
| 44100 Hz through Oboe SRC | 23 ms |
| Performance mode not LowLatency | 205 ms |
| Maximum buffer size | 53 ms |

- <https://developer.android.com/games/sdk/oboe/low-latency-audio>

### 2.4 TinySoundFont real-time safety

The header comment of `tsf.h` states:

> "Your audio output which calls the tsf_render* functions will most likely run on a different thread than where
> the playback tsf_note* functions are called.
> In which case some sort of concurrency control like a mutex needs to be used so they are not called at the same time.
> Alternatively, you can pre-allocate a maximum number of voices [...]
> That way memory re-allocation will not happen during tsf_note_on and TSF should become mostly thread safe."

When `tsf_set_max_voices` is set, `tsf_note_on` does **not** allocate.
It uses a free voice again, or it stops the voice that is furthest into its release.
Without `tsf_set_max_voices`, TSF grows the voice array through `TSF_REALLOC` in steps of 4.

**This design removes the caveat**:
the audio callback drains the events and makes all `tsf_*` calls *inside* the callback.
Thus, exactly one thread touches TSF.

- <https://github.com/schellingb/TinySoundFont>
- <https://raw.githubusercontent.com/schellingb/TinySoundFont/main/tsf.h>

### 2.5 SF3

SF3 is SF2 with Ogg/Vorbis-compressed samples.
`tsf.h` decodes SF3 only if `stb_vorbis.c` is included first:

```c
#include "stb_vorbis.c"
#define TSF_IMPLEMENTATION
#include "tsf.h"
```

The decoder is gated on `#ifdef STB_VORBIS_INCLUDE_STB_VORBIS_H`.
Without it, TSF skips compressed samples with no error (`shdr->start = shdr->end = ... = 0`).
The result is a soundfont that loads but makes no sound.

TSF **decompresses all samples into RAM at load**.
SF3 makes the download smaller, not the runtime memory.
Budget approximately 25 MB of heap and 1–2 s of decode at the first load.

### 2.6 Sound bank licensing

Salamander Grand Piano is **CC BY 3.0** (Alexander Holm).
The README and LICENSE of the upstream repository both state CC BY 3.0 Unported,
so the app must carry the attribution.
`SalamanderC5-Lite` SF2 is approximately 24.5 MB, with 7 velocity layers (ppp/pp/p/mp/mf/f/ff-fff).

- <https://github.com/sfzinstruments/SalamanderGrandPiano>
- <https://sites.google.com/view/hed-sounds/salamander-c5-light>

§11.1 records how the shipped SF3 is built and where its license file is.

### 2.7 Play size limits

Play permits 200 MB of compressed download for each device configuration.
The sound bank is not near this limit.

- <https://support.google.com/googleplay/android-developer/answer/9859372>

## 3. Configuration

### 3.1 minSdk stays 26

No part of the stack needs API 33:

| Requirement | Min API |
|---|---|
| AAudio + MMAP (through Oboe) | 27 |
| `SharingMode::Exclusive` | 26 |
| `android.media.midi` (MIDI 1.0) | 23 |
| TinySoundFont | none |

On API 26, Oboe uses OpenSL ES. AAudio MMAP applies from API 27.

API 33 adds MIDI **2.0 on the USB transport only**. `MidiUmpDeviceService` is API 35 (Android 15).
Decision 5 puts the two out of scope.
A higher minSdk removes devices and gives nothing in return.

- <https://source.android.com/docs/core/audio/midi>
- <https://midi.org/community/midi-news-stories/android-13-developer-preview-2-support-for-midi-2-0>

Examine this decision again only if v2 targets MIDI 2.0.

### 3.2 Identifiers

- namespace and applicationId: `dev.thomas_kiljanczyk.openpiano`
- Convention plugin prefix: `openpiano.*`
- build-logic group: `dev.thomas_kiljanczyk.openpiano.buildlogic`

### 3.3 Toolchain

The version catalog comes from LyricCast, with the unused entries removed.
`android/gradle/libs.versions.toml` and the Gradle wrapper hold the current values:

| | Value | Origin |
|---|---|---|
| AGP | 9.5.3 | OpenPiano |
| Gradle | 9.9.3 | OpenPiano wrapper |
| Kotlin | 2.5.0 | LyricCast |
| KSP | 2.3.15 | LyricCast |
| Hilt | 2.61 | LyricCast |
| detekt | 2.0.0-alpha.7 | LyricCast |
| compileSdk / targetSdk | 37 (compileSdk minor 1) | both |
| JVM toolchain / target | 17 | LyricCast |
| NDK | 30.0.16248370 (`ndkVersion` in the catalog) | OpenPiano |

The catalog has no Room, Cast, Nearby, zip4j, zstd, coil, reorderable, mediarouter, or exifinterface entries.
It adds `oboe`.

`android/gradle.properties` keeps these LyricCast settings:
`org.gradle.parallel`, `caching`, `configuration-cache`, `configuration-cache.parallel`, `tooling.parallel`,
and `jvmargs=-Xmx8192m`.
It also sets `android.experimental.enableScreenshotTest` for the screenshot tooling.

## 4. Target tree

```
/
  AGENTS.md                       # OpenPiano-specific
  CLAUDE.md                       # "@AGENTS.md"
  README.md
  PLAN.md
  .gitignore
  .github/
    workflows/                    # CI, release, store listing, baseline profile, privacy policy
    actions/                      # android-setup, app-version, free-disk-space
  android/
    settings.gradle.kts           # TYPESAFE_PROJECT_ACCESSORS, includeBuild("build-logic")
    build.gradle.kts
    gradle.properties
    gradlew  gradlew.bat
    gradle/wrapper/
    gradle/libs.versions.toml
    gradle/gradle-daemon-jvm.properties
    build-logic/
      settings.gradle.kts
      convention/
        build.gradle.kts
        src/main/kotlin/
          AndroidApplicationConventionPlugin.kt
          AndroidApplicationComposeConventionPlugin.kt
          AndroidLibraryConventionPlugin.kt
          AndroidFeatureConventionPlugin.kt
          AndroidHiltConventionPlugin.kt
          AndroidNativeConventionPlugin.kt
          ComposeLibraryConventionPlugin.kt
          KotlinQualityConventionPlugin.kt
          dev/thomas_kiljanczyk/openpiano/buildlogic/   # Abis, AppVersion, Compose, Detekt, Kotlin
    config/detekt/detekt.yml
    app/
    baselineprofile/
    core/{analytics,audio,common,data,datastore-proto,designsystem,midi,model,testing,ui}/
    feature/keyboard/impl/
    feature/settings/impl/
    tools/                        # banner, icon, soundfont, screenshot tooling
```

These LyricCast parts are not ported: Room, Cast, Nearby, `core/domain`, `core/session`, `core/sync`,
and `core/tutorial`.
The guided tour uses the external [Onboard](https://github.com/ThomasKiljanczykDev/Onboard) library.

### 4.1 Module responsibilities

The `## Modules` table in `AGENTS.md` lists each module and its contents.

## 5. `core:audio`

### 5.1 Gradle

```kotlin
plugins {
    alias(libs.plugins.openpiano.android.library)
    alias(libs.plugins.openpiano.android.native)
    alias(libs.plugins.openpiano.android.hilt)
}

android {
    namespace = "dev.thomas_kiljanczyk.openpiano.core.audio"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.oboe)
    implementation(libs.kotlinx.coroutines.android)
}
```

`AndroidNativeConventionPlugin` sets:

- `buildFeatures.prefab = true`
- `externalNativeBuild.cmake { path = "src/main/cpp/CMakeLists.txt" }`
- `defaultConfig.externalNativeBuild.cmake.arguments += "-DANDROID_STL=c++_shared"`
- `ndk.abiFilters` from `SUPPORTED_ABIS`: `arm64-v8a`, `armeabi-v7a`, `x86_64`
- 16 KB page alignment for Android 15+: the AGP and NDK defaults produce it (§11.3).
  Oboe ≥1.9.3 supports 16 KB pages.

CMake:

```cmake
find_package(oboe REQUIRED CONFIG)
target_link_libraries(openpiano_audio PRIVATE oboe::oboe android log)
```

### 5.2 Native files — `core/audio/src/main/cpp/`

```
CMakeLists.txt
third_party/README.md        # upstream commits of the vendored files
third_party/tsf.h            # vendored, MIT, unmodified
third_party/stb_vorbis.c     # vendored, public domain
MidiMessage.h
LockFreeQueue.h
SynthEngine.h / .cpp
Reverb.h / .cpp
Limiter.h / .cpp
AudioEngine.h / .cpp
jni_bridge.cpp
```

### 5.3 Design rules — non-negotiable

1. **One writer, one reader.** The UI thread writes the queue. The audio thread reads it. SPSC only.
2. **Power-of-two capacity** (1024, `kQueueCapacity`), fixed at construction.
   Head and tail are `std::atomic<uint32_t>`, with release on write and acquire on read.
   When the queue is full, drop the event and increment a counter. Never block.
3. **Every `tsf_*` call happens on the audio thread**, inside `onAudioReady`, after the queue is drained.
   The audio path has no mutex.
4. Call `tsf_set_max_voices(tsf, 64)` immediately after load, **before** the stream starts.
5. SoundFont loading (file I/O + Vorbis decode) happens on a background thread while the stream is stopped.
   v1 loads once at startup. It has no hot-swap.
6. Nothing in `onAudioReady` allocates, locks, sleeps, or does I/O.

### 5.4 MIDI message encoding

The message is a packed `int32`: `(status << 16) | (data1 << 8) | data2`.
The status is MIDI 1.0 (`0x90` note-on, `0x80` note-off), with the channel in the low nibble.
A v2 AMidi adapter emits this exact shape, so external hardware needs no change to the bus.

### 5.5 Stream configuration

```cpp
oboe::AudioStreamBuilder builder;
builder.setPerformanceMode(oboe::PerformanceMode::LowLatency)
       ->setSharingMode(oboe::SharingMode::Exclusive)
       ->setFormat(oboe::AudioFormat::Float)
       ->setChannelCount(oboe::ChannelCount::Stereo)
       ->setUsage(oboe::Usage::Game)
       ->setSampleRateConversionQuality(oboe::SampleRateConversionQuality::Medium)
       ->setDataCallback(this)
       ->setErrorCallback(this);
```

- Do **not** call `setSampleRate`.
  Use the native rate of the device, and pass `stream->getSampleRate()` to `tsf_set_output`.
  A forced 44100 adds approximately 140 ms (§2.3).
- Google recommends `Usage::Game` for the lowest latency.
  If real hardware shows that this is wrong for a music app, measure again before you change it.
- Implement `onErrorAfterClose` to build the stream again.
  Exclusive streams disconnect more easily, for example on a headphone unplug or a route change.
  Audio loss on a headphone unplug is a v1 bug, not a v2 improvement.
- Log `getXRunCount()` in debug builds.

### 5.6 Callback

```cpp
DataCallbackResult onAudioReady(AudioStream*, void* audioData, int32_t numFrames) {
    MidiMessage msg;
    while (queue_.pop(msg)) {
        applyToSynth(msg);          // tsf_channel_note_on / tsf_channel_note_off
    }
    tsf_render_float(tsf_, static_cast<float*>(audioData), numFrames, /*flag_mixing=*/0);
    return DataCallbackResult::Continue;
}
```

The timing granularity is one burst, approximately 2–4 ms at 48 kHz with double buffering.
This is below the perception threshold.
Sample-accurate sub-block rendering is a deferred refinement:
it splits the block at event boundaries and renders additively with `flag_mixing=1`.
It needs timestamps on the queue and is useful only for external MIDI input.

### 5.7 Kotlin surface

```kotlin
interface AudioEngine {
    val isReady: StateFlow<Boolean>
    fun start()
    fun stop()
    fun noteOn(note: Int, velocity: Int)
    fun noteOff(note: Int)
    fun allNotesOff()
    fun setReverbEnabled(enabled: Boolean)
}
```

`noteOn` and `noteOff` are **synchronous JNI calls that only enqueue**.
Never route them through a coroutine, a `Flow`, or the ViewModel.
That route puts a dispatcher hop and a recomposition in the latency path.
The pointer handler of the UI calls the engine directly.

Lifecycle: `start()` on the process `ON_START`, and `stop()` on the process `ON_STOP` (`ProcessLifecycleOwner`).
Never start or stop the engine for each activity.
The engine is a `@Singleton`.
The native engine and the decoded soundfont live as long as the process and are freed at process death.

## 6. `feature:keyboard:impl`

### 6.1 Rendering

One `Canvas` draws all keys.
Do not compose a `Box` for each key.
Hundreds of composables that recompose on each touch miss frames and compete for pointer ownership.

Read the pressed-note state **inside** the draw lambda.
Then only the draw phase is invalidated, not the composition.

Layout:

- White keys: uniform width, full height.
- Black keys: width ≈ 0.6 × white, height ≈ 0.62 × white.
  Each black key is centered on the boundary between its two white neighbors (C♯ D♯ · F♯ G♯ A♯).
  Real pianos offset these keys a little. v1 centers them.
- Hit-test the **black keys first**, then the white keys.

### 6.2 Touch

One `Modifier.pointerInput` on the container:

```kotlin
awaitPointerEventScope {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        for (change in event.changes) {
            when {
                change.changedToDownIgnoreConsumed() -> { /* map pointerId -> note, noteOn */ }
                change.changedToUpIgnoreConsumed()   -> { /* noteOff, unmap */ }
                change.positionChanged()             -> { /* glissando: noteOff old, noteOn new */ }
            }
            change.consume()
        }
    }
}
```

- The state is a `MutableMap<PointerId, Int>` (pointer → MIDI note).
- **Multi-touch** comes from one map entry for each `PointerId`.
- **Press and hold** comes from the note-on and note-off semantics: the note sustains until the pointer lifts.
  It needs no timer and no long-press detector.
- Do **not** use `detectTapGestures`. It consumes the events and handles effectively one pointer.
- `change.consume()` prevents an ancestor scroll container from taking the gesture.
- Prevent a stuck note when a pointer lifts outside the composable.

Reference: <https://developer.android.com/develop/ui/compose/touch-input/pointer-input>

### 6.3 Configurable UI (like existing apps)

v1:

- Visible white-key count: 7–21, default 10. A slider in the settings sets it.
- Overview strip above the keyboard: the full 88-key piano drawn small, with an outline on the played window.
  A touch or a drag centers the window on the finger.
- Shift buttons on each side of the overview strip:
  the outer `«` / `»` move one octave (7 white keys), and the inner `‹` / `›` move one white key.
  The anchor is clamped, so the window stays inside A0–C8.
- Key labels: off, C only, or all note names.
- Landscape-first. The keyboard fills the width.

Deferred to v2: two-row split keyboard, sustain latch, Y-position velocity, pitch bend, and instrument picker.

### 6.4 Settings

`user_preferences.proto`:

```proto
message UserPreferences {
  reserved 2;
  reserved "lowest_octave";

  int32 visible_white_keys = 1;
  KeyLabelMode label_mode = 3;
  int32 lowest_note = 4;
  ReverbState reverb_state = 5;
  bool midi_output_enabled = 6;
  TouchHitTestMode touch_hit_test_mode = 7;
  int32 area_overlap_threshold_percent = 8;
  string language_tag = 9;
  ThemeMode theme_mode = 10;
  int32 tutorial_completed_version = 11;
}
```

Field 2 (`lowest_octave`) is reserved. `lowest_note` replaces it.
`lowest_note` is the MIDI note of the leftmost white key.
`KeyboardSettings` in `core:data` holds the defaults.

Proto DataStore stores the settings.
The repository in `core:data` exposes them as a `Flow`, and `KeyboardViewModel` collects that `Flow`.
A settings change affects the layout only, never the audio path.

## 7. Execution order

1. **Restructure.** Move the scaffold to `android/`.
   Add `build-logic`, the convention plugins, `config/detekt`, the root `AGENTS.md`, `CLAUDE.md`, `README.md`,
   and `.github/`.
   Rename the package to `dev.thomas_kiljanczyk.openpiano`, and delete the `com.example.openpiano` template package.
   Write the catalog again. Verify with `./gradlew build detekt lint`, then commit.
2. **Empty modules.** Create each module in §4 with its `build.gradle.kts` and namespace,
   connected to the convention plugins. Verify with `./gradlew build`.
3. **`core:audio` — silence.** Open and close the Oboe stream with Float, Stereo, native rate, LowLatency,
   and Exclusive. The callback writes zeros. Add the JNI bridge and the lifecycle.
   Verify: the stream opens on a device.
   Log the negotiated rate, the burst size, and the granted sharing mode.
   `getSharingMode()` shows whether Exclusive was granted, because the system can downgrade the request.
4. **`core:audio` — sound.** Vendor `tsf.h` and `stb_vorbis.c`. Load the SF3 from the assets.
   Add the ring buffer. Drain and render. Verify: a hardcoded note plays.
5. **`feature:keyboard:impl` — layout.** Canvas keys, correct geometry, no audio.
6. **Connect touch.** Multi-touch map, direct engine calls, pressed-state rendering.
7. **Config.** Proto DataStore, octave switching, visible-key count, labels.
8. **Measure.** Use OboeTester on a real device.
   Confirm that Exclusive is granted, the native rate is used, and the XRun count is low.
   Record the measured round-trip latency in `README.md`.

Steps 3 and 4 hold the risk. Do not start step 5 until a note sounds.

## 8. Testing

| Layer | Approach |
|---|---|
| Key geometry and hit testing | JVM unit tests on the pure-Kotlin `KeyboardLayout` in `core:model`. The math is outside Compose, so tests need no Compose |
| MIDI encoding | JVM unit tests on pack and unpack |
| Ring buffer | C++ test, or a JNI-driven instrumented test that asserts no drops under load |
| Multi-touch | Compose instrumented test with `performMultiModalInput` or multi-pointer `performTouchInput`. A fake `AudioEngine` records the engine calls |
| Settings repository | JVM test over a test DataStore (LyricCast pattern) |
| Audio output | Manual. v1 has no automated assertion on sound |

CI (`ci-android.yml`) uses the LyricCast shape: `lint` and `detekt` in parallel,
then `assemble` (`assembleFossDebug assemblePlayDebug`), then `unit-tests`, then a GMD instrumented matrix.
The `android-setup` action writes a stub `google-services.json` for the `play` flavor.
The NDK build makes `assemble` slower, so the build cache is important.

## 9. Conventions (from LyricCast AGENTS.md)

- **Comments: default to none.** Write a comment only for a hidden constraint, a workaround,
  or a non-obvious invariant.
  Do not restate identifiers, write section headers, or write `@param`/`@return` that repeats the name.
  No `ExcessiveComment` house rule is ported (§11.5), so the comment rule has no build check.
- Never write a comment that narrates the conversation that produced the change.
  `style > ForbiddenComment` rejects `as requested`, `per the user`, and `phase N`.
- detekt is the only Kotlin style gate, with ktlint inside it. No Spotless and no standalone ktlint.
- **No detekt baseline, on purpose.** Tune the config or fix the source. Never freeze a finding.
- Conventional Commits v1.0.0. The scope is optional.
- Never disable a quality gate without a one-line reason. Never force-push `main`.

The C++ in `core:audio` is outside detekt.
clang-format formats it with `android/.clang-format`, and `AGENTS.md` states the style.

## 10. Open items for the implementer (resolved, see §11)

1. Find a public-domain Salamander **SF3** and ship its license file.
   The fallback is a Polyphone conversion of the SF2. This item blocks step 4.
2. Confirm on real hardware that `Usage::Game` is better than `Usage::Media`.
3. Confirm that AGP and the pinned NDK emit 16 KB-aligned `.so` files without an explicit linker flag.
4. Decide the SF3 load-time UX (approximately 1–2 s of decode): a splash,
   or a visible keyboard that is muted and shows an indicator.
5. Verify that detekt 2.0.0-alpha.6 + `detekt-rules-ktlint-wrapper` from LyricCast resolve against Kotlin 2.4.10,
   before `config/detekt-rules` is ported.

## 11. Resolutions

Each resolution replaces the open item with the same number in §10.

### 11.1 Sound bank

No public-domain Salamander SF3 exists.
`android/tools/soundfont/build_sf3.py` builds `android/core/audio/src/main/assets/piano.sf3` (2.36 MB)
from the CC BY 3.0 Salamander Grand Piano V3 FLAC samples:

- 30 pitches, velocity layer 13 of 16, mono.
- Register-dependent truncation with a 0.3 s fade.
- Ogg/Vorbis through libsndfile, in a hand-written sfbk.

The attribution ships in `assets/LICENSE.txt` and `README.md`.

`tsf_riffchunk_read` does not skip the RIFF word-alignment pad byte.
Thus, the generator pads each chunk payload to an even length and counts the pad in the chunk size.
An odd-sized `smpl` chunk makes `tsf_load_filename` return NULL with no error.

### 11.2 `Usage::Game`

Not verified against `Usage::Media` on hardware. §5.5 stays as written.

### 11.3 16 KB page alignment

No linker flag is necessary.
AGP 9.4.0 with NDK 29.0.14206865 emits `LOAD` segments aligned to 0x4000.

### 11.4 SF3 load-time UX

The keyboard is visible and accepts touch immediately.
A `LinearProgressIndicator` shows until `AudioEngine.isReady` becomes true. No splash.

### 11.5 detekt 2.0.0-alpha.6

detekt 2.0.0-alpha.6 resolves against Kotlin 2.4.10, but the group is `dev.detekt` and the config schema is different:

- `build:` and `formatting:` do not exist.
- The ktlint ruleset id is `ktlint`.
- `LongParameterList` and `TooManyFunctions` have new threshold names.
- Integer rule options must be quoted strings.

`config/detekt-rules` (the `ExcessiveComment` house rule) is not ported.
The detekt 2.x rule API is different from 1.x, and the rule is only a backstop (§9).

### 11.6 AGP 9 built-in Kotlin

AGP 9 applies the Kotlin plugin itself and rejects an explicit `org.jetbrains.kotlin.android`.
Thus, the convention plugins apply only the AGP plugin.
`CommonExtension` has no type parameters.

### 11.7 Measured stream configuration

Pixel 9 (tokay), Android 16, debug build:

```
stream open: rate=48000 burst=96 sharing=Exclusive perf=LowLatency format=Float
AudioEngineStats(sampleRate=48000, framesPerBurst=96, exclusive=true, xRunCount=0, droppedEvents=0)
```

The system granted Exclusive and did not downgrade it.
The OboeTester round-trip latency is not measured (§7 step 8).

## 12. v2 — MIDI Output (USB)

The v1 scope (§1, decisions 2 and 5) excludes external MIDI hardware:
no `MidiService` IPC in the audio hot path, and no `core:midi`.
v2 builds on the v1 keyboard and TinySoundFont synth.
In v2, the Android device sends MIDI 1.0 over USB to a DAW on a PC.
BLE MIDI is a separate, later plan. This section covers USB only.

**Transport.** The transport is USB peripheral mode.
The USB gadget MIDI function of the kernel exposes it when a cable connects the phone to a host.
It is system-level and independent of any app, so the app needs no `MidiDeviceService` declaration.
On-device apps see the created device as a `MidiDeviceInfo` with `type == TYPE_USB` ("Android USB Peripheral Port").

`UsbMidiOutputPort` is a `MidiManager` **client**:

1. It registers a `MidiManager.DeviceCallback`.
2. It opens the `TYPE_USB` device.
3. It writes into the input port of that device.

The framework sends those writes over the physical USB cable to the connected host (a DAW).
`MidiDeviceService` registers the *app* as a virtual device that other apps on the phone can open.
It has no bridge to the physical USB port, so it cannot do this job.

This path works on a Pixel 9.
The Android emulator has no physical USB controller and cannot exercise this path,
so each new target device needs a manual on-device check.
`android.software.midi` is declared `required="false"`.
A device without MIDI support uses only the in-app synth.
On such a device, `getSystemService(MidiManager::class.java)` returns null, and `UsbMidiOutputPort` stays disconnected.

**Module.** `core:midi` is plain Kotlin and Android with Hilt, with no Oboe or native dependency.
It owns two types:

- `MidiOutputPort`: the transport-agnostic interface, with `isConnected: StateFlow<Boolean>`, `noteOn`, and `noteOff`.
- `UsbMidiOutputPort`: the only implementation, a `MidiManager` client as described above.

A future `BleMidiOutputPort` can implement the same interface without a change to its public shape.

**Threading model.** MIDI output is a second consumer of the touch event.
It does not read the internal SPSC queue of `core:audio`.
The Compose pointer handler in `feature:keyboard:impl` calls `AudioEngine.noteOn`/`noteOff`
and `MidiOutputPort.noteOn`/`noteOff` independently and synchronously on the UI thread.
This path has no dispatcher hop and no new thread.
It does not touch the audio thread or its lock-free ring buffer.
Thus, the design obeys the §2.2 warning: a blocking `AMidi`-style send never happens on the audio thread.

**Settings.** `user_preferences.proto` has `midi_output_enabled` (bool, default false, field 6).
No output-channel selector exists.
The output uses channel 0, the same as the synth constant `CHANNEL = 0`.

## 13. Bluetooth LE MIDI output

The device is a BLE MIDI peripheral. A host such as macOS connects to it.
Android has no API for this role, so `core:midi` implements the GATT server.

- Output only, one host. The characteristic requires encryption, so the host pairs.
- USB has priority while it is enabled and connected.
- `midiOutputEnabled` and `bluetoothMidiOutputEnabled` are separate settings.
- Advertising runs only in the foreground. There is no foreground service.
- A bonded host keeps its subscription, so the app stores the subscribed addresses.
