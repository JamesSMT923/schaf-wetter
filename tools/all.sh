#!/bin/bash
# Rendert alle Widget-Animationen nach out/w: Schleifen (<szene>_<d|n>[_h].webp) und Purzelbaum-Clips (…_f1/_f2.webp).
# Optional nur bestimmte Szenen: bash tools/all.sh partly frost
cd "$(dirname "$0")/../out" || exit 1; mkdir -p f w
S=${*:-sunny partly windy storm cloudy overcast rain heavyrain thunder snow heavysnow sleet fog sand frost glaze dew}; H=" rain heavyrain thunder sleet glaze "
A=(); for n in $S; do for d in d n; do A+=($n:$d); [[ $H == *" $n "* ]] && A+=($n:$d:h); done; done
job() { a=$1; IFS=: read n d m <<< "$a"; s=${n}_$d${m:+_h}; node ../tools/render.js $a && img2webp -loop 0 -lossy -q 42 -m 6 -d 67 f/$s/*.png -o w/$s.webp >/dev/null 2>&1
  node ../tools/render.js $n:$d:${m}f && for j in 1 2; do img2webp -loop 1 -lossy -q 50 -m 6 -d 96 $(ls f/${s}_f$j/*.png | awk 'NR%2==0') -o w/${s}_f$j.webp >/dev/null 2>&1; done; }
for k in 0 1 2 3; do ( for ((i=k;i<${#A[@]};i+=4)); do job ${A[i]}; done ) & done; wait; ls -la w > done.txt
