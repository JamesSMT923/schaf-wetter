#!/usr/bin/env python3
"""Builds web/emma.txt: MeteoAlarm warning regions (EMMA_ID) as simplified outlines, so the app can tell
on the phone itself which region a place lies in. Nothing about the places ever leaves the device.
Source: geocodes.json from the MeteoAlarm re-user area (https://meteoalarm.org/en/live/page/re-user-area),
also shipped in the npm package iobroker.meteoalarm. Needs: pip install shapely
Usage: python3 tools/emma.py path/to/geocodes.json
Format, one region per line:  CODE CC lon,lat lon,lat ...|lon,lat ...   (coordinates in 1/100 degree, rings split by |)"""
import json, sys
from shapely.geometry import shape
src = json.load(open(sys.argv[1]))
out = []
for f in src['features']:
    p = f['properties']; g = shape(f['geometry']).simplify(0.008, preserve_topology=True)
    polys = [g] if g.geom_type == 'Polygon' else list(getattr(g, 'geoms', []))
    rings = []
    for q in polys:
        if q.is_empty or q.area < 1e-5: continue
        pts = []; last = None
        for x, y in q.exterior.coords:
            pt = (round(x * 100), round(y * 100))
            if pt != last: pts.append(pt); last = pt
        if len(pts) >= 4: rings.append(' '.join(f'{x},{y}' for x, y in pts))
    if not rings:  # tiny region: keep a small box around its centre
        c = shape(f['geometry']).centroid; x, y = round(c.x * 100), round(c.y * 100)
        rings.append(f'{x-1},{y-1} {x+1},{y-1} {x+1},{y+1} {x-1},{y+1} {x-1},{y-1}')
    out.append(f"{p['code']} {p['country']} " + '|'.join(rings))
open('web/emma.txt', 'w').write('\n'.join(sorted(out)) + '\n')
print(len(out), 'regions')
