# Android TV makeover: design review, glass version

This folder is a **design only** alternative look for the custom home screen (launcher) on a TCL 55" Google TV. There is no TV code here and nothing has been installed on the TV.

It has the same screens, the same content and every fix from [design review 2](https://github.com/SamPraneeth/AndriodTVMakeOver/tree/design-review-2/design). Only the look changes: frosted, see-through panels float over a full-screen movie picture, with soft light edges and a lift toward you on focus. Compare this branch with `design-review-2` and pick the one you like better.

It is an original design inspired by the frosted-glass style of TV home screens such as Apple's. No Apple screens, icons, wallpapers, logos or names are used. The backdrop is drawn from simple shapes (a lighthouse at dusk for the sample movie), and the type is Inter, a free font.

**All titles, posters, cast names, ratings, input names and app icons are samples.** Posters are drawn shapes and app icons are lettered placeholders (N, P, Y, ...). In the real build, each app's icon would be the icon already installed on the TV.

> **Before any build:** glass, focus and text size get checked on the real 55-inch TV from the sofa. Live blur is the most demanding part of this look (see Speed below).

## The glass look

| Part | How it looks |
|------|--------------|
| Backdrop | The movie's own picture fills the screen. On Search and Home scrolled down it is blurred and darkened, so text on top stands out. With no movie (Apps, Settings) it is soft colour light. |
| Panels | Dark frosted glass: 67% dark tint, 36 px blur, a thin light edge and a highlight along the top. Small buttons and chips use a lighter version. |
| Text | White, and a light grey (#E3E8F0) for secondary lines. Inter 600 to 700 for titles, 500 for body. |
| Colour | Kept quiet: white and the movie's own colours. Colour tags only for review-site ratings, and amber for "Needs your yes". |
| Play | Solid white, and the biggest button wherever it appears, so it never looks like just another glass button. |

## Focus (the hover animation)

One thing has focus at a time, and it shows it three ways, all at once:

1. **Lift:** it moves 8 px toward you and grows to 1.06× (list rows: 2 px and 1.02×). 220 ms, ease-out (0.23, 1, 0.32, 1).
2. **Glow:** a 4 px white ring with a soft white glow. This is the only ring on screen.
3. **Light pass:** a band of light sweeps across it once (700 ms) when focus lands. Poster art also shifts a few pixels for depth.

The current page in the sidebar is a filled icon with a side bar, never a ring. If the TV's "remove animations" setting is on, focus shows the ring only: no lift, light pass or art shift. Holding an arrow jumps focus with no animation.

## Ratings from several review sites

Ratings now come from more than IMDb. Each site has its own badge in our style: a coloured tag with the site's name and the score next to it. No official logos are used.

| Where | Ratings shown |
|-------|---------------|
| Home, Tonight's pick | IMDb, Rotten Tomatoes critics, Rotten Tomatoes audience, Metacritic |
| Home, posters | IMDb and Rotten Tomatoes critics (two, so the art isn't crowded) |
| Home scrolled down, Trending | IMDb and Rotten Tomatoes critics, in the row text |
| Search, movie card | IMDb, Rotten Tomatoes critics and audience, Metacritic |
| Movie details | All five: IMDb, Rotten Tomatoes critics and audience, Metacritic, Letterboxd |

**Where the numbers would come from:** the OMDb API (a free key with a daily limit) returns the IMDb rating, the Rotten Tomatoes critics score and the Metacritic score. Rotten Tomatoes audience scores and Letterboxd ratings have no official free API, so those two are shown **if a source is found**. If none is, their badges are left out and the rest stay. All scores shown are samples.

## Contrast check

Glass over a picture can make text hard to read, so every piece of text on the six TV screens was measured against what is really behind it. The check renders each screen with the text hidden, then compares each text colour with the lightest 2% of pixels under that text (the worst case). The script is in [tools/](tools/).

| Screen | Texts checked | Lowest contrast | Where |
|--------|---------------|-----------------|-------|
| 1 · Home | 53 | 8.0:1 | Rotten Tomatoes chips on posters |
| 2 · Home, scrolled down | 36 | 7.3:1 | "Inputs" heading |
| 3 · Search | 58 | 8.0:1 | "RT critics" badge |
| 4 · Movie details | 43 | 7.6:1 | Letterboxd score |
| 5 · Apps and bloatware | 47 | 4.9:1 | "Your apps" label |
| 6 · Settings | 25 | 6.5:1 | subtitle |

Every text passes 4.5:1. To stay safe with any movie picture, text that sits straight on the picture has a dark wash behind it (left and bottom of Home and Details), and the panel tint is strong enough that white text on a panel still passes 6.3:1 even if the picture behind it were pure white (grey text 5.1:1).

## Speed on the TV

Live blur makes the TV's graphics chip work harder than solid panels, and Google TV sets have modest chips. The design keeps the cost down:

- The blurred backdrop on Search and Home scrolled down is one still picture, blurred once, not a live blur.
- Only two or three live glass panels are on screen at once.
- No video plays behind the glass. A trailer plays only when you press Trailer.

This would be tested on the real 55" set first. If it stutters, the same screens switch to **solid panels** (the reduced-transparency version below), which keeps the layout and contrast.

## Reduced transparency

There is a solid version of every panel: the same layout with a solid dark fill (#1A2133) and no blur. It is used when the TV is too slow for live blur, or when see-through effects are turned off. In the HTML it follows `prefers-reduced-transparency`, and the focus sheet (screen 7) shows glass and solid side by side.

## The screens

Each screen has a TV view at 1920x1080 and a "board" picture with the design notes underneath. Orange pins (Q) point to the owner's questions. In the notes, blue badges (R) are review points from review 2 and teal badges (G) are notes about the glass look.

| # | Screen | TV view | Board with notes |
|---|--------|---------|------------------|
| 1 | Home | [picture](png/1-home.png) | [board](png/1-home-board.png) |
| 2 | Home, scrolled down | [picture](png/2-home-scrolled.png) | [board](png/2-home-scrolled-board.png) |
| 3 | Search | [picture](png/3-search.png) | [board](png/3-search-board.png) |
| 4 | Movie details | [picture](png/4-details.png) | [board](png/4-details-board.png) |
| 5 | Apps and bloatware | [picture](png/5-apps.png) | [board](png/5-apps-board.png) |
| 6 | Settings | [picture](png/6-settings.png) | [board](png/6-settings-board.png) |
| 7 | Focus and motion | (board only) | [board](png/7-motion-board.png) |

## Pictures

### 1 · Home
![Home](png/1-home.png)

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

- Which look is better on a TV from the sofa: version 2's lavender and plum, or this glass one?
- Is text on the glass and on the picture easy to read?
- Is there ever more than one ring on screen, and does Play always stand out?
- Is the movie picture behind the menu nice to have, or a distraction?

## How the pictures were made

The PNGs were drawn in a headless Chromium browser from the same HTML, so the blur and glass show as a browser draws them. The [screens/](screens/) pages are the reference: open them in a desktop browser at 1920 px wide and hover cards to see the focus animations. [screens/index.html](screens/index.html) links them all. [source/](source/) holds the design canvas files (`*Glass.dc.html` plus the canvas's `canvas.json`, which also lists the version 1 and 2 boards kept on the other branches). [tools/](tools/) has the generator (`glass.py`) and the contrast check (`contrast.js`, `contrast.py`).
