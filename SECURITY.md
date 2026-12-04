# Security

## Reporting

Report a vulnerability privately through GitHub: this repository, **Security**, **Report a vulnerability**. Please do
not open a public issue for it. A problem in SmartTube's own code is best reported to
[SmartTube](https://github.com/yuliskov/SmartTube) as well.

## Supported versions

Only the latest release.

## Design notes

| Topic | How Laterna handles it |
| --- | --- |
| Sign-in | A one-time code on youtube.com/activate; Laterna never sees your password. The token stays in the app's private storage. Revoke it under "Your connections to third-party apps and services" in your Google account |
| Updates | Laterna reads `laterna.json` from this repository's latest release and offers the signed APK named there; Android checks that it carries the same signature as the installed app. Laterna never downloads SmartTube's builds on its own |
| Taken from SmartTube at runtime | `constants.json` from SmartTube's GitHub releases, a file of settings for talking to YouTube. Whoever controls that release can change how the app talks to YouTube, not install code. Its contents are data, read by SmartTube's own code |
| Downloads | SmartTube's voice search bridge is downloaded from SmartTube's GitHub releases only when you choose it under About; Android asks before it is installed |
| Permissions | As SmartTube's: network, storage for backups, the microphone for voice search, starting at boot, notifications, drawing over other apps, asking to install an update or remove a package |
