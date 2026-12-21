<p align="center">
  <img src="smarttubetv/src/stlaterna/art/laterna-banner-1920.png" alt="Laterna: a lantern over a town at night" width="100%">
</p>

# Laterna for Android TV

SmartTube in a new look for Android TV and Google TV. Laterna is a fork of
[SmartTube](https://github.com/yuliskov/SmartTube) by yuliskov, free software under the MIT license, and keeps all of
its features: playback without ads, SponsorBlock, casting from the phone, account sign-in. It is not affiliated with
SmartTube, Google or YouTube. Made with AI.

| Get it | How |
| --- | --- |
| EsteemWorks, the family's app manager | Install [EsteemWorks for Android TV](https://github.com/esteemworks/app-manager/releases/latest) once; it installs Laterna and keeps it up to date |
| The APK | `arm64-v8a` for most TVs, `armeabi-v7a` for older 32-bit ones, from the [releases](../../releases/latest) |
| Fire TV with Fire OS 6, Android 7.1 and 8 | The APK named `legacy`, from the [releases](../../releases/latest) |

## What Laterna adds

| Area | Laterna |
| --- | --- |
| Look | The night scene of Andito behind every screen, panels of frosted glass, soft shadows, one focus everywhere (a lit plate with a white ring) |
| Light and dark | A light look with light glass and dark text, by day or by hand, or as Andito is; the player and OLED backgrounds stay dark |
| Navigation | A rail at the top that grows into the menu, sections switch on OK, the account at the top of the list |
| Search | The search disc grows into the search bar, the scene behind it stays sharp |
| Player | A compact glass panel with one row of buttons, its own loading ring, the info line with thin symbols instead of emoji |
| Settings | A section "Laterna" with light and dark, accent color, background (the lanterns, the magic lantern, a plain one without a picture, each also for OLED) and motion; switches and rows as in Andito |
| Sign-in | The scene behind two glass sheets, the code large, the QR code on a white card |
| Start | Home in well under a second, a start window with the lantern instead of a dark screen |
| Accessibility | Light accents are deepened until white symbols keep 3:1 contrast |

Everything else is SmartTube as it is. Choosing another color scheme under Settings brings back SmartTube's own look.

## Install

Laterna needs Android 9 or later; for Android 7.1 and 8, such as a Fire TV stick with Fire OS 6, there is the APK named
`legacy`. It finds and loads its updates itself and asks before it installs one; EsteemWorks does not serve it. The simplest way is EsteemWorks for Android TV (above). By hand, take the APK from
the [releases](../../releases/latest) and install it from a USB stick, or with ADB:

```
adb install -r SmartTube_laterna_<version>_arm64-v8a.apk
```

Laterna installs next to SmartTube; both can stay on the device.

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
| `smarttubetv/src/stlaternalegacy/` | the build for Android 7.1 and 8: its update manifest and fixed font cuts; all else is shared with `stlaterna` |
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

<p align="center"><sub>An app of</sub><br>
  <a href="https://esteemworks.github.io/"><picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://esteemworks.github.io/assets/img/esteemworks-wordmark-ember-dark.svg">
    <img src="https://esteemworks.github.io/assets/img/esteemworks-wordmark-ember-light.svg" alt="EsteemWorks" height="28">
  </picture></a>
</p>
