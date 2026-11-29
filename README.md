# Juggluco Portrait

A fork of [Juggluco](https://github.com/j-kaltes/Juggluco) that adds a modern **portrait-mode UI** built with **Jetpack Compose** and **Vico 3.x charts**, running side by side with the original landscape OpenGL/NanoVG renderer.

Juggluco is an open-source Android app that receives glucose values over Bluetooth from Libre 2/2+/3/3+, Sibionics GS1Sb, Dexcom G7/ONE+, Accu-Chek SmartGuide, CareSens Air and Aidex X sensors. This fork keeps all of that functionality and changes only how the app looks and is operated on a phone.

<p align="center">
  <img src="docs/screenshots/portrait-dashboard.png" alt="Portrait dashboard: glucose gauge, chart and time-in-range tiles" width="320">
  &nbsp;&nbsp;
  <img src="docs/screenshots/landscape-chart.png" alt="Landscape 24-hour glucose chart" width="520">
</p>

## What this fork adds

- **Portrait support.** The original app only worked in landscape. The new UI has a portrait layout with a glucose gauge (current value, change and trend arrow), the glucose curve, and time-in-range tiles (TIR, high, low, GMI, CV%, short-term prediction).
- **Compose/Vico chart.** The glucose curve is a Compose chart with range-coloured segments, target-range band, long-press value marker and day navigation. Colours for in-range, warning and critical values can be changed from Settings → Display → Colors.
- **Switch UIs at runtime.** Settings has a toggle between the new Compose/Vico UI (default) and the original NanoVG UI. Both are kept fully working and use the same preferences, so switching does not reset your settings. Orientation can be set to free, landscape or reverse landscape.
- **Compose menus.** The menus and dialogs of the original UI are being re-implemented in Compose, using the same native settings and `SharedPreferences` keys. Covered so far include settings, alarms (with scheduled alarm profiles), reminders, calibration, statistics, sensor and Bluetooth devices, Nightscout, LibreView, backup and export, floating glucose, theme and language, IOB, meals, numbers/labels and logging.

## What this fork does not change

The native C++ core (sensor protocols, alarms, database, networking) and the original NanoVG renderer and menus are kept as they are; the Compose UI is an addition, not a replacement. WearOS still uses the original renderer; a Compose version for WearOS is planned but not started.

Progress, phases and design rules are tracked in [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md).

## Building this fork

Follow the build instructions below, then, for a debug phone build:

```
./gradlew assembleMobileLibre3SiDexNogoogleDebug
```

The APK is written to `Common/build/outputs/apk/`. The debug build uses the application id `tk.glucodata.debug`, so it installs next to the original Juggluco.

## License and credits

Juggluco is written by Jaap Korthals Altes and released under the GNU GPL v3; this fork keeps the same license. All sensor support and the native core come from the upstream project: https://github.com/j-kaltes/Juggluco

---

# About Juggluco (upstream README)

Libre 2/2+/3/3+, Sibionics GS1, Dexcom G7/1+, Accu-Chek, CareSensAir, Aidex X

The motivation to write Juggluco was the need to use the sensor glucose values for something more than knowing my current glucose level or getting a global view the success of my glucose control.
I wanted to use the glucose curve to easily refer back to previous experiences and see exactly how it went in relation to insulin doses, carbohydrate intake and activities. A little isolated slowly generated curve in portrait mode doesn’t allow for that.
Juggluco is an app that receives glucose values via Bluetooth from Freestyle Libre 2, 2+, 3 and 3+, Sibionics GS1Sb, Dexcom G7/ONE+, Accu-Chek SmartGuide, CareSens Air and Aidex X sensors. In addition, Juggluco can scan NovoPen® 6 and NovoPen Echo® Plus and receive test results via Bluetooth from Contour Next glucose meters. 
Juggluco can send glucose values to all kinds of smartwatches, see left menu→Watch→Help: https://www.juggluco.nl/Jugglucohelp/watchinfo.html 
The phone version of Juggluco can talk out incoming glucose values, display it in a widget on the home screen and in floating glucose above other apps. Juggluco can display the usual glucose statistics. Other apps can receive data from Juggluco via glucose broadcasts and the web server in Juggluco. Juggluco can send data to Health Connect, Libreview and Nightscout. Data can also be exported to a file or send to another exemplar of Juggluco on another phone, tablet, emulator or watch. It has the option to set low and high glucose alarms and medication reminders.
<h4>Start</h4>To use a <b>Libre 2</b> sensor, scan it with Juggluco. To take over a <b>Libre 3</b> sensor from Abbott's Libre 3-only app, you need to enter in left menu→Settings→Exchange data→Libreview the same account as when activating the sensor and press <i>Get account ID</i>, to receive a number from Libreview. When you now scan the sensor this number will be sent to the sensor. No Libreview account is needed, when the Libre 3 sensor is activated with Juggluco: enter an arbitrary number before scanning the sensor. The first time it takes 2 to 10 minutes before Juggluco receives a glucose value via Bluetooth from the sensor. To prevent interference, force stop apps and turn off devices previously used with the sensor. To keep Juggluco running in the background, allow background activity and turn off battery optimizations for Juggluco. Don’t hide Juggluco’s notification. 
After scanning a Libre 2 sensor with Juggluco, Abbott’s Libre 2 app can only scan the sensor (when two apps are on the same phone they can both receive glucose values from European Libre 2 sensors, but this can give connection problems.) Libre 3 sensors can still be used with Abbott’s Libre 3 only app after using it with Juggluco: stop Juggluco and scan the sensor with Abbott’s Libre 3 app, agreeing that you stop the current sensor and start a new one. When going back to Juggluco you have to scan again. 
Scan with left menu→<i>Photo</i> the data matrix on the applicator for of <b>Dexcom G7/ONE+</b>, the package of <b>Sibionics GS1Sb</b> and <b>Aidex X</b> and the inner package of <b>CareSens Air</b>, and the blue cap of <b>Accu-Check SmartGuide</b> sensors. For the last enter the pin when asked. Warning: CareSens Air sensors can switch device only once. See: https://www.juggluco.nl/Juggluco/sensors
<h1>Wear OS</h1>The phone version of Juggluco scans the sensor and sends this data to the WearOS version of Juggluco. Bluetooth on both phone and watch needs to be turned on. For fast transmission, also WIFI. After initialization, you can switch on and off directly connecting the sensor with the watch, with left menu→Watch→Wear OS config→<i>Direct sensor-watch connection</i>. https://github.com/j-kaltes/Juggluco/wiki#wearos-watches collects information about how well different watches work with Juggluco. 
Wear OS version contains complications to display the glucose level on a watch face.

https://www.juggluco.nl/Jugglucohelp/introhelp.html

## BUILD Juggluco
To download do:

git clone --recurse-submodules  https://github.com/j-kaltes/Juggluco.git

(If you have already done git clone without submodules, cd to the Juggluco root directory and execute: git submodule update --init)


The following files need to be added to build Juggluco and can be found by unzipping an Arm/Arm64/x86/x86_64 Juggluco apk from
https://www.juggluco.nl/Juggluco/download.html

libcalibrat2.so and/or libcalibrate.so in lib/* of the APK should be put in the corresponding directories (e.g. the libraries from armeabi-v7a of the apk should be put in armeabi-v7) in:    
./Common/src/main/jniLibs/x86_64/    
./Common/src/main/jniLibs/armeabi-v7a/   
./Common/src/main/jniLibs/x86/   
./Common/src/main/jniLibs/arm64-v8a/   
   
libCALCULATION.so libnative-algorithm-jni-v116A.so libnative-algorithm-v1_1_6A.so libnative-sensitivity-v110.so libnative-algorithm-jni-v115G.so libnative-algorithm-v1_1_5G.so libnative-encrypy-decrypt-v110.so libnative-struct2json.so in:   
./Common/src/mobileSi/jniLibs/armeabi-v7a/   
./Common/src/mobileSi/jniLibs/arm64-v8a/   

To build a logging mobile phone release version, do the following from the Juggluco root directory:

./gradlew assembleMobileLibre3SiDexNogoogleReleaseLog

