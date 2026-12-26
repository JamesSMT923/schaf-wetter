// Moon phase and moon rise/set, computed on the device (port of the formulas in SunCalc by Vladimir Agafonkin, BSD-2-Clause).
const rad = Math.PI / 180, dayMs = 864e5, J1970 = 2440588, J2000 = 2451545, e = rad * 23.4397;
const toDays = d => d / dayMs - .5 + J1970 - J2000;
const ra = (l, b) => Math.atan2(Math.sin(l) * Math.cos(e) - Math.tan(b) * Math.sin(e), Math.cos(l));
const dec = (l, b) => Math.asin(Math.sin(b) * Math.cos(e) + Math.cos(b) * Math.sin(e) * Math.sin(l));
const azAlt = (H, phi, d) => Math.asin(Math.sin(phi) * Math.sin(d) + Math.cos(phi) * Math.cos(d) * Math.cos(H));
const sidereal = (d, lw) => rad * (280.16 + 360.9856235 * d) - lw;
function sunCoords(d) { const M = rad * (357.5291 + .98560028 * d), C = rad * (1.9148 * Math.sin(M) + .02 * Math.sin(2 * M) + .0003 * Math.sin(3 * M)), L = M + C + rad * 102.9372 + Math.PI; return { dec: dec(L, 0), ra: ra(L, 0) }; }
function moonCoords(d) { const L = rad * (218.316 + 13.176396 * d), M = rad * (134.963 + 13.064993 * d), F = rad * (93.272 + 13.22935 * d);
  const l = L + rad * 6.289 * Math.sin(M), b = rad * 5.128 * Math.sin(F), dt = 385001 - 20905 * Math.cos(M); return { ra: ra(l, b), dec: dec(l, b), dist: dt }; }
/** Altitude of the moon in radians, corrected for parallax and refraction */
function moonAlt(ms, lat, lng) { const lw = rad * -lng, phi = rad * lat, d = toDays(ms), c = moonCoords(d), H = sidereal(d, lw) - c.ra; let h = azAlt(H, phi, c.dec);
  h = h + rad * .017 / Math.tan(h + rad * 10.26 / (h + rad * 5.10)); return h; }
/** {phase 0..1 (0 new, .5 full), fraction lit 0..1} */
export function moonPhase(ms = Date.now()) { const d = toDays(ms), s = sunCoords(d), m = moonCoords(d), sdist = 149598000;
  const phi = Math.acos(Math.sin(s.dec) * Math.sin(m.dec) + Math.cos(s.dec) * Math.cos(m.dec) * Math.cos(s.ra - m.ra)), inc = Math.atan2(sdist * Math.sin(phi), m.dist - sdist * Math.cos(phi));
  const angle = Math.atan2(Math.cos(s.dec) * Math.sin(s.ra - m.ra), Math.sin(s.dec) * Math.cos(m.dec) - Math.cos(s.dec) * Math.sin(m.dec) * Math.cos(s.ra - m.ra));
  return { fraction: (1 + Math.cos(inc)) / 2, phase: .5 + .5 * inc * (angle < 0 ? -1 : 1) / Math.PI }; }
/** Moon rise and set (ms or null) on the local day that starts at dayStartMs */
export function moonTimes(dayStartMs, lat, lng) { const hc = .133 * rad, at = h => dayStartMs + h * 36e5; let h0 = moonAlt(at(0), lat, lng) - hc, rise = null, set = null, ye = 0;
  for (let i = 1; i <= 24; i += 2) { const h1 = moonAlt(at(i), lat, lng) - hc, h2 = moonAlt(at(i + 1), lat, lng) - hc, a = (h0 + h2) / 2 - h1, b = (h2 - h0) / 2, xe = -b / (2 * a), D = b * b - 4 * a * h1; ye = (a * xe + b) * xe + h1;
    let roots = 0, x1 = 0, x2 = 0; if (D >= 0) { const dx = Math.sqrt(D) / (Math.abs(a) * 2); x1 = xe - dx; x2 = xe + dx; if (Math.abs(x1) <= 1) roots++; if (Math.abs(x2) <= 1) roots++; if (x1 < -1) x1 = x2; }
    if (roots === 1) { if (h0 < 0) rise = i + x1; else set = i + x1; } else if (roots === 2) { rise = i + (ye < 0 ? x2 : x1); set = i + (ye < 0 ? x1 : x2); }
    if (rise !== null && set !== null) break; h0 = h2; }
  return { rise: rise === null ? null : at(rise), set: set === null ? null : at(set), always: rise === null && set === null && ye > 0 }; }
