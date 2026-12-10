<p align="center"><img src="docs/icon.png" width="128" alt="PDF Merger"></p>

<h1 align="center">Simple PDF Merger</h1>

<p align="center"><b>PDF-Dateien auf Android zusammenfügen – sortiert, mit Lesezeichen, komplett offline</b><br>Ordner- oder Dateiauswahl · Gliederung aus Dateinamen · Arbeit im Hintergrund · 11 Oberflächensprachen</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue" alt="License Apache-2.0">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84" alt="Android 10+">
  <img src="https://img.shields.io/badge/Version-5.0-brightgreen" alt="Version 5.0">
  <img src="https://img.shields.io/badge/Offline-100%25-087F83" alt="Offline">
</p>

<p align="center"><a href="README.md">English</a> · <b>Deutsch</b> · <a href="README.fr.md">Français</a> · <a href="README.ru.md">Русский</a> · <a href="README.zh.md">中文</a> · <a href="README.hi.md">हिन्दी</a></p>

---

Simple PDF Merger fügt mehrere PDF-Dateien auf dem Android-Handy zu einer einzigen PDF zusammen. Die Dateien werden alphabetisch nach Dateinamen sortiert, und jede kann in der neuen Datei ein eigenes Lesezeichen mit ihrem ursprünglichen Namen bekommen. Alles geschieht auf dem Gerät: Die App hat keine Internetberechtigung und lädt nichts hoch.

Auf dem Handy heißt die App **PDF Merger**.

<p align="center">
  <img src="docs/screenshots/de/1-language.png" width="190" alt="Sprachwahl beim ersten Start">
  <img src="docs/screenshots/de/2-main.png" width="190" alt="Hauptbildschirm">
  <img src="docs/screenshots/de/3-progress.png" width="190" alt="Fortschritt">
  <img src="docs/screenshots/de/4-settings.png" width="190" alt="Einstellungen">
</p>
<p align="center"><sub>Sprachwahl beim ersten Start · Hauptbildschirm · Fortschritt · Einstellungen</sub></p>

## Funktionen

- **Ordner oder Dateien:** einen Ordner (einschließlich Unterordnern) oder einzelne PDFs wählen. Weitere Auswahlen ergänzen die Liste; doppelte Dateien werden übersprungen.
- **Alphabetische Reihenfolge** nach Dateinamen.
- **Gliederung aus Dateinamen** (standardmäßig an): Buchstaben und Ziffern bleiben erhalten, Sonderzeichen werden entfernt. Ist sie ausgeschaltet, enthält das Ergebnis überhaupt keine Gliederung.
- **Ausgabeordner** nach Wahl, der für das nächste Mal gespeichert bleibt; sonst landet die Datei in „Downloads“.
- **Fortschritt** in Prozent mit vergangener Zeit und geschätzter Restzeit, auch in der Benachrichtigung.
- **Arbeit im Hintergrund** als Foreground-Service. Android 15 begrenzt diese Art von Dienst auf etwa 6 Stunden pro Tag; die App beendet den Vorgang dann sauber und meldet es.
- Buttons zum **Zurücksetzen, Abbrechen und Beenden**.
- **11 Oberflächensprachen:** Englisch, Deutsch, Mandarin (vereinfachtes Chinesisch), Hindi, Spanisch, Französisch, Arabisch, Bengali, Portugiesisch, Russisch und Urdu. Arabisch und Urdu werden von rechts nach links dargestellt.
- **Debug-Protokoll**, das sich selbst wieder abschaltet (siehe unten).

## Download und Installation

1. Das [neueste Release](../../releases/latest) öffnen und `PDF-Merger-v5.0.apk` herunterladen.
2. Wer möchte, vergleicht die Datei mit `SHA256SUMS.txt` aus demselben Release.
3. Die APK auf dem Handy öffnen und die Installation aus dieser Quelle erlauben, wenn Android danach fragt.
4. Beim ersten Start die Sprache wählen. Sie lässt sich später unter **Einstellungen** ändern.

Benötigt Android 10 oder neuer.

## Bedienung

1. **Ordner wählen** oder **PDFs wählen** antippen.
2. Bei Bedarf einen Ausgabeordner festlegen und die Gliederung ein- oder ausschalten.
3. **PDFs jetzt zusammenfügen** antippen. Während der Verarbeitung kann man die App verlassen; der Fortschritt bleibt in der Benachrichtigung sichtbar.
4. Danach **Letzte PDF öffnen** antippen. Die Datei heißt `zusammengefuegt_<Datum>_<Uhrzeit>.pdf`.

## Debug-Protokoll

- Aktiv in den ersten 24 Stunden nach der Installation, danach nur für einen wählbaren Zeitraum nach jedem App-Start (standardmäßig 1 Minute, bis hin zu dauerhaft).
- Lässt sich über das Menü ⋮ oder in den Einstellungen sofort einschalten und bleibt dann an, bis man es ausschaltet.
- Ein Zusammenfügen, das bei aktivem Protokoll beginnt, wird bis zu seinem Ende protokolliert.
- Pro App-Start und pro Zusammenfügen entsteht eine UTF-8-Textdatei. Sie lässt sich in der App ansehen, exportieren oder teilen. Dateien älter als 30 Tage werden automatisch gelöscht, höchstens 100 bleiben erhalten.
- Die Protokolle sind auf Englisch, damit Fehlerberichte in jeder Sprache gleich aussehen.

## Datenschutz

- Keine Internetberechtigung, keine Werbung, kein Tracking, kein Konto.
- PDFs werden über die Dateiauswahl von Android geöffnet und nur auf dem Gerät verarbeitet.
- Protokolle enthalten Dateinamen, Schritte, Zeiten, das Gerätemodell und Fehler – nie PDF-Inhalte – und bleiben auf dem Gerät, solange man sie nicht teilt.

## Aus dem Quellcode bauen

Voraussetzungen: JDK 17 oder neuer, Android SDK Platform 35 und Build-Tools 35.0.0. Das Projekt verwendet Gradle 8.7 (Wrapper), das Android Gradle Plugin 8.6.1 und PDFBox-Android 2.0.27.0.

```sh
./gradlew assembleRelease
```

Das erzeugt eine unsignierte APK in `app/build/outputs/apk/release/`. Zum Signieren mit `-PsigningDir=/pfad/zum/ordner` einen Ordner angeben, der `github-signing.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) und den Keystore enthält. Schlüssel sind nicht Teil dieses Repositorys.

## Übersetzungen

Alle Texte der Oberfläche stehen in `tools/strings_data.py`. Nach einer Änderung schreibt `python3 tools/gen_strings.py app/src/main/res` alle `values*/strings.xml` neu und prüft, ob die Platzhalter übereinstimmen.

## Lizenz

Apache License 2.0 – siehe [LICENSE](LICENSE) und [NOTICE](NOTICE). Die App verwendet PDFBox-Android (Apache License 2.0).

---

<sub>Diese Seite und die Übersetzungen der App wurden mit KI-Unterstützung erstellt. Korrekturen sind willkommen.</sub>
