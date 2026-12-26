#!/usr/bin/env python3
"""Schreibt alle XML-Ressourcen der App nach app/res (Aufruf im Hauptordner: python3 tools/res.py)."""
import os
F = {
'app/res/drawable/bar.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><gradient android:angle="270" android:startColor="#FF5274" android:endColor="#E31E55"/><corners android:radius="8dp"/></shape>''',
'app/res/drawable/ic_down.xml': r'''<?xml version="1.0" encoding="utf-8"?><vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFF" android:pathData="M12,17l7,-8H5z"/></vector>''',
'app/res/drawable/ic_gear.xml': r'''<?xml version="1.0" encoding="utf-8"?><vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#1D5C46" android:pathData="M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94 0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6 3.6,1.62 3.6,3.6 -1.62,3.6 -3.6,3.6z"/></vector>''',
'app/res/drawable/ic_refresh.xml': r'''<?xml version="1.0" encoding="utf-8"?><vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#1D5C46" android:pathData="M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z"/></vector>''',
'app/res/drawable/ic_up.xml': r'''<?xml version="1.0" encoding="utf-8"?><vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFF" android:pathData="M12,7l7,8H5z"/></vector>''',
'app/res/drawable/panel.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><gradient android:angle="270" android:startColor="#F7FFFFFF" android:endColor="#E6DDE7EF"/><corners android:radius="10dp"/></shape>''',
'app/res/drawable/round.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval"><gradient android:angle="270" android:startColor="#FFFFFF" android:endColor="#DFE6EA"/></shape>''',
'app/res/layout/s_still.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<ImageView xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/still" android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="fitCenter" android:importantForAccessibility="no"/>''',
'app/res/layout/widget.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@android:id/background" android:layout_width="match_parent" android:layout_height="match_parent" android:clipChildren="false">
<FrameLayout android:id="@+id/scene" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="40dp" android:layout_marginBottom="92dp"/>
<LinearLayout android:id="@+id/top" android:layout_width="match_parent" android:layout_height="46dp" android:gravity="center_vertical" android:paddingStart="4dp" android:paddingEnd="4dp" android:clipToPadding="false">
 <ImageView android:id="@+id/refresh" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginEnd="6dp" android:padding="9dp" android:elevation="3dp" android:background="@drawable/round" android:src="@drawable/ic_refresh" android:contentDescription="Aktualisieren"/><ImageView android:id="@+id/gear" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginEnd="6dp" android:padding="9dp" android:elevation="3dp" android:background="@drawable/round" android:src="@drawable/ic_gear" android:contentDescription="Orte und Einstellungen"/>
 <LinearLayout android:layout_width="0dp" android:layout_height="40dp" android:layout_weight="1" android:layout_marginStart="4dp" android:background="@drawable/bar" android:elevation="4dp" android:gravity="center_vertical">
  <TextView android:id="@+id/city" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="12dp" android:textSize="18dp" android:textColor="#FFFFFF" android:textStyle="bold" android:maxLines="1" android:ellipsize="end"/>
  <TextView android:id="@+id/idx" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="#FFFFFF" android:textStyle="bold"/>
  <ImageView android:id="@+id/prev" android:layout_width="36dp" android:layout_height="40dp" android:padding="7dp" android:src="@drawable/ic_up" android:contentDescription="Vorheriger Ort"/>
  <ImageView android:id="@+id/next" android:layout_width="36dp" android:layout_height="40dp" android:padding="7dp" android:src="@drawable/ic_down" android:contentDescription="Nächster Ort"/>
 </LinearLayout>
</LinearLayout>
<LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:orientation="vertical" android:layout_gravity="top|end" android:gravity="end" android:layout_marginTop="50dp" android:layout_marginEnd="10dp">
 <TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="40dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/><TextView android:id="@+id/hilo" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="16dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
</LinearLayout>
<LinearLayout android:id="@+id/days" android:layout_width="match_parent" android:layout_height="92dp" android:layout_gravity="bottom" android:layout_marginBottom="16dp" android:clipToPadding="false"><FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:background="@drawable/panel" android:elevation="3dp">
 <TextView android:id="@+id/day0" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="15dp" android:textColor="#26323B" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_marginStart="8dp" android:layout_marginTop="6dp"/>
 <ImageView android:id="@+id/ic0" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
 <TextView android:id="@+id/t0" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="#26323B" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_gravity="bottom|end" android:layout_marginEnd="8dp" android:layout_marginBottom="5dp"/>
</FrameLayout><FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:background="@drawable/panel" android:elevation="3dp">
 <TextView android:id="@+id/day1" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="15dp" android:textColor="#26323B" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_marginStart="8dp" android:layout_marginTop="6dp"/>
 <ImageView android:id="@+id/ic1" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
 <TextView android:id="@+id/t1" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="#26323B" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_gravity="bottom|end" android:layout_marginEnd="8dp" android:layout_marginBottom="5dp"/>
</FrameLayout><FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:background="@drawable/panel" android:elevation="3dp">
 <TextView android:id="@+id/day2" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="15dp" android:textColor="#26323B" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_marginStart="8dp" android:layout_marginTop="6dp"/>
 <ImageView android:id="@+id/ic2" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
 <TextView android:id="@+id/t2" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="#26323B" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_gravity="bottom|end" android:layout_marginEnd="8dp" android:layout_marginBottom="5dp"/>
</FrameLayout></LinearLayout>
<TextView android:id="@+id/stand" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="11dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5" android:layout_gravity="bottom|center_horizontal" android:layout_marginBottom="1dp"/>
</FrameLayout>''',
'app/res/mipmap-anydpi-v26/ic.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@color/icbg"/><foreground android:drawable="@drawable/ic_fg"/></adaptive-icon>''',
'app/res/values/v.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app">Schaf-Wetter</string>
    <string name="widget">Schaf-Wetter 3D</string>
    <string name="descr">Schwebende Wiese mit Schaf, Wetter jetzt und die nächsten drei Tage</string>
    <color name="icbg">#8CCBF0</color>
    <style name="App" parent="@android:style/Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/icbg</item>
        <item name="android:statusBarColor">@android:color/transparent</item>
        <item name="android:navigationBarColor">@android:color/transparent</item>
    </style>
</resources>''',
'app/res/xml/widget.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="250dp" android:minHeight="280dp" android:minResizeWidth="220dp" android:minResizeHeight="230dp"
    android:targetCellWidth="4" android:targetCellHeight="4" android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="1800000" android:initialLayout="@layout/widget" android:previewImage="@drawable/preview"
    android:description="@string/descr" android:widgetCategory="home_screen"/>''',
}
NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
# Je Szene und Tageszeit: animiertes WebP plus ProgressBar, die es im Launcher von selbst abspielt
HUT = 'rain heavyrain thunder sleet glaze'.split()  # zweites Szenario mit Hütte
for s in 'sunny partly windy storm cloudy overcast rain heavyrain thunder snow heavysnow sleet fog sand frost glaze dew'.split():
    for n in [f'{s}_{d}{h}' for d in 'dn' for h in (['', '_h'] if s in HUT else [''])]:
        F[f'app/res/drawable/a_{n}.xml'] = f'<?xml version="1.0" encoding="utf-8"?>\n<animated-image {NS} android:src="@drawable/s_{n}" android:repeatCount="-1" android:autoStart="false"/>'
        F[f'app/res/layout/s_{n}.xml'] = f'<?xml version="1.0" encoding="utf-8"?>\n<ProgressBar {NS} android:layout_width="match_parent" android:layout_height="match_parent" android:minWidth="48dp" android:minHeight="48dp" android:maxWidth="4000dp" android:maxHeight="4000dp" android:padding="0dp" android:indeterminateOnly="true" android:indeterminateDrawable="@drawable/a_{n}" android:indeterminateBehavior="repeat" android:indeterminateDuration="8000" android:importantForAccessibility="no"/>'
        # Purzelbaum beim Ortswechsel: läuft einmal (repeatCount 0) und bleibt auf dem letzten Bild stehen
        for k in '12':
            F[f'app/res/drawable/a_{n}_f{k}.xml'] = f'<?xml version="1.0" encoding="utf-8"?>\n<animated-image {NS} android:src="@drawable/s_{n}_f{k}" android:repeatCount="0" android:autoStart="false"/>'
            F[f'app/res/layout/s_{n}_f{k}.xml'] = F[f'app/res/layout/s_{n}.xml'].replace(f'@drawable/a_{n}"', f'@drawable/a_{n}_f{k}"').replace('8000', '960')
for p, t in F.items():
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, 'w', encoding='utf-8').write(t + '\n')
