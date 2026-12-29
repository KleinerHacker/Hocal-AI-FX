# FP-006 IP-04: Automatic Thumbnail Creation

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `ui-tooling`, `ui-async`, `testing` und `project-docs` laden
* [ ] Status von IP-04 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 und IP-03 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Festlegen: `lib/fx-model` benötigt `hocal-thumbnail`; `lib/model` bleibt frei davon
* [ ] Festlegen: das `ProjectManager` besitzt einen Hintergrund-Thread, der die Liste fehlender Thumbnails abarbeitet
* [ ] Festlegen: Ergebnis wird auf dem FX-Thread übergeben, nur über `Platform`
* [ ] Festlegen: Eintrag ohne Ersteller oder mit nicht dekodierbarem Inhalt wird protokolliert und im selben Lauf nicht erneut versucht
* [ ] Prüfen: Media-Store ist aus dem Hintergrund-Thread lesbar; sonst Inhalt zuerst auf dem FX-Thread kopieren
* [ ] Festlegen: ein Eintrag ist ausstehend, solange sein Thumbnail auf die Erzeugung wartet oder gerade entsteht
* [ ] Festlegen: Einträge ohne Ersteller und fehlgeschlagene Einträge sind nie ausstehend
* [ ] Festlegen: keine Anzeige in der Statusleiste, keine Rückfrage und kein Warten beim Beenden
* [ ] Einordnung nach Skill `ui-async` festlegen; prüfen, dass Speichern eines Thumbnails während „Speichern“ unschädlich ist

## Aufgabe 3: Abhängigkeit

* [ ] `module-info.java` von `lib/fx-model` um `hocal-thumbnail` ergänzen; Gradle-Abhängigkeit eintragen
* [ ] Architektur-Regel nennt die Abhängigkeit bereits aus IP-01; Wortlaut prüfen
* [ ] Skill `ui-async` um Erzeugung, Einordnung und Ausnahme von Statusleiste und Rückfrage beim Beenden ergänzen

## Aufgabe 4: Erzeugung

* [ ] Dienst im `ProjectManager` beobachtet die Liste und erzeugt je Eintrag das Thumbnail über `ThumbnailCreator`
* [ ] Inhalt im Hintergrund lesen, Thumbnail erzeugen, Ergebnis auf dem FX-Thread speichern
* [ ] Ergebnis verwerfen, wenn Eintrag oder Projekt inzwischen ersetzt wurde
* [ ] Beobachtbaren Zustand „ausstehend“ je Eintrag anbieten; von außen nur lesbar, Änderung nur auf dem FX-Thread
* [ ] Ersetzen des Projekts bricht die Arbeit des alten ab; Thread endet mit der Anwendung

## Aufgabe 5: Fehlerfälle

* [ ] Medienart ohne Ersteller und nicht dekodierbaren Inhalt protokollieren; Eintrag bleibt ohne Thumbnail
* [ ] Zustand „ausstehend“ bei jedem Ende zurücksetzen: Erfolg, Fehler, Ausnahme und Ersetzen des Projekts

## Aufgabe 6: Tests

* [ ] Alte Datei ohne Thumbnails: alle Bilder bekommen ihr Thumbnail
* [ ] Import eines Bildes: Thumbnail entsteht ohne Zutun des Aufrufers
* [ ] Neue History-Version: Thumbnail entsteht ohne Zutun des Aufrufers
* [ ] Das Geändert-Flag bleibt durch das Erzeugen unverändert
* [ ] Nicht dekodierbarer Inhalt und andere Medienarten bleiben ohne Thumbnail und ohne Fehler
* [ ] Ein Thumbnail wird nie zweimal erzeugt
* [ ] Großes Projekt öffnet, ohne auf die Erzeugung zu warten
* [ ] Eintrag ist bis zum Ende der Erzeugung ausstehend, danach nicht mehr; auch nach Fehler und Projektwechsel
* [ ] Eintrag einer Medienart ohne Ersteller ist nie ausstehend
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:lib:hocal-fx-model:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-04 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
