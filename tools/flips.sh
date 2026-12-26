#!/bin/bash
# Rendert die Purzelbaum-Clips für alle Szenen nach out/w/<szene>_<d|n>_f1.webp und _f2.webp
cd "$(dirname "$0")/../out" || exit 1; mkdir -p f w
A=(); for n in sunny windy storm cloudy rain heavyrain thunder snow heavysnow sleet fog sand; do A+=($n:d $n:n); done
for k in 0 1 2 3; do ( for ((i=k;i<24;i+=4)); do a=${A[i]}; s=${a/:/_}; node ../tools/render.js $a:f; for j in 1 2; do img2webp -loop 1 -lossy -q 58 -m 3 -d 48 f/${s}_f$j/*.png -o w/${s}_f$j.webp >/dev/null 2>&1; done; done ) & done; wait
