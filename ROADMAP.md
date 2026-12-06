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
- **Chapters as a row.** The chapters of a video as cards above the suggestions, the current one lit.
- **Search history in the glass.** Recent searches as chips under the field, removable one by one.

## Ideas without a plan yet

- A screensaver from the scene: the background alone, slowly moving, with the clock as a plain readout.
- A "continue watching" row at the top of Home that does not need an account (from the watch history kept on the TV).

## Rules that stay

- No pills: a corner is at most a third of the shorter side.
- Readouts are plain text, gathered at the end, never between controls.
- A menu opened anew starts at its top; only going back restores the place.
- Measure on the Chromecast with Google TV before a release: frame time with `dumpsys gfxinfo`, and no layout pass in
  frames where nothing changes size.
