# SystemClipboard: Kopieren und Einfügen von und nach außen

## Verhalten: Nach außen

- Kopieren von Medien oder Ordnern legt sie zusätzlich als Dateien in die System-Zwischenablage
- Gilt für Strg+C, Ribbon, Kachel-Kontextmenü und Baum-Kontextmenü
- Dateinamen, Verlaufseintrag und Ordnerstruktur wie beim Ziehen nach draußen
- Ausschneiden bleibt intern; die System-Zwischenablage erhält nur eine interne Markierung
- Verschlüsselte Projekte: Hinweisbox bei jedem Kopieren; Abbrechen kopiert nur intern
- Box: Titel „Verschlüsseltes Projekt“, OK/Abbrechen, Vorgabe Abbrechen, Fragezeichen, modal zum Hauptfenster
- Beim Beenden verschwinden die eigenen Dateien aus Zwischenablage und Temp-Verzeichnis

## Verhalten: Von außen

- Strg+V, Ribbon und beide Kontextmenüs fügen kopierte Bilddateien wie beim Reinziehen ein
- Passende Dateien werden importiert, alle anderen in einer Meldung genannt
- Bilddaten (Screenshot, Browser) werden als PNG-Medium „Eingefügtes Bild“ angelegt, bei Bedarf nummeriert
- Liegen Dateien und Bilddaten an, zählen die Dateien
- Eigenes Kopiertes wird immer intern eingefügt, nie als Datei erneut importiert
- Ohne passenden Inhalt außen (z. B. Text) gilt weiter die interne Zwischenablage
- Einfügen von außen ist wie der Import während Speichern, Import und Laden gesperrt

## 1. Zwischenablage (`app/ui`)

- [x] Neue Klasse `SystemClipboard`: eigene Dateien schreiben, Markierung je Programmlauf, fremden Inhalt erkennen
- [x] Dateien über vorhandene `DragExport` anlegen und sofort füllen
- [x] Vorherige eigene Kopie beim nächsten Kopieren oder Ausschneiden verwerfen
- [x] Beim Schließen die Zwischenablage leeren, falls sie noch die eigenen Dateien enthält
- [x] Bilddaten ohne neue Abhängigkeit als PNG schreiben (Helfer in `app/util`)
- [x] Temporäre PNG nach dem Import sofort löschen

## 2. Hauptfenster

- [x] Kopieren und Ausschneiden beschreiben die System-Zwischenablage
- [x] Einfügen wählt fremden Inhalt, sonst die interne Zwischenablage
- [x] Fremden Inhalt bei Fensterfokus, Tastendruck und Mausklick neu lesen
- [x] Einfügen-Schaltflächen und -Menüeinträge auch bei fremdem Inhalt aktivieren
- [x] `HocalDialog.confirmCopyOut` als einfacher Alert, mit Demo

## 3. Tests

- [x] `MainWindowClipboardIT`: Dateien und Bilddaten einfügen, Meldung, Sperren, Aktivierung
- [x] `MainWindowClipboardIT`: Kopieren von Medien und Ordnern, Ausschneiden, Hinweisbox
- [x] Vorhandene Fenstertests vor jedem Lauf mit leerer System-Zwischenablage starten

## 4. Texte

- [x] Englische Schlüssel für Hinweisbox und Namen des eingefügten Bildes
- [x] Deutsche Übersetzung ausschließlich per `translator`-Agent

## 5. Dokumentation und Abschluss

- [x] Skill `ui-async`: Kopieren nach außen einordnen
- [x] `ScreenshotTour` um die Hinweisbox ergänzen
- [x] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md`
- [x] Planablage `.claude/plans/implementation/SystemClipboard.md`, nach Abschluss per `git rm` entfernen
- [x] Commit und Push auf `claude/festive-einstein-vbdtfb`, keine lokalen Builds
- [ ] Du probierst Kopieren und Einfügen auf deinem System aus, auch mit Screenshot
