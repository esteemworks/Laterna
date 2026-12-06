# Backup to Google Drive

## What Laterna does now (32.87.4)

- The backup lives in a folder of its own on Google Drive, `LaternaBackup/io.github.esteemworks.laterna`, and the
  local backup in `Documents/LaternaBackup`. SmartTube uses `SmartTubeBackup`.
- Laterna's own settings (`shared_prefs/laterna.xml`: colors, background, glass, motion, the player's bar and the rest
  of Laterna's choices) are part of the backup and come back with a restore, together with SmartTube's settings.
- Inside the folder the backup is the same as SmartTube's: `backup.zip` with `shared_prefs` and `files`.

## What still says SmartTube, and why

Google's consent screen ("... wants to access your Google Account") shows the name of the Google Cloud project behind
the OAuth client. Laterna does not have a client of its own yet: like SmartTube, it loads the client ID and secret at
run time from SmartTube's release (`constants.json` on github.com/yuliskov/SmartTube, read in MediaServiceCore,
`ConstantsService`). So the consent screen shows SmartTube's project name.

A client of Laterna's own needs a Google account to create it. That cannot be done without one, so it waits for the
owner of the project. Until then everything works as it is.

## The steps, once (about 15 minutes)

Use a Google account that may own the project for good. A separate account for EsteemWorks is better than a personal
one.

1. Open console.cloud.google.com, create a project named **Laterna**.
2. APIs and services, Library: enable the **Google Drive API**.
3. Google Auth Platform, Branding: app name **Laterna**, a support email, audience **External**. No logo: a logo
   needs Google's brand review.
4. Google Auth Platform, Data access: add the scope `https://www.googleapis.com/auth/drive.file` (non sensitive, no
   review needed).
5. Google Auth Platform, Audience: **Publish app** (status "In production"). In "Testing" a sign-in only lasts seven
   days.
6. Google Auth Platform, Clients, Create client: type **TVs and Limited Input devices**, name **Laterna TV**.
7. Put the client ID and the client secret into the repository esteemworks/laterna as Actions secrets
   `LATERNA_DRIVE_CLIENT_ID` and `LATERNA_DRIVE_CLIENT_SECRET`. Not into a file and not into a chat.

The client secret of a TV client is not a secret in the strict sense (Google says so for installed apps), but it stays
out of the repository all the same.

## What happens after that

- The release workflow passes both values into the build, and Laterna answers the request for `constants.json` with
  its own client, falling back to SmartTube's when the values are missing.
- The consent screen then says Laterna.
- Everyone signs in once more: a sign-in belongs to one client.
- With `drive.file`, a client sees only the files it made itself. A backup made after the switch is then no longer
  visible to SmartTube, and the backups made before the switch are no longer visible to Laterna. A backup in a format
  SmartTube can read as well is planned for later (see `ROADMAP.md`).
