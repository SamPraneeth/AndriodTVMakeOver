# Android TV makeover: design review 1

This folder is a **design only** proposal for a custom home screen (launcher) on a TCL 55" Google TV. There is no TV code here and nothing has been installed on the TV. It is up for a second-opinion review before any building starts.

The look is an original design inspired by the style of a Dribbble "Music Player" shot (airy lavender background, white panel, plum feature card, navy bottom bar, rounded cards). No artwork from that shot is copied.

**All titles, posters, cast names, ratings and app icons are samples.** Posters are drawn shapes, and app icons are lettered placeholders (N, P, Y, ...). Real data would come from IMDb ratings and TMDB posters, cast and where-to-watch info.

## The screens

Each screen has a TV view at 1920x1080 and a "board" picture that adds the design notes underneath. The orange numbered pins on each screen point to the question they answer (list below).

| # | Screen | Picture | Board with notes | Questions it answers |
|---|--------|---------|------------------|----------------------|
| 1 | Home | [1-main.png](png/1-main.png) | [board](png/1-main-board.png) | 1, 2, 3, 4, 5, 6, 7, plus where to watch |
| 2 | Search | [2-search.png](png/2-search.png) | [board](png/2-search-board.png) | 7, 5, 4, 3, 6 |
| 3 | Movie details | [3-details.png](png/3-details.png) | [board](png/3-details-board.png) | 7, 5, 4, 3, 6, 1 |
| 4 | Apps and bloatware | [4-apps.png](png/4-apps.png) | [board](png/4-apps-board.png) | 2, 6, 4, 3 |
| 5 | Smooth and light (settings) | [5-settings.png](png/5-settings.png) | [board](png/5-settings-board.png) | 6, 2, 3 |
| 6 | Focus and motion | (board only) | [board](png/6-motion-board.png) | Focus / hover states and animation timing |

## Pictures

### 1 · Home
![Home](png/1-main.png)

### 2 · Search
![Search](png/2-search.png)

### 3 · Movie details
![Movie details](png/3-details.png)

### 4 · Apps and bloatware
![Apps and bloatware](png/4-apps.png)

### 5 · Smooth and light
![Smooth and light](png/5-settings.png)

### 6 · Focus and motion
![Focus and motion](png/6-motion-board.png)

## The owner's questions

1. **Template**: build our own launcher in the style of the chosen design template.
2. **Bloatware**: remove the TCL and Google extras. Shown as a list where each extra is switched off one at a time, only after the owner says yes, and can be undone.
3. **Our own app screens**: Home, Search, Details, Apps and Settings are all screens of this one launcher, so they share one look.
4. **Restyling other apps**: Netflix, YouTube and others keep their own design (Android can't restyle other apps). Only their tiles in the launcher use this style.
5. **IMDb recommendations on Home**: "Tonight's pick" and "Recommended for you" use IMDb ratings, with posters and "more like this" from TMDB.
6. **Smooth, less RAM**: no autoplay video, background extras off, animation speed setting, live memory reading in the bottom bar.
7. **Search with IMDb info from Home**: Search (or the remote's mic button) opens results as a movie card in place, with an "Open in IMDb" option rather than embedding the IMDb site.

Later additions from the owner: Home shows where each title streams (app icon inside each poster card), and the bottom bar shows a "Watching in [app icon]" on every screen.

## What to look at in review

- **10-foot readability**: text sizes and weights when seen from a sofa about 3 m away on a 55" screen.
- **Focus states**: on a TV, "hover" is wherever the remote's focus sits. Focused items grow (1.07 for cards, 1.02 for rows), get a white and blue ring, and lift on a shadow over 220 ms. Is focus always obvious?
- **D-pad flow**: can every item be reached with arrow keys in a sensible order, and does Back always return to the same spot?
- **Contrast**: light grey text on lavender and white, and white text on the plum card.
- **Density**: is Home too busy for a TV, and is anything missing?
- **Feasibility**: anything here that a Google TV launcher can't do.

## How to open the design

- **Pictures**: open the PNGs in [png/](png/). GitHub shows them directly.
- **Live pages**: the [screens/](screens/) folder has one plain HTML page per screen. Download the folder and open any page in a desktop browser at 1920 px wide; hover over cards to see the focus animations. [screens/index.html](screens/index.html) links all six. The pages load the Manrope font from Google Fonts.
- **Source**: [source/](source/) holds the original design canvas files (`*.dc.html` plus `canvas.json`). They need the design tool's runtime to open, so use `screens/` instead to view them.
