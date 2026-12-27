#!/usr/bin/env python3
"""Writes all XML resources of the app into app/res (run from the project folder: python3 tools/res.py)."""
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
'app/res/drawable/bubble.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><solid android:color="#F2FFF3C4"/><stroke android:width="2dp" android:color="#E89B12"/><corners android:radius="14dp" android:bottomLeftRadius="3dp"/></shape>''',
'app/res/layout/widget.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@android:id/background" android:layout_width="match_parent" android:layout_height="match_parent" android:clipChildren="false">
<FrameLayout android:id="@+id/scene" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="40dp" android:layout_marginBottom="92dp"/>
<LinearLayout android:id="@+id/top" android:layout_width="match_parent" android:layout_height="46dp" android:gravity="center_vertical" android:paddingStart="4dp" android:paddingEnd="4dp" android:clipToPadding="false">
 <ImageView android:id="@+id/refresh" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginEnd="6dp" android:padding="9dp" android:elevation="3dp" android:background="@drawable/round" android:src="@drawable/ic_refresh" android:contentDescription="@string/cd_refresh"/><ImageView android:id="@+id/gear" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginEnd="6dp" android:padding="9dp" android:elevation="3dp" android:background="@drawable/round" android:src="@drawable/ic_gear" android:contentDescription="@string/cd_places"/>
 <LinearLayout android:layout_width="0dp" android:layout_height="40dp" android:layout_weight="1" android:layout_marginStart="4dp" android:background="@drawable/bar" android:elevation="4dp" android:gravity="center_vertical">
  <TextView android:id="@+id/city" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="12dp" android:textSize="18dp" android:textColor="#FFFFFF" android:textStyle="bold" android:maxLines="1" android:ellipsize="end"/>
  <TextView android:id="@+id/idx" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="#FFFFFF" android:textStyle="bold"/>
  <ImageView android:id="@+id/prev" android:layout_width="36dp" android:layout_height="40dp" android:padding="7dp" android:src="@drawable/ic_up" android:contentDescription="@string/cd_prev"/>
  <ImageView android:id="@+id/next" android:layout_width="36dp" android:layout_height="40dp" android:padding="7dp" android:src="@drawable/ic_down" android:contentDescription="@string/cd_next"/>
 </LinearLayout>
</LinearLayout>
<LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:orientation="vertical" android:layout_gravity="top|end" android:gravity="end" android:layout_marginTop="50dp" android:layout_marginEnd="10dp">
 <TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="40dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/><TextView android:id="@+id/hilo" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="16dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
 <TextView android:id="@+id/det" android:layout_width="wrap_content" android:layout_height="28dp" android:layout_marginTop="6dp" android:paddingStart="10dp" android:paddingEnd="10dp" android:gravity="center" android:background="@drawable/chip" android:elevation="2dp" android:text="@string/w_details" android:textSize="13dp" android:textColor="@color/chipink" android:textStyle="bold" android:fontFamily="sans-serif" android:maxLines="1"/>
</LinearLayout>
<TextView android:id="@+id/bubble" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="top|start" android:layout_marginTop="54dp" android:layout_marginStart="8dp" android:maxWidth="190dp" android:paddingStart="10dp" android:paddingEnd="10dp" android:paddingTop="6dp" android:paddingBottom="6dp" android:background="@drawable/bubble" android:elevation="4dp" android:textSize="13dp" android:textColor="#3A2A00" android:textStyle="bold" android:fontFamily="sans-serif" android:maxLines="3" android:ellipsize="end" android:visibility="gone"/>
<LinearLayout android:id="@+id/days" android:layout_width="match_parent" android:layout_height="92dp" android:layout_gravity="bottom" android:layout_marginBottom="16dp" android:clipToPadding="false"><FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:background="@drawable/panel" android:elevation="3dp">
 <TextView android:id="@+id/day0" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="15dp" android:textColor="@color/ink" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_marginStart="8dp" android:layout_marginTop="6dp"/>
 <ImageView android:id="@+id/ic0" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
 <TextView android:id="@+id/t0" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="@color/ink" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_gravity="bottom|end" android:layout_marginEnd="8dp" android:layout_marginBottom="5dp"/>
</FrameLayout><FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:background="@drawable/panel" android:elevation="3dp">
 <TextView android:id="@+id/day1" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="15dp" android:textColor="@color/ink" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_marginStart="8dp" android:layout_marginTop="6dp"/>
 <ImageView android:id="@+id/ic1" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
 <TextView android:id="@+id/t1" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="@color/ink" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_gravity="bottom|end" android:layout_marginEnd="8dp" android:layout_marginBottom="5dp"/>
</FrameLayout><FrameLayout android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:layout_margin="3dp" android:background="@drawable/panel" android:elevation="3dp">
 <TextView android:id="@+id/day2" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="15dp" android:textColor="@color/ink" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_marginStart="8dp" android:layout_marginTop="6dp"/>
 <ImageView android:id="@+id/ic2" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
 <TextView android:id="@+id/t2" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="13dp" android:textColor="@color/ink" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:layout_gravity="bottom|end" android:layout_marginEnd="8dp" android:layout_marginBottom="5dp"/>
</FrameLayout></LinearLayout>
<TextView android:id="@+id/stand" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="11dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5" android:layout_gravity="bottom|center_horizontal" android:layout_marginBottom="1dp"/>
</FrameLayout>''',
'app/res/mipmap-anydpi-v26/ic.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@color/icbg"/><foreground android:drawable="@drawable/ic_fg"/></adaptive-icon>''',
'app/res/values/v.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="icbg">#8CCBF0</color>
    <style name="App" parent="@android:style/Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/icbg</item>
        <item name="android:statusBarColor">@android:color/transparent</item>
        <item name="android:navigationBarColor">@android:color/transparent</item>
    </style>
</resources>''',
'app/res/values/strings.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app">3D Weather Sheep</string>
    <string name="widget">3D Weather Sheep (large)</string>
    <string name="widget_s">3D Weather Sheep 2×2</string>
    <string name="widget_t">3D Weather Sheep 1×2</string>
    <string name="widget_1">3D Weather Sheep 1×1</string>
    <string name="descr">Floating meadow with a sheep, weather now and for the next three days</string>
    <string name="descr_s">Animated sheep with temperature</string>
    <string name="descr_1">Today\'s weather icon and temperature</string>
    <string name="cd_refresh">Refresh</string>
    <string name="cd_places">Places and settings</string>
    <string name="cd_prev">Previous place</string>
    <string name="cd_next">Next place</string>
    <string name="w_add">Add a place</string>
    <string name="w_details">Details ›</string>
    <string name="w_loading">Loading …</string>
    <string name="w_at">Updated %s</string>
    <string name="w_gear">Tap the gear, find a place</string>
    <string name="w_nodata">No data yet</string>
    <string name="u_perm">Allow \"Install unknown apps\" for 3D Weather Sheep in the settings, come back and tap Install again.</string>
    <string name="u_search">Checking GitHub …</string>
    <string name="u_none">You have the latest version.</string>
    <string name="u_new">Version %1$s is available (%2$d MB).</string>
    <string name="u_err">Update failed: %s</string>
    <string name="u_load">Downloading %s …</string>
    <string name="u_sum">Checksum does not match, file discarded</string>
    <string name="u_ready">Please confirm the installation.</string>
    <string name="n_channel">Weather warnings</string>
    <string name="n_aqi">poor air quality</string>
    <string name="n_aqi_t">The European air quality index reaches %d. Sensitive people should limit time outdoors.</string>
    <string name="n_uv">high UV</string>
    <string name="n_uv_t">UV index up to %s today. Sunscreen, hat and shade around midday.</string>
    <string name="n_storm">storm gusts</string>
    <string name="n_storm_t">Gusts up to %d km/h expected.</string>
    <string name="n_rain">heavy rain</string>
    <string name="n_rain_t">Up to %s mm of rain in one hour expected.</string>
    <string name="n_heat">heat</string>
    <string name="n_heat_t">Up to %s expected. Drink enough.</string>
    <string name="n_glaze">freezing rain</string>
    <string name="n_glaze_t">Black ice is likely. Take care on roads and paths.</string>
    <string name="n_cold">severe frost</string>
    <string name="n_cold_t">Down to %s expected.</string>
    <string name="n_pollen">pollen</string>
    <string name="l_here">My location</string>
    <string name="o_l1">yellow warning: %1$s</string>
    <string name="o_l2">orange warning: %1$s</string>
    <string name="o_l3">red warning: %1$s</string>
    <string name="o_from">from %1$s</string>
    <string name="o_wind">wind</string>
    <string name="o_snowice">snow and ice</string>
    <string name="o_thunderstorm">thunderstorms</string>
    <string name="o_thunderstorms">thunderstorms</string>
    <string name="o_fog">fog</string>
    <string name="o_hightemperature">heat</string>
    <string name="o_lowtemperature">cold</string>
    <string name="o_coastalevent">coastal event</string>
    <string name="o_forestfire">forest fire</string>
    <string name="o_avalanche">avalanches</string>
    <string name="o_avalanches">avalanches</string>
    <string name="o_rain">rain</string>
    <string name="o_flooding">flooding</string>
    <string name="o_rainflood">rain and flooding</string>
    <string name="n_pollen_t">%1$s: level \"%2$s\" (%3$d grains per m³).</string>
    <string name="p_l1">low</string>
    <string name="p_l2">moderate</string>
    <string name="p_l3">high</string>
    <string name="pl_erle">Alder</string>
    <string name="pl_birke">Birch</string>
    <string name="pl_gras">Grass</string>
    <string name="pl_beifuss">Mugwort</string>
    <string name="pl_ambrosia">Ragweed</string>
    <string name="r_channel">Daily weather</string>
    <string name="r_title">%1$s today: %2$s</string>
    <string name="r_text">%1$s to %2$s, chance of rain %3$d %%. Max UV %4$s.</string>
    <string name="u_channel">App updates</string>
    <string name="u_note">3D Weather Sheep %s is available</string>
    <string name="u_note_t">Tap to open the app and install it.</string>
    <string name="w_close">✕</string>
    <string name="sc_sunny">Sunny</string>
    <string name="sc_partly">Mostly sunny</string>
    <string name="sc_windy">Windy</string>
    <string name="sc_storm">Storm</string>
    <string name="sc_cloudy">Partly cloudy</string>
    <string name="sc_overcast">Overcast</string>
    <string name="sc_rain">Rain</string>
    <string name="sc_heavyrain">Heavy rain</string>
    <string name="sc_thunder">Thunderstorm</string>
    <string name="sc_snow">Snow</string>
    <string name="sc_heavysnow">Heavy snow</string>
    <string name="sc_sleet">Sleet</string>
    <string name="sc_fog">Fog</string>
    <string name="sc_sand">Sandstorm</string>
    <string name="sc_frost">Ground frost</string>
    <string name="sc_glaze">Freezing rain</string>
    <string name="sc_dew">Dew</string>
</resources>''',
'app/res/values-de/strings.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="widget">3D Weather Sheep (groß)</string>
    <string name="descr">Schwebende Wiese mit Schaf, Wetter jetzt und die nächsten drei Tage</string>
    <string name="descr_s">Animiertes Schaf mit Temperatur</string>
    <string name="descr_1">Wettersymbol und Temperatur von heute</string>
    <string name="cd_refresh">Aktualisieren</string>
    <string name="cd_places">Orte und Einstellungen</string>
    <string name="cd_prev">Vorheriger Ort</string>
    <string name="cd_next">Nächster Ort</string>
    <string name="w_add">Ort hinzufügen</string>
    <string name="w_details">Details ›</string>
    <string name="w_loading">Lade …</string>
    <string name="w_at">Stand %s</string>
    <string name="w_gear">Zahnrad antippen, Ort suchen</string>
    <string name="w_nodata">Noch keine Daten</string>
    <string name="u_perm">Erlaube in den Einstellungen „Unbekannte Apps installieren“ für 3D Weather Sheep, komm zurück und tipp erneut auf Installieren.</string>
    <string name="u_search">Suche auf GitHub …</string>
    <string name="u_none">Du hast die neueste Version.</string>
    <string name="u_new">Version %1$s ist da (%2$d MB).</string>
    <string name="u_err">Update fehlgeschlagen: %s</string>
    <string name="u_load">Lade %s …</string>
    <string name="u_sum">Prüfsumme stimmt nicht, Datei verworfen</string>
    <string name="u_ready">Bitte die Installation bestätigen.</string>
    <string name="n_channel">Wetterwarnungen</string>
    <string name="n_aqi">schlechte Luftqualität</string>
    <string name="n_aqi_t">Der europäische Luftqualitätsindex erreicht %d. Empfindliche Menschen sollten weniger Zeit draußen verbringen.</string>
    <string name="n_uv">hoher UV-Index</string>
    <string name="n_uv_t">UV-Index heute bis %s. Sonnencreme, Hut und mittags Schatten.</string>
    <string name="n_storm">Sturmböen</string>
    <string name="n_storm_t">Böen bis %d km/h erwartet.</string>
    <string name="n_rain">Starkregen</string>
    <string name="n_rain_t">Bis zu %s mm Regen in einer Stunde erwartet.</string>
    <string name="n_heat">Hitze</string>
    <string name="n_heat_t">Bis %s erwartet. Genug trinken.</string>
    <string name="n_glaze">Glatteis</string>
    <string name="n_glaze_t">Gefrierender Regen, Glätte wahrscheinlich. Vorsicht auf Straßen und Wegen.</string>
    <string name="n_cold">strenger Frost</string>
    <string name="n_cold_t">Bis %s erwartet.</string>
    <string name="n_pollen">Pollenflug</string>
    <string name="l_here">Mein Standort</string>
    <string name="o_l1">Gelbe Warnung: %1$s</string>
    <string name="o_l2">Orange Warnung: %1$s</string>
    <string name="o_l3">Rote Warnung: %1$s</string>
    <string name="o_from">ab %1$s</string>
    <string name="o_wind">Wind</string>
    <string name="o_snowice">Schnee und Glätte</string>
    <string name="o_thunderstorm">Gewitter</string>
    <string name="o_thunderstorms">Gewitter</string>
    <string name="o_fog">Nebel</string>
    <string name="o_hightemperature">Hitze</string>
    <string name="o_lowtemperature">Kälte</string>
    <string name="o_coastalevent">Küstenereignis</string>
    <string name="o_forestfire">Waldbrand</string>
    <string name="o_avalanche">Lawinen</string>
    <string name="o_avalanches">Lawinen</string>
    <string name="o_rain">Regen</string>
    <string name="o_flooding">Hochwasser</string>
    <string name="o_rainflood">Regen und Hochwasser</string>
    <string name="n_pollen_t">%1$s: Stufe „%2$s“ (%3$d Pollen pro m³).</string>
    <string name="p_l1">gering</string>
    <string name="p_l2">mittel</string>
    <string name="p_l3">stark</string>
    <string name="pl_erle">Erle</string>
    <string name="pl_birke">Birke</string>
    <string name="pl_gras">Gräser</string>
    <string name="pl_beifuss">Beifuß</string>
    <string name="pl_ambrosia">Ambrosia</string>
    <string name="r_channel">Tägliches Wetter</string>
    <string name="r_title">%1$s heute: %2$s</string>
    <string name="r_text">%1$s bis %2$s, Regenrisiko %3$d %%. UV bis %4$s.</string>
    <string name="u_channel">App-Updates</string>
    <string name="u_note">3D Weather Sheep %s ist da</string>
    <string name="u_note_t">Tippen, um die App zu öffnen und zu installieren.</string>
    <string name="w_close">✕</string>
    <string name="sc_sunny">Sonnig</string>
    <string name="sc_partly">Heiter</string>
    <string name="sc_windy">Windig</string>
    <string name="sc_storm">Sturm</string>
    <string name="sc_cloudy">Wolkig</string>
    <string name="sc_overcast">Bedeckt</string>
    <string name="sc_rain">Regen</string>
    <string name="sc_heavyrain">Starkregen</string>
    <string name="sc_thunder">Gewitter</string>
    <string name="sc_snow">Schnee</string>
    <string name="sc_heavysnow">Starker Schneefall</string>
    <string name="sc_sleet">Schneeregen</string>
    <string name="sc_fog">Nebel</string>
    <string name="sc_sand">Sandsturm</string>
    <string name="sc_frost">Bodenfrost</string>
    <string name="sc_glaze">Glatteis</string>
    <string name="sc_dew">Tau</string>
</resources>''',
'app/res/values/c.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<resources><color name="ink">#26323B</color><color name="chipink">#1D5C46</color></resources>''',
'app/res/values-night/c.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<resources><color name="ink">#E8EEF2</color><color name="chipink">#9FE3C4</color></resources>''',
'app/res/drawable/chip.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><solid android:color="#E6FFFFFF"/><corners android:radius="14dp"/></shape>''',
'app/res/drawable-night/chip.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><solid android:color="#E61C2823"/><corners android:radius="14dp"/></shape>''',
'app/res/drawable-night/panel.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle"><gradient android:angle="270" android:startColor="#F22B363F" android:endColor="#E61B232B"/><corners android:radius="10dp"/></shape>''',
'app/res/drawable-night/round.xml': r'''<?xml version="1.0" encoding="utf-8"?><shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval"><gradient android:angle="270" android:startColor="#2C3A35" android:endColor="#1C2622"/></shape>''',
'app/res/drawable/ic_stat.xml': r'''<?xml version="1.0" encoding="utf-8"?><vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFF" android:pathData="M7,9a4,3.5 0,1 1,8 -1a3.5,3.5 0,1 1,2 6.8H8a3,3 0,0 1,-1 -5.8zM9,15v4h1.6v-4zM14,15v4h1.6v-4z"/></vector>''',
'app/res/layout/w_small.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent">
<FrameLayout android:id="@+id/scene" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginTop="14dp"/>
<TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="top|end" android:layout_marginEnd="4dp" android:textSize="24dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
<TextView android:id="@+id/city" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="bottom|start" android:layout_marginStart="4dp" android:textSize="12dp" android:ellipsize="end" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
<TextView android:id="@+id/bubble" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="top|start" android:layout_marginTop="16dp" android:layout_marginStart="4dp" android:maxWidth="150dp" android:paddingStart="10dp" android:paddingEnd="10dp" android:paddingTop="6dp" android:paddingBottom="6dp" android:background="@drawable/bubble" android:elevation="4dp" android:textSize="11dp" android:textColor="#3A2A00" android:textStyle="bold" android:fontFamily="sans-serif" android:maxLines="3" android:ellipsize="end" android:visibility="gone"/>
</FrameLayout>''',
'app/res/layout/w_tall.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="vertical" android:gravity="center_horizontal">
<FrameLayout android:id="@+id/scene" android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="1"/>
<TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content" android:textSize="20dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
<TextView android:id="@+id/city" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_marginBottom="2dp" android:textSize="10dp" android:ellipsize="end" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
</LinearLayout>''',
'app/res/layout/w_tiny.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent">
<ImageView android:id="@+id/icon" android:layout_width="match_parent" android:layout_height="match_parent" android:layout_marginBottom="12dp" android:scaleType="fitCenter" android:importantForAccessibility="no"/>
<TextView android:id="@+id/temp" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="bottom|center_horizontal" android:textSize="15dp" android:textColor="#FFFFFF" android:textStyle="bold" android:fontFamily="sans-serif" android:includeFontPadding="false" android:maxLines="1" android:shadowColor="#B0000000" android:shadowDx="0" android:shadowDy="1.5" android:shadowRadius="5"/>
<TextView android:id="@+id/city" android:layout_width="0dp" android:layout_height="0dp" android:visibility="gone"/>
</FrameLayout>''',
'app/res/xml/w_small.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android" android:minWidth="110dp" android:minHeight="110dp" android:minResizeWidth="80dp" android:minResizeHeight="80dp"
    android:targetCellWidth="2" android:targetCellHeight="2" android:resizeMode="horizontal|vertical" android:updatePeriodMillis="1800000" android:initialLayout="@layout/w_small"
    android:previewImage="@drawable/s_sunny_d" android:description="@string/descr_s" android:widgetCategory="home_screen"/>''',
'app/res/xml/w_tall.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android" android:minWidth="40dp" android:minHeight="110dp" android:minResizeWidth="40dp" android:minResizeHeight="80dp"
    android:targetCellWidth="1" android:targetCellHeight="2" android:resizeMode="horizontal|vertical" android:updatePeriodMillis="1800000" android:initialLayout="@layout/w_tall"
    android:previewImage="@drawable/s_sunny_d" android:description="@string/descr_s" android:widgetCategory="home_screen"/>''',
'app/res/xml/w_tiny.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android" android:minWidth="40dp" android:minHeight="40dp" android:minResizeWidth="40dp" android:minResizeHeight="40dp"
    android:targetCellWidth="1" android:targetCellHeight="1" android:resizeMode="horizontal|vertical" android:updatePeriodMillis="1800000" android:initialLayout="@layout/w_tiny"
    android:previewImage="@drawable/i_sunny" android:description="@string/descr_1" android:widgetCategory="home_screen"/>''',
'app/res/xml/widget.xml': r'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="250dp" android:minHeight="280dp" android:minResizeWidth="220dp" android:minResizeHeight="230dp"
    android:targetCellWidth="4" android:targetCellHeight="4" android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="1800000" android:initialLayout="@layout/widget" android:previewImage="@drawable/preview"
    android:description="@string/descr" android:widgetCategory="home_screen"/>''',
}
NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
# Per scene and time of day: animated WebP plus a ProgressBar that the launcher plays by itself
HUT = 'rain heavyrain thunder sleet glaze'.split()  # second scenario with the hut
for s in 'sunny partly windy storm cloudy overcast rain heavyrain thunder snow heavysnow sleet fog sand frost glaze dew'.split():
    for n in [f'{s}_{d}{h}' for d in 'dn' for h in (['', '_h'] if s in HUT else [''])]:
        F[f'app/res/drawable/a_{n}.xml'] = f'<?xml version="1.0" encoding="utf-8"?>\n<animated-image {NS} android:src="@drawable/s_{n}" android:repeatCount="-1" android:autoStart="false"/>'
        F[f'app/res/layout/s_{n}.xml'] = f'<?xml version="1.0" encoding="utf-8"?>\n<ProgressBar {NS} android:layout_width="match_parent" android:layout_height="match_parent" android:minWidth="48dp" android:minHeight="48dp" android:maxWidth="4000dp" android:maxHeight="4000dp" android:padding="0dp" android:indeterminateOnly="true" android:indeterminateDrawable="@drawable/a_{n}" android:indeterminateBehavior="repeat" android:indeterminateDuration="8000" android:importantForAccessibility="no"/>'
        # somersault when switching places: plays once (repeatCount 0) and stops on the last frame
        for k in '12':
            F[f'app/res/drawable/a_{n}_f{k}.xml'] = f'<?xml version="1.0" encoding="utf-8"?>\n<animated-image {NS} android:src="@drawable/s_{n}_f{k}" android:repeatCount="0" android:autoStart="false"/>'
            F[f'app/res/layout/s_{n}_f{k}.xml'] = F[f'app/res/layout/s_{n}.xml'].replace(f'@drawable/a_{n}"', f'@drawable/a_{n}_f{k}"').replace('8000', '960')
for p, t in F.items():
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, 'w', encoding='utf-8').write(t + '\n')
