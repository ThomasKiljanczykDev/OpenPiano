![OpenPiano](docs/images/OpenPiano-banner.png "OpenPiano")

<p>
  <img src="docs/images/google-play-badge-unavailable.png" height="60" alt="Not yet available on Google Play">
  <img src="docs/images/fdroid-badge-unavailable.png" height="60" alt="Not yet available on F-Droid">
</p>

[![CI (Android)](https://github.com/ThomasKiljanczykDev/OpenPiano/actions/workflows/ci-android.yml/badge.svg?branch=main)](https://github.com/ThomasKiljanczykDev/OpenPiano/actions/workflows/ci-android.yml)
[![Publish privacy policy](https://github.com/ThomasKiljanczykDev/OpenPiano/actions/workflows/cd-privacy-policy.yml/badge.svg?branch=main)](https://github.com/ThomasKiljanczykDev/OpenPiano/actions/workflows/cd-privacy-policy.yml)
[![License: GPL v3+](https://img.shields.io/badge/License-GPLv3%2B-blue.svg)](LICENSE)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-support-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/thomas.kiljanczyk.dev)

# OpenPiano

OpenPiano is an open source touchscreen piano keyboard app with low-latency sound.
Its USB or Bluetooth MIDI output can also drive external gear or a DAW.

### Bluetooth MIDI on macOS

1. In OpenPiano, turn on **Bluetooth MIDI output** in the settings.
2. On the Mac, open **Audio MIDI Setup**, then **Window > Show MIDI Studio**.
3. Select the **Bluetooth** button in the toolbar, then **Connect** next to your device, and accept the pairing.

### Chords cut off on OnePlus devices

System three-finger gestures take over the touches when you press a chord.
Add OpenPiano to the OnePlus gaming mode and turn on its multi-touch prevention.

OpenPiano has no ads, no in-app purchases, and no account.
I wrote OpenPiano because every "free" piano app that I tried interrupted play with full-screen ads.

## Not affiliated

OpenPiano has no relation to these other "OpenPiano" projects:

- [OpenPiano — Virtual Piano for Windows](https://sourceforge.net/projects/openpiano/) (Justagwas)
- [OpenPiano JUCE piano engine](https://github.com/michele-perrone/OpenPiano) (michele-perrone)

## Overview

The [Android app README](android) has the build instructions, the features, and the screenshots.

## Privacy

The Play Store build (`play` flavor) uses two Firebase services:

- Firebase Analytics for aggregate usage metrics (active users, country, city).
  It uses automatic collection only, with no custom events and no advertising ID.
- Firebase Crashlytics for crash reports. Debug builds do not send crash reports.

The `foss` flavor has no Firebase service. All other builds use the `foss` flavor.

[PRIVACY.md](PRIVACY.md) has the full policy.

## Releasing

[docs/RELEASING.md](docs/RELEASING.md) is the release runbook.
It covers the version bump, the signing keystore, and the GitHub Actions release workflow.
The store listing text and images are in [fastlane/metadata](fastlane/metadata).

## Support

If OpenPiano is useful to you, you can [buy me a coffee](https://buymeacoffee.com/thomas.kiljanczyk.dev).

## License

OpenPiano is licensed under the GNU General Public License v3.0 or later. See [LICENSE](LICENSE).
[NOTICE.md](NOTICE.md) lists the third-party components and their licenses.

## Attribution

The bundled sound bank `android/core/audio-android/src/main/assets/piano.sf3` comes from "Salamander Grand Piano V3"
by Alexander Holm, licensed under [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/).

`android/core/audio-android/src/main/assets/LICENSE.txt` records the full provenance,
the conversion steps, and the upstream license text.
The scripts in `android/tools/soundfont/` produce the SF3 from the upstream source.
