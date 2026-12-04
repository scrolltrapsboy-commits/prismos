# PRISM CONNECT (Android companion for PRISM OS)

Built to the Stitch "PRISM CONNECT" design: slate-blue gradient, lime #D9F33D accent, navy pill nav,
Radio Canada Big / Alata / Spline Sans Mono fonts and Material Symbols icons (all bundled), 28 screens.
Package `com.prism.glass`. It drives **PRISM OS only** (not the stock boAt firmware).

## Run it
1. PC: in the `prism-os` folder run `python -m prism.applink` (or double-click `run_link.bat`).
   It prints the PC address and a 6-character pairing code. Phone and PC must be on the same Wi-Fi
   (allow Python through Windows Firewall for private networks).
2. Build the APK: put this folder in a GitHub repo, open Actions > "Build APK" > Run, download `app-debug.apk`.
3. App: Get Started > allow permissions > Device Discovery > enter PC address + code > Pair.

## What then happens by itself
Time sync; weather (Open-Meteo, every 10 min, pushed as soon as it loads); followed live score (every 20 s);
steps from the phone step counter; phone notifications; turn-by-turn from GPS + OSRM (distance, street, arrow,
remaining, ETA updated about once a second). Brightness, quick settings, alarms, faces (40), music and utility
screens are controlled from the app, and the app shows the live OS screen you can tap and swipe.

## Honest limits
* PRISM OS is a simulator running on your PC. It is NOT on the real boAt watch and flashing is blocked.
* Heart rate, SpO2, sleep: no sensor, so empty until you choose labelled SAMPLE data.
* Score feed (ESPN) format is unverified; navigation uses public OSRM/Nominatim servers.
* The Kotlin has never been compiled (no Android toolchain in my sandbox). If the GitHub build fails, send me the red log lines.
