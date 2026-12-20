# Android TV makeover: design review 2

This folder is the second **design only** proposal for a custom home screen (launcher) on a TCL 55" Google TV. There is no TV code here and nothing has been installed on the TV. It reworks [design review 1](https://github.com/SamPraneeth/AndriodTVMakeOver/tree/design-review-1/design) around tv-reviewer's ten points and a second-opinion review. Compare the two branches side by side.

The look keeps the same identity as review 1: airy lavender, a white panel, plum feature cards and rounded corners, an original design inspired by the style of a Dribbble "Music Player" shot. No artwork from that shot is copied.

**All titles, posters, cast names, ratings, input names and app icons are samples.** Posters are drawn shapes and app icons are lettered placeholders (N, P, Y, ...). In the real build, each app's icon would be the icon already installed on the TV.

> **Before any build:** focus visibility and text size get checked on the real 55-inch TV from the sofa. Screenshots on a laptop can't show how this reads from 3 m away.

## What changed, by review point

| # | Review point | What changed |
|---|--------------|--------------|
| 1 | Text too small for 3 m | Body text 28 px and up, labels 24 px and up, titles 44 to 64 px. Words were cut to fit (the Search plot is one line). |
| 2 | Replacing the home screen is risky | Settings has a **Go back to Google TV home** card. The design notes say the Mac can turn Google's home back on with one command if Home ever breaks. Design only: nothing is done on the TV. |
| 3 | Bloatware switches promise too much | The Apps screen shows a **checklist per extra**: Safe, Your yes, Off via your Mac. "Needs your yes", "Turned off" and "Locked" labels stay. A note says updates or a factory reset can bring extras back. |
| 4 | Some settings can't be built | Removed the background-app limit and the per-app memory bars. Kept total memory. Animation speed is marked **Needs one-time setup**. |
| 5 | Focus and "you are here" look the same | One ring per screen, for focus only. The current page in the rail has a fill and a side bar. The focus sheet shows the difference. |
| 6 | IMDb features overpromise | "Recommended for you" became **Drama and sci-fi for you** (genres the owner picks, sorted by review scores, TMDB posters). Trending says it isn't personal. "Open in IMDb" became a **QR code** that opens the IMDb page on the owner's phone. The alternative (send the link to the phone) is noted. |
| 7 | Home too busy and bright | Home's first view is Tonight's pick, a Continue card and one row. Apps, inputs and Trending are one press down (screen 2). The sidebar is icons only. Every screen has an **evening (dark) version** in the same lavender and plum palette. |
| 8 | Missing TV basics | **HDMI inputs** and Live TV on the scrolled-down Home. **Android settings** shortcuts (Picture, Sound, Wi-Fi, Inputs). An **on-screen keyboard** on Search. |
| 9 | "Watching in" bar | Became a **Continue** card that shows only when the app shares progress. It keeps the app icon the owner asked for. The progress bar can't take focus. |
| 10 | Grey text contrast | Grey text on light backgrounds uses #5D5C78 (passes 4.5:1). |

## Review scores (added after review 2)

The owner asked for Rotten Tomatoes and other review sites next to IMDb. They appear as small badges of our own (text and colour, not the sites' logos):

| Where | Scores shown |
|-------|--------------|
| Home, Tonight's pick | IMDb, Rotten Tomatoes critics, Metacritic |
| Home, posters | Rotten Tomatoes critics and IMDb (two, so the poster stays clear) |
| Home scrolled down, Trending | IMDb and Rotten Tomatoes critics |
| Search, movie card | IMDb, Rotten Tomatoes critics, Metacritic |
| Movie details | All five: IMDb, RT critics, RT audience, Metacritic, Letterboxd |

**Where the scores would come from:** the [OMDb API](https://www.omdbapi.com/) (free key with a daily limit) returns IMDb, Rotten Tomatoes critics and Metacritic scores. Rotten Tomatoes audience score and Letterboxd have no official free API, so they are shown **only if a source is found**, and the screens work without them.

From the second-opinion review: the status area (Wi-Fi, time) is quieter, **Play on Netflix** is the largest button on the details and search screens, and the QR code and secondary buttons are toned down.

Kept from review 1: the focus timing spec, the plum card contrast, the "Needs your yes" and "Locked" labels, the "We can't add memory" note, where to watch on Home, and app icons inside the poster cards.

## The screens

Each screen has a TV view at 1920x1080 and a "board" picture with the design notes underneath. Orange pins (Q) point to the owner's questions; blue badges (R) in the notes point to review points.

| # | Screen | Light | Evening (dark) |
|---|--------|-------|----------------|
| 1 | Home | [picture](png/1-home.png) · [board](png/1-home-board.png) | [picture](png/1-home-evening.png) · [board](png/1-home-evening-board.png) |
| 2 | Home, scrolled down | [picture](png/2-home-scrolled.png) · [board](png/2-home-scrolled-board.png) | [picture](png/2-home-scrolled-evening.png) · [board](png/2-home-scrolled-evening-board.png) |
| 3 | Search | [picture](png/3-search.png) · [board](png/3-search-board.png) | [picture](png/3-search-evening.png) · [board](png/3-search-evening-board.png) |
| 4 | Movie details | [picture](png/4-details.png) · [board](png/4-details-board.png) | [picture](png/4-details-evening.png) · [board](png/4-details-evening-board.png) |
| 5 | Apps and bloatware | [picture](png/5-apps.png) · [board](png/5-apps-board.png) | [picture](png/5-apps-evening.png) · [board](png/5-apps-evening-board.png) |
| 6 | Settings | [picture](png/6-settings.png) · [board](png/6-settings-board.png) | [picture](png/6-settings-evening.png) · [board](png/6-settings-evening-board.png) |
| 7 | Focus and motion | (board only) | [board](png/7-motion-board.png) |

## Pictures

### 1 · Home
![Home](png/1-home.png)
![Home, evening](png/1-home-evening.png)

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

## The owner's questions

1. **Template**: our own launcher in the style of the chosen design template.
2. **Bloatware**: remove the TCL and Google extras, one at a time, each only after the owner says yes.
3. **Our own app screens**: Home, Search, Details, Apps and Settings are screens of this one launcher.
4. **Restyling other apps**: Netflix, YouTube and others keep their own design. Only their tiles use this style.
5. **IMDb on Home**: IMDb ratings sort the picks; posters, cast and where to watch come from TMDB.
6. **Smooth, less RAM**: no autoplay video, extras off, animation speed after one-time setup, total memory reading.
7. **Search with IMDb info from Home**: results open as a movie card in place, with a QR code for the IMDb page.

## What to look at in review

- Is the first view of Home calm enough, and is Play always the most obvious action?
- Is there ever more than one ring on screen?
- Does the evening version work in a dark room without losing the plum identity?
- Anything here a Google TV launcher still can't do.

## How the pictures were made

The PNGs were drawn from the same HTML with a print-style renderer (WeasyPrint), not a full browser, so small spacing details can differ from a browser. The [screens/](screens/) pages are the reference: open them in a desktop browser at 1920 px wide and hover cards to see the focus animations. [screens/index.html](screens/index.html) links them all. [source/](source/) holds the design canvas files (`*.dc.html` plus `canvas.json`, version 1 and 2), which need the design tool's runtime to open.
