# Roadmap

What Laterna takes on next, in rough order. Larger changes to the look start as a design in Claude Design and follow
the family's rules in EsteemWorks.Kit (`tv/STYLESHEET.md`) before any code. Done items move to `CHANGELOG.md`.

## Next

- **Light mode for morning and day.** A light scene and light glass from the morning until the evening, switching on its
  own by the time of day or set by hand under Settings, Laterna. Needs its own tokens in the Kit (glass, text, focus
  glow on light ground) and a light version of each background. Design first.
- **A background for each world.** The scene follows the section: the lantern terrace for Home, a calmer one for Music,
  a stadium at night for Sports, and so on. Each drawn in code like the two we have, still holding still while the
  remote is in use.
- **The channel's page in the glass.** Banner, name and subscribers over the scene, the uploads as rows below. Only
  testable with an account, so it waits for a test account that is not a person's own.

## Later

- **The player's More as a sheet.** The buttons that are not in the bar as a grid of tiles instead of a list, with the
  bar's choice editable right there.
- **The chapter that plays, lit.** Since 32.87.7 the chapters are a row of cards; the one that plays should carry a
  mark and its own progress (design: canvas "Laterna player redesign", B2).
- **The notch's other moments.** SponsorBlock skips with the length skipped, up next in the last seconds, live viewers,
  speed when it is not 1x (canvas N3), each switchable on the notch's page.
- **The description as a sheet.** The video's description, its links and facts in the sheet of comments (canvas D5).
- **Suggestions on a glass shelf.** The rows under the player on the family's shelf instead of Leanback's (canvas B3).
- **Customizing and arranging.** One way to choose and order the items of the context menu, the player's buttons and
  the rows, the family's logic from EsteemWorks.Kit issue 2.
- **The bell's sheet while it loads.** Since 32.87.8 the sheet opens once the notifications have come (about a second);
  a loading row in the sheet would answer at once. Channel pictures in the rows instead of the thumbnail, if YouTube
  sends them.
- **Rules that stay, for every screen.** No setting that cycles and settings reachable where they act (both since
  32.87.8 in the player): go through the other screens' menus for the same.
- **Search history in the glass.** Recent searches as chips under the field, removable one by one.
- **The backup under Laterna's own name at Google too.** Google's consent screen still shows SmartTube's project,
  because Laterna signs in to Drive with SmartTube's client. Waits for a Google Cloud project of Laterna's own; the
  steps are in `docs/DRIVE-BACKUP.md`.
- **A backup SmartTube can read as well.** One file that SmartTube's restore understands, so moving between the two
  keeps the settings, also once Laterna has a Drive client of its own.

## Ideas without a plan yet

- A screensaver from the scene: the background alone, slowly moving, with the clock as a plain readout.
- A "continue watching" row at the top of Home that does not need an account (from the watch history kept on the TV).

## Rules that stay

- No pills: a corner is at most a third of the shorter side.
- No setting cycles: two values are a switch, more a page of choices. A setting is reachable where it acts.
- Readouts are plain text, gathered at the end, never between controls.
- A menu opened anew starts at its top; only going back restores the place.
- Measure on the Chromecast with Google TV before a release: frame time with `dumpsys gfxinfo`, and no layout pass in
  frames where nothing changes size.
