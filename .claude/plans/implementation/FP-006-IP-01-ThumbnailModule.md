# FP-006 IP-01: Thumbnail Module

## Aufgabe 1: Vorbereitung

* [x] Skills `testing`, `ci-pipeline` und `project-docs` laden
* [x] Status von IP-01 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [x] Prüfen, dass FP-002 abgeschlossen ist
* [x] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [x] Rolle des Moduls festlegen: `lib/thumbnail` (`hocal-thumbnail`) erzeugt, skaliert und kodiert Thumbnails als Bytes, ohne Java FX
* [x] Festlegen: Box höchstens 256 Pixel breit und 72 Pixel hoch, Seitenverhältnis bleibt, nie vergrößern
* [x] Festlegen: Ausgabe ist PNG; Erzeugung und Skalieren mit `ImageIO` aus `java.desktop`
* [x] Festlegen: je Medienart ein `ThumbnailCreator`; zuerst nur Bilder; andere Medien bekommen keinen Ersteller
* [x] Festlegen: `ThumbnailCache` hält nur Bytes im Speicher, begrenzt in der Größe, Schlüssel ist die Eintrag-Kennung

## Aufgabe 3: Modul

* [x] Gradle-Modul `:lib:hocal-thumbnail` anlegen, Eintrag in `settings.gradle.kts`, `module-info.java` mit `java.desktop`
* [x] Kover, Dokka und Lizenzprüfung wie bei den anderen Modulen einbinden; Pipeline nach Skill `ci-pipeline` anpassen

## Aufgabe 4: Erzeugung

* [x] `ThumbnailCreator` als Schnittstelle mit Prüfung, ob die Erweiterung unterstützt wird, und Erzeugung aus einem Strom
* [x] Bild-Ersteller: lesen, in die Box skalieren, als PNG-Bytes liefern; nicht lesbaren Inhalt als typisierten Fehler melden
* [x] `ThumbnailCache` mit Obergrenze und Entfernen einzelner Einträge anlegen

## Aufgabe 5: Architektur-Regel

* [x] `.claude/rules/architecture.md` ändern: ZIP-Datei-Cache und Verschlüsselung entfallen
* [x] Java-FX-Ausnahme für `lib/thumbnail` streichen; Abhängigkeit von `lib/fx-model` auf `lib/thumbnail` benennen
* [x] README und MkDocs um das Modul ergänzen

## Aufgabe 6: Tests

* [x] Bild beliebiger Größe liefert PNG innerhalb von 256 mal 72 Pixeln
* [x] Seitenverhältnis bleibt erhalten; kleines Bild wird nicht vergrößert
* [x] Nicht lesbarer Inhalt liefert einen typisierten Fehler
* [x] Nicht unterstützte Erweiterung wird abgelehnt
* [x] Cache liefert denselben Eintrag ohne zweite Erzeugung und hält seine Obergrenze
* [x] Test läuft ohne Bildschirm
* [x] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [x] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build und Tests über die GitHub-Pipeline prüfen, nicht lokal
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [x] Abweichungen vom Plan im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-01 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
