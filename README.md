# Schaf-Wetter

Nachbau des MediaTek „Weather 3D Widget“ (2012/13, das Widget mit dem Schaf) als eigenständige Android-App ab Android 9. Modelle, Texturen und Code sind neu, aus dem Original wurde nichts übernommen.

- `web/scene.js`: die 3D-Szene (three.js), 17 Wetterlagen, Tag und Nacht, zweites Szenario mit Hütte
- `web/app.html`: Oberfläche der App (Live-3D, Orte, Einstellungen)
- `app/`: Android-Teil in Java, Widget in `SheepWidget.java`, Wetterabruf in `Weather.java`, Update-Knopf in `Updater.java`
- `tools/`: rendert Animationen und Symbole, schreibt die XML-Ressourcen
- `build.sh`: baut und signiert `out/Schaf-Wetter.apk`

## Bauen (Debian/Ubuntu)

    sudo apt install aapt apksigner zipalign webp openjdk-21-jdk-headless nodejs npm python3 zip
    npm install three@0.170.0 playwright && npx playwright install chromium
    cp node_modules/three/build/three.module.min.js web/
    mkdir -p app/assets app/res/drawable-nodpi out key
    python3 tools/res.py
    bash tools/all.sh                                   # 44 Schleifen und 88 Purzelbaum-Clips nach out/w
    for f in out/w/*.webp; do cp "$f" "app/res/drawable-nodpi/s_$(basename "$f")"; done
    node tools/icons.js
    for f in app/res/drawable-nodpi/i_*.png; do cwebp -quiet -q 90 "$f" -o "${f%.png}.webp" && rm "$f"; done
    cp out/w/sunny_d.png app/res/drawable-nodpi/preview.png

Dazu nach `tools/`: `android.jar` (Android-SDK, Plattform 35), dieselbe oder eine ältere als `res.jar`, und `r8.jar`. Nach `key/`: `schaf.jks` und `pass.txt`. Der Schlüssel gehört nicht ins Repo. Dann `bash build.sh`.

Wetterdaten: [Open-Meteo](https://open-meteo.com) (CC BY 4.0). three.js: MIT-Lizenz.

## Versionen
- 1.2 (26.12.2026): Neue Szenen Heiter (Sonne mit Wolken), Bedeckt (ohne Sonne), Bodenfrost, Glatteis (Schaf rutscht aus) und Tau. Zweites Szenario: Bei Regen, Gewitter, Schneeregen und Glatteis sitzt das Schaf in seiner Hütte, im Widget per Tipp auf die Insel umschalten (mit Purzelbaum). Aktualisieren schlägt ebenfalls einen Purzelbaum. Detailansicht in der App (UV, Luftqualität, Feinstaub, Ozon, Wind, Feuchte, Taupunkt, Druck, Sicht, Boden, Sonne, Pollen). Update-Knopf, der auf Wunsch die neueste APK aus den GitHub-Releases lädt.
- 1.1.1 (26.12.2026): Datenschutz: Wetterabruf schickt kein Handymodell mehr mit (eigener User-Agent „Schaf-Wetter“), Koordinaten auf zwei Stellen (etwa 1 km) gerundet.
- 1.1 (26.12.2026): Schaf verhält sich wie im Original: grast (Sonne, Wolken, Gewitter, Schneeregen), schläft unter dem Baum mit fünf „Z“ und schreckt hoch (Wind, Regen, Schnee, Nebel), dreht eine Runde mit Trinken am Teich (Sturm, Starkregen, starker Schnee, Sand). Szenen dauern 14 s, 19,7 s bzw. 11,7 s wie die Original-Animationen. Beim Ortswechsel mit den Pfeilen schlägt die Insel auch im Widget einen Purzelbaum (Clips aus `tools/flips.sh`, laufen einmal, danach die Schleife).
- 1.0 (26.12.2026): erste Version.
