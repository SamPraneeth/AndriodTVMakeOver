# Launcher (phase 3, with the movie data from phase 4)

Status: **round 10** (IMDb file fix, remote and focus fixes, Refresh pool, VPN country retries, hover info, input states), not yet built into an APK here or tried on the TV. Round 9 with the IMDb file runs on the TV. "Set as home" doesn't take on Google TV; the Home button helper and the safe path are below.

## What changed in round 9

**Home**
- **Refresh** is now an icon beside Tonight's pick's title (its name shows on focus). Down from Refresh, Watch on or Details goes to the first pick in Picks for you, not past it to Your apps.
- **Your apps row:** after your apps come three tiles: **All apps** (opens the Apps page), **Google Play Store** (its own icon from the TV; if it doesn't open, the row says so) and **Edit**. Edit lets you show or hide apps with OK and move a shown app with the arrows under it. Saved on the TV; until you edit, the row shows the same apps as before. An app you uninstall drops out; a new app stays in All apps until you add it. The Play Store tile is also first on the Apps page.
- **VPN line** on the right side, above the countries: "VPN on, India" with a flag, "VPN on", or "VPN off". It's checked when the network changes and each time Home comes back to the front. It shows any VPN app (Android doesn't say which). If TV Makeover is left out of the VPN in Surfshark's Bypasser, it shows "VPN off". The country is **off to start**: Settings → "VPN country on Home" turns it on, and then TV Makeover asks **country.is** (free, no key or account, https; it sees only the TV's internet address) each time the VPN connects or changes server. With a country, that country moves first in where to watch, if it's one of the five.
- **Continue watching** (in the lower part of Home, after Your apps): Android's Watch Next list, newest first, from apps that share it with Android TV. OK opens the title in its app. Off until you allow it from the Mac (below). Apps that don't share their list can't show. Netflix does share its list on this TV, with progress bars. Each card shows the picture the app itself gave Android: an https picture is fetched from that app's own picture server, a content:// picture is read from the app on the TV, and nothing is looked up by title. With no picture the card shows the app's icon and the title once. Settings says which it is when the row is empty: no permission, Android refusing the read, or nothing shared yet.

**Search**
- The big search bar can be reached and pressed from every tab; pressing it goes to By name and the keyboard.
- **Microphone** beside the bar: Google's speech input listens and types the words into the search box. TV Makeover doesn't record audio itself, so it needs no microphone permission. Hidden if no speech app answers. Untested on the TV.
- Tabs: **By name**, **By genre**, **By year**. By genre is always **All time** and has **All genres** at the top of its list. By year lists the last 12 months and each year, newest first, across all genres.
- **Language** pill beside Movies / Series, in By genre and By year: All languages, English, Telugu, Hindi, Malayalam, Tamil, Kannada, Spanish. For now it means the **original language** (TMDB has no dub data); see "Telugu audio" below.
- **IMDb vote minimums by language** (all time / a single year / this year and last year): All languages and English 10,000 / 1,000 / 250; Hindi and Spanish 5,000 / 500 / 150; Telugu, Tamil and Malayalam 2,500 / 250 / 100; Kannada 1,000 / 100 / 50. A short list says the minimum on screen.

**Details**
- **Audio from every country and service**, not just one: "Telugu audio: Prime Video (India), JioHotstar (India)", then all audio languages, then subtitles. Before, Details read only the first service in the TV's own country, which is why Aavesham showed only "Malayalam" on Prime Video. Settings → **My language** (Telugu to start) sets which language comes first. `adb logcat -s TVMakeover` prints every country, service and audio track the Streaming Availability API returned for a title.

**Telugu audio in lists.** With a language picked in By genre or By year, the list now also shows titles made in another language that have an audio track in it (Aavesham in Telugu, for example), sorted by IMDb score with the rest. The strip under a poster says where: "Telugu audio: Prime Video (US, no VPN)". This needs the Streaming Availability key; with no key, lists stay as before.

How the list fills:

- The launcher keeps its own list of which titles have which audio tracks, from the Streaming Availability API's filter search (20 titles a page, each with its audio tracks). It walks the US catalogs first (what plays at home with no VPN), then India's: Malayalam, Tamil, Hindi and Kannada movies in the US; those plus English in India; then series. Most popular first.
- Malayalam and Tamil movies in the US come first, so the first day covers the dubs most likely to have Telugu audio.
- 30 pages a day, at most 300 a month, inside the 900-a-month cap that Details uses too. A full walk is 240 pages, so about 8 days, fewer when a catalog runs out of pages. Each new month it walks again.
- Pages are saved on the TV as they arrive (`audio-index.json` in the app's files), so a restart picks up where it stopped.
- If the API refuses (HTTP 429), the list stops for the day; the third refusal in a month pauses it until next month. Details lookups keep their own room.
- A language list adds at most 60 titles from this list, so new OMDb score lookups stay well inside 900 a day.
- Settings, under My language, shows how far it got: pages done, titles found with your language, last update.

**Several entries for one service.** Prime Video can list one title more than once in a country (the original and a dub). The launcher now reads every entry, combines their audio tracks, and when one entry has your language, pressing that service opens that entry. Whether the API returns those separate dub entries isn't known yet; see "Check on the TV" below.

**Look for Telugu on Prime Video.** When no service lists your language for a title, Details shows a second button that asks the service's app to search for the title plus your language. It's a search, not a promise. Whether Prime Video's TV app takes a search request isn't confirmed; if it doesn't, the button just opens the app.

**Check on the TV.** Open Aavesham and K.G.F: Chapter 2 in Details, then run `adb logcat -s TVMakeover`. A line starting `audio movie:` lists each entry on its own, like `US prime[subscription] audios=Malayalam ...`. If Prime Video shows only one entry with no Telugu, the API doesn't have the Telugu versions, and the audio list will miss titles like these.

**IMDb scores from IMDb's own file.** IMDb scores and vote counts everywhere (Home, Details, By genre, By year, Search) now come from IMDb's daily ratings file, `title.ratings.tsv.gz` on datasets.imdbws.com, for personal, non-commercial use. OMDb stays for Rotten Tomatoes, Metacritic, IMDb's genres and finding titles by name.

- A minute after the launcher comes up, it downloads the file in the background when it's due (never at startup or on the screen's thread): the first time, then once a day. A failed try is tried again after 5 minutes, then 30 minutes, 2 hours, 6 hours, and every 12 hours after that. Installing a new build starts that count over, so a fixed build tries within minutes.
- The file is read line by line as it downloads; the text is never held. IMDb's file isn't in number order (ids are in text order), so the titles kept are held in memory as one 8-byte number each, sorted, repeated ids dropped (the row with more votes wins), and written as a small sorted copy on the TV (8 bytes a title, in the app's own files). Memory at the worst moment is about 8 MB for up to a million titles kept, and at most about 30 MB if all 1.6 million were kept. If the app's memory gets short, it stops and keeps the old copy. Titles with fewer than 20 votes are left out to save space; every list needs at least 50, and such a title falls back to OMDb's score on Details.
- The new copy replaces the old one only when the download is complete and the file looks right (same header, at least 300,000 rows, no more than 1% unreadable rows). Otherwise, or if the TV has under 64 MB free, the old copy stays.
- When the first good copy lands, Home and the lists switch to its scores without a restart.
- The file's score always wins over a score saved earlier from OMDb. Lists re-sort once a new copy is in.
- Before the first download, scores come from OMDb as before.
- Settings shows when it last updated, how many titles, the space used, the download size and time, and IMDb's credit line: "Information courtesy of IMDb (https://www.imdb.com). Used with permission."
- The real file size, download time and space used haven't been measured; the TV shows them in Settings and in `adb logcat -s TVMakeover` (a line starting `imdb file:`, with the memory peak and the app's memory limit).
- The file is never part of the repo.

## What changed in round 10

All from the TV and tv-reviewer's remote test (Dec 23):

- **IMDb file:** IMDb's rows are in text order, not number order, so the TV refused the file. Any order works now (see "IMDb scores" above). A failed try is tried again after 5 minutes, then 30 minutes, 2 hours, 6 hours, then every 12 hours; a new install starts that count over.
- **Back in the lower half of Home** goes up to the posters.
- **Edit apps:** the highlight stays on the app you're editing; OK hides or shows only that app, and it keeps its place until Done; the arrows move it one place each press; Done or Back finishes, and the highlight lands on Edit.
- **Highlight:** Up from a pick goes to Tonight's pick. Rows remember the last item. Opening Search, Apps or Settings from the side menu puts the highlight on the page's first item. Pausing the Home button now takes two presses of OK within 4 seconds; turning it on is one press.
- **Watch button** (Details' "Open in" and Home's Watch on): a service with your language first, in the VPN's country when the VPN is on and its country is known, then the TV's own country, then any country (a film listed only in India still gets a button). VPN on with the country unknown: the TV's country first. Title on no service in the VPN's country: the next country.
- **Settings:** every row takes the highlight, so the page scrolls to the bottom.
- **Phone codes** (IMDb page, the Mac step) open big in the middle of the screen, over everything; OK or Back closes them.
- **Lists:** Down from an empty list and Right from a row's last poster stay put. By year opens on Last 12 months.
- **Wording:** "No internet" and "Today's lookups are used up. More tomorrow." instead of "Nothing found".
- **Scores** wrap to a second line on Home and in the search preview instead of being cut.
- **Refresh:** Home's pool now grows in the background (TMDB pages for your 7 languages, movies and series, up to 120 new titles a run, one TMDB call at a time), aiming for 300+ titles that pass IMDb 7.5+ and 200 votes, scored from IMDb's file. Each press gives a full row and a new Tonight's pick: titles never shown first, then the ones shown longest ago, remembered across restarts. If fewer than a row pass the rule, the best of the rest fill in. Rotten Tomatoes and Metacritic are looked up only for what's on screen. The log line `picks:` gives the pool size and usable count per language.
- **VPN country:** waits for Android to check the VPN (up to 8 seconds), asks country.is over the VPN itself, and tries again after 3, 10, 30 and 60 seconds, then once each time Home comes back (at least a minute apart). Home says "VPN on, finding country" or "VPN on, country unknown". Settings shows the last try's time and result (never the address).
- **Hover info:** a line at the bottom of the screen gives what a cut-off name or a bare icon leaves out: the full name, year, IMDb score, language and story start on posters and search rows; service, country, included, rent or buy and your language (when the saved list knows it) on Watch on; and what Refresh, the mic, Edit, All apps, the edit arrows and Continue watching cards do. In By genre and By year the strip under the grid adds the story start. The side menu and Search's tabs show one line about each tab.
- **Continue watching from every app:** apps take turns, newest first within each app, and the first card is the newest overall, so a long Netflix list no longer pushes Prime Video out. Rows 95% or more watched, older than 90 days, "new" or "watchlist" promotions and rows marked not browsable are hidden; "next episode" rows stay; rows with no time stay, after the dated ones. A blank title uses the episode title, else the app's name. Settings shows each app's count ("Prime Video: 0 shared"), and the log shows what was dropped and why. YouTube isn't added through notification access.
- **Memory:** when another app is in front, TV Makeover lets go of posters, the background picture, Home's pool, saved lookups and IMDb lookups kept in memory; they come back from the TV's disk on return (what's on screen stays, so Home doesn't come back blank). Posters kept in memory are capped at about 6 MB, the background picture is drawn at 960 x 540 (2 MB, was 3.7 MB), links kept in memory are capped at 60 titles, Continue watching pictures at 2 MB, and Settings' live lines stop when Settings or the launcher isn't in front. Settings shows "TV memory in use" and "TV Makeover uses X MB" (the whole app, the Home button helper included). Before, on 758eb78: 76 to 81 MB in all (native 28 MB, Java 9 MB). To compare after installing: `adb shell dumpsys meminfo com.sampraneeth.tvmakeover` on Home, and again a minute after opening another app (the TOTAL PSS line, and Native Heap).
- **Inputs:** each input says Ready, Asleep, or Off or not connected (a console that's off can look unplugged, so it never says "Nothing plugged in"). A name the TV lists for a device on an HDMI port (a console over HDMI-CEC) becomes the title, with the port under it, and is remembered for that port. HDMI 1, 2, 3, then AV. AV doesn't say "Ready", since it can read connected with nothing in it. Tiles change while Home is open.

### Your steps for round 9 (from the Mac, after your yes)

```sh
git stash push --include-untracked -- scripts   # only if git status shows changes in scripts/
git pull
./gradlew assembleRelease                         # with JDK 21, as in "3. Build"
adb connect <TV-IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd appops set com.sampraneeth.tvmakeover APP_AUTO_START allow
# Then on the TV: Accessibility, TV Makeover Home button off and on again.
# Optional, for Continue watching:
adb shell pm grant com.sampraneeth.tvmakeover android.permission.READ_TV_LISTINGS
```

Optional on the TV: Settings → "VPN country on Home" on (sends the TV's internet address to country.is when the VPN connects). To undo Continue watching: `adb shell pm revoke com.sampraneeth.tvmakeover android.permission.READ_TV_LISTINGS`.

## What changed in round 8: fixes from the TV test

**Genre search**
- **Movies / Series:** two separate lists, each its own top 50. It opens on Movies and keeps your choice when you change genre or year.
- **Year:** the pill beside Movies / Series opens a year list in place of the genres: **All time** (the default), **Last 12 months**, then each year back to 1950, newest first. Back closes it.
- **All time:** the top 50 by real IMDb score (from OMDb), each with at least **10,000 IMDb votes**. IMDb's own Top 250 uses 25,000; 10,000 keeps strong Telugu, Tamil, Malayalam, Kannada and Hindi titles in. Ties go to the title with more votes.
- **Single years:** at least **1,000 IMDb votes**, or **250** for this year and last year (newer titles have fewer votes). Last 12 months keeps the old rule: every title, best score first, titles with no score at the end.
- **Only real scores:** All time and single years show only titles with an IMDb score. If fewer than 50 pass, the line above the grid says so ("Only 34 ... with 10,000+ IMDb votes").
- **How the list is built:** TMDB can't sort by IMDb score, so the launcher takes TMDB's best-rated titles in the genre (with a TMDB vote minimum), adds the best in each of your 7 languages, looks each one up on OMDb and sorts by IMDb score. It is close to IMDb's own ranking for well-known titles, but a title TMDB rates low and IMDb rates high can be missed. An exact copy of IMDb's ranking would need IMDb's own data files, which this launcher doesn't download.
- **Genres TMDB lacks for series** (Thriller, Horror, History, Music, Romance): candidates come from nearby TMDB series genres and only series IMDb lists under that genre are kept (IMDb's genre comes from OMDb). Kids and Reality have no movie list; the screen says so. TMDB's shared series genres (Action & Adventure, Sci-Fi & Fantasy, War & Politics) are split the same way.
- **Cost:** a list's first open looks up about 80 to 150 titles on OMDb. Scores for titles two or more years old are kept 30 days (3 days for newer ones) and shared by every list, so later lists cost much less. The 900-a-day limit allows several new lists a day; when it runs out the line says "More tomorrow".
- **Missing IMDb scores (the "first 15 only" bug):** the launcher now remembers why a title has no score and says it in the strip: not enough votes on IMDb yet, not found on IMDb, didn't load (tried again after 15 minutes), or the day's lookups are used up. When TMDB has no IMDb id, it asks OMDb by name and year and uses the answer only if both match. Failed lookups were kept for 12 hours with no retry before; now there's one quiet retry and another try after 15 minutes. At most 2 OMDb calls run at once. The IMDb score only ever comes from OMDb's IMDb rating, never from Rotten Tomatoes or Metacritic. `adb logcat -s TVMakeover` shows, for each list, how many titles were scored and why the rest weren't.
- **Strip under the grid:** IMDb, Rotten Tomatoes and Metacritic, then the IMDb vote count ("12,345 votes"); with no score, the reason instead of an empty line.
- **Grid:** scrolls by whole rows, so two full rows always show.

**Everywhere**
- **Release year** in the top-left corner of every poster tile (genre grid and Home picks). The year, logo and score chips are smaller and stay in the corners so the title printed on the poster stays readable.
- **Countries:** Australia and New Zealand join India, the US and the UK, with their flags. A hyphen follows each flag. Titles saved earlier fetch where-to-watch again once (TMDB only, no OMDb lookups).
- **Side bar:** the focused icon shows its name (Home, Search, Inputs, Apps, Settings) beside the rail, without moving the page.

**Home**
- **Refresh** (next to "Your apps, inputs and Trending"): a new Tonight's pick, a new row and a new background, from the saved pool, leaving out what was showing. A press makes no OMDb lookups.
- **Where to watch** moves to Home's right side: one line per country, flag, hyphen, logos. Five fit. Watch on stays under the pick (two services, so it fits beside the countries).

**Details**
- Score badges wrap instead of cutting Metacritic to "M...", and the IMDb vote count follows them.
- Where to watch no longer cuts off at a line under the Back button when it scrolls.

## What changed in round 6: browse by genre

(Round 8 above changed the default to All time and split movies and series; "Last 12 months" below is now one choice in the year list.)

Search now has two modes at the top: **By name** (the keyboard, as before) and **By genre**.

- Pick a genre on the left, for example Mystery, and press OK. You get movies and series released in the **last 12 months up to today**, highest **IMDb score** first (the real score from OMDb). Titles with no IMDb score yet go at the end. There is no minimum score. Nothing unreleased is shown.
- **Layout ("12 posters"):** 6 posters per row, two full rows visible. Each poster shows its IMDb score bottom-left and the service logo top-right; the focused one adds Rotten Tomatoes. The name is drawn on the poster only when there's no poster art. The strip under the grid shows the focused title: name, year, movie or series, language, "1 of 57", and the IMDb, Rotten Tomatoes and Metacritic scores it has (missing ones are hidden). The strip uses what's already loaded, so it makes no extra lookups.
- While scores load, the panel says "Getting IMDb scores, 12 of 57" with a cyan progress bar and 12 empty poster boxes. The posters appear once, already sorted, so nothing moves under the focus. Moving through genres doesn't load anything; only pressing OK does.
- **Your languages aren't buried.** For each genre it asks TMDB separately for English, Telugu, Hindi, Malayalam, Tamil, Kannada and Spanish (up to 4 movies and 3 series each, most popular first), then adds up to 8 popular titles in any language. That's about 57 titles at most per genre.
- **Cost:** a genre's list is saved for 12 hours and each title's scores for 3 days. The first open of a genre uses up to about 57 of the 900 daily OMDb lookups; opening it again the same day uses none. When the daily 900 runs out, the rest show at the end without a score.
- **Genres:** TMDB has separate movie and series genre lists. They're merged into one list of 20. Where TMDB has no series genre, the panel says "Movies only": Thriller, Horror, History, Music and Romance. Kids and Reality are series only. Action and Adventure share TMDB's "Action & Adventure" series genre; Fantasy and Sci-fi share "Sci-Fi & Fantasy"; War uses "War & Politics".
- **Series** count as new when their **first episode** came out in the last 12 months. A show that started earlier and had a new season this year won't show up, because TMDB's search can't filter by season dates.

## What changed in round 5: open the title inside its app

Pressing a service (a Watch on chip on Home, a where-to-watch chip or "Open in" on Details) now tries to open **that title** inside the app, not just the app's home:

- The links come from the **Streaming Availability API** (Movie of the Night). TMDB's where-to-watch data has no links into apps.
- The launcher asks for a title's links only when its Details page opens or a service is pressed, keeps them for a week, and stops at **900 lookups a month**, below the free plan's limit.
- The link is handed only to that service's app. If there's no key, no link, or the app doesn't take links, the app opens as before.
- Where the API lists them, Details shows the **audio and subtitle languages** on that service (for example "Audio on Netflix: English, Hindi · Subtitles: English"). Otherwise it keeps the original and spoken languages from TMDB.
- The credit the API asks for shows on Details and in Settings when its data is used.

### Third key (optional): Streaming Availability

1. Go to developers.movieofthenight.com and sign up for the **free plan** (no card needed). Making the account and accepting its terms is your step.
2. Copy your API key from the dashboard.
3. Add a third line to `local.properties`:

   ```
   streaming.apiKey=YOUR_STREAMING_AVAILABILITY_KEY
   ```

4. Build and install again. Settings → bottom of the page says "Open in the app: on".

The API's docs don't state the free plan's monthly number; it was given to us as 1,000 a month, so the launcher stops at 900. Your dashboard there shows what's used.

### Which apps to test on the TV

How each app takes a link isn't documented, so each needs one try. In TV Makeover, open a title's Details and press each service it lists. These are the apps the launcher knows:

| App | Package | Expect |
|---|---|---|
| Netflix | `com.netflix.ninja` | The title's page (uses the extra `source=30`) |
| Prime Video | `com.amazon.amazonvideo.livingroom` | The title's page, or the app's home |
| JioHotstar | `in.startv.hotstar` | Not known: India coverage for Hotstar isn't confirmed |
| Disney+, Max, Apple TV, Paramount+, Peacock, ZEE5, SonyLIV | see `core/Providers.kt` | Only if installed |

To try a link by hand from the Mac (read only for TV settings; it just opens the app):

```sh
# Which apps say they take Netflix links (read only):
adb shell cmd package query-activities --components -a android.intent.action.VIEW -d https://www.netflix.com/title/80057281

# Open a Netflix title page in the Netflix app (80057281 is Stranger Things):
adb shell am start -a android.intent.action.VIEW -d "https://www.netflix.com/title/80057281" -e source 30 -p com.netflix.ninja

# Same idea for Prime Video and JioHotstar, with a title link copied from their website:
adb shell am start -a android.intent.action.VIEW -d "<link from amazon.com/gp/video/...>" -p com.amazon.amazonvideo.livingroom
adb shell am start -a android.intent.action.VIEW -d "<link from hotstar.com/in/...>" -p in.startv.hotstar
```

If `am start` says "Activity not found", that app doesn't take links, and the launcher opens its home instead. `./scripts/home-logcat.sh live <TV-IP>` while pressing a service shows what was opened.

## What changed in round 4

From the owner's test of round 2 on the TV (real data works):

- **Real service logos:** Watch on and Where to watch now show each service's official logo, from TMDB's watch provider data (JustWatch). The letter badges (N, P, A, F) are gone. A logo that hasn't loaded yet shows the service's name. The JustWatch/TMDB credit stays.
- **Poster for Tonight's pick:** Home's pick had no poster slot at all (the design used the background instead), so a title like The Godfather showed none. The poster now sits beside the title.
- **Flags for India, the US and the UK** in place of IN/US/UK, with each service as its own chip (logo and Included/Rent/Buy) under its flag. The lines wrap onto the next line instead of running off the right edge; on Details, Where to watch moved to the right-hand column and scrolls if needed.
- **Languages under the title:** the original language and the languages spoken in it, from TMDB. TMDB doesn't list which dubs or subtitles a service has, so the screen says so rather than guessing.
- Saved titles from before this round are fetched again once, so the logos and languages appear.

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

The build needs **Java 21**. Android Studio's own Java (version 25) is too new for this project's Gradle 8.11.1 and the build fails with it. Once:

```sh
brew install openjdk@21
```

Then, in each Terminal window you build from:

```sh
export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
java -version    # should say 21
```

In the project folder:

```sh
git checkout launcher-mvp
git status --short scripts
```

If that lists anything (for example scripts copied in from `phase-1` earlier), set them aside first, or `git pull` stops with "Please commit your changes or stash them":

```sh
git stash push --include-untracked -m "old scripts copy" -- scripts
```

This only touches the `scripts/` folder. Your `local.properties` (the keys) is git-ignored and outside it, so it stays as it is. The set-aside copy can be seen with `git stash list` and isn't needed: the updated scripts come with the pull. Then:

```sh
git pull
./gradlew assembleRelease                         # with JDK 21, as in "3. Build"
```

The APK is `app/build/outputs/apk/release/app-release.apk`. To run the tests of the launcher's rules:

```sh
./gradlew testReleaseUnitTest
```

### 4. Install (your step, after your yes)

```sh
adb connect <TV-IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
# TCL TVs: let TV Makeover start its Home button helper on its own (see "If Home doesn't open TV Makeover")
adb shell cmd appops set com.sampraneeth.tvmakeover APP_AUTO_START allow
```

`-r` replaces round 1 and keeps its settings. Run the `appops` line after every install or update: it may go back to the TV's default after an update or a restart (not known yet). On a TV without that setting, the line just prints an error and changes nothing. If the helper was already on, turn it off and on again in Accessibility after this line.

## Make it the TV's home screen (your steps, after your yes)

### Why "set as home" didn't work on Google TV

Google TV keeps the Home button for its own apps. Its home screen (`launcherx`) and its setup app (`setupwraith`, which has a "recovery" home screen) are system apps that answer Home with a higher priority than any installed app is allowed to have. When the top answer has a higher priority, Android uses it and ignores the home screen you picked. So:

- `cmd package set-home-activity` says Success, but Home still opens Google TV.
- Turning off `launcherx` only uncovers `setupwraith`'s recovery screen, which also outranks TV Makeover.
- Turning off `setupwraith` too can leave a blank screen after a restart. **Don't turn off `setupwraith`.** `rollback.sh --home` now turns it back on.

The way launchers do it on Google TV is a small **Home button helper**: an accessibility service that opens the launcher whenever Google TV's home screen opens. TV Makeover now has one. Google TV's apps stay on, so nothing is disabled and undoing it is one switch.

The helper only sees when Google TV's home screen opens (it's limited to Google TV's home app), and it reads nothing on screen. It never covers Google TV's setup app, so setup and recovery screens always show. If TV Makeover crashes, the helper stands down for 5 minutes, so Home goes to Google TV instead of into a crash loop. Google TV's home shows for a moment before TV Makeover opens.

**Pressing Home fast (round 7 fix).** Pressing Home two or more times quickly used to leave the TV on Google home: the helper skipped any press within 1.5 seconds of the last one and never looked again. Now it skips only repeats within 0.6 seconds, and 0.7 seconds after Google home shows it looks again: if TV Makeover hasn't come forward since, it opens it (at most twice more, within 2 seconds). At most 8 opens in 10 seconds, so it can't fight Google home in a loop. If TV Makeover came forward and you then opened another app, it leaves you there. The helper can't see other apps (it only watches Google TV's home), so if you press Home and then a remote's app button within about a second, before TV Makeover appears, it may still bring TV Makeover forward.

### Safe path, one step at a time

Keep **USB debugging** on the whole time (on this TV that's the Developer options switch; ADB still connects over Wi-Fi), and keep the Mac on the same Wi-Fi.

1. **Rollback first.** From this folder (the scripts are now on this branch too):

   ```sh
   ./scripts/rollback.sh --home <TV-IP>            # shows what it would do
   ./scripts/rollback.sh --apply --home <TV-IP>    # Google TV home back to normal
   ```

   This turns Google TV's setup and home apps back on, makes Google TV the home screen, and turns off TV Makeover's helper if it was on.

2. **Install this build** (see "Install" above).

3. **Turn on the helper** on the TV: Settings → System → Accessibility → **TV Makeover Home button** → On. Android shows a notice about what accessibility services can do; accepting it is your choice. (TV Makeover's Settings page has an "Open Accessibility" button that goes there.) Then check TV Makeover's Settings page: it should say **Helper running: yes**. If it says no, run the `appops` line from "Install" and turn the helper off and on again.

4. **Test without restarting.** Open Netflix or YouTube, then press Home. TV Makeover should open after a short flash of Google TV. Try it three or four times, from different apps.

5. **Only then, one restart.** Unplug the TV for 10 seconds or restart it. After it starts, Google TV's home shows briefly, then TV Makeover.

6. **If anything looks wrong at any step:** run `./scripts/rollback.sh --apply --home <TV-IP>`. Or on the TV, turn the helper off in Accessibility, or pause it in TV Makeover → Settings → Home screen.

Don't run `pm disable-user` on `setupwraith` or `launcherx` for this. Neither is needed.

### If Home doesn't open TV Makeover

**Found on the owner's TCL TV (55S551G, Android 12):** Accessibility showed the helper on, but TV Makeover's Settings said "Helper running: no". The TV keeps an app permission called auto start (app op `APP_AUTO_START`), set to `ignore` for TV Makeover, and it refused to start the helper. TCL's Safety Guard app on this TV has no Auto Launch tab to change it, so it's done from the Mac:

```bash
adb shell cmd appops set com.sampraneeth.tvmakeover APP_AUTO_START allow
```

Then turn the helper off and on in Accessibility. To undo it: the same line with `default` in place of `allow` (`rollback.sh --home` does this too). It's not yet known whether the TV keeps `allow` after a restart or an app update, so run the line again after each install, and if Settings ever says "Helper running: no" again. TV Makeover's Settings page says this too when the helper is on but not running.

TV Makeover's Settings page now shows the helper's live state under the Home button row: whether it's turned on in Accessibility, whether it's running, how many Google home screens it watches, whether it's paused, whether it's standing down after a crash (and until when), the last Google TV screen it saw and its last decision (for example "Google home seen, opening TV Makeover" or "not opening: TV Makeover crashed at 16:50:02, standing down until 16:55:02"). A photo of that page usually says why.

The same lines go to the TV's log, read-only, from the Mac:

```bash
adb logcat -s TVMakeoverHome
```

Press Home once and the log shows each step: the screen seen, allowed or not and why, the recheck, the open, and any open error.

### Record what happens (logcat)

If Home or a restart doesn't behave, this records the TV's log on the Mac. It changes nothing on the TV.

While pressing Home:

```sh
./scripts/home-logcat.sh live <TV-IP>
```

Press Home a few times, then Ctrl+C.

After a restart (run it as soon as the TV is back on; it reconnects by itself for up to 3 minutes):

```sh
./scripts/home-logcat.sh boot <TV-IP>
```

Both save two files in `scan-output/` in this folder (git ignores it): the full log, and a short `-filtered.txt` copy with only the lines about home screens, TV Makeover, Google TV's home and setup apps, and crashes. Send the filtered copy, after a look, because logs can name apps and accounts.

Without the script, the same thing by hand:

```sh
adb connect <TV-IP>:5555
adb logcat -c
adb logcat -v threadtime -b main,system,crash,events > ~/Desktop/tv-home-log.txt
# press Home a few times, then Ctrl+C
grep -E -i "tvmakeover|AndroidRuntime|FATAL|am_crash|ActivityTaskManager|setupwraith|FallbackHome|launcherx" ~/Desktop/tv-home-log.txt > ~/Desktop/tv-home-log-filtered.txt
```

TV Makeover also keeps its last crash, if any, at the bottom of its Settings page.

## Go back to Google TV's home screen

Any time, from the Mac:

```sh
./scripts/rollback.sh --apply --home <TV-IP>
```

It turns Google TV's setup and home apps back on, turns TV Makeover's helper off (other accessibility services are kept), puts TV Makeover's auto start back to the TV's default if it was set to allow, makes Google TV the home screen and presses Home. Settings → "Go back to Google TV home" on the TV shows the same command and a QR code of it.

## What to check on the TV

- [ ] Focus: a thin ring with a clear gap to the next tile, on every screen.
- [ ] Nothing is cut off at the edges (Settings: Memory and "Go back to Google TV home").
- [ ] Home shows real titles with posters and all three scores, and different ones after a restart.
- [ ] Where to watch shows India, US and UK where there's data.
- [ ] Search finds a movie and a series, and the IMDb QR code opens the right page on your phone.
- [ ] The background changes between restarts.
- [ ] Back never closes the launcher; from Details it returns to where you were.
- [ ] With the helper on: Home from any app opens TV Makeover, and after one restart the TV ends on TV Makeover.
- [ ] HDMI switching from Home → Inputs, and the Picture and Sound shortcuts.
- [ ] Speed: Home ready within 2 seconds (the very first start fetches titles and can take longer), apps open within 1 second, no lag moving focus. If the glass stutters, turn Glass panels off in Settings.

## Remove it

Run the rollback first (it turns the helper off), then:

```sh
adb uninstall com.sampraneeth.tvmakeover
```
