# Openbu-NG

<p align="center">
<img src="screenshots/openbu-ng-dashboard.png" width="300" alt="Openbu-NG dashboard on a Bambu Lab H2D during a print">
</p>

Openbu-NG ("next generation") is a fork of [cygnusx-1-org/openbu](https://github.com/cygnusx-1-org/openbu). This section lists what the fork adds on top of upstream `master` (1.0.27), and is kept up to date as the fork changes. The original README follows below the line; it describes upstream and does not cover any of this.

## Install

Download the APK from [Releases](https://github.com/tchavei/openbu/releases): `arm64-v8a` for most phones, `armeabi-v7a` for old 32-bit ones. Openbu-NG has its own package id (`io.github.tchavei.openbung`), so it installs next to upstream's Openbu and does not replace it. The two apps do not share data: add your printer again in Openbu-NG.

## Issues

Report problems with Openbu-NG, or ask for features, in this fork's [issue tracker](https://github.com/tchavei/openbu/issues), not upstream's: upstream does not have these changes.

## Merged upstream pull requests

These were open upstream and are merged here as-is:

- [#58](https://github.com/cygnusx-1-org/openbu/pull/58) ETA follows the system 12h/24h setting.
- [#62](https://github.com/cygnusx-1-org/openbu/pull/62) Camera stream reconnects after the app returns from the background.
- [#63](https://github.com/cygnusx-1-org/openbu/pull/63) X2D and dual-nozzle support: one card per nozzle, both external spools.

## Fixes

- **Dashboard froze about 90 seconds after connecting (H2D).** The app declared a 60 s MQTT keep-alive but never sent a ping, so the printer closed the session and every value on screen went stale until the app was reopened. The app now pings every 30 s.
- **A dropped session went unnoticed.** If the MQTT session drops while the dashboard is on screen, the app now makes one reconnect attempt after 3 s. If that fails it shows the connection screen with the error instead of stale data.
- **Wrong nozzle temperature on dual-nozzle printers.** Upstream shows a single nozzle value, which on the H2D is the left nozzle even while the right one prints. With #63 each nozzle has its own card.
- **Chamber light on H2-series printers.** Both LED strips are switched, not only the first one.
- **Temperature presets** are limited to the maximum of the connected printer.
- **External camera fullscreen with the VLC decoder** opened a blank screen.
- **File manager** ignores taps while a transfer is running, which could corrupt the FTPS session.
- **Needless reconnect on resume** when an idle printer's status had not changed for 30 s.
- **HMS wiki link led to a missing page.** For a code that is not in the app's wiki table, the app guessed a wiki address, and Bambu's wiki has no page at many of those. The guessed link is gone; every error has a web search link instead.
- **Access code kept out of logcat.** Stream URLs and the FTP login are logged with the credentials masked.
- A status line that was written to logcat every second is only written with debug logging on.

## Changes

- **Dual-nozzle cards.** Left and right nozzle sit side by side in their own row. The nozzle in use is outlined. Each card shows the temperature, the nozzle material with its flow type, and the diameter, for example `Tungsten Carbide (S)` / `0.4mm`. Flow letters: `S` standard, `H` high flow, `U` TPU high flow.
- **Confirmation before Pause, Resume and Stop**, so a stray tap cannot change the running job.
- **AMS and external spool cards follow the nozzle sides.** On dual-nozzle printers the card feeding the left nozzle is on the left and the one feeding the right nozzle is on the right. Before, an AMS was always drawn first, so an AMS on the right nozzle sat on the left.
- **Filament Backup card.** Below the AMS cards, a card shows whether the printer's AMS filament backup setting is on and, when it is, which slots back each other up: one line per group with the nozzle side, the material and the slot names as on the printer (`A1`, `A2`, `A4`). The slot in use is highlighted. The card is read-only and appears on printers with an AMS.
- **Screenshot button.** A camera button on the stream, on the dashboard and in fullscreen, saves the current frame at the stream's own resolution (not the size it has on screen) and opens the Android share sheet. Not available for an external camera played with the VLC decoder.
- **HMS errors show what they mean.** The HMS dialog shows Bambu's description above each code, for example `Threaded rods need lubrication now.` / `0501-0400-0003-0002`. Both can be selected and copied, and "Search the web" looks the code up. The texts are bundled per printer type, in English, and refreshed with `scripts/hms-descriptions.py`; the app does not contact Bambu's servers.
- **Clearer file manager.** Tapping a file opens a menu with Save to Downloads, Share and Delete instead of downloading at once, and a message confirms where a file was saved. The folders at the top level have readable names (Print job files, Camera recordings, Timelapses), and Timelapses opens the Timelapses screen. The upload button is labelled "Upload". The camera folder no longer lists its index file and thumbnail folder, the way up is a "Parent folder" row with an up arrow, and the upload picker greys out photos, PDFs and other files that cannot be print files.
- **AMS drying card.** Next to the Chamber fan card, a card shows the dryer of an AMS 2 Pro or AMS HT: off, or drying with the temperature and the time left. Tapping it opens a dialog to start a cycle (material, temperature, hours) or to stop the running one. The defaults are Bambu's recommendations for the loaded materials. As in Bambu Studio, the temperature is capped while the printer is printing, Start is blocked when the temperature would soften a loaded filament in the AMS inlet, and when the printer refuses to dry (for example without the AMS power supply) the dialog says why. Only shown on printers that accept drying commands over the local connection.
- **Camera switch.** Next to the Chamber Light switch, a Camera switch turns the printer's camera stream off and on (on by default; it is the same setting as "Internal stream" in Settings > General). On printers with an RTSP camera (X1, H2, X2, P2 series) switching it off also closes the video connection, so no video is downloaded. On P1 and A1 printers it only hides the picture.
- **Update check.** At every start the app asks GitHub for the fork's latest release. When a newer version exists it shows a prompt with Download, which opens the release page, and "Skip this version", which stops the prompt for that version. Without internet nothing is shown. Settings also has an Updates card that runs the same check on a tap and says whether the installed version is up to date.
- **Transparent and translucent filament colours.** The colour picker in Set Filament has a Transparent swatch for clear spools and a Translucent checkbox for see-through coloured ones. Both were missing, so a slot could be shown that way but not set to it, and editing such a slot made it opaque.
- **Chamber temperature can be set.** On printers with a heated chamber the Chamber card shows the current and the target temperature, and tapping it opens the same dialog as Bed to set the target: off (0 °C), or 40 °C and up, which is the lowest target these printers accept: H2D, H2D Pro, H2S, H2C and X2D up to 65 °C, X1E up to 60 °C. As in Bambu Studio, the change is refused while the printer is printing in cooling mode, a target asks first when the printer is not in heating mode, because it then switches its air duct to heating mode by itself, and when the printer refuses because PLA, PETG or TPU is loaded in the extruder the app says why. On other printers the card stays read-only.
- **Delete a timelapse.** Each recording in Timelapses has a delete button, with a confirmation.
- **Share a timelapse.** Each recording in Timelapses has a share button: it downloads the video if needed and opens the Android share sheet, so it can go to a chat app or be saved with a file manager.
- `./gradlew assembleDirectDebug -Pemulator` also builds an x86_64 APK for emulators.

## How this was checked

- On a Bambu Lab H2D during a print: dual-nozzle temperatures, nozzle material labels, active nozzle highlight, keep-alive (session stable for 5 minutes, previously dropped at 90 s), automatic reconnect, chamber light (both strips reported off and on again), the Pause and Stop confirmations (opened and cancelled), the left/right order of the AMS and external spool cards, the Filament Backup card (on, one group of three slots on the right nozzle, matching the loaded spools), the screenshot button (1680x1080 picture from the dashboard card and from fullscreen, share sheet opened), the HMS dialog (descriptions for two maintenance reminders, text selection, web search), sharing a timelapse (cached and freshly downloaded MP4, share sheet opened), the file manager's folder names, hidden camera index files, file menu and upload picker filter, the delete confirmations (opened and cancelled), and AMS drying on the AMS 2 Pro (a PETG cycle at the print-time limit of 55 °C, started from the app during a print, reported by the printer as heating, then stopped from the app; the printer acknowledged both commands), the Camera switch (download through the VPN fell from about 2.3 Mbit/s to 0.15 Mbit/s with the camera off and the printer stayed connected; the stream came back when switched on), the update check (up to date on 1.0.30 in Settings, no prompt at start), and the Transparent swatch and Translucent checkbox in Set Filament (shown and selectable; cancelled, nothing sent), and the Chamber card (current and target temperature during a print; tapping it showed the cooling-mode refusal, nothing sent). On the idle H2D: setting the chamber temperature (40 °C from the app, after the heating-mode question: acknowledged by the printer, reported as the target with the air duct switched to heating mode; then 0 °C: acknowledged, heater off; a 35 °C target sent by an earlier build was refused by the printer, which is why the dialog now starts at 40 °C).
- Against a mock printer in an emulator: card layout at 320 to 411 dp width, confirming Pause and Resume, credential masking in logcat, the file manager's save, share and delete and the timelapse delete (with and without a thumbnail) against a mock of the printer's file storage, and AMS drying against a mock dryer: the temperature cap while printing, the softening warning with two materials loaded, the refusal text without AMS power, starting and stopping a cycle with the same commands Bambu Studio sends, and the card while drying and cooling; the Camera switch across an app restart and at 320 to 411 dp width; the update check with an older build (the start-up prompt offers 1.0.30, Download opens the release page, Skip this version silences it on later starts, the Settings card offers it too) and without network (no prompt, the card reports the failure); the Transparent filament colour (sent as `00000000`, preselected when reopening a transparent slot, cleared by picking a colour or typing a hex value, dialog at 320 and 360 dp width) and the Translucent checkbox (sent with alpha `80`, ticked when reopening a translucent slot, opaque again when unticked, disabled while Transparent is selected); setting the chamber temperature (the same command Bambu Studio sends, the 65 °C limit, the refusal while printing in cooling mode, the steppers going from 0 straight to 40 °C and back, the heating-mode question with Cancel and Set, no question when already in heating mode, the printer's refusal with low-temperature filament loaded, back to 0, card and dialog at 320 and 360 dp width).
- Not yet checked on hardware: confirming Pause, Resume or Stop, per-nozzle temperature setting, VLC fullscreen, file manager, the Filament Backup card with the setting off, with no matching spools, or on a single-nozzle printer, the screenshot button on printers with the older frame-based camera (P1/A1) or with an external camera, deleting or uploading a file on a real printer, the drying card with an AMS HT or with several AMS units, the Camera switch on a P1 or A1 printer, setting a slot to transparent or translucent on a real printer, the printer's refusal of a chamber temperature with low-temperature filament loaded, the Chamber card on an X1E or X2D.

---

# Openbu
<p align="center">
<img src="app/src/main/ic_launcher-playstore.png" width="180">
</p>

<hr style="display: inline-block; width: 100%; border: 1px dotted #ff00cc;">

Openbu is a open source [Kotlin](https://en.wikipedia.org/wiki/Kotlin) based [Android](https://en.wikipedia.org/wiki/Android_(operating_system)) app written for [Bambu Lab](https://bambulab.com/en-us) printers in [Developer Mode](https://help.simplyprint.io/en/article/bambu-lab-lan-only-mode-and-developer-mode-how-to-enable-xa0hch/).

## Backstory(aka Why not Handy or Lanbu?)
I own a [Bambu Lab](https://bambulab.com/en-us) [P1S](https://bambulab.com/en-us/p1). I would have stuck with the older pre-1.08 firmware, but then I purchased a [AMS HT](https://us.store.bambulab.com/products/ams-ht?from=home_web_top_navigation) which needed 1.08+ firmware to be properly supported. I also wanted [OrcaSlicer](https://github.com/OrcaSlicer/OrcaSlicer) support under [Linux](https://en.wikipedia.org/wiki/Linux), and there is no [Bambu Connect](https://wiki.bambulab.com/en/software/bambu-connect) for [Linux](https://en.wikipedia.org/wiki/Linux). It has been "Under Development" for about a year.

I quickly found [Lanbu](https://play.google.com/store/apps/details?id=com.Glowbeast.LanBu&hl=en_US), but I have a few issues with it. It isn't open source, it isn't especially pretty, the author locked the video feature behind a paywall, and it doesn't auto-detect the printers on the network.

## Status
This is a new project, and has stated above I own a [P1S](https://bambulab.com/en-us/p1) and a [AMS HT](https://us.store.bambulab.com/products/ams-ht). This makes it harder to test and support A1, P2, X1, and H2 series printers.

I workaround this with a program that mocks the [MQTT](https://en.wikipedia.org/wiki/MQTT) output, and a MJPEG stream for A1 and P1 series printers. I use another solution to simulate the RTSPS video stream of other models.

> [!NOTE]
> This means user testing of every possible configuration would be very helpful, and then open [issues](https://github.com/cygnusx-1-org/openbu/issues).

I have currently tested this on a [Google Pixel 8 Pro](https://www.gsmarena.com/google_pixel_8_pro-12545.php) running [Android 16](https://en.wikipedia.org/wiki/Android_16). The current minimum [Android](https://en.wikipedia.org/wiki/Android_(operating_system)) version is [8/Oreo](https://en.wikipedia.org/wiki/Android_Oreo).

I am strongly considering adding this to the [Google Play Store](https://play.google.com/store/apps?hl=en_US), but we will see. They sometimes make that a challenge. I already have one app in the store.

## Features
* Auto-detects printers, and auto fills in the ip address and serial number. Hence only requires the access code.
* Saving the printer connection settings by default
* Bed and nozzle temperature control
* Fan speed control
* Allows the user to add an external [RTSP](https://en.wikipedia.org/wiki/Real-Time_Streaming_Protocol) stream to the dashboard by entering a [RTSP](https://en.wikipedia.org/wiki/Real-Time_Streaming_Protocol) URL, and with pinch to zoom
* Supports the A1 and P1 series video stream based on JPEGs with pinch to zoom.
* Support [RTSP](https://en.wikipedia.org/wiki/Real-Time_Streaming_Protocol) streams from non-P1 series internal cameras with pinch to zoom
* Supports toggling of the chamber light
* [AMS HT](https://us.store.bambulab.com/products/ams-ht?from=home_web_top_navigation), [AMS](https://us.store.bambulab.com/products/ams-multicolor-printing?from=home_web_top_navigation), and [AMS 2 Pro](https://us.store.bambulab.com/products/ams-2-pro?from=home_web_top_navigation)
  - Knows the correct number of trays per model
  - Shows temperature, humidity, filament types, and filament colors
  - Assigning filament types and filament colors per tray
* Showing filament type and filament color of the External Spool
* Assigning filament types and filament for the External Spool
* Shows job status including layers, time left, estimated time, job name, and percentage of job done
* Shows status of the nozzle and bed
* Shows status of part fan, aux fan, and chamber fan depending on what the printer model has
* Setting print speed
* Pause/Resume and Stop
* File management via `File Manager` which uses `FTPS`
* Skip Objects support
* Remote access via [openbu-relay](/helm/openbu-relay)

[Feature requests](https://github.com/cygnusx-1-org/openbu/issues) are welcome.

## Building
The only prerequisites are the [Android SDK](https://developer.android.com/studio) and a network connection. The Gradle wrapper fetches Gradle itself, and `gradle/gradle-daemon-jvm.properties` makes it auto-provision the required [JDK](https://en.wikipedia.org/wiki/Java_Development_Kit) through [Foojay](https://foojay.io/), so no local JDK install or `JAVA_HOME` setup is needed.

Point the build at your SDK, either by opening the project in [Android Studio](https://developer.android.com/studio) (which writes `local.properties` for you) or by setting `ANDROID_HOME` yourself:

```
git clone https://github.com/cygnusx-1-org/openbu.git
cd openbu
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew assembleDirectDebug
```

That produces per-[ABI](https://developer.android.com/ndk/guides/abis) APKs under `app/build/outputs/apk/direct/debug/`. Use `./gradlew installDirectDebug` to build and install onto a connected device. Debug builds get the `.debug` application id suffix, so they install alongside a release or Play copy of the app.

There are two product flavors: `direct` for sideloaded APKs and `play` for [Play Store](https://play.google.com/store/apps?hl=en_US) bundles. Swap the flavor into any task name, e.g. `assemblePlayDebug` or `bundlePlayRelease`.

> [!NOTE]
> Signing credentials live in `keystore.properties`, which is deliberately not in the repo. Without it, debug builds are unaffected and release builds simply come out unsigned. To sign your own release builds, copy [keystore.properties.example](keystore.properties.example) to `keystore.properties` and fill it in.

## Screenshots
<p align="center">
<img src="screenshots/actively-printing.png" width="180">
</p>

[All screenshots](https://github.com/cygnusx-1-org/openbu/tree/master/screenshots)
