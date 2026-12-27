# Screenshots in der CI-Pipeline

## Aufgabe 1: Plan ablegen

* [x] Plan nach `.claude/plans/implementation/Screenshots.md` übernehmen und committen

## Aufgabe 2: Aufnahme-Programm

* [x] Neues Source-Set `app/ui/src/screenshots`, weder Teil der Anwendung noch ein Test
* [x] Gradle-Task `:app:hocal-ui:screenshots`, Ausgabe als PNG nach `app/ui/build/screenshots`
* [x] Headless mit Monocle und Software-Rendering, wie in den Fenstertests
* [x] Vorhandene Test-Abhängigkeit `openjfx-monocle` zusätzlich nur für dieses Source-Set eintragen
* [x] Oberfläche auf Englisch; Daten, Einstellungen und Templates in einem Arbeitsordner unter `build`
* [x] Benutzerverzeichnis wird weder gelesen noch beschrieben
* [x] Beispielbilder zur Laufzeit zeichnen, keine Bilddateien ins Repository legen
* [x] Bei jedem Fehler mit Exit-Code ungleich 0 enden
* [x] `check` kompiliert das Source-Set mit; Kover und Dokka schließen es aus

## Aufgabe 3: Ansichten (14 Bilder)

* [x] Hauptfenster mit Beispielprojekt: Ordner, Bilder in der Galerie, Auswahl, Statusleiste
* [x] Datei-Menü: Seiten „New“, „Open“ und „Save“ mit zuletzt genutzten Einträgen
* [x] Einstellungsfenster: Kategorien „General“ und „Appearance“
* [x] Dialoge: Passwort eingeben, Passwort wählen, Export-Konflikt, Warte-Pop-up
* [x] Dialoge: ungespeicherte Änderungen, Schließen bei laufender Aktion, Löschen, Fehler
* [x] Datei-Auswahldialoge des Betriebssystems bleiben außen vor

## Aufgabe 4: Pipeline

* [x] In `ci.yml` eigener Job `screenshots` auf `ubuntu-latest`, nach `build`, nur bei Code-Änderungen
* [x] Paket-Token nur am Gradle-Schritt; `timeout-minutes` gegen hängende Dialoge
* [x] Upload mit `actions/upload-artifact@v7`: Artefakt `screenshots`, `retention-days: 1`
* [x] `if-no-files-found: error`
* [x] `release.yml` bleibt unverändert

## Aufgabe 5: Dokumentation

* [x] Skill `ci-pipeline`: Job `screenshots` und seine Regeln beschreiben
* [x] `README.md`: Screenshots lokal erzeugen und in der Pipeline herunterladen
* [x] KDoc im neuen Source-Set; kein `CHANGELOG`-Eintrag

## Aufgabe 6: Auslieferung und Prüfung

* [ ] Kein lokaler Build; Commit und Push auf `claude/relaxed-sagan-1nl7gv`, landet in PR #37
* [ ] Pipeline prüfen und Fehler beheben
* [ ] Artefakt herunterladen und Bilder ansehen, falls der Zugriff das erlaubt
* [ ] Plandatei nach grüner Pipeline mit `git rm` entfernen
