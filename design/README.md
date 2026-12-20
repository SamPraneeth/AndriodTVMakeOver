# Android TV makeover: glass design (final)

This folder is a **design only** alternative look for the custom home screen (launcher) on a TCL 55" Google TV. There is no TV code here and nothing has been installed on the TV.

**The owner picked this glass look as the final design.** It has the same screens, content and fixes as [design review 2](https://github.com/SamPraneeth/AndriodTVMakeOver/tree/design-review-2/design), restyled as frosted panels over a full-screen movie picture, plus tv-reviewer's last fixes before building (listed below).

It is an original design inspired by the frosted-glass style of TV home screens such as Apple's. No Apple screens, icons, wallpapers, logos or names are used. The backdrop is drawn from simple shapes (a lighthouse at dusk for the sample movie), and the type is Inter, a free font.

**All titles, posters, cast names, ratings, input names and app icons are samples.** Posters are drawn shapes and app icons are lettered placeholders (N, P, Y, ...). In the real build, each app's icon would be the icon already installed on the TV.

> **Before any build:** glass, focus and text size get checked on the real 55-inch TV from the sofa. Live blur is the most demanding part of this look (see Speed below).

## Last fixes before building

tv-reviewer asked for these once the glass look was picked. All are in:

| # | Fix | What changed |
|---|-----|--------------|
| 1 | Focus hard to see on white buttons | The focus ring is now a 4 px dark gap, then a 4 px white ring, so it shows on white buttons (Open in Netflix, Resume, Fast) as well as on glass. |
| 2 | Live blur is heavy for a TV | Each movie picture is blurred **once** when it loads and reused behind the panels, not blurred live every frame. A new picture fades in over 400 ms. |
| 3 | "Go back to Google TV home" can't work from the app | An app can't switch Google's home back on, so the card now shows the one Mac command, on screen or by QR code, in place of a one-press button. |
| 4 | Home usually has nothing to continue | New board **1b** shows Home without the Continue card. The movie picture fills the right side, so it still looks complete. |
| 5 | IMDb QR code too small from the sofa | The code is larger on Details, and OK on it makes it about 1.9 times bigger (hover it in the HTML to see). |
| 6 | "Needs your yes" didn't say what happens next | Pressing it records your yes, and the row then shows the one command to run on your Mac. The app name in the command is a sample. |
| 7 | "Play on Netflix" may not open the exact movie | The button now says **Open in Netflix**. It says Play only where a link to the exact title is known to work. |
| 8 | HDMI and Android settings untested | HDMI switching and the Picture, Sound, Wi-Fi and Inputs shortcuts get checked on the real TCL TV before building. |
| 9 | Too many scores | Posters show the IMDb score only, and the Rotten Tomatoes score appears while a poster has focus. Rotten Tomatoes audience and Letterboxd are gone. A score is hidden when there is none (Glasshouse has no Rotten Tomatoes score, to show this). Sample numbers match across screens. |
| 10 | Rating badges | Each rating has a small mark of our own (a star for IMDb, a ring that fills to the percent for Rotten Tomatoes, three bars for Metacritic) next to the site's name in text. These aren't the sites' logos and don't imitate them. |

## The glass look

| Part | How it looks |
|------|--------------|
| Backdrop | The movie's own picture fills the screen. On Search and Home scrolled down it is blurred and darkened, so text on top stands out. With no movie (Apps, Settings) it is soft colour light. |
| Panels | Dark frosted glass: 67% dark tint, 36 px blur, a thin light edge and a highlight along the top. Small buttons and chips use a lighter version. |
| Text | White, and a light grey (#E3E8F0) for secondary lines. Inter 600 to 700 for titles, 500 for body. |
| Colour | Kept quiet: white and the movie's own colours. Small coloured marks for the ratings, and amber for "Needs your yes". |
| Main button | Solid white (Open in Netflix, Resume), and the biggest button wherever it appears, so it never looks like just another glass button. |

## Focus (the hover animation)

One thing has focus at a time, and it shows it three ways, all at once:

1. **Lift:** it moves 8 px toward you and grows to 1.06× (list rows: 2 px and 1.02×). 220 ms, ease-out (0.23, 1, 0.32, 1).
2. **Glow:** a ring made of a 4 px dark gap and a 4 px white ring, with a soft white glow. The dark gap keeps it visible on white buttons. This is the only ring on screen.
3. **Light pass:** a band of light sweeps across it once (700 ms) when focus lands. Poster art also shifts a few pixels for depth.

The current page in the sidebar is a filled icon with a side bar, never a ring. If the TV's "remove animations" setting is on, focus shows the ring only: no lift, light pass or art shift. Holding an arrow jumps focus with no animation.

## Ratings

| Where | Ratings shown |
|-------|---------------|
| Home, Tonight's pick | IMDb, Rotten Tomatoes, Metacritic |
| Home, posters | IMDb, plus Rotten Tomatoes while the poster has focus |
| Home scrolled down, Trending | IMDb, in the row text |
| Search, movie card | IMDb, Rotten Tomatoes, Metacritic |
| Movie details | IMDb, Rotten Tomatoes, Metacritic |

**Where the numbers come from:** the OMDb API (a free key with a daily limit) returns the IMDb rating, the Rotten Tomatoes critics score and the Metacritic score. When OMDb has no score for a site, that badge is left out. All scores shown are samples.

The site names are shown as plain text next to our own marks. A real app would check each site's terms for showing its scores.

## Contrast check

Glass over a picture can make text hard to read, so every piece of text on the six TV screens was measured against what is really behind it. The check renders each screen with the text hidden, then compares each text colour with the lightest 2% of pixels under that text (the worst case). The script is in [tools/](tools/).

| Screen | Texts checked | Lowest contrast | Where |
|--------|---------------|-----------------|-------|
| 1 · Home | 45 | 9.7:1 | "Continue" label |
| 1b · Home, nothing to continue | 40 | 11.8:1 | row subtitle |
| 2 · Home, scrolled down | 36 | 8.0:1 | "Inputs" heading |
| 3 · Search | 56 | 9.3:1 | keyboard keys |
| 4 · Movie details | 40 | 8.0:1 | plot text on the picture |
| 5 · Apps and bloatware | 49 | 4.9:1 | "Your apps" label |
| 6 · Settings | 25 | 6.5:1 | subtitle |

Every text passes 4.5:1. The checker skips text that is hidden until focus (the Rotten Tomatoes score on posters), which sits on a dark backing when it shows. To stay safe with any movie picture, text that sits straight on the picture has a dark wash behind it (left and bottom of Home and Details), and the panel tint is strong enough that white text on a panel still passes 6.3:1 even if the picture behind it were pure white (grey text 5.1:1).

## Speed on the TV

Live blur makes the TV's graphics chip work harder than solid panels, and Google TV sets have modest chips. The design keeps the cost down:

- Each movie picture is blurred once when it loads, and panels show that blurred copy behind them, so nothing is blurred live. The HTML mockups draw the frosting with CSS blur only to show the look.
- A new backdrop fades in over 400 ms instead of re-blurring.
- No video plays behind the glass. A trailer plays only when you press Trailer.

This would be tested on the real 55" set first. If it stutters, the same screens switch to **solid panels** (the reduced-transparency version below), which keeps the layout and contrast.

## Reduced transparency

There is a solid version of every panel: the same layout with a solid dark fill (#1A2133) and no blur. It is used when the TV is too slow for live blur, or when see-through effects are turned off. In the HTML it follows `prefers-reduced-transparency`, and the focus sheet (screen 7) shows glass and solid side by side.

## The screens

Each screen has a TV view at 1920x1080 and a "board" picture with the design notes underneath. Orange pins (Q) point to the owner's questions. In the notes, blue badges (R) are review points from review 2 and teal badges (G) are notes about the glass look.

| # | Screen | TV view | Board with notes |
|---|--------|---------|------------------|
| 1 | Home | [picture](png/1-home.png) | [board](png/1-home-board.png) |
| 1b | Home, nothing to continue | [picture](png/1b-home-nothing-to-continue.png) | [board](png/1b-home-nothing-to-continue-board.png) |
| 2 | Home, scrolled down | [picture](png/2-home-scrolled.png) | [board](png/2-home-scrolled-board.png) |
| 3 | Search | [picture](png/3-search.png) | [board](png/3-search-board.png) |
| 4 | Movie details | [picture](png/4-details.png) | [board](png/4-details-board.png) |
| 5 | Apps and bloatware | [picture](png/5-apps.png) | [board](png/5-apps-board.png) |
| 6 | Settings | [picture](png/6-settings.png) | [board](png/6-settings-board.png) |
| 7 | Focus and motion | (board only) | [board](png/7-motion-board.png) |

## Pictures

### 1 · Home
![Home](png/1-home.png)

### 1b · Home, nothing to continue
![Home, nothing to continue](png/1b-home-nothing-to-continue.png)

### 2 · Home, scrolled down
![Home, scrolled down](png/2-home-scrolled.png)

### 3 · Search
![Search](png/3-search.png)

### 4 · Movie details
![Movie details](png/4-details.png)

### 5 · Apps and bloatware
![Apps and bloatware](png/5-apps.png)

### 6 · Settings
![Settings](png/6-settings.png)

### 7 · Focus and motion
![Focus and motion](png/7-motion-board.png)

## What stayed the same as review 2

All ten review points: text 28 px and up (labels 24 px and up), the Go back to Google TV home card, the extras checklist (Safe, Your yes, Off via your Mac), total memory only, animation speed marked Needs one-time setup, one focus ring with the current page as a fill and side bar, Drama and sci-fi for you, Trending marked as not personal, IMDb as a QR code, a calm Home (Tonight's pick, Continue and one row), HDMI inputs, Android settings shortcuts, the on-screen keyboard, the Continue card with the app icon only when progress exists, app icons inside poster cards, and the We can't add memory note.

## What to look at in review

- Do the last fixes above read clearly from the sofa?
- Is text on the glass and on the picture easy to read?
- Is there ever more than one ring on screen, and does the main white button always stand out?
- Is the movie picture behind the menu nice to have, or a distraction?

## How the pictures were made

The PNGs were drawn in a headless Chromium browser from the same HTML, so the blur and glass show as a browser draws them. The [screens/](screens/) pages are the reference: open them in a desktop browser at 1920 px wide and hover cards to see the focus animations. [screens/index.html](screens/index.html) links them all. [source/](source/) holds the design canvas files (`*Glass.dc.html` plus the canvas's `canvas.json`, which also lists the version 1 and 2 boards kept on the other branches). [tools/](tools/) has the generator (`glass.py`) and the contrast check (`contrast.js`, `contrast.py`).
