# FP-003 IP-01: Project Manager Load And Save

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `testing` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-001 und FP-002 abgeschlossen sind
* [ ] Branch `FP-003-ProjectFileOperations` für den Feature Plan verwenden
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] `ProjectManager` hält je offenem Projekt genau eine `EncryptedTempMediaStore`-Instanz
* [ ] Schnittstelle festlegen: `fileProperty` (nullable, nur lesbar), `load(file)`, `save()`, `save(file)`
* [ ] `resolveContent(entry)` liefert `InputStream` oder `ByteArray`; nie einen `Path`/`File`
* [ ] Fehlerfall festlegen: `load`/`save` wirft einen typisierten Fehler, Projekt bleibt unverändert

## Aufgabe 3: Laden und Speichern

* [ ] `load(file)`: neue `EncryptedTempMediaStore` anlegen, mit `ProjectFileReader` aus FP-001 lesen
* [ ] Bei Erfolg: Projekt, gehaltene Datei und Media Store gegen die neuen austauschen
* [ ] Bei Fehler: alten Media Store unverändert lassen, Fehler weiterreichen
* [ ] `save()` ohne gehaltene Datei verhält sich wie `save(file)`
* [ ] `save(file)`: mit `ProjectFileWriter` schreiben, Datei bei Erfolg übernehmen
* [ ] Jede der drei Methoden prüft den FX-Thread mit `Platform.isFxApplicationThread()`

## Aufgabe 4: reset() und Aufräumen

* [ ] `reset()`: alten Media Store leeren und seinen temporären Ordner löschen
* [ ] `reset()`: neues leeres `Project`, neue leere `EncryptedTempMediaStore`, gehaltene Datei auf `null`
* [ ] Jedes erfolgreiche `load()` räumt den vorherigen Media Store genauso auf
* [ ] `resolveContent(entry)` liest aus dem aktuell gehaltenen Media Store über die Eintrags-UUID

## Aufgabe 5: Tests

* [ ] `load` einer gültigen Datei ersetzt Projekt, Datei und Media Store
* [ ] `load` einer ungültigen Datei lässt Projekt, Datei und Media Store unverändert
* [ ] `save` ohne gehaltene Datei verhält sich wie `save(file)`
* [ ] `save(file)` übernimmt die Datei nur bei Erfolg
* [ ] `reset()` löscht die gehaltene Datei und den temporären Ordner des alten Media Store
* [ ] `resolveContent` liefert Inhalt für ein geladenes und für ein neu angelegtes Projekt
* [ ] Aufruf außerhalb des FX-Threads wird abgewiesen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:lib:hocal-fx-model:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
