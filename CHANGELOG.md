# Changelog

Laterna follows SmartTube's version numbers; each entry names the SmartTube version it is built on.

## 32.87.44 (SmartTube 32.87)

- Laterna for older devices, first of all Fire TV sticks with Fire OS 6 (Android 7.1): an APK of its own, `Laterna-32.87.44-legacy.apk`, with the same look. It looks for its own updates, loads them and offers them at the bell; Android before 12 asks once before it installs one
- Nothing changes for Android 9 and later

## 32.87.43 (SmartTube 32.87)

- The YouTube button's service checks itself: the settings ask the system whether it really runs, and say "Running", "Off" or "Blocked by the TV". Learning no longer says no button came when the service never started
- Where the TV keeps the service from starting (TCL's app boot guard, other makers' autostart guards), Laterna brings it up itself when it starts: it wakes the service's own process first, then switches the service off and on, and tries again up to three times. It needs WRITE_SECURE_SETTINGS, given once over adb
- `tools/Setup-Device.ps1` sets a TV up once for Laterna and Andito, whatever its maker: WRITE_SECURE_SETTINGS, every known autostart switch, no battery limits, then a check that each switched-on service runs. `-Undo` takes it back

## 32.87.42 (SmartTube 32.87)

- The remote's YouTube button can open Laterna, also where YouTube or the TV's own home screen is switched off and the button did nothing: Settings, Laterna, Remote, YouTube button. Off until switched on. A small accessibility service of Laterna's own takes that one button and passes every other key on at once; it reads nothing on the screen and is switched on once in the TV's accessibility settings. The remote of the Dynalink Google TV stick is known, any other remote's button is learned once
- The same page measures how much later keys arrive with the service on, 20 presses without it and 20 with it. When keys reach the service late in daily use, it stops taking keys by itself and the page says when and why

## 32.87.41 (SmartTube 32.87)

- A section name too long for the open drawer (German "Wiedergabelisten" and the like) reads on with Laterna's own ticker while its entry has the focus: a second's wait, then it glides inside its box with faded edges and back. SmartTube's endless marquee drew its moving copy without a clip and ran out over the symbol and past the glass

## 32.87.40 (SmartTube 32.87)

- Cards in rows keep two lines for their title, as in grids: under a short title the channel and the facts stood higher than beside it
- The settings' pages below the first carry the sheet's back button before their title (72, radius 20); Up from the first row reaches it, OK goes back a page
- The search field is 72 high like the other search fields (filter tile 56, microphone 44, text 32) and stands 56 under the glass's top like every shelf's content (it was 100 high, 36 under)
- The chevron at the end of a settings row ends where the switches end (11 px short before)

## 32.87.39 (SmartTube 32.87)

- A channel page's first row heading stands as far under the glass's edge as Home's: the page now aligns its rows as Home does (it stood 20 px higher)
- Grids (Subscriptions, History, Playlists) start where Home's rows start, 56 in from the glass, instead of centring four columns 14 px further in
- Channels: the list and the videos start 56 in from the glass and 56 below its top, as the other shelves' contents; the channels follow each other 8 apart, as the rail's sections, instead of 30

## 32.87.38 (SmartTube 32.87)

- Soft shadows and glows fade out fully: each was cut straight at the distance of its blur, where it still had about a twentieth of its strength (most visible as a line above a focused card's glow)
- The channel picture's shadow is whole: the screen cut it straight at the left
- The settings sheet has its shadow along the left again, and the shadow under the top bar and the clock is no longer cut flat at their foot
- Sign in and Add device: the shadows of the code's panel and of the actions' sheet are no longer cut by the frame around them
- A focused card's glow reaches up past its row's frame toward the heading

## 32.87.37 (SmartTube 32.87)

- A channel's head sits against the glass's top edge instead of in the middle of its band: the notch hanging from the screen's top covered the top of a long name
- The focus coming into the head's controls from the top bar or from the videos lands on Subscribe, the row's first control, not on the control nearest to where it came from

## 32.87.36 (SmartTube 32.87)

- A channel's page has its controls in the head, under the channel's name: Subscribe in the accent, or Subscribed with the accent's check; while subscribed the bell with YouTube's choices (All, Personalized, None, the one in use checked); a tile that searches the channel, whose results come as the first row with the focus on them; a tile that sorts its videos. Left and right stay in the row
- SmartTube's row of search and sorting above a channel's videos is gone in Laterna's look: Up from the videos slid the page down onto it and left an empty band. Up now goes to the controls in the head, and on into the top bar
- A channel's page shows the channel's banner at its top, at the screen's width, fading into a color of the banner, which takes the scene's place. A veil of that color lies behind the name and the controls as far as they reach, so they read on any banner. A switch under Look turns it off
- The head names the channel by its own videos' facts: a video shared with other channels no longer gives it the double name ("Need To Know and 4 more"), and the subscribers show even when the page was opened from a video

## 32.87.35 (SmartTube 32.87)

- The chosen channel's ring in Channels has its glow, a soft light in the accent around it, as the rail's current section has
- The notch on Channels follows the focus: on a channel's row it shows the channel's subscribers, on the videos beside the list each video's facts. It no longer kept the first video's, and after another channel was chosen it no longer stayed empty or showed the first video of the new channel while the focus was still on its row
- On Channels what rolls up fades out at the glass's top edge, in the list of channels and among the videos
- With the videos rolled down the head of Channels stays small when the focus goes back to the channel list; it grew again although the videos were still rolled
- The notch has its page under Look in Laterna's settings, no longer under Player: it shows in the overview too

## 32.87.34 (SmartTube 32.87)

- Channels shows which channel the videos belong to: the chosen channel keeps a ring in the accent around its picture, with room to it and the glow of the rail's current section, and its name in full light. With the focus on the channel the ring glides into a bar left of the row, as the drawer marks its section
- With the focus on a channel in Channels the notch shows the channel and its subscribers, taken from one of its videos
- The list of Channels starts with a field to search the channels (no longer called a filter) and beside it a tile to sort them: Default, Newest upload, Unseen first, Alphabetical. Newest upload orders the channels by the subscriptions feed. Field and tile are flat surfaces on the glass, with the rows' focus plate, and the menu is as wide as they are
- The channel list has a track of its own, and the videos' track lies inside the glass's right edge between its top and the screen's foot, no longer over the cards and cut at both ends
- On Channels the scene in the glass stays still while the head shrinks or grows; it went along with the glass and jumped back afterwards
- In the drawer the section one leaves goes back to the soft strength at once; its name stayed light until the focus had passed over it

## 32.87.33 (SmartTube 32.87)

- On a channel's videos (Channels, a channel's page) the views and the age stand on one line in the soft colour. SmartTube leaves the channel's name out there, and Laterna had put the views in its place, in the accent; only a video of two channels still named a channel there

## 32.87.32 (SmartTube 32.87)

- Channels lies on the shelf of glass as Home does: the channel list is its left column and the videos stand beside it, instead of both lying on the scene. What rolls up stops at the glass's top edge, and the lists no longer slide sideways when the focus moves between them

## 32.87.31 (SmartTube 32.87)

- The channel list under Channels shows each channel as a row of the menus: its picture round, its name beside it, a soft plate on the row with the focus and a point in the accent where there is something new, instead of SmartTube's grey bars
- A channel's page has the bar of the start page at the upper right: search, notifications, account, settings and the clock. Up from the videos leads into it, and the videos come back into place
- A channel's page shows the channel's picture also when it was opened from a video or a link, as long as Laterna has met the channel before
- The comments sheet has the scroll track of the other sheets, clear of the round corners, and its rows the menus' plate

## 32.87.30 (SmartTube 32.87)

- Long titles read on: on the card with the focus a cut title moves up a line at a time after a second and comes back, the player's title runs sideways while it is shown, and so do a channel's name on its card and the heads of menus and sheets
- Holding OK on a card, a search suggestion or a sign-in row lights it softly inside its round corners instead of Leanback's grey circle, which grew past the card and was cut off by the next one
- The head of a video's menu stands as far from the top of the glass as from its sides
- The scroll track in sheets and in the section drawer ends before the round corners instead of running out of the lower corner

## 32.87.29 (SmartTube 32.87)

- Up from the open section drawer into the bar closes the drawer: the page and the bar come back to full light and the bar is used as usual, instead of moving through a greyed bar beside the open drawer
- A release starts the catalog at once, so the app manager finds it within minutes instead of hours

## 32.87.28 (SmartTube 32.87)

- Notch in the overview: when the focus leaves the cards (the bar, the section drawer, a menu), it shows only the time and the date. Back on a card, its facts return
- The facts of the cards around the focus are loaded ahead, a few at a time and the nearest first, so the notch and the channel pictures on the cards are there at once
- Under Settings, Laterna, Notch, "In the overview", "Card facts stay" chooses how long a card's facts show: 3, 5, 7 or 10 seconds, or while the card has the focus
- The notch keeps one depth like a real cutout, in the overview and in the player alike, so it no longer grows downwards when a video opens. Only its size changes it
- On a TV that scales the picture up, nothing behind the notch shows above it in the overview either

## 32.87.27 (SmartTube 32.87)

- Notch in the overview: it tells the time and the date in place of the clock in the bar, and beside them what the card with the focus does not show: the channel with its picture and subscribers, a video's likes and dislikes, how long a live has run and how many watch it. On the home page, in the search and on a channel's page
- Under Settings, Laterna, Notch, "In the player" and "In the overview" each have their own switch and their own left and right side. The overview's notch is off until it is switched on
- The date is a switch of its own, "Show the date", and stands beside the time. A side that showed the date is free now and the switch is on
- Subscribers read short: "613K subs"
- A channel the notch has met shows its picture on its cards at once

## 32.87.26 (SmartTube 32.87)

- Top bar with Andito's measures: 88 high, 40 from the top and the right edge, the points 72 with 4 between. The point with the focus names itself, its name coming out beside the symbol, instead of a tooltip
- The account sits in the bar between the notifications and the settings, its picture as big as the symbols; OK opens the account's settings
- The clock stands in a glass of its own right of the bar, the time and the short date beside each other
- The section list is a drawer at the left edge: closed it lies flush against the edge, with the focus it slides out with the names left of the symbols. It is as high as its entries need and stays in the middle of the screen; Right closes it
- While the drawer is open, what lies on the page and in the bar fades and the screen takes a light tint; the glass stays milky, and the drawer casts a clearer shadow
- A section's menu (hold OK or the menu key) opens beside its entry as a small menu instead of the sheet from the right; Move up and Move down keep the page shown and the menu goes along with the entry. Home stays first and cannot be moved
- The app's name beside the page title fades in when the head grows back
- Rows that scroll up no longer show past the rounded upper corners of the glass

## 32.87.25 (SmartTube 32.87)

- Light mode: the symbols of the settings and the EsteemWorks name under About are dark on the light glass instead of white on white

## 32.87.24 (SmartTube 32.87)

- Notch: a small size, flatter and with smaller type. Under Settings, Laterna, Notch, "Size" chooses Normal or Small, and a change shows at once, also while a video plays

## 32.87.23 (SmartTube 32.87)

- Player: the likes, the dislikes and the channel's subscribers are back, on a quiet line of their own under channel, chapter, views and date, the likes and dislikes behind the thin thumbs of the buttons
- Comments: the thumb, the reply arrow and the heart stand level with their numbers instead of hanging below them

## 32.87.22 (SmartTube 32.87)

- Light mode: light glass and dark text as in Andito, with a day picture behind it. Under Settings, Laterna, "Light and dark" chooses Like Andito (the default while Andito is installed), With the sun, Light or Dark. The change shows at once, the old look fading into the new one
- Every background has its day: the lanterns and the lanterns in depth by day, the magic lantern in both forms as a matinee with the house lights up
- The player and anything over a video stay dark, and so does an OLED background in every mode
- New background "Plain", without a picture, as Andito's: a few arcs of almost the same grey with a breath of the accent, light or dark with the mode, and as "Plain, OLED" in black with fine arcs in the accent

## 32.87.21 (SmartTube 32.87)

- Player: buttons chosen for the bar, or switched on or off in the player settings, show at once, without opening the video again. Play, back and next still follow on the next video
- Player: the SponsorBlock symbol sits in the middle of its button and is as large as the others
- Long texts: Down and Up choose the links and time codes one after the other, OK opens the chosen one; where none is left in sight, Down and Up read on. A short text with links takes the focus for them
- Kit piece `ReadingPane` version 2

## 32.87.20 (SmartTube 32.87)

- Search: OK on a suggestion, one from your history too, searches at once, also after a first search. Before, the focus fell into the field and the search stopped until it was started from the keyboard

## 32.87.19 (SmartTube 32.87)

- Long texts (a video's description, Privacy and notices) are read to their end: Down and Up scroll by a page, the scroll track shows where you are, and OK opens the topmost link or time code in sight. Text that fits takes no focus
- Kit piece `ReadingPane` version 1

## 32.87.18 (SmartTube 32.87)

- Player: the glass is frosted and the video dimmed the first time the controls come up, not only after they were hidden and shown again

## 32.87.17 (SmartTube 32.87)

- Player: the glass is never clear over the video. Its frost loads first, and until it has come the glass is dark instead of a light tint

## 32.87.16 (SmartTube 32.87)

- Player: the button groups are frosted the first time the controls come up, and stay frosted while they are small with the focus on the bar

## 32.87.15 (SmartTube 32.87)

- Player: the frosted glass is darker, as dark as Home's over its night scene, and frosted the first time the controls come up

## 32.87.14 (SmartTube 32.87)

- Player: all its glass is frosted, the pane under the rows, the button groups, tooltips and menus. Over a video there is nothing to blur, so the video's thumbnail, blurred, shows through the glass, as Home's glass shows its scene. The pane used to dim the moving picture only and read as clear glass
- Player: the veil under the open controls is a step deeper, so the text stands out more from the video

## 32.87.13 (SmartTube 32.87)

- Player: the pane behind the rows reads as milky glass, a step lighter than the veil, with light from above and its edge line. Over a video it had looked like the veil itself

## 32.87.12 (SmartTube 32.87)

- Player: Down from the controls brings up a pane of glass behind the suggestions and the other rows, as on Home; it goes again on Up. The rows start where Home's do, long rows run to the edge, short ones spread over the width, the rows fade at the pane's edges and a thin track shows where one is. The controls stay as they are
- Account: Up from Home in the rail reaches the account again after a search. The search page had taken its place, so Up went to the search
- Search: the suggestion with the focus shows it, with the light plate and its ring
- Search: the field with the focus is lit evenly and calmly, without the glare over its upper half
- Settings, menus, notices and choice pages fade into the glass at the top and the bottom while more lies past them, and a thin track shows where one is. The settings used to be cut hard at the bottom
- Player: on a TV that draws its interface smaller and scales it up to 4K, no line of video shines through above the notch any more
- Accent: the choice that follows the home screen is called Like Andito
- Updates: without the EsteemWorks app manager, Laterna updates itself in the background every six hours on Android 12 and later, never while it is shown or plays (with the screen off it may). Settings, Laterna, Update automatically turns it off. Where Android wants to ask, the update keeps waiting at the bell

## 32.87.10 (SmartTube 32.87)

- Player: the veil lies lightly over the whole picture and is a step darker under the title and the buttons, so the words read on a bright video
- Player: with the notch on, the clock beside the title no longer flashes up each time the controls come up
- Notch: the date can stand beside the time, left or right
- Comments: no grey box beside the picture when moving between comments, only the focus plate. The fades lie on the list's own edges, no comment shows on past them, and the comment with the focus stands clear of them

## 32.87.9 (SmartTube 32.87)

- Menus: every action in the menu of a video, a channel or the rail has its symbol before its name
- Menu of a video: the head shows what it is about, the video's picture, its title, the channel with its picture, views and age
- Cards: the channel's picture stands before its name once Laterna has met the channel, in the player or on a channel card. The channel and the facts below the title are on two lines again on Home, where YouTube had changed how it separates them

## 32.87.8 (SmartTube 32.87)

- The bell has a real sheet: an update for Laterna comes first, then the notifications, the new ones apart from the earlier ones, each with its thumbnail, channel and time. OK plays, holding OK offers Play, Add to queue and Hide. Signed out, with nothing new, or when YouTube does not answer, the sheet says so and offers the one thing to do. The bell is lit while its sheet is open and has a point when something new waits
- Player: the buttons name themselves in a tooltip under their group instead of growing; Next shows the next video with its picture and title. Long names no longer stretch the bar
- Player: the playback mode is a page of choices with every mode, the one that is on checked, instead of a button that cycles through modes you cannot see
- Player: More ends with the settings that act on the player: the notch, the buttons in the bar and all player settings
- Player: while the bar has the focus for seeking, the buttons below step back, smaller and fainter, and grow back when the focus goes down to them
- Player: the veil behind the controls is lighter and goes on evenly under the suggestions, without an edge when you scroll down
- Player: Up with the controls hidden opens them again. Skipping to the next chapter with Up stays a choice in the player settings
- Notch: with the progress line on, the notch is a little taller, so the line no longer sits tight under the pictures
- Backgrounds: Lanterns and Magic lantern also come in depth, layers from far to near with the far ones soft and mist between them, each also as an OLED cut. Choose them under Settings, Laterna, Background

## 32.87.7 (SmartTube 32.87)

- Player: the clock now hangs from the top edge in the middle as a small black notch, instead of the corner where subtitles and logos live. Beside the time it can show the channel's picture, a progress ring, the time left, when the video ends, its likes or the chapter's number; a thin line shows how far the video is, and a chapter that begins is named for a few seconds. All of it is set under Settings, Laterna, Notch
- Player: the buttons name themselves when they get the focus, the button grows to hold its name and the others move aside. The tooltips are gone: they stayed on the picture as lone labels when the controls hid, and stood over each other
- Comments and live chat in Laterna's sheet: one row per comment with the picture, the author and the age, the words, and likes and replies as symbols; no bubbles. The player button is called Comments
- Chapters as a row of cards under the controls, each with its title and start time
- More: the further actions with their own symbols, and Unsubscribe named as such while subscribed

## 32.87.6 (SmartTube 32.87)

- Player: no more crashes on TVs with a Realtek chip (the TCL among them) while moving through the player. The glass of the buttons took its color from frames copied out of the playing video, and the driver of those TVs crashed in that copy; it now takes its color from the video's thumbnail, once per video

## 32.87.5 (SmartTube 32.87)

- Signed out, the first start stays on Home, which shows the sign-in hint, instead of jumping to Music; Music is one step down the menu

## 32.87.4 (SmartTube 32.87)

- Signed out, the account row at the top of the menu lights up again when the focus comes to it; it stayed dark after a while (the light lost its link to the row)
- The first start after an install or an update shows the right background at once: the scene as it was last built, or the plain night of the start window, never the older picture of the town
- Sign in: the code to scan sits on a square card, centred on the code and the words beside it, and no longer higher than them
- Backup: the folder on Google Drive and in Documents is called LaternaBackup, and Laterna's own settings (colors, background, glass, motion, the player's bar) are backed up and restored with the rest
- Checks before every release keep the account row's light, the start background, the code's place and the backup's contents from going back

## 32.87.3 (SmartTube 32.87)

- Player: the chapter that plays stands in the line of facts, beside the channel, and no longer as a line of its own
- Player: choose which buttons sit in the bar and which go under More, under Settings, Laterna, Player
- Player: the glass of the buttons takes a little of the picture's color, slowly and without a live blur; it holds still while you move through the buttons
- Player: a full layout pass ran in every frame for as long as the player was open; it no longer does, which saves the Chromecast about half of Laterna's processor time while a video plays
- Player: the date is a plain readout at the right, no longer a plate that looked like a button
- Tooltips as labels: a dark plate with a small pointer, above the group of buttons, after half a second of rest
- Corners: no more pills; a corner is at most a third of the shorter side, on the player's groups, the microphone, the search field and the empty state's button
- A found update waits at the bell in the top bar, marked with a point, and no longer as a section at the top of the menu; the bell offers it first
- The round launcher icon of Google TV has no white corners any more (adaptive icon)
- German for Laterna's own settings

## 32.87.2 (SmartTube 32.87)

- Signed in, the menu shows the account's name beside its picture, not "Sign in"
- The account row lights up only while it has the focus
- OK on the account opens the account dialog: another account, add an account, or none; it no longer switches straight to the next account

## 32.87.1 (SmartTube 32.87)

The first version of Laterna.

- The look of Andito on every screen: a night scene, frosted glass, soft shadows, one focus, Bricolage Grotesque
- A rail on the left that grows into the menu; sections switch on OK
- A calmer first menu on a fresh install: Home, Subscriptions, History, Playlists, Channels and Music; the other sections can be switched on under Settings, Sections
- The menu opens and closes more smoothly, and the scene holds still while the remote is in use
- Search as a page in the glass: the field on top, suggestions and results below it
- Player: a floating dock of glass over the picture, the bar over the full width, eleven buttons and the rest under More, an info line of channel, views and date
- Suggestions under the player work again, and SponsorBlock segments carry the SponsorBlock logo and their own colors
- Settings: a section "Laterna" with accent, background and motion; a new accent shows at once, without a restart
- Backgrounds drawn in code: a lantern terrace by default, and a magic lantern show
- A clearer focus on cards: a white ring and the accent as a glow under the card
- The signed-out Home opens with the focus on Sign in
- Sign-in and "Add device" with the scene behind two glass sheets and the QR code on a white card
- About page naming SmartTube as the base; made with AI
- Own icon, banner and start window
- Light accents keep white symbols at 3:1 contrast
- Android 9 or later
