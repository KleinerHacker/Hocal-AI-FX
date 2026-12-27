# Screenshots in der CI-Pipeline

## Aufgabe 1: Plan ablegen

* [ ] Plan nach `.claude/plans/implementation/Screenshots.md` übernehmen und committen

## Aufgabe 2: Aufnahme-Programm

* [ ] Neues Source-Set `app/ui/src/screenshots`, weder Teil der Anwendung noch ein Test
* [ ] Gradle-Task `:app:hocal-ui:screenshots`, Ausgabe als PNG nach `app/ui/build/screenshots`
* [ ] Headless mit Monocle und Software-Rendering, wie in den Fenstertests
* [ ] Vorhandene Test-Abhängigkeit `openjfx-monocle` zusätzlich nur für dieses Source-Set eintragen
* [ ] Oberfläche auf Englisch; Daten, Einstellungen und Templates in einem Arbeitsordner unter `build`
* [ ] Benutzerverzeichnis wird weder gelesen noch beschrieben
* [ ] Beispielbilder zur Laufzeit zeichnen, keine Bilddateien ins Repository legen
* [ ] Bei jedem Fehler mit Exit-Code ungleich 0 enden
* [ ] `check` kompiliert das Source-Set mit; Kover und Dokka schließen es aus

## Aufgabe 3: Ansichten (14 Bilder)

* [ ] Hauptfenster mit Beispielprojekt: Ordner, Bilder in der Galerie, Auswahl, Statusleiste
* [ ] Datei-Menü: Seiten „New“, „Open“ und „Save“ mit zuletzt genutzten Einträgen
* [ ] Einstellungsfenster: Kategorien „General“ und „Appearance“
* [ ] Dialoge: Passwort eingeben, Passwort wählen, Export-Konflikt, Warte-Pop-up
* [ ] Dialoge: ungespeicherte Änderungen, Schließen bei laufender Aktion, Löschen, Fehler
* [ ] Datei-Auswahldialoge des Betriebssystems bleiben außen vor

## Aufgabe 4: Pipeline

* [ ] In `ci.yml` eigener Job `screenshots` auf `ubuntu-latest`, nach `build`, nur bei Code-Änderungen
* [ ] Paket-Token nur am Gradle-Schritt; `timeout-minutes` gegen hängende Dialoge
* [ ] Upload mit `actions/upload-artifact@v7`: Artefakt `screenshots`, `retention-days: 1`
* [ ] `if-no-files-found: error`
* [ ] `release.yml` bleibt unverändert

## Aufgabe 5: Dokumentation

* [ ] Skill `ci-pipeline`: Job `screenshots` und seine Regeln beschreiben
* [ ] `README.md`: Screenshots lokal erzeugen und in der Pipeline herunterladen
* [ ] KDoc im neuen Source-Set; kein `CHANGELOG`-Eintrag

## Aufgabe 6: Auslieferung und Prüfung

* [ ] Kein lokaler Build; Commit und Push auf `claude/relaxed-sagan-1nl7gv`, landet in PR #37
* [ ] Pipeline prüfen und Fehler beheben
* [ ] Artefakt herunterladen und Bilder ansehen, falls der Zugriff das erlaubt
* [ ] Plandatei nach grüner Pipeline mit `git rm` entfernen
