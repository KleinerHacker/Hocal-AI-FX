# FP-006 IP-05: Thumbnails In Gallery And History

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `ui-async`, `component`, `fx-component-lifecycle`, `testing` und `project-docs` laden
* [ ] Status von IP-05 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01, IP-03, IP-04, IP-06 und FP-003 mit echtem Bild in der Kachel abgeschlossen sind
* [ ] Prüfen, dass die History-Liste aus FP-005 vorhanden ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; `GalleryItem` und Medien-Vorschau untersuchen
* [ ] Festlegen: Kachel liest das Thumbnail über `ProjectManager.thumbnail`; die Vorschau zeigt weiter das echte Bild
* [ ] Festlegen: ein Renderer je `ThumbnailType`, zuerst nur für Bilder; ohne Renderer bleibt das Typ-Icon
* [ ] Festlegen: Eintrag ohne Thumbnail zeigt das Typ-Icon, bis es erzeugt ist; danach wechselt die Kachel von selbst
* [ ] Festlegen: `ProgressIndicator` liegt über dem Typ-Icon, solange das Thumbnail aussteht; in der History-Liste kleiner
* [ ] Festlegen: Indikator folgt nur dem Zustand „ausstehend“ des `ProjectManager`, nicht der Liste der fehlenden
* [ ] Festlegen: gelesene Bytes werden über den Cache von `lib/thumbnail` nur einmal dekodiert

## Aufgabe 3: Kachel

* [ ] `GalleryItemViewModel` liest das Thumbnail des aktuellen Eintrags und stellt es als `Image` bereit
* [ ] Kachel zeigt das Thumbnail; ohne Thumbnail oder bei Fehler das Typ-Icon
* [ ] Kachel wechselt auf das Thumbnail, sobald der Eintrag die Liste der fehlenden verlässt
* [ ] Kachel zeigt den Indikator, solange das Thumbnail aussteht; nach einem Fehler bleibt nur das Typ-Icon
* [ ] Zustand „ausstehend“ nur beobachten, solange die Kachel auf dem Bildschirm ist
* [ ] Dekodiertes Bild beim Verlassen des Bildschirms freigeben, nach Skill `fx-component-lifecycle`

## Aufgabe 4: History-Liste

* [ ] Zelle von `ImageHistoryPanel` zeigt das Thumbnail ihres Eintrags statt des Typ-Icons
* [ ] Ohne Thumbnail oder bei Fehler bleibt das Typ-Icon; danach wechselt die Zelle von selbst
* [ ] Zelle zeigt den Indikator wie die Kachel; eine wiederverwendete Zelle folgt ihrem neuen Eintrag
* [ ] Dekodierte Bilder der Zellen beim Ausblenden freigeben

## Aufgabe 5: Tests

* [ ] Kachel eines Bildes mit Thumbnail zeigt es
* [ ] Kachel mit ausstehendem Thumbnail zeigt Icon und Indikator; nach der Erzeugung nur das Thumbnail
* [ ] Fehlgeschlagene Erzeugung beendet den Indikator; das Icon bleibt
* [ ] Nicht lesbares Thumbnail zeigt das Icon
* [ ] Andere Medienarten zeigen unverändert ihr Icon und nie einen Indikator
* [ ] Vorschau zeigt weiter das echte Bild, ohne Indikator
* [ ] History-Liste zeigt Thumbnails; ein ausstehender Eintrag zeigt den Indikator und erhält es später
* [ ] Laufende Erzeugung erscheint nicht in der Statusleiste und löst beim Beenden keine Rückfrage aus
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch
* [ ] Screenshots: Beispieldaten so ergänzen, dass Galerie und History-Liste Thumbnails zeigen

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-05 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-05 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-05 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
