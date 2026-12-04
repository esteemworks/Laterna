# Laterna for Android TV

Laterna is a calm, glass-styled media client for Android TV and Google TV. It is built on
[SmartTube](https://github.com/yuliskov/SmartTube) by yuliskov, free software under the MIT license, and keeps all of
its features: playback without ads, SponsorBlock, casting from the phone, account sign-in.

Laterna is an EsteemWorks project by Leon Tüpker. It is not affiliated with SmartTube, Google or YouTube.

## What Laterna adds

| Area | Laterna |
| --- | --- |
| Look | The night scene of TV Home behind every screen, panels of frosted glass, soft shadows, one focus everywhere (a lit plate with a white ring) |
| Navigation | A rail at the top that grows into the menu, sections switch on OK, the account at the top of the list |
| Search | The search disc grows into the search bar, the scene behind it stays sharp |
| Player | A compact glass panel with one row of buttons, its own loading ring, the info line with thin symbols instead of emoji |
| Settings | A section "Laterna" with accent color, background and motion; switches and rows as in TV Home |
| Sign-in | The scene behind two glass sheets, the code large, the QR code on a white card |
| Start | Home in well under a second, a start window with the lantern instead of a dark screen |
| Accessibility | Light accents are deepened until white symbols keep 3:1 contrast |

Everything else is SmartTube as it is. Choosing another color scheme under Settings brings back SmartTube's own look.

## Install

Laterna needs Android 9 or later. Releases with a signed APK will be published on this repository's
[releases page](../../releases). Until then, build it yourself (below) and install it with ADB:

```
adb install -r SmartTube_laterna_<version>_arm64-v8a.apk
```

Take `armeabi-v7a` for older 32-bit devices. Laterna installs next to SmartTube; both can stay on the device.

Every release is signed with Laterna's own key. Its certificate's SHA-256 is

```
02:65:42:A5:37:9E:7D:65:4F:07:6C:8A:44:43:3F:F8:04:84:94:7A:EE:B0:A8:58:1E:E2:B5:BF:82:D1:54:BC
```

Check it with `apksigner verify --print-certs <apk>`, and the files against `SHA256SUMS.txt` of the release.

## Versions

A Laterna version is SmartTube's version with Laterna's own count behind it: `32.87.1` is the first Laterna release
built on SmartTube 32.87. A tag `v<version>` builds, signs and publishes the release on GitHub
(`.github/workflows/laterna-release.yml`), with the notes from the matching section of [CHANGELOG.md](CHANGELOG.md).

## Privacy

No account of ours, no telemetry, no crash reports, no ads of our own. Laterna talks to YouTube to show what you
watch, and to a few services you can turn off. Every one of them is listed in [PRIVACY.md](PRIVACY.md).

## Build

| Need | Version |
| --- | --- |
| JDK | 17 |
| Android SDK | as in `gradle.properties` (`compileSdkVersion`) |

```
git clone --recurse-submodules https://github.com/esteemworks/Laterna.git
cd Laterna
./gradlew :smarttubetv:assembleStlaternaDebug
```

The APKs land in `smarttubetv/build/outputs/apk/stlaterna/debug/`. `MediaServiceCore` and `SharedModules` are
SmartTube's own modules as git submodules, unchanged.

## How the code is laid out

Laterna is the build flavor `stlaterna` of SmartTube. Its look lives in classes of its own, so SmartTube's updates
can be merged:

| Where | What |
| --- | --- |
| `TvHomeGlass.java` | glass, shadows, focus, fonts, motion |
| `TvHomeLook.java` | the screens; `TvHomeLook.isOn` switches the whole look |
| `TvHomeMenu.java`, `TvHomeRail.java`, `TvHomeScene.java`, `TvHomePreferences.java` | menu, rail, night scene, settings |
| `smarttubetv/src/stlaterna/` | icon, banner, start window, Laterna's texts; `art/` holds the sources and the script that renders them |

A change to a SmartTube file is a single line marked `// TV Home`.

## About SmartTube

SmartTube's own README, with its FAQ on codecs, casting and voice search, is kept in
[docs/upstream/SmartTube-README.md](docs/upstream/SmartTube-README.md). Most of it holds for Laterna too.

## Made with AI

Laterna's changes were written with Claude (Anthropic) under the author's direction, review and testing on a real
TV.

## License

MIT, as SmartTube. See [LICENSE](LICENSE). Bricolage Grotesque is under the SIL Open Font License 1.1
(`smarttubetv/src/main/assets/licenses`).
Every other library and its license is listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
