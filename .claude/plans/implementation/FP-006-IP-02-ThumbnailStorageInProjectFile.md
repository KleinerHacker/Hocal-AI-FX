# FP-006 IP-02: Thumbnail Storage In Project File

## Aufgabe 1: Vorbereitung

* [x] Skills `features`, `testing` und `project-docs` laden
* [x] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [x] Prüfen, dass FP-003 mit Media-Store-Schreibweg und Lesepfad abgeschlossen ist
* [x] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [x] Skill `features` lesen; Feature Plan FP-001 zu Dateiformat und Media-Store prüfen
* [x] Festlegen: Dateiname `<uuid>.thumb.png` mit der Kennung des History-Eintrags im Verzeichnis des Mediums
* [x] Festlegen: Thumbnail steht nicht im Manifest; der Code leitet den Namen aus dem Eintrag ab, an einer einzigen Stelle
* [x] Festlegen: Thumbnail wird unkomprimiert abgelegt und im verschlüsselten Projekt mit verschlüsselt
* [x] Festlegen: ein Eintrag ohne Thumbnail ist beim Lesen erlaubt und wird gemeldet; Dateiversion bleibt 1

## Aufgabe 3: Media-Store

* [x] Media-Store hält je History-Eintrag ein optionales Thumbnail neben dem Inhalt
* [x] Thumbnail unterliegt demselben Schutz wie Medieninhalt; nie im Klartext auf der Platte
* [x] Lesepfad für ein Thumbnail eines Eintrags ergänzen

## Aufgabe 4: Lesen und Schreiben

* [x] Schreiber legt `<uuid>.thumb.png` neben jede Version, wenn ein Thumbnail vorhanden ist
* [x] Leser und Validierung akzeptieren die optionale Datei je Eintrag und lehnen eine Thumbnail-Datei ohne Eintrag ab
* [x] Fehler beim Lesen eines Thumbnails lässt das Laden des Projekts nicht scheitern; Eintrag gilt als ohne Thumbnail
* [x] Speichergrenzen für die kleinen Dateien prüfen; ein öffentlicher Typ meldet die Einträge ohne Thumbnail

## Aufgabe 5: Dokumentation

* [x] Formatbeschreibung und Hinweise im Schema ergänzen
* [ ] Beschreibung des Dateiformats in FP-001 zum Abschluss des Feature Plans korrigieren

## Aufgabe 6: Tests

* [x] Round Trip: Projekt mit Thumbnails speichern und laden, alle Thumbnails sind wieder da
* [x] Verschlüsseltes Projekt hält die Thumbnails verschlüsselt
* [x] Projekt ohne Thumbnails wird geladen und meldet alle Einträge als fehlend
* [x] Thumbnail-Datei ohne Eintrag wird abgelehnt
* [x] Beschädigtes Thumbnail lässt das Laden nicht scheitern
* [x] Regressionstest `RT` mit einer Datei ohne Thumbnails
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [x] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build und Tests über die GitHub-Pipeline prüfen, nicht lokal
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [x] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-02 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
