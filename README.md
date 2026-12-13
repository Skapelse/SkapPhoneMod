# iPhone Mod (Fabric, Minecraft Java 1.21.11) — Stage 1

**Status: UNTESTED.** Written without being able to compile against 1.21.11. Expect to fix some signatures.
Every place I'm unsure is marked `VERIFY` in the source.

## Implemented
- Gradle/Loom/Fabric skeleton (Mojang mappings, Java 21)
- `P` key opens a tilted, held-phone overlay; world stays visible behind it
- Lock screen, home screen (12 apps + dock + page dots), status bar, dynamic island
- Inverse-transform mouse hit-testing for the tilted phone
- Rear camera prototype: live feed read back from the main render target right after the world pass
  (before the GUI, so the phone cannot appear in its own feed), ~12 fps, 1x/2x digital zoom,
  shutter + flash, PNG saved to `<game dir>/iphone_mod/photos/`

## NOT implemented yet
True 0.5x (needs a second world pass), front/selfie camera, video recording, Photos app, settings,
contacts, messages, calls/FaceTime, relay server, App Store, mini-games. All other app icons open a "Not implemented" page.

## Build
1. Check versions at https://fabricmc.net/develop/ for 1.21.11 and update `gradle.properties`.
2. Generate the wrapper (needs Gradle 9.2+ installed once): `gradle wrapper --gradle-version 9.2.0`
3. `./gradlew build` -> `build/libs/iphone-mod-0.1.0.jar`; `./gradlew runClient` to test.

## Test
Join a world, press `P`, click to unlock, open Camera, look around: the feed should follow you live.
Click the shutter: a PNG appears in `iphone_mod/photos`. Click the home bar or press `P` to close.

## Automatic build (GitHub Actions)
Every push builds the mod via `.github/workflows/build.yml`. Open the repo's **Actions** tab, click the latest run,
and download `iphone-mod-jar` under Artifacts. If the build fails, the compiler errors are in the run log.
