#!/bin/bash
cd "$(dirname "$0")/../out" || exit 1; rm -rf f w; mkdir -p f w
A=(); for n in sunny windy storm cloudy rain heavyrain thunder snow heavysnow sleet fog sand; do A+=($n:d $n:n); done
for k in 0 1 2 3; do ( for ((i=k;i<24;i+=4)); do a=${A[i]}; s=${a/:/_}; node ../tools/render.js $a; img2webp -loop 0 -lossy -q 58 -m 3 -d 67 f/$s/*.png -o w/$s.webp >/dev/null 2>&1; cp f/$s/008.png w/$s.png; done ) & done; wait; ls -la w > done.txt
