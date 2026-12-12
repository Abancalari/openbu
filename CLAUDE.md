# Openbu (tchavei fork)

Fork of cygnusx-1-org/openbu. Remote `upstream` is the original, `origin` is the fork.

## README

README.md starts with the "Fork changes" section, which lists everything this fork changes.
Update that section with every user-visible change, including the "How this was checked"
list. The upstream README follows below the horizontal rule and its text stays untouched.

## Build

    ./gradlew assembleDirectDebug

APKs land in `app/build/outputs/apk/direct/debug/` (`-dirty` in the name means uncommitted
changes). Debug builds use the package `org.cygnusx1.openbu.debug`, so they install next to
the upstream-signed app, and later builds from the same machine update in place and keep the
saved printers. Add `-Pemulator` to also get an x86_64 APK.

There are no unit tests. Verify changes one of the two ways below.

## Testing in an emulator against a mock printer

Local tooling lives outside the repo in `~/.config/openbu/mock/`:

- `mock.py`: dual-nozzle mock printer (MQTT over TLS on 8883). It logs every command the app
  sends to `/tmp/openbu-mock-events.log`, applies pause/resume/stop and light commands to the
  status it reports, and drops clients that send nothing for 90 s, like the H2D does.
- `ui.py`: `show [regex]`, `tap <text>`, `shot <file>` against `emulator-5554`.

Steps:

    python3 ~/.config/openbu/mock/mock.py &
    $ANDROID_HOME/emulator/emulator -avd openbu-test -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect &
    ./gradlew assembleDirectDebug -Pemulator
    adb -s emulator-5554 install -g app/build/outputs/apk/direct/debug/*x86_64.apk
    adb -s emulator-5554 shell am start -n org.cygnusx1.openbu.debug/org.cygnusx1.openbu.MainActivity

In the app: Manual entry, IP `10.0.2.2`, any 8-character access code, serial `094000000000001`.

- The AVD `openbu-test` uses `system-images;android-34;aosp_atd;x86_64`. That image is
  headless: screenshots are black, so read the screen with `uiautomator dump` (`ui.py show`).
  Text bounds in the dump are enough to check wrapping and layout.
- The image has no soft keyboard, so a BACK key press leaves the app.
- `adb shell wm size 720x1600` with `wm density 320` or `360` simulates narrow phones.
- Always pass `-s emulator-5554`; a phone may be attached at the same time.

## Testing on a real printer through a phone

    adb install -r app/build/outputs/apk/direct/debug/*arm64-v8a.apk
    adb shell am start -n org.cygnusx1.openbu.debug/org.cygnusx1.openbu.MainActivity

- Connection details of the test printer are in `~/.config/openbu/*.json`. They are not part
  of the repo: never commit them or print them.
- Reading status is fine. Ask before sending anything that changes the printer: temperatures,
  fans, pause/resume/stop, lights, filament settings.
- MQTT health shows in logcat under the tags `BambuMqtt` and `AutoReconnect`. "MQTT connection
  lost" about 90 s after connecting means the keep-alive ping is broken.
- Settings > Debug > Debug logging dumps every full report to logcat. Turn it off afterwards.
