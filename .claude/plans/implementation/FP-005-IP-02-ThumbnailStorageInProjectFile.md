# FP-005 IP-02: Thumbnail Storage In Project File

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `testing` und `project-docs` laden
* [ ] Status von IP-02 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-003 mit Media-Store-Schreibweg und Lesepfad abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Skill `features` lesen; Feature Plan FP-001 zu Dateiformat und Media-Store prüfen
* [ ] Festlegen: Dateiname `<uuid>.thumb.png` mit der Kennung des History-Eintrags im Verzeichnis des Mediums
* [ ] Festlegen: Thumbnail steht nicht im Manifest; der Code leitet den Namen aus dem Eintrag ab, an einer einzigen Stelle
* [ ] Festlegen: Thumbnail wird unkomprimiert abgelegt und im verschlüsselten Projekt mit verschlüsselt
* [ ] Festlegen: ein Eintrag ohne Thumbnail ist beim Lesen erlaubt und wird gemeldet; Dateiversion bleibt 1

## Aufgabe 3: Media-Store

* [ ] Media-Store hält je History-Eintrag ein optionales Thumbnail neben dem Inhalt
* [ ] Thumbnail unterliegt demselben Schutz wie Medieninhalt; nie im Klartext auf der Platte
* [ ] Lesepfad für ein Thumbnail eines Eintrags ergänzen

## Aufgabe 4: Lesen und Schreiben

* [ ] Schreiber legt `<uuid>.thumb.png` neben jede Version, wenn ein Thumbnail vorhanden ist
* [ ] Leser und Validierung akzeptieren die optionale Datei je Eintrag und lehnen eine Thumbnail-Datei ohne Eintrag ab
* [ ] Fehler beim Lesen eines Thumbnails lässt das Laden des Projekts nicht scheitern; Eintrag gilt als ohne Thumbnail
* [ ] Speichergrenzen für die kleinen Dateien prüfen; ein öffentlicher Typ meldet die Einträge ohne Thumbnail

## Aufgabe 5: Dokumentation

* [ ] Formatbeschreibung und Hinweise im Schema ergänzen
* [ ] Beschreibung des Dateiformats in FP-001 zum Abschluss des Feature Plans korrigieren

## Aufgabe 6: Tests

* [ ] Round Trip: Projekt mit Thumbnails speichern und laden, alle Thumbnails sind wieder da
* [ ] Verschlüsseltes Projekt hält die Thumbnails verschlüsselt
* [ ] Projekt ohne Thumbnails wird geladen und meldet alle Einträge als fehlend
* [ ] Thumbnail-Datei ohne Eintrag wird abgelehnt
* [ ] Beschädigtes Thumbnail lässt das Laden nicht scheitern
* [ ] Regressionstest `RT` mit einer Datei ohne Thumbnails
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:lib:hocal-model:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-02 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-02 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-02 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
