# 3D Weather Sheep

An Android weather app and home screen widget with a little sheep on a floating meadow. The scene changes with the weather at your places, and the sheep grazes, naps under the tree, slides on black ice or hides in its hut when it rains.

It is a free re-creation of the MediaTek "Weather 3D Widget" from 2012/13. Models, textures and code are all new; nothing was taken from the original.

![Widget on the home screen, live 3D view, history chart, dark mode](https://github.com/JamesSMT923/weather-sheep-3d/releases/latest/download/screenshots.jpg)

## Download

Get **3D-Weather-Sheep.apk** from [Releases](https://github.com/JamesSMT923/weather-sheep-3d/releases/latest) and open it on your phone (Android 9 or newer). Android asks once to allow installs from that app. Later updates install from inside the app: Settings, App update, Check.

## Features

- **Widgets in four sizes:** large 4×4 with three-day forecast, 2×2 and 1×2 with the animated sheep, 1×1 with icon and temperature
- **17 weather scenes**, each by day and by night: sunny, mostly sunny, partly cloudy, overcast, windy, storm, rain, heavy rain, thunderstorm, snow, heavy snow, sleet, fog, sandstorm, ground frost, freezing rain, dew
- **Second scenario with a hut:** in rain, thunderstorms, sleet and freezing rain the sheep can stay dry. Tap the sheep on the widget to switch
- **Somersault:** the island flips when you switch places or refresh, like the original
- **Weather details** (swipe up in the app): hourly strip for the next 72 hours, daily list up to 16 days, feels-like temperature, UV, European air quality index, wind and gusts, humidity, dew point, precipitation, particulates, ozone, NO₂, pressure, visibility, clouds, ground temperature, pollen, Saharan dust
- **Sun and moon:** sunrise, sunset and day length, moonrise, moonset and the current moon phase. At night the moon in the scene shows the real phase
- **Charts with explanations** for every value, grouped into weather, air and pollen. History 1, 3 or 7 days, forecast 3, 7, 14 or 16 days. Below each chart: what the value means and from when it becomes a problem (for example UV 6 and up)
- **Warnings** as notifications and as a speech bubble at the sheep (tap to hide it for today): poor air, high UV, storm gusts, heavy rain, heat, freezing rain, severe frost, pollen. Every type and threshold, the look-ahead window, how often a warning may repeat and quiet hours are adjustable. Optional daily weather reminder
- **Clothes for the sheep:** off, matching the weather (beanie and scarf when cold, rain hat, sunglasses, party hat on New Year's Eve) or your own choice
- **Pollen nose:** the sheep gets a red nose and sneezes when a pollen type you chose reaches your level
- **Automatic update check** daily or weekly (optional, notification only)
- **Use my location** (optional, off by default): approximate or precise, adds "My location" as the first place, read while the app is open and optionally in the background every 1, 3, 6 or 12 hours so the widget follows you. Shows the detected place; "Not right?" lets you pick a nearby name or type your own
- **Official warnings** (optional, off by default): MeteoAlarm for about 38 European countries, and NINA in Germany (civil protection, floods, police, DWD). Shown at the top of the details, as speech bubble and as notification from the level you choose (yellow, orange, red)
- **English and German**, following the phone language
- **Dark mode:** automatic or fixed light or dark
- **Battery saver:** off, automatic with Android battery saver, or always. The widget then shows a still image
- Up to seven places, °C or °F

## Privacy

- Weather comes from [Open-Meteo](https://open-meteo.com) without an account or key, over HTTPS.
- Only your search text and the centre of each saved place, rounded to about 1 km, are sent. The device location is never used unless you switch on "Use my location". Then you choose "Approximate" (coarse location, rounded to about 1 km) or "Precise" (GPS, stored to about 100 m). Android asks once for permission, there is no background location, and it is only read while the app is open. Weather requests are always rounded to about 1 km. The place name comes from the phone's built-in geocoder (on phones with Google services this asks Google); without one the place is just called "My location".
- Official warnings (if switched on) come from [MeteoAlarm](https://meteoalarm.org) and [warnung.bund.de](https://warnung.bund.de) (BBK). The app always downloads the complete list of current warnings for a whole country, the same file for everybody, and checks on the phone which warning covers which saved place. No coordinates, place names or region codes are sent. The country and MeteoAlarm region of a place are looked up offline in `web/emma.txt` (built by `tools/emma.py`). Lists are loaded about once an hour; texts and outlines of German warnings are cached.
- The app introduces itself as "WeatherSheep", not with your phone model and Android version.
- GitHub is contacted only when you tap "Check" for updates, or daily or weekly if you turn on the automatic check (off by default). The APK is checked against the SHA-256 that GitHub reports before Android installs it.
- No ads, no tracking, no Google services, no cloud backup.

## How it works

Android widgets cannot draw 3D. So every scene is pre-rendered from the same three.js scene as a seamless animated WebP (960×810, 12 fps) and played by a `ProgressBar` with an `<animated-image>` drawable, the one widget element that launchers animate by themselves. That is why the APK is large. Inside the app the phone renders the scene live.

| Path | Content |
| --- | --- |
| `web/scene.js` | the 3D scene (three.js), weather scenes, sheep behaviour |
| `web/app.html` | app interface: live 3D, details, charts, places, settings, both languages |
| `app/src/de/schafwetter/` | Android part in Java: widgets (`SheepWidget`), weather (`Weather`), warnings (`Alerts`), updates (`Updater`) |
| `tools/` | renders animations and icons, writes the XML resources, UI test |
| `build.sh` | builds and signs `out/3D-Weather-Sheep.apk` |

The package name stays `de.schafwetter` from the first versions so that updates install over older ones.

## Build (Debian/Ubuntu)

    sudo apt install aapt apksigner zipalign webp openjdk-21-jdk-headless nodejs npm python3 zip
    npm install three@0.170.0 playwright && npx playwright install chromium
    cp node_modules/three/build/three.module.min.js web/
    mkdir -p app/assets app/res/drawable-nodpi out key
    python3 tools/res.py
    bash tools/all.sh                                   # 44 loops and 88 somersault clips into out/w (about an hour)
    for f in out/w/*.webp; do cp "$f" "app/res/drawable-nodpi/s_$(basename "$f")"; done
    node tools/icons.js
    for f in app/res/drawable-nodpi/i_*.png; do cwebp -quiet -q 90 "$f" -o "${f%.png}.webp" && rm "$f"; done
    cp out/w/sunny_d.png app/res/drawable-nodpi/preview.png

Also put into `tools/`: `android.jar` (Android SDK, platform 35), the same or an older one as `res.jar`, and `r8.jar`. Into `key/`: `schaf.jks` and `pass.txt`. The signing key never goes into the repository. Then run `bash build.sh`.

UI test without a phone: `node tools/apptest.js en` or `node tools/apptest.js de dark` writes screenshots to `out/`.

## Licences

Weather data: [Open-Meteo](https://open-meteo.com) (CC BY 4.0). Warnings: MeteoAlarm (EUMETNET) and NINA (Bundesamt für Bevölkerungsschutz und Katastrophenhilfe); region outlines from the MeteoAlarm geocodes. three.js: MIT licence.
