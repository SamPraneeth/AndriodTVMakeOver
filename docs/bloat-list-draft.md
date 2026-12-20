# Bloat list: starting draft

Status: **draft, not checked against this TV yet.** It's based on packages commonly found on TCL Google TVs running Android TV 12 (MediaTek chips), not on a scan of this TV. Some names below, especially TCL's own, vary by model and region and are marked "confirm in scan". Once the owner's first scan exists (`scripts/scan.sh`), every row gets checked against it: rows for packages that aren't on the TV are dropped, and anything on the TV that isn't listed here starts in **Ask**.

**Nothing is removed in phase 1.** Later, each removal waits for the owner's yes, one app at a time. The plan is to disable first (`pm disable-user --user 0`), which `scripts/rollback.sh` undoes, and to remove for the user only by choice.

## Groups

- **Safe:** extras that nothing else depends on. Removing one only loses that app.
- **Ask:** depends on whether the owner uses it, or removing it may change something visible (screensaver, recommendations, a TCL feature).
- **Keep:** removing it could break Google TV, the remote, voice, updates, casting, HDMI inputs, picture and sound settings, or the rollback itself. Never removed.

## Safe

| Package | What it is |
|---|---|
| `com.google.android.play.games` | Google Play Games for TV |
| `com.google.android.youtube.tvmusic` | YouTube Music for TV (move to Ask if it's used) |
| `tv.pluto.android` | Pluto TV, free ad-supported channels (if preinstalled) |
| `com.tubitv` | Tubi, free ad-supported movies (if preinstalled) |
| `com.tcl.esticker` | TCL store-demo sticker overlay (confirm in scan) |

## Ask

| Package | What it is | Why ask |
|---|---|---|
| `com.google.android.youtube.tv` | YouTube for TV | Keep if it's watched |
| `com.google.android.videos` | Google TV app (Play Movies & TV) | Holds purchases and the library; the Google TV home screen uses it |
| `com.google.android.tvrecommendations` | Feeds recommendation rows | The Google TV home screen may show empty rows without it |
| `com.google.android.apps.tv.dreamx` | Ambient mode (photo and art screensaver) | The screensaver falls back to a plain one |
| `com.google.android.feedback` | Google feedback reporter | Low risk; only sends crash and feedback reports |
| `com.google.android.tv.bugreportsender` | Bug report sender | Low risk; only used for bug reports |
| `com.google.android.tv` or `com.android.tv` | Live Channels | Needed only for antenna or app-based live channels |
| `com.amazon.amazonvideo.livingroom` | Prime Video | Keep if it's used |
| `com.disney.disneyplus` | Disney+ | Keep if it's used |
| `com.spotify.tv.android` | Spotify | Keep if it's used |
| `com.apple.atve.androidtv.appletv` | Apple TV | Keep if it's used |
| Other preinstalled streaming apps | Hulu, Max, Paramount+, Peacock, Sling and others, depending on region | Keep the ones that are used |
| `com.tcl.waterfall.overseas` | TCL home content rows (confirm in scan) | May be tied to TCL's content and ads |
| `com.tcl.guard` / `com.tcl.tvweishi` | TCL cleaner and TV manager (confirm in scan) | Usually removable, but check what it does on this model |
| `com.tcl.MultiScreenInteraction_TV` | TCL T-Cast phone screen sharing (confirm in scan) | Only needed for TCL's own casting; Chromecast is separate |
| `com.tcl.messagebox` | TCL notification messages (confirm in scan) | Could carry update notices |
| `com.tcl.useragreement` | TCL user agreement and privacy screens (confirm in scan) | Removing may affect TCL services |
| Any other `com.tcl.*` app | TCL extras | Checked one by one against the scan |

## Keep

| Package | What it is | What breaks without it |
|---|---|---|
| `com.google.android.apps.tv.launcherx` | Google TV home screen | The rollback target; without it there's no home screen to go back to |
| `com.google.android.tvlauncher` | Android TV fallback home (if present) | A second way back home |
| `com.google.android.tungsten.setupwraith` | Google TV setup | Setup, account and home screen features |
| `com.google.android.gms` | Google Play services | Sign-in, casting, Assistant, most apps |
| `com.google.android.gsf` | Google services framework | Same as above |
| `com.android.vending` | Google Play Store | App and system component updates |
| `com.google.android.katniss` | Google Assistant and voice search | The remote's mic button |
| `com.google.android.apps.mediashell` | Chromecast built-in | Casting from phones |
| `com.google.android.tv.remote.service` | Android TV remote service | Phone remote and some remote features |
| `com.google.android.leanback.ime` | Gboard for TV | The on-screen keyboard |
| `com.android.tv.settings` | Settings | All settings |
| `com.android.providers.tv` | TV provider | HDMI inputs, channels and home screen rows |
| `com.google.android.tv.frameworkpackagestubs` | System stubs | Apps that open system screens |
| `com.google.android.marvin.talkback`, `com.google.android.tts` | TalkBack and text-to-speech | Accessibility |
| `com.android.*` and `com.google.android.ext.*` system packages | Android system plumbing (package installer, downloads, permissions) | Installing apps, updates, basic system features |
| `com.mediatek.*` | MediaTek TV services | HDMI input switching, live TV, picture and sound, which phase 3 needs |
| `com.tcl.versionUpdateApp` | TCL system updates (confirm in scan) | TCL firmware updates |
| TCL settings and picture or sound menu | TCL's own settings app (name confirmed from scan) | The Picture and Sound shortcuts |
| `com.tcl.factory.view` | TCL factory and service menu (confirm in scan) | Service repairs |
| `com.netflix.ninja` | Netflix | The movie picks open Netflix |

## Next step

After the owner's first scan, this list gets rewritten as the phase 2 app list: every installed package, what it does, and the risk of removing it, still with nothing removed.
