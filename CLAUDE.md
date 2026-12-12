# Openbu (tchavei fork)

Fork of cygnusx-1-org/openbu. Remote `upstream` is the original, `origin` is the fork.

## README

README.md starts with the "Openbu-NG" section, which lists everything this fork changes.
Update that section with every user-visible change, including the "How this was checked"
list. The upstream README follows below the horizontal rule and its text stays untouched, except
for its Discord link and Donations section, which the fork removed on purpose.

## Build

    ./gradlew assembleDirectDebug

APKs land in `app/build/outputs/apk/direct/debug/` (`-dirty` in the name means uncommitted
changes). The app is called Openbu-NG and has its own package id, `io.github.tchavei.openbung`
(debug builds: `io.github.tchavei.openbung.debug`), so release and debug builds install next
to each other and next to upstream's app. The code namespace stays `org.cygnusx1.openbu`.
Later debug builds from the same machine update in place and keep the saved printers. Add
`-Pemulator` to also get an x86_64 APK.

## Releases

Bump `versionName` and `versionCode` in `app/build.gradle.kts`, commit, then push a tag equal
to `versionName` (for example `1.0.28`). `.github/workflows/release.yml` builds the release
APKs, signs them and publishes a GitHub release with both attached.

- The signing key is in `~/.config/openbu/signing/`, with a backup in
  `~/Documents/openbu-ng-signing/`. The workflow reads it from the repo secrets
  `KEYSTORE_B64`, `KEYSTORE_PASSWORD` and `KEY_ALIAS`. Never commit or print any of it.
- `./gradlew assembleDirectRelease` builds the same signed APKs locally through the
  git-ignored `keystore.properties`.

There are no unit tests. Verify changes one of the two ways below.

## Testing in an emulator against a mock printer

Local tooling lives outside the repo in `~/.config/openbu/mock/`:

- `mock.py`: dual-nozzle mock printer (MQTT over TLS on 8883). It logs every command the app
  sends to `/tmp/openbu-mock-events.log`, applies pause/resume/stop and light commands to the
  status it reports, and drops clients that send nothing for 90 s, like the H2D does. Its
  AMS 2 Pro has a simulated dryer that follows `ams_filament_drying` commands (a minute of
  drying passes per second), with PETG in slot 1 and PLA in the others. A JSON list in
  `/tmp/openbu-mock-dry-reasons`, for example `[1]`, makes it refuse to dry for that reason.
  The mock starts mid-print; stop the print in the app to test the idle-printer paths.
- `ftps.py`: mock of the printer's FTPS storage on 9990, for the file manager and Timelapses
  screens. It serves sample files from `/tmp/openbu-mock-storage` (recreated at every start)
  and logs every command to the same events log. Deleting and uploading are tested here,
  never on a real printer's files. The app always connects to port 990, so redirect that
  inside the emulator once per boot:

      adb -s emulator-5554 root
      adb -s emulator-5554 shell iptables -t nat -A OUTPUT -p tcp -d 10.0.2.2 --dport 990 -j DNAT --to-destination 10.0.2.2:9990

- `ui.py`: `show [regex]`, `tap <text>`, `shot <file>` against `emulator-5554`.

Steps:

    python3 ~/.config/openbu/mock/mock.py &
    python3 ~/.config/openbu/mock/ftps.py &
    $ANDROID_HOME/emulator/emulator -avd openbu-test -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect &
    ./gradlew assembleDirectDebug -Pemulator
    adb -s emulator-5554 install -g app/build/outputs/apk/direct/debug/*x86_64.apk
    adb -s emulator-5554 shell am start -n io.github.tchavei.openbung.debug/org.cygnusx1.openbu.MainActivity

In the app: Manual entry, IP `10.0.2.2`, any 8-character access code, serial `094000000000001`.

- The AVD `openbu-test` uses `system-images;android-34;aosp_atd;x86_64`. That image is
  headless: screenshots are black, so read the screen with `uiautomator dump` (`ui.py show`).
  Text bounds in the dump are enough to check wrapping and layout.
- The image has no soft keyboard, so a BACK key press leaves the app.
- The image has no file picker either, so uploads cannot be started there.
- `adb shell wm size 720x1600` with `wm density 320` or `360` simulates narrow phones.
- Always pass `-s emulator-5554`; a phone may be attached at the same time.

## Testing on a real printer through a phone

    adb install -r app/build/outputs/apk/direct/debug/*arm64-v8a.apk
    adb shell am start -n io.github.tchavei.openbung.debug/org.cygnusx1.openbu.MainActivity

- Connection details of the test printer are in `~/.config/openbu/*.json`. They are not part
  of the repo: never commit them or print them.
- Reading status is fine. Ask before sending anything that changes the printer: temperatures,
  fans, pause/resume/stop, lights, filament settings, AMS drying.
- MQTT health shows in logcat under the tags `BambuMqtt` and `AutoReconnect`. "MQTT connection
  lost" about 90 s after connecting means the keep-alive ping is broken.
- Settings > Debug > Debug logging dumps every full report to logcat. Turn it off afterwards.
