# FP-006 IP-06: Thumbnail Types

## Aufgabe 1: Vorbereitung

* [x] Branch `Feature/Thumbnail-Types` auf dem Stand von PR #53 anlegen
* [x] IP-04 im Feature Plan abschließen und dessen Plandatei entfernen
* [x] Diesen Plan als `.claude/plans/implementation/FP-006-IP-06-ThumbnailTypes.md` ablegen
* [x] IP-06 in Feature Plan, Status und Übersicht eintragen; Reihenfolge vor IP-05
* [x] Skills `fx-model`, `testing` und `project-docs` laden

## Aufgabe 2: `lib/thumbnail`

* [x] `ThumbnailType` ergänzen, vorerst nur `IMAGE`; jede Art hat einen Namen für die Projektdatei
* [x] `Thumbnail` ergänzen: Art und Inhalt, ohne Format
* [x] Interface `ThumbnailCreator` bündelt Art, Dateitypen, Erzeugen und Prüfen
* [x] Prüfung von `IMAGE` in `ImageThumbnailCreator` verschieben: PNG in 256 x 72
* [x] Neue Art braucht nur: Implementierung, Art-Wert, ein Eintrag in der Erzeuger-Liste
* [x] Unbekannte Art gilt als unbrauchbar
* [x] `ThumbnailGenerator` und `ThumbnailCache` arbeiten mit `Thumbnail`

## Aufgabe 3: `lib/model`

* [x] Media-Store speichert und kopiert je Thumbnail Artname und Inhalt, ohne Arten zu kennen
* [x] ZIP-Eintrag heißt `<id>.thumb.<art>`; Bilder heißen `.thumb.image`
* [x] Reader akzeptiert jeden gültigen Artnamen, höchstens ein Thumbnail je Version
* [x] PNG-Prüfung aus dem Reader entfernen; Prüfung erhält Artname und Inhalt von außen
* [x] Writer bildet den Namen aus dem gespeicherten Artnamen

## Aufgabe 4: `lib/fx-model`

* [x] `ProjectThumbnails` speichert `Thumbnail` und prüft geladene je Art
* [x] `ProjectManager.thumbnail(entry)` liefert `Thumbnail` statt Stream
* [x] Abhängigkeit auf `lib/thumbnail` wird Teil der öffentlichen API (`requires transitive`)

## Aufgabe 5: Plan für die Oberfläche anpassen

* [x] IP-05: ein Renderer je Art, zuerst nur für Bilder
* [x] IP-05: ohne passenden Renderer bleibt das Typ-Icon
* [x] IP-05: Aufgabe für Screenshots mit sichtbaren Thumbnails ergänzen

## Aufgabe 6: Tests

* [x] Referenzdatei mit Thumbnails auf `.thumb.image` umstellen
* [x] Andere Art übersteht Speichern, Laden und Kopieren
* [x] Zwei Thumbnails zu einer Version werden abgelehnt
* [x] Unbekannte Art wird beim Öffnen neu erzeugt
* [x] Bestehende Tests von Store, Reader, Writer, Erzeuger und `ProjectManager` anpassen
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [x] `docs/docs/project-file.md`, KDoc und Feature Plan anpassen; kein CHANGELOG-Eintrag
* [ ] Build und Tests nur über die GitHub-Pipeline eines Pull Requests prüfen
* [ ] Nach grüner Pipeline: Status `COMPLETED`, Feature Plan abhaken, Plandatei entfernen
