#!/bin/bash
# Builds out/3D-Weather-Sheep.apk. Needs: aapt2, zipalign, apksigner, JDK, tools/android.jar, tools/r8.jar
set -e; cd "$(dirname "$0")"; T=$PWD/tools; B=$PWD/build; rm -rf $B; mkdir -p $B/{gen,cls,dex}
cp web/{app.html,scene.js,astro.js,three.module.min.js,emma.txt} app/assets/; cp app/res/drawable-nodpi/i_*.webp app/assets/
aapt2 compile --dir app/res -o $B/res.zip
aapt2 link -o $B/base.apk -I $T/res.jar --manifest app/AndroidManifest.xml --java $B/gen -A app/assets -0 webp --auto-add-overlay $B/res.zip
javac -nowarn --release 11 -cp $T/android.jar -d $B/cls $(find app/src $B/gen -name '*.java') 2>&1 | grep -v 'Picked up\|^Note' || true
ls $B/cls/de/schafwetter/MainActivity.class >/dev/null 2>&1 || { echo 'javac failed, no APK built'; exit 1; }
java -cp $T/r8.jar com.android.tools.r8.D8 --release --min-api 28 --lib $T/android.jar --output $B/dex $(find $B/cls -name '*.class') 2>&1 | grep -v 'Picked up' || true
(cd $B/dex && zip -q ../base.apk classes.dex)
zipalign -f -p 4 $B/base.apk $B/al.apk
apksigner sign --ks key/schaf.jks --ks-pass file:key/pass.txt --out out/3D-Weather-Sheep.apk $B/al.apk
apksigner verify --print-certs -v out/3D-Weather-Sheep.apk 2>&1 | grep -E 'Verified|SHA-256 digest' | head -5; ls -la out/3D-Weather-Sheep.apk
