# FP-006 IP-03: Project Manager Thumbnail Access

## Aufgabe 1: Vorbereitung

* [x] Skills `fx-model`, `testing` und `project-docs` laden
* [x] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [x] Prüfen, dass IP-02 abgeschlossen ist
* [x] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [x] Agent `model-explore` starten; Aufbau von `ProjectManager` und der Modelle der History erfassen
* [x] Festlegen: `ProjectManager.thumbnail(entry)` liefert lesbaren Inhalt als Strom, nie einen Pfad
* [x] Festlegen: beobachtbare Liste der Einträge ohne Thumbnail aus jeder Quelle: geladene Datei, Import, neue Version
* [x] Festlegen: ein internes Speichern eines Thumbnails für IP-04; setzt das Geändert-Flag nicht
* [x] Festlegen: alle öffentlichen Aufrufe nur auf dem FX-Thread, geprüft wie bei `reset()`

## Aufgabe 3: Zugriff

* [x] `ProjectManager.thumbnail(entry)` ergänzen; ohne Thumbnail kommt ein leeres Ergebnis
* [x] Beobachtbare Liste fehlender Thumbnails ergänzen; sie folgt dem gehaltenen Projekt
* [x] Speichern eines Thumbnails für einen Eintrag intern ergänzen; der Eintrag verlässt danach die Liste

## Aufgabe 4: Lebensdauer

* [x] Beim Ersetzen des Projekts die Liste und die Thumbnails mit dem alten Media-Store verwerfen

## Aufgabe 5: Tests

* [x] Gespeichertes Thumbnail ist lesbar, wird gespeichert und nach dem Laden wieder geliefert
* [x] Geladene Datei ohne Thumbnails füllt die Liste der fehlenden
* [x] Import und neue Version tragen ihren Eintrag in die Liste ein
* [x] Speichern eines Thumbnails nimmt den Eintrag aus der Liste und setzt das Geändert-Flag nicht
* [x] Ersetzen des Projekts leert die Liste
* [x] Aufruf abseits des FX-Threads wird abgewiesen
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [x] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; kein CHANGELOG-Eintrag, da für Anwender nichts sichtbar ist
* [ ] Build und Tests über die GitHub-Pipeline des Pull Requests prüfen, nicht lokal
* [ ] Fehler beheben und das Ergebnis der Pipeline melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-03 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
