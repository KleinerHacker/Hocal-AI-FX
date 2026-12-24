# FP-005 IP-06: History Panel Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `fx-component-lifecycle`, `testing` und `project-docs` laden
* [ ] Status von IP-06 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02 und FP-006 mit Thumbnail-Zugriff und automatischer Erzeugung abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; Galerie-Kachel und Vorschau als Vorlage untersuchen
* [ ] Festlegen: Panel bindet von außen an die History-Liste eines Mediums; es hält keinen Projektzustand
* [ ] Festlegen: Name ist das gespeicherte Feld des Eintrags; ein leerer Name zeigt den Namen der Datenart, `original` als „Original“
* [ ] Festlegen: Thumbnail kommt aus `ProjectManager.thumbnail` (FP-006); in `app/ui` wird nichts skaliert
* [ ] Festlegen: Auswahl wird nur angezeigt; keine weitere Funktion und keine weiteren Werte der Einträge

## Aufgabe 3: Komponente

* [ ] Agent `component-creator` starten; `ImageHistoryPanel` mit View, ViewModel und FXML anlegen
* [ ] `ListView` mit eigener Zelle aus Thumbnail und Name aufbauen
* [ ] Einzelauswahl als Eigenschaft nach außen melden
* [ ] Neue Einträge erscheinen ohne erneutes Öffnen; Registrierung folgt dem Bildschirmzustand

## Aufgabe 4: Thumbnails

* [ ] Thumbnail über `ProjectManager.thumbnail` lesen und als `Image` darstellen
* [ ] Eintrag ohne Thumbnail zeigt das Typ-Icon, bis es erzeugt ist; danach erscheint das Thumbnail von selbst
* [ ] Dargestellte Bilder beim Ausblenden freigeben

## Aufgabe 5: Texte, Demo

* [ ] Texte für Namen anlegen; Übersetzungen über `translator`
* [ ] Demo `ImageHistoryPanelDemo` im Quellsatz `demo` anlegen

## Aufgabe 6: Tests

* [ ] Alle Einträge eines Mediums erscheinen mit Thumbnail und Name
* [ ] Ein neuer Eintrag erscheint ohne erneutes Öffnen
* [ ] Auswahl wird markiert und nach außen gemeldet
* [ ] Gespeicherter Name wird angezeigt; leerer Name zeigt den Namen der Datenart
* [ ] Eintrag ohne Thumbnail zeigt das Typ-Icon und erhält es später
* [ ] Registrierung wird beim Ausblenden wieder gelöst
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-06 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-06 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-06 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
