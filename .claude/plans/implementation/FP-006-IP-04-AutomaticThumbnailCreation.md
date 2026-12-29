# FP-006 IP-04: Automatic Thumbnail Creation

## Aufgabe 1: Vorbereitung

* [x] Skills `fx-model`, `ui-tooling`, `ui-async`, `testing` und `project-docs` laden
* [x] Status von IP-04 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 und IP-03 abgeschlossen sind; IP-03 wartet noch auf die Pipeline
* [x] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [x] Festlegen: `lib/fx-model` benötigt `hocal-thumbnail`; `lib/model` bleibt frei davon
* [x] Festlegen: das `ProjectManager` besitzt einen Hintergrund-Thread, der die Liste fehlender Thumbnails abarbeitet
* [x] Festlegen: Ergebnis wird auf dem FX-Thread übergeben, nur über `Platform`
* [x] Festlegen: Eintrag ohne Ersteller oder mit nicht dekodierbarem Inhalt wird protokolliert und im selben Lauf nicht erneut versucht
* [x] Prüfen: Media-Store ist aus dem Hintergrund-Thread lesbar; sonst Inhalt zuerst auf dem FX-Thread kopieren
* [x] Festlegen: ein Eintrag ist ausstehend, solange sein Thumbnail auf die Erzeugung wartet oder gerade entsteht
* [x] Festlegen: Einträge ohne Ersteller und fehlgeschlagene Einträge sind nie ausstehend
* [x] Festlegen: keine Anzeige in der Statusleiste, keine Rückfrage und kein Warten beim Beenden
* [x] Einordnung nach Skill `ui-async` festlegen; prüfen, dass Speichern eines Thumbnails während „Speichern“ unschädlich ist

## Aufgabe 3: Abhängigkeit

* [x] `module-info.java` von `lib/fx-model` um `hocal-thumbnail` ergänzen; Gradle-Abhängigkeit eintragen
* [x] Architektur-Regel nennt die Abhängigkeit bereits aus IP-01; Wortlaut prüfen
* [x] Skill `ui-async` um Erzeugung, Einordnung und Ausnahme von Statusleiste und Rückfrage beim Beenden ergänzen

## Aufgabe 4: Erzeugung

* [x] Dienst im `ProjectManager` beobachtet die Liste und erzeugt je Eintrag das Thumbnail über `ThumbnailCreator`
* [x] Inhalt im Hintergrund lesen, Thumbnail erzeugen, Ergebnis auf dem FX-Thread speichern
* [x] Ergebnis verwerfen, wenn Eintrag oder Projekt inzwischen ersetzt wurde
* [x] Beobachtbaren Zustand „ausstehend“ je Eintrag anbieten; von außen nur lesbar, Änderung nur auf dem FX-Thread
* [x] Ersetzen des Projekts bricht die Arbeit des alten ab; Thread endet mit der Anwendung

## Aufgabe 5: Fehlerfälle

* [x] Medienart ohne Ersteller und nicht dekodierbaren Inhalt protokollieren; Eintrag bleibt ohne Thumbnail
* [x] Zustand „ausstehend“ bei jedem Ende zurücksetzen: Erfolg, Fehler, Ausnahme und Ersetzen des Projekts

## Aufgabe 6: Tests

* [x] Alte Datei ohne Thumbnails: alle Bilder bekommen ihr Thumbnail
* [x] Import eines Bildes: Thumbnail entsteht ohne Zutun des Aufrufers
* [x] Neue History-Version: Thumbnail entsteht ohne Zutun des Aufrufers
* [x] Das Geändert-Flag bleibt durch das Erzeugen unverändert
* [x] Nicht dekodierbarer Inhalt und andere Medienarten bleiben ohne Thumbnail und ohne Fehler
* [x] Ein Thumbnail wird nie zweimal erzeugt
* [x] Großes Projekt öffnet, ohne auf die Erzeugung zu warten
* [x] Eintrag ist bis zum Ende der Erzeugung ausstehend, danach nicht mehr; auch nach Fehler und Projektwechsel
* [x] Eintrag einer Medienart ohne Ersteller ist nie ausstehend
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [x] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; kein CHANGELOG-Eintrag, da für Anwender nichts sichtbar ist
* [ ] Build und Tests über die GitHub-Pipeline des Pull Requests prüfen, nicht lokal
* [ ] Fehler beheben und das Ergebnis der Pipeline melden
* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-04 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
