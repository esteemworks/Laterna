# Privacy

Laterna has no server of its own, no telemetry, no crash reporting and no ads of its own. It keeps everything it
stores on the TV. It talks to YouTube to show what you watch, and to the services below.

## Connections

| Host | When | What it is for |
| --- | --- | --- |
| `youtube.com`, `youtubei.googleapis.com`, `googleapis.com`, `ggpht.com`, `suggestqueries-clients6.youtube.com` | Always while you browse and watch | Videos, pictures, search suggestions. Google receives what any YouTube app sends: your address, the device and what you open |
| `oauth2.googleapis.com`, `youtube.com/activate` | Only if you sign in | Signing in with a one-time code. The token stays on the TV |
| `github.com/yuliskov/SmartTube` | When the app needs it, usually once per start | A file of settings (`constants.json`) that SmartTube publishes for its clients. Only the request itself is sent, nothing about you |
| `sponsor.ajay.app` (SponsorBlock) | On by default, switchable under Settings | Segments to skip, looked up by the video's id only |
| `returnyoutubedislikeapi.com` | When the player shows a video's details | The dislike count, looked up by the video's id |
| `dearrow-thumb.ajay.app`, `sponsor.ajay.app` (DeArrow) | Only if you turn DeArrow on | Titles and thumbnails written by the community |
| Google Drive | Only if you start a backup to Drive | Your Laterna settings, in your own Drive |
| `dns.google`, `dns.cloudflare.com`, `doh.cleanbrowsing.org` | Only if you choose DNS over HTTPS | Name lookups |
| `github.com/esteemworks/Laterna` | From time to time if "Notify about updates" is on (the default), or when you check by hand under About | Laterna's update file `laterna.json` and, if you install an update, the new APK. Only the request itself is sent |
| `github.com/yuliskov/SmartTubeNext` | Only if you choose the voice search bridge under About | Downloading the bridge app |
| `flagcdn.com` | Where a country flag is shown | The flag picture |

Casting from a phone uses YouTube's own pairing service, the same as the official app. Voice search uses the speech
recognition of the TV's system, under its own privacy terms.

## What stays on the TV

Settings, the sign-in token, search history and the place in each video, in the app's private storage. Uninstalling
Laterna deletes them. A backup goes only where you send it (a file on the device or your Google Drive).

## AI

Laterna's changes were written with Claude (Anthropic) under the author's direction. The app itself contains no AI
and sends nothing to an AI service.

## Contact

Questions about privacy: open an issue in this repository, or report privately as in [SECURITY.md](SECURITY.md).
