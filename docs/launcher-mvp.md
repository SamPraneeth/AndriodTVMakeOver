# Launcher, first version (phase 3)

Status: **code written, not yet built into an APK or tried on the TV.** Nothing has been installed on the TV or the Mac, and Google's home screen is untouched.

This is the first version of the custom home screen in the Glass look. It runs **beside** Google's home screen as a normal app: it is not set up as a home app, so pressing Home on the remote still goes to Google TV. Making it the home screen comes later, right after a second rollback test (see the build plan).

## What's in it

| Screen | What works | What's a sample |
|---|---|---|
| Home | Greeting, Tonight's pick, rating badges, Watch on chips, one row of picks. Pressing a chip or poster opens that service's app | The movies, posters and scores |
| Home, one press down | Your apps (installed apps, with their own icons), Inputs (the TV's HDMI inputs), Trending | Trending titles |
| Apps | Every installed app. Extras on this TV: reads whether each extra from the phase 1 list is on or turned off | Nothing: the extras' state is read from the TV |
| Settings | Picture, Sound, Wi-Fi and Inputs shortcuts, live memory reading, Glass panels on/off, Go back to Google TV home (the Mac command and a QR code of it) | Nothing |

Search, Movie details and the Saved list come with the movie data phase (phase 4), so they aren't in the side rail yet.

### tv-reviewer's fixes that are in

- **Focus is visible on white:** a dark gap, then a cyan ring and a soft glow. Lift (1.06×, rows 1.02×) and a light pass over 220 ms and 700 ms. With the TV's "remove animations" setting on, it shows the ring only. Holding an arrow moves focus with no animation.
- **No live blur:** the movie picture is drawn and blurred **once** when it loads (a small copy, on a background thread). Glass panels show their own piece of that copy. A new picture fades in over 400 ms. "Glass panels" off in Settings switches to solid panels.
- **Home has no Continue card.**
- **Scores used sparingly:** posters show IMDb only, and Rotten Tomatoes appears while a poster has focus. A missing score is left out. No Rotten Tomatoes audience score and no Letterboxd.
- **Our own marks:** a star for IMDb, a ring that fills to the percent for Rotten Tomatoes, three bars for Metacritic, each next to the site's name in plain text. No third-party logos.
- **QR code:** larger, and pressing OK on it makes it about 1.9 times bigger.

### Fixes to the first (Codex) build

From branch `codex/tv-launcher-mvp` only two things were kept: the app-launch helper and the cyan focus ring. Also:

- Focus starts on Home's first button when the app opens.
- Back never closes the launcher. On another page it goes to Home; on Home one press down it goes back to the top; at the top it does nothing.
- The app list loads on a background thread, is kept in memory, and refreshes when an app is installed, updated or removed.
- `targetSdk 34`, with a `<queries>` block for TV and phone launcher apps, TV inputs, and the extras it reads.
- Unused libraries removed. It uses Compose UI and Foundation, Activity Compose, coroutines, and ZXing (for the QR code).
- Text sizes: the design is 1920×1080 px and the TV lays out 960×540 dp, so 1 sp ≈ 2 px.

### Not done yet

- Checked on the real TV: speed, focus, text size from the sofa, the glass look, HDMI switching, and whether Picture and Sound open TCL's own menus or Android's.
- Search, Details, posters and scores from OMDb and TMDB (phase 4).
- The type is the TV's own sans-serif, not Inter.
- Animation speed (needs a one-time setup from the Mac) and Autoplay trailers from the design.

## Build the APK on the Mac

Everything below happens on your Apple Silicon MacBook Air. Nothing touches the TV until step 3.

### 1. One-time setup

The easiest way is **Android Studio** (free, from developer.android.com/studio). It brings Java and the Android SDK with it.

1. Install Android Studio and open it once. Let it download the SDK it suggests.
2. Open this project folder (`AndriodTVMakeOver`, branch `launcher-mvp`). Wait for "Gradle sync" to finish.

That's all. If you'd rather use the Terminal only, you need a JDK 17 or newer and the Android SDK command-line tools, and a `local.properties` file in the project folder with `sdk.dir=/Users/<you>/Library/Android/sdk` (this file stays out of git).

### 2. Build

In the project folder:

```sh
git checkout launcher-mvp
./gradlew assembleRelease
```

The first build downloads Gradle and the libraries, which takes a few minutes. The APK is then at:

```
app/build/outputs/apk/release/app-release.apk
```

The release build is the one to use on the TV: Compose runs much faster minified. It's signed with your Mac's own Android debug key (Android Studio makes it), which is all `adb install` needs. No keys go in the repo.

To run the tests of the launcher's rules (Back, app list order, which scores show, the blur, extras):

```sh
./gradlew testReleaseUnitTest
```

### 3. Install on the TV (your step, after your yes)

The TV and the Mac on the same Wi-Fi, ADB connected as in phase 1:

```sh
adb connect <TV-IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

Then open **TV Makeover** from the TV's apps list, or from the Mac:

```sh
adb shell am start -n com.sampraneeth.tvmakeover/.MainActivity
```

Pressing Home on the remote still goes to Google TV.

### 4. What to check on the TV

The phase 3 "done when" list from the build plan:

- [ ] It opens beside Google's home screen, and Home still goes to Google TV.
- [ ] The remote works on every screen: arrows, OK, Back. Back never closes it.
- [ ] HDMI switching works from Home → Inputs.
- [ ] The Picture and Sound shortcuts work. If they open Android's pages and not TCL's Picture menu, this read-only command lists what can handle them, so the shortcut can be pointed at TCL's own page:

  ```sh
  adb shell cmd package query-activities --components -a android.settings.DISPLAY_SETTINGS
  ```

- [ ] Speed: Home ready within 2 seconds, apps start opening within 1 second, no lag moving focus. If the glass stutters, turn **Glass panels** off in Settings.

## Remove it

Either one works:

```sh
adb uninstall com.sampraneeth.tvmakeover
```

or on the TV: Settings → Apps → TV Makeover → Uninstall.

Since it isn't the home app, removing it changes nothing else. Google TV's home screen stays as it is.
