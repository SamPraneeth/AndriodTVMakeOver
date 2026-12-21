# Launcher (phase 3, with the movie data from phase 4)

Status: **round 2 written, not yet built into an APK here or tried on the TV.** Round 1 (commit 85d5813) was installed on the TV by the owner. Nothing in this round has been run on the TV or the Mac.

## What changed in round 2

From the owner's feedback on the TV:

1. **Focus:** the wide cyan glow is gone. Focus is now a thin, crisp ring (a 2 dp dark gap, then a 2 dp cyan line) and a lift of at most a few dp, so a focused tile never reaches its neighbour. Focusable tiles sit 18 dp apart (Settings shortcuts included).
2. **Can be the home screen:** the app now has the HOME and DEFAULT categories, so the TV can use it as its home screen. Installing it doesn't make it the home screen; that's a step you run from the Mac (below).
3. **Real movies and series:** titles, posters and plots from TMDB, and IMDb, Rotten Tomatoes (critics) and Metacritic scores from OMDb. Picks follow the build plan: thriller, mystery, sci-fi, drama, comedy and animation; English, Telugu, Hindi, Malayalam, Tamil, Kannada and Spanish; IMDb 7.5 or higher with at least 200 votes; top rated first. Without keys it shows sample titles and says so.
4. **Search** in the side rail: an on-screen keyboard, TMDB search for movies and series, results with posters and the three scores, and a QR code of the IMDb page for your phone. OK on a result opens its Details page.
5. **Nothing runs off the edge:** every screen keeps 5% safe margins (about 48 dp each side), and the whole layout is drawn to fit the TV's real width, whatever display size the TV reports. Settings shows that size at the bottom, in case anything still looks cut off.
6. **New picks every time:** Tonight's pick and the rows are a new random set from the real titles each time the launcher starts, and each time the TV comes back after 20 minutes or more.
7. **Scores and Watch on** stay: IMDb, Rotten Tomatoes and Metacritic badges, and the Watch on row with the services for this TV's country.
8. **Where to watch in India, the US and the UK** on Home's pick and on Details, from TMDB's watch provider data (JustWatch). A country with no data is left out. The credit TMDB asks for is in Settings and under Where to watch.
9. **Seven backgrounds** of our own, in the same starry dusk style: the lighthouse, moon over mountains, a city at night, desert dunes, an aurora over a lake, an island at sunset and a crescent moon over hills. They're drawn in code (no stock or third-party pictures), blurred once when shown, never live, and one is picked at random each start.

Also from a code review: posters load correctly when titles change, the cache stays small, OMDb lookups stay under its free limit (the launcher stops at 900 a day), and Back from Details returns focus to the card you opened.

## What's in the launcher

| Screen | What it shows |
|---|---|
| Home | Tonight's pick (scores, Watch on, India/US/UK), Picks for you. One press down: your apps, TV inputs, Trending this week |
| Search | Keyboard, results with scores, a preview with where to watch and the IMDb QR code |
| Details | Poster, scores, plot, Open in (the service's app), where to watch in India, the US and the UK, IMDb QR code (OK makes it bigger) |
| Apps | Every installed app, and the extras from the phase 1 list (on or turned off, read only) |
| Settings | Picture, Sound, Wi-Fi and Inputs shortcuts, memory, Glass panels on/off, Go back to Google TV home, where the data comes from |

### Not done yet

- Checked on the TV: speed, the new focus ring, text size from the sofa, HDMI switching, and whether Picture and Sound open TCL's own menus.
- "Open in Netflix" opens the app, not the exact title (Netflix doesn't give TMDB a link to the title).
- Picks can't promise a dubbed or subtitled version (TMDB only records the original language).
- Cast, trailer and watchlist from the design.

## On the Mac: free keys, build, install

Everything here is on your Apple Silicon MacBook Air. Nothing touches the TV until "Install".

### 1. Get the two free keys (once)

**TMDB** (titles, posters, where to watch):

1. Make a free account at themoviedb.org and confirm your email.
2. Open your profile → **Settings** → **API**, choose to request an API key, pick **Developer**, accept TMDB's terms and fill in the short form (personal, non-commercial use: a home screen for your own TV).
3. Copy the **API Key** (the shorter one, not the long "API Read Access Token").

**OMDb** (IMDb, Rotten Tomatoes and Metacritic scores):

1. Go to omdbapi.com → **API Key**, choose **FREE (1,000 daily limit)**, enter your email.
2. Open the email from OMDb and click the activation link. The key is in that email.

Signing up and accepting each site's terms is your step.

### 2. Put the keys where the build finds them

In the project folder, open (or create) the file `local.properties` and add two lines:

```
tmdb.apiKey=YOUR_TMDB_KEY
omdb.apiKey=YOUR_OMDB_KEY
```

`local.properties` is git-ignored, so the keys never go into the public repo. They are built into the APK on your Mac, so don't share the APK file.

### 3. Build

Android Studio (from round 1) is all you need. In the project folder:

```sh
git checkout launcher-mvp
git pull
./gradlew assembleRelease
```

The APK is `app/build/outputs/apk/release/app-release.apk`. To run the tests of the launcher's rules:

```sh
./gradlew testReleaseUnitTest
```

### 4. Install (your step, after your yes)

```sh
adb connect <TV-IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

`-r` replaces round 1 and keeps its settings.

## Make it the TV's home screen (your step, after your yes)

The build plan says Google's home screen is turned off only after the launcher works and a second rollback test passes. The rollback script is on branch `phase-1` (`git checkout phase-1 -- scripts` copies it into this branch's folder, or run it from a `phase-1` checkout).

**a. Second rollback test.** First see what it would do (changes nothing), then run it:

```sh
./scripts/rollback.sh --home <TV-IP>
./scripts/rollback.sh --apply --home <TV-IP>
```

The TV should go to Google TV's home screen as normal.

**b. Choose TV Makeover as home:**

```sh
adb shell cmd package set-home-activity com.sampraneeth.tvmakeover/.MainActivity
adb shell input keyevent KEYCODE_HOME
```

If Home now opens TV Makeover, you're done.

**c. Only if Home still opens Google TV.** Google TV often keeps the Home button for itself. Then turn off Google TV's home app (this is the "Google's home screen is turned off" step from the build plan):

```sh
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
adb shell input keyevent KEYCODE_HOME
```

If a Google setup screen or a blank screen shows instead, run the rollback below.

## Go back to Google TV's home screen

Any time, from the Mac:

```sh
./scripts/rollback.sh --apply --home <TV-IP>
```

It turns Google TV's home app back on, makes it the home screen and presses Home. Settings → "Go back to Google TV home" on the TV shows the same command and a QR code of it.

## What to check on the TV

- [ ] Focus: a thin ring with a clear gap to the next tile, on every screen.
- [ ] Nothing is cut off at the edges (Settings: Memory and "Go back to Google TV home").
- [ ] Home shows real titles with posters and all three scores, and different ones after a restart.
- [ ] Where to watch shows India, US and UK where there's data.
- [ ] Search finds a movie and a series, and the IMDb QR code opens the right page on your phone.
- [ ] The background changes between restarts.
- [ ] Back never closes the launcher; from Details it returns to where you were.
- [ ] HDMI switching from Home → Inputs, and the Picture and Sound shortcuts.
- [ ] Speed: Home ready within 2 seconds (the very first start fetches titles and can take longer), apps open within 1 second, no lag moving focus. If the glass stutters, turn Glass panels off in Settings.

## Remove it

Run the rollback first if it's the home screen, then:

```sh
adb uninstall com.sampraneeth.tvmakeover
```
