# Weltnachrichten-App

Native Android-App mit Kotlin und Jetpack Compose für die neuesten Nachrichtenvideos aus aller Welt.

## Funktionen

- TikTok-artiger vertikaler Fullscreen-Feed
- Wischen zwischen Videos und seitliche Navigationsbuttons
- Kombinierter Feed von DW, France 24, Al Jazeera und Reuters
- Filter nach Nachrichtensender
- Neueste Videos nach Veröffentlichungsdatum sortiert
- In-App-Wiedergabe über hardwarebeschleunigten WebView-Player
- Öffnen des Originalvideos auf YouTube
- Aktualisieren und Fehlerzustände mit erneutem Versuch

## APK

Der installable Debug-Build liegt unter `dist/nachrichten-app-1.1-tiktok.apk`.

## Bauen

Voraussetzungen: JDK 17 oder neuer und Android SDK Platform 35.

```bash
export ANDROID_HOME=/pfad/zum/android-sdk
./gradlew testDebugUnitTest assembleDebug
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/nachrichten-app-1.1-tiktok.apk
```

## Videoquellen

- DW: https://www.youtube.com/@DWNews
- France 24: https://www.youtube.com/@FRANCE24
- Al Jazeera: https://www.youtube.com/@AlJazeeraEnglish
- Reuters: https://www.youtube.com/@Reuters

## Video-Player

Der WebView-Player sendet eine HTTPS-Referer-URL, um YouTube-Fehler 153 zu vermeiden, und verwendet hardwarebeschleunigte Videowiedergabe. Für eine später registrierte App sollte `PLAYER_BASE_URL` in `NewsScreen.kt` durch die mit dem Store registrierte App-ID oder Domain ersetzt werden.
