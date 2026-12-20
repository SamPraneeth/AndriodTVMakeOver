# Build plan

Status: approved on December 20, 2026. Planning document only. No app code exists yet, and nothing has been installed or changed on the TV.

## Goal

Replace the stock Google TV home screen with a cleaner, faster launcher in the Glass design, remove unwanted preinstalled apps (each one only with the owner's yes), and show movie picks based on IMDb and TMDB ratings.

## The TV

| | |
|---|---|
| Model | TCL 55" Google TV |
| OS | Android TV OS 12 |
| Build | STT2.230203.001 |
| Kernel | 5.4.284 |
| Security patch | December 5, 2025 |

## Stack

- Kotlin with Jetpack Compose for TV.
- Built on an Apple Silicon MacBook Air.
- Installed on the TV over ADB on Wi-Fi.

## Design reference

Branch `design-review-glass`, folder `design/`.

## Requirements

### Speed

Start-up, app opening and navigation must all feel fast. Targets:

- The home screen is ready within 2 seconds of the TV turning on.
- An app starts opening within 1 second of pressing it.
- Moving focus with the remote shows no visible lag.

### Repository

- The repo stays public.
- API keys never go in the repo.

### Movie picks

- Genres: a random mix of thriller, mystery, sci-fi, drama, comedy and animation. Picks are not limited to these genres.
- Sorted top-rated first.
- Rating of 7.5 or higher, with at least 200 votes, so a movie with a handful of votes can't show a misleading score.

### Languages

- A random mix of English, Telugu, Hindi, Malayalam, Tamil, Kannada and Spanish.
- Dubbed and subtitled versions are both wanted, but TMDB only records a movie's original language. It can't confirm whether a dubbed or subtitled version exists, so picks can't promise one.

## Phases

### 1. Safety first

ADB connects over Wi-Fi, the list of installed apps is saved, and one tested command brings Google's home screen back.

**Done when:** that rollback command has worked once.

### 2. App scan, read only

List every installed app with what it does and how risky removing it is. Nothing is disabled in this phase. Later, each removal waits for the owner's yes.

**Done when:** the owner has the list.

### 3. Launcher, first version

Home, Home scrolled, Apps, Settings and focus motion in the Glass look, with blur drawn ahead of time (pre-rendered) rather than live.

**Done when:**
- It runs beside Google's home screen.
- The remote works on every screen.
- HDMI input switching and the Picture and Sound shortcuts work on the TCL.

Google's home screen is turned off only after this, right after a second rollback test.

### 4. Movie data

The owner creates free OMDb and TMDB API keys. Then add Search, Details and picks from the genres above.

**Done when:** posters, the IMDb QR code and Open in Netflix work, or Netflix at least opens. Keys stay out of the public repo.

### 5. Speed on the real TV

**Done when:** scrolling is smooth and the speed targets above are met on the TV itself.

## Owner's steps

- Turn on Developer options and wireless debugging on the TV, then accept the Mac's prompt.
- Create the OMDb and TMDB keys.
- Say yes to each app removal.

## Risks

- A Google TV update may turn Google's home screen back on, and removed apps may come back.
- Netflix links may only open the app, not the movie.
- Turning off Google's home screen without a working launcher would leave a blank screen. That is why the rollback comes first.
