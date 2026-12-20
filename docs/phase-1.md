# Phase 1: safety first

Status: prepared, not run. Nothing has been installed on the Mac or changed on the TV.

Phase 1 connects the Mac to the TV over Wi-Fi ADB, saves a read-only scan of every installed app, and gets one tested way back to Google's home screen ready. Everything here is run by the owner on their own Mac and TV.

**Done when** (from [build-plan.md](build-plan.md)): the rollback command has worked once.

## What's in this phase

| File | What it does | Changes the TV? |
|---|---|---|
| `scripts/connect-check.sh` | Connects over Wi-Fi ADB and says whether the TV allowed the Mac | No |
| `scripts/scan.sh` | Saves package lists, current home launcher, memory summary and build info to a text file | No |
| `scripts/rollback.sh` | Re-enables given apps and makes Google TV's home screen the launcher again. Dry run unless `--apply` is added | Only with `--apply` |
| `docs/bloat-list-draft.md` | Starting draft of which apps look safe to remove, which to ask about, and which to keep | No |

The scripts work with the bash 3.2 that comes with macOS. None of them store an IP address or serial number in the repo. Scan files go to `scan-output/`, which git ignores, so they stay on the Mac.

## 1. Set up ADB on the Mac

Pick one way.

**Homebrew** (if `brew` is already installed):

```sh
brew install --cask android-platform-tools
```

**Google's download** (no Homebrew needed):

1. Download "SDK Platform-Tools for Mac" from Google's official page: https://developer.android.com/tools/releases/platform-tools
2. Unzip it into your home folder, so you have `~/platform-tools/adb`.
3. Add it to your PATH, then open a new Terminal window:

```sh
echo 'export PATH="$HOME/platform-tools:$PATH"' >> ~/.zshrc
```

Check it worked:

```sh
adb version
```

## 2. Turn on debugging on the TV

1. On the TV, open **Settings > System > About**, scroll to **Android TV OS build** and press OK on it 7 times until it says you're a developer.
2. Open **Settings > System > Developer options** and turn on **USB debugging**. If you also see **Network debugging** or **ADB over network**, turn that on too. This TCL may have no Wireless debugging switch at all, and that's fine: on many TVs without one, USB debugging alone opens ADB over Wi-Fi on port 5555.
3. Find the TV's IP address in **Settings > Network & Internet**, under your Wi-Fi network.

Keep the Mac and the TV on the same Wi-Fi. HDMI can't be used for ADB: it only carries picture and sound, so there's nothing to plug in for this.

## 3. Connect check

Try the direct Wi-Fi connection first. From the repo folder:

```sh
./scripts/connect-check.sh <TV-IP>
```

What to expect:

- The first time, the TV shows **"Allow USB debugging?"** with the Mac's key. Choose **Allow**, and tick **"Always allow from this computer"** so it doesn't ask every time.
- If you weren't quick enough, the script says the TV hasn't allowed the Mac yet. Run it again and choose Allow.
- When it works, it prints the TV model and Android version, which should say Android 12.

Doing it by hand instead:

```sh
adb connect <TV-IP>:5555
adb devices
```

`adb devices` should list `<TV-IP>:5555  device`. `unauthorized` means the TV prompt is still waiting for Allow.

### If the connection is refused

"Connection refused" or "failed to connect" means the TV isn't listening on port 5555. The script also checks the port and says whether it's closed or just waiting for Allow. Try these in order:

1. **Reboot the TV**, check USB debugging is still on (turn it off and on again), then rerun the script.
2. **Check the network.** The Mac and TV must be on the same Wi-Fi, not a guest or IoT network, which often blocks devices from seeing each other. Turn off any VPN on the Mac while connecting.
3. **Check the Mac's Local Network permission.** If you see "No route to host", macOS may be blocking Terminal from reaching devices on your network. Look in **System Settings > Privacy & Security > Local Network** and make sure Terminal (or the terminal app you use) is allowed.
4. **Look again in Developer options** for anything named Network debugging, ADB over network or Wireless debugging. If Wireless debugging is there, choose **Pair device with pairing code**, then on the Mac run `adb pair <TV-IP>:<pairing-port>`, enter the code, and run `./scripts/connect-check.sh <TV-IP> <port-shown-on-the-Wireless-debugging-screen>`. Add that port to the later commands as well, for example `./scripts/scan.sh <TV-IP> <port>`.

**About USB:** Google's Android TV docs say standard retail Android TVs may not listen for network ADB until a computer connects once over USB and runs `adb tcpip 5555`. On a TV, though, that's unlikely to work. TCL describes its TV's USB ports as being for videos, pictures and software upgrades. They're host ports, like the ports on the Mac, and two host ports can't talk to each other. Connecting them would need a USB-A to USB-A cable, which isn't a standard cable and can damage one side when it joins two hosts. So don't buy one for this.

**About phone apps:** ADB apps for an Android phone connect to the TV the same way the Mac does, over port 5555, so they don't help when the port is closed.

If none of this opens the port, stop there and say so. The next options depend on this exact TV model and firmware and get looked at then.

## 4. Read-only scan

```sh
./scripts/scan.sh <TV-IP>
```

This takes about a minute and saves `scan-output/scan-<date>-<time>.txt`. It holds:

- build properties (model, Android version, build, security patch)
- counts of installed, system, third-party and disabled apps
- the current home launcher, and every launcher installed
- `pm list packages` with `-f`, `-s`, `-3`, `-d` and `-u`
- a memory summary from `dumpsys meminfo`

Keep this first scan. It's the record of how the TV looked before any change, and the list to restore from if anything goes wrong later. Don't commit it to the public repo.

## 5. Rollback: look first, then test once

See what the rollback would do. This changes nothing:

```sh
./scripts/rollback.sh --home <TV-IP>
```

It shows the commands it would run to make sure Google TV's home app (`com.google.android.apps.tv.launcherx`) is installed and enabled, set it as the home launcher, and press Home.

To finish phase 1, run it once for real:

```sh
./scripts/rollback.sh --apply --home <TV-IP>
```

Today Google's home screen is already the launcher, so this should look like nothing happened apart from the TV going to the home screen. That's the point: it proves the command works before anything is changed. If the script can't find Google TV's home activity, pass the line from your scan's "Current home launcher" section:

```sh
./scripts/rollback.sh --apply --home --home-component <package/activity> <TV-IP>
```

Bringing back apps later works the same way:

```sh
./scripts/rollback.sh <TV-IP> com.example.app another.app          # dry run
./scripts/rollback.sh --apply <TV-IP> com.example.app another.app  # run it
./scripts/rollback.sh --from-file my-list.txt <TV-IP>              # names from a file
```

For each app it re-installs it from the TV's system image if it was removed for the user (`cmd package install-existing`), then re-enables it (`pm enable --user 0`).

## After phase 1

- Send back the scan file's summary and package lists (not the whole file if you'd rather not), so the draft in [bloat-list-draft.md](bloat-list-draft.md) can be checked against what's really on this TV.
- Nothing gets disabled or removed until the owner says yes to each app.
- You can turn USB debugging off between sessions. Only choose Allow on the TV prompt for your own Mac.
