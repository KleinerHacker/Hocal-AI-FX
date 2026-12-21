# FP-005 IP-01: Thumbnail Module

## Aufgabe 1: Vorbereitung

* [ ] Skills `testing`, `ci-pipeline` und `project-docs` laden
* [ ] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass FP-002 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Rolle des Moduls festlegen: `lib/thumbnail` (`hocal-thumbnail`) erzeugt, skaliert und kodiert Thumbnails als Bytes, ohne Java FX
* [ ] Festlegen: Box höchstens 256 Pixel breit und 72 Pixel hoch, Seitenverhältnis bleibt, nie vergrößern
* [ ] Festlegen: Ausgabe ist PNG; Erzeugung und Skalieren mit `ImageIO` aus `java.desktop`
* [ ] Festlegen: je Medienart ein `ThumbnailCreator`; zuerst nur Bilder; andere Medien bekommen keinen Ersteller
* [ ] Festlegen: `ThumbnailCache` hält nur Bytes im Speicher, begrenzt in der Größe, Schlüssel ist die Eintrag-Kennung

## Aufgabe 3: Modul

* [ ] Gradle-Modul `:lib:hocal-thumbnail` anlegen, Eintrag in `settings.gradle.kts`, `module-info.java` mit `java.desktop`
* [ ] Kover, Dokka und Lizenzprüfung wie bei den anderen Modulen einbinden; Pipeline nach Skill `ci-pipeline` anpassen

## Aufgabe 4: Erzeugung

* [ ] `ThumbnailCreator` als Schnittstelle mit Prüfung, ob die Erweiterung unterstützt wird, und Erzeugung aus einem Strom
* [ ] Bild-Ersteller: lesen, in die Box skalieren, als PNG-Bytes liefern; nicht lesbaren Inhalt als typisierten Fehler melden
* [ ] `ThumbnailCache` mit Obergrenze und Entfernen einzelner Einträge anlegen

## Aufgabe 5: Architektur-Regel

* [ ] `.claude/rules/architecture.md` ändern: ZIP-Datei-Cache und Verschlüsselung entfallen
* [ ] Java-FX-Ausnahme für `lib/thumbnail` streichen; Abhängigkeit von `lib/fx-model` auf `lib/thumbnail` benennen
* [ ] README und MkDocs um das Modul ergänzen

## Aufgabe 6: Tests

* [ ] Bild beliebiger Größe liefert PNG innerhalb von 256 mal 72 Pixeln
* [ ] Seitenverhältnis bleibt erhalten; kleines Bild wird nicht vergrößert
* [ ] Nicht lesbarer Inhalt liefert einen typisierten Fehler
* [ ] Nicht unterstützte Erweiterung wird abgelehnt
* [ ] Cache liefert denselben Eintrag ohne zweite Erzeugung und hält seine Obergrenze
* [ ] Test läuft ohne Bildschirm
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:lib:hocal-thumbnail:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-01 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
