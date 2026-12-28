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

- [ ] Neue Klasse `SystemClipboard`: eigene Dateien schreiben, Markierung je Programmlauf, fremden Inhalt erkennen
- [ ] Dateien über vorhandene `DragExport` anlegen und sofort füllen
- [ ] Vorherige eigene Kopie beim nächsten Kopieren oder Ausschneiden verwerfen
- [ ] Beim Schließen die Zwischenablage leeren, falls sie noch die eigenen Dateien enthält
- [ ] Bilddaten ohne neue Abhängigkeit als PNG schreiben (Helfer in `app/util`)
- [ ] Temporäre PNG nach dem Import sofort löschen

## 2. Hauptfenster

- [ ] Kopieren und Ausschneiden beschreiben die System-Zwischenablage
- [ ] Einfügen wählt fremden Inhalt, sonst die interne Zwischenablage
- [ ] Fremden Inhalt bei Fensterfokus, Tastendruck und Mausklick neu lesen
- [ ] Einfügen-Schaltflächen und -Menüeinträge auch bei fremdem Inhalt aktivieren
- [ ] `HocalDialog.confirmCopyOut` als einfacher Alert, mit Demo

## 3. Tests

- [ ] `MainWindowClipboardIT`: Dateien und Bilddaten einfügen, Meldung, Sperren, Aktivierung
- [ ] `MainWindowClipboardIT`: Kopieren von Medien und Ordnern, Ausschneiden, Hinweisbox
- [ ] Vorhandene Fenstertests vor jedem Lauf mit leerer System-Zwischenablage starten

## 4. Texte

- [ ] Englische Schlüssel für Hinweisbox und Namen des eingefügten Bildes
- [ ] Deutsche Übersetzung ausschließlich per `translator`-Agent

## 5. Dokumentation und Abschluss

- [ ] Skill `ui-async`: Kopieren nach außen einordnen
- [ ] `ScreenshotTour` um die Hinweisbox ergänzen
- [ ] KDoc, `README.md`, `docs/docs/main-window.md`, `CHANGELOG.md`
- [ ] Planablage `.claude/plans/implementation/SystemClipboard.md`, nach Abschluss per `git rm` entfernen
- [ ] Commit und Push auf `claude/festive-einstein-vbdtfb`, keine lokalen Builds
- [ ] Du probierst Kopieren und Einfügen auf deinem System aus, auch mit Screenshot
