# OpenPiano moves to Kotlin Multiplatform and gets an iOS app

## Decision

OpenPiano gets an iOS app in two stages.

1. **Stage 1:** the Android app moves to Kotlin Multiplatform (KMP) and Compose Multiplatform (CMP).
   Android version 1.4.0 ships the result with no change that users can see.
2. **Stage 2:** the iOS app ships on the App Store.
   Stage 2 starts when an Apple Developer Program membership is available.

CMP renders every screen on Android and iOS.
Native code owns only the parts that the platform owns: audio output, MIDI transports, and system pickers.

### Scope

- **Devices:** iPhone and iPad, iOS 17 and later.
  No desktop target, no Web target.
- **Orientation:** landscape only, on the two landscape orientations.
  The iPad app supports Split View and Stage Manager.
- **iOS v1 features:** the keyboard, the settings, the guided tour, the 6 locales (en, de, es, fr, pl, pt-BR),
  and MIDI output.
- **Builds:** one iOS build, with the same scope as the Android `play` flavor.
  No FOSS iOS build exists, because F-Droid has no iOS equivalent.

### Licence

- A GPLv3 section 7 additional permission in `LICENSE` permits App Store distribution.
  The sole copyright holder grants the permission.
- Every contributor accepts the additional permission through a contributor licence agreement.
- The Salamander Grand Piano sound bank is CC BY 3.0.
  CC BY 3.0 does not permit DRM, and Apple wraps App Store binaries in DRM.
  Before the first App Store release, the author, Alexander Holm, gets a request for written permission.
  If the author does not give permission, then the iOS app downloads the SF3 file from a GitHub Release
  at first launch.

### Module structure

- Each module changes in place to KMP.
  The `core` and `feature` boundaries stay.
- New convention plugins `openpiano.kmp.library` and `openpiano.kmp.compose` apply
  `com.android.kotlin.multiplatform.library`.
- Every converted module declares `iosArm64` and `iosSimulatorArm64` from stage 1.
  `iosMain` holds stubs until stage 2.
- `app` stays a `com.android.application` module and keeps the `foss` and `play` flavors.
- A thin `shared` module aggregates the KMP modules and exports the iOS framework.
- `tools:*` modules stay Android-only.

### Audio

- One C++ engine serves the two platforms: TinySoundFont, stb_vorbis, the lock-free SPSC queue, and the effects.
- A C header, `openpiano_engine.h`, is the only boundary into the engine.
  Kotlin/Native cinterop reads C headers, not C++ headers.
- `AudioEngine` is a `commonMain` interface.
- Android keeps Oboe and the JNI bridge in an Android-only CMake module.
  The KMP library plugin does not support `externalNativeBuild`.
- iOS uses a RemoteIO audio unit with a C render callback.
  CMake builds the engine and the RemoteIO backend into one static library for each iOS target.
- The render callback obeys the hot-path rules in `AGENTS.md`.
  The render callback never calls into Kotlin.

### MIDI

- `MidiOutputPort` is a `commonMain` interface.
- Android keeps `UsbMidiOutputPort`.
- iOS gets two ports through CoreMIDI, called from Kotlin/Native without a wrapper library:
  - `NetworkMidiOutputPort`: RTP-MIDI through `MIDINetworkSession`.
  - `BleMidiOutputPort`: the iPhone advertises a BLE MIDI peripheral.
    A Swift adapter presents `CABTMIDILocalPeripheralViewController`.
- The settings get a MIDI transport selector.
- BLE MIDI on Android gets a separate plan.

### Dependency injection

- [Metro](https://github.com/ZacSweers/metro) replaces Hilt in every module, the tests included.
- MetroX `metrox-viewmodel-compose` supplies ViewModels.
  ViewModels with a `SavedStateHandle` use assisted factories.
- Test graphs replace `@HiltAndroidTest` and `@TestInstallIn`.
- The version catalog and `build-logic` drop Hilt.

### Settings persistence

- [Wire](https://github.com/square/wire) generates multiplatform Kotlin from `user_preferences.proto`.
  Wire replaces protobuf-javalite.
- `datastore-core` reads the file through `OkioStorage` and an `OkioSerializer`.
  The file path does not change.
- A test reads a settings file that release 1.3.0 wrote.

### UI and resources

- Strings move to CMP `composeResources` in the module that owns them.
  `pt-BR` keeps the `values-pt-rBR` qualifier.
- Android `res` keeps only the strings that the system reads: the app name, `locales_config`,
  and manifest labels.
- Navigation Compose 2.10 with type-safe routes, from the JetBrains multiplatform artifact.
- The guided tour uses [Onboard](https://github.com/ThomasKiljanczykDev/Onboard) 0.4.0 or later.
  `TutorialFlowTest` matches on the stable test tags in `TourTestTags`, not on Onboard strings.
- `LocaleManager` is an `expect`/`actual` interface.
  On iOS, the language setting opens the system per-app language page through
  `UIApplication.openSettingsURLString`.
- `TouchAreaSupport` is an `expect`/`actual` interface.
  CMP does not expose touch size on iOS, so iOS hides the touch-area setting and uses center-point hit tests.

### iOS host

- A container view controller hosts `ComposeUIViewController`.
  The container defers system gestures on all edges and hides the home indicator automatically.
- `Info.plist` sets `CADisableMinimumFrameDurationOnPhone` to `true` for 120 Hz.
- The bundle ID is `dev.thomas-kiljanczyk.openpiano`.
  The Android `applicationId` does not change.

### Swift interop and build

- The iOS app consumes the Objective-C framework of `shared` through direct integration
  (`embedAndSignAppleFrameworkForXcode`).
- No SKIE, no Swift export.
- Swift code is limited to the app entry, the Firebase adapter, and the BLE MIDI adapter.

### Analytics and crash reports

- iOS uses the Firebase iOS SDK through SwiftPM: automatic-only Analytics and Crashlytics.
- A Swift adapter implements `AnalyticsHelper`.
- CrashKiOS symbolicates Kotlin crashes in Crashlytics.

### Repository and CI

- The Xcode project lives in `ios/`.
  Gradle stays in `android/`.
- `fastlane/` gets iOS lanes.
- An iOS workflow on GitHub macOS runners compiles the iOS targets, runs `iosSimulatorArm64Test`,
  and builds the app for the simulator.
  The existing gate job covers the workflow.
  The workflow runs when `android/**` or `ios/**` changes.
- `release-ios.yml` uploads to TestFlight and the App Store through fastlane `pilot` and `deliver`.
  The workflow has a `dry_run` input and signs with App Store Connect API key secrets.
  No release runs from a workstation.
- Each stage 1 step updates `AGENTS.md`: the module table, the convention plugins, the hot-path rules for iOS,
  and the verification command.

### Order of work

Each step merges to `main` and keeps the Android app releasable.

Stage 1:

1. OpenPiano on Onboard 0.4.0.
2. Toolchain spike: `core:model` as KMP on Kotlin 2.5.0, AGP 9.5.3, CMP 1.13.0, and detekt 2.0.0-alpha.8,
   with an iOS framework build.
   If AGP 9.5.3 fails with Kotlin 2.5.0, the work waits for a Kotlin 2.5.x patch.
   AGP does not go down.
3. Wire and `OkioStorage` for settings.
4. Metro, Hilt removed.
5. Strings to `composeResources`.
6. KMP conversion: `core:model`, `core:common`, `core:analytics`, `core:data`, `core:designsystem`, `core:ui`,
   `core:midi`, then the feature modules.
7. Audio split: the C header, the `commonMain` interface, and the Android CMake module.
8. Android release 1.4.0.

Stage 2:

1. Apple Developer Program membership and the sound bank permission request.
2. The `ios/` shell, the container view controller, and the `shared` framework.
3. The RemoteIO backend.
4. CoreMIDI network and BLE ports, and the transport selector.
5. Firebase, CrashKiOS, and the `LocaleManager` and `TouchAreaSupport` actuals.
6. `release-ios.yml`, then the iOS v1 release.

### Release 1.4.0 criteria

- The app shall keep the settings of release 1.3.0, and a test shall prove it.
- The touch-to-sound latency shall not exceed the latency of release 1.3.0 on a Pixel 9.
- The baseline profile shall match the 1.4.0 code.
- The `foss` APK shall contain no Firebase code.
- The F-Droid build shall stay reproducible.

### Follow-up ADRs

- 0002: audio engine split and the RemoteIO backend.
- 0003: Metro.
- 0004: Wire settings persistence.
- 0005: MIDI on iOS, at the start of stage 2.

Each follow-up ADR lands in the PR that starts its work.

## Reason

The UI is most of the code, so CMP keeps one UI.
Audio output and MIDI depend on platform APIs, so they stay native.
The Oboe path on Android has measured latency, so the iOS work adds a backend and keeps Oboe.
Hilt has no KMP support.
Metro 1.6 supports Kotlin 2.5 and iOS.
The official DataStore KMP support covers only Preferences.
Wire reads the binary format of the existing settings file.
SKIE does not support Kotlin 2.5, and Swift export is Beta and works only on iOS 18 and later.
iOS has no documented USB MIDI device mode, so iOS uses network and BLE transports.
The KMP library plugin has no product flavors and no CMake support, so flavors and Oboe stay in Android modules.
Kotlin 2.5.0 lists AGP 8.8.2 to 9.4.1 as tested, so a spike proves AGP 9.5.3 first.

## Consequence

- Each converted module loses Android and Java imports from `commonMain`.
- The Metro migration rewrites 3 `@HiltViewModel`, 1 `@AndroidEntryPoint`, 11 `@Module`,
  1 `@HiltAndroidTest`, and 1 `@TestInstallIn`.
- The macOS CI job adds CI minutes on every Android change.
- A string change goes to `composeResources` in all 6 locales.
- CMP string formats accept only `%n$s` and `%n$d`.
- Detekt has no type resolution for `iosMain` code.
- Metro has one primary maintainer and a compiler plugin.
  A Kotlin upgrade can wait for a Metro release.
- CrashKiOS 1.0.0 is a beta, with a documented workaround for release-build links.
- Every new contributor signs the contributor licence agreement.

## Sources

Versions and facts as of 2026-12-12.

- CMP 1.13.0: <https://github.com/JetBrains/compose-multiplatform/releases/tag/v1.13.0>
- CMP and Kotlin compatibility: <https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html>
- Kotlin 2.5 Gradle, AGP, and Xcode ranges: <https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html>
- CMP resources: <https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html>
- CMP iOS touch: <https://kotlinlang.org/docs/multiplatform/compose-ios-touch.html>
- KMP library plugin limits: <https://developer.android.com/kotlin/multiplatform/plugin>
- Kotlin/Native C interop: <https://kotlinlang.org/docs/native-c-interop.html>
- AVAudioSession buffer duration: <https://developer.apple.com/documentation/avfaudio/avaudiosession/setpreferrediobufferduration(_:)>
- Edge gestures: <https://developer.apple.com/documentation/uikit/uiviewcontroller/preferredscreenedgesdeferringsystemgestures>
- `MIDINetworkSession`: <https://developer.apple.com/documentation/coremidi/midinetworksession>
- `CABTMIDILocalPeripheralViewController`: <https://developer.apple.com/documentation/coreaudiokit/cabtmidilocalperipheralviewcontroller>
- Metro compatibility: <https://github.com/ZacSweers/metro/blob/main/docs/compatibility.md>
- Hilt KMP status: <https://github.com/google/dagger/issues/3916>
- DataStore KMP: <https://developer.android.com/kotlin/multiplatform/datastore>
- Swift export: <https://kotlinlang.org/docs/native-swift-export.html>
- SKIE: <https://github.com/touchlab/SKIE>
- iOS integration methods: <https://kotlinlang.org/docs/multiplatform/multiplatform-ios-integration-overview.html>
- CrashKiOS: <https://touchlab.co/crashkios/>
- FSF on the App Store: <https://www.fsf.org/news/2010-05-app-store-compliance>
- GPL FAQ, copyright holder: <https://www.gnu.org/licenses/gpl-faq.html#DeveloperViolate>
- VLC on the App Store: <https://www.videolan.org/press/ios2out.html>
- App Store SDK requirements: <https://developer.apple.com/news/upcoming-requirements/>
