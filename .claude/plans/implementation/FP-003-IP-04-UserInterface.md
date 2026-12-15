# FP-003-IP-04: Benutzeroberfläche

## Voraussetzungen

* IP-02, IP-03

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `dialog`, `fx-component-lifecycle`, `icons`, `translation` und `testing` laden
* [ ] Agenten `component-explore` und `dialog-explore` vor dem Anlegen neuer Teile verwenden

## Aufgabe 2: Anbindung der Bibliothek

* [ ] `app/ui/build.gradle.kts` und `module-info` um `hocal-flow` ergänzen
* [ ] Prüfen, ob das Medienmodul des Toolkits im Build fehlt, und es ergänzen
* [ ] Muss eine neue Abhängigkeit hinzukommen, den Benutzer vorher fragen

## Aufgabe 3: Katalog beim Start

* [ ] Katalog beim Start der Anwendung einmal laden und der Oberfläche bereitstellen
* [ ] Fehler beim Laden in einem Dialog melden, Agent `dialog-creator` und Dialog-Basis `HocalDialog` verwenden
* [ ] Anwendung startet bei Katalogfehler ohne Flows weiter, die Ansichten melden fehlenden Flow
* [ ] Tests: Laden, Fehlerfall, Dialog

## Aufgabe 4: Medientyp und Flow-Auswahl

* [ ] `MediaKind` (Bild, Video) aus der Dateiendung über die Vorschau-Registry bestimmen
* [ ] Unbekannte Endung zählt als Bild und zeigt wie bisher den Platzhalter
* [ ] `FlowSelector` liefert zu einem Medientyp den ersten Flow des Katalogs
* [ ] Tests: Typerkennung, Auswahl, kein Flow vorhanden

## Aufgabe 5: Umschalten der Hauptansicht

* [ ] Gemeinsame Schnittstelle der Hauptansichten festlegen
* [ ] Inhaltsbereich in `MainWindowView.fxml` und `MainWindowView.kt` austauschbar machen
* [ ] `MainWindowViewModel` reicht Medium, Medientyp und Flow an die aktive Ansicht
* [ ] Leere Auswahl zeigt die Bild-Hauptansicht
* [ ] Prompt-Text einer Ansicht bleibt beim Verlassen erhalten
* [ ] Registrierungen beim Betreten und Verlassen nach Skill `fx-component-lifecycle`
* [ ] Tests: Umschalten bei Auswahl je eines Mediums beider Typen

## Aufgabe 6: Bild-Hauptansicht

* [ ] `ImageMainView` mit dem Layout aus FP-002 anlegen: Details, Medienansicht mit Prompt-Eingabe, Verlauf
* [ ] `PromptInput` ohne Modell-ComboBox und ohne Flow-Leiste, mit Anzeige des Flow-Namens
* [ ] `ModelProvider`, `PlaceholderModelProvider`, `ModelOption`, `FlowOption`, ihre Nachrichtenschlüssel und Tests entfernen
* [ ] Generierungs-Details zeigen Flow und Modelle der Stufen mit Katalognamen, ohne Treffer die Ids
* [ ] Sende-Taste behält ihren Handler ohne Umsetzung
* [ ] Taste `+` und Chips der Prompt-Eingabe ausblenden, Kommentar nennt den Grund, Code und `GalleryDialog` bleiben
* [ ] `MainWindowIT`, `PromptInputTest` und `PromptInputViewModelTest` anpassen

## Aufgabe 7: Video-Hauptansicht

* [ ] `VideoMainView` mit eigenem Layout anlegen: Videobereich, Prompt-Eingabe des Video-Flows, Verlauf, Details
* [ ] Wiedergabe eines gewählten Videos, wo das Toolkit das Format abspielt
* [ ] Nicht abspielbares Medium zeigt Platzhalter mit Erklärung, wie ein defektes Bild
* [ ] Wiedergabe beim Verlassen von Ansicht und Medium anhalten und freigeben
* [ ] Flow-Name des Video-Flows wie in der Bild-Ansicht anzeigen
* [ ] Taste `+` und Chips auch in der Video-Ansicht ausblenden, gleicher Kommentar
* [ ] Testvideo vom Projekt selbst erzeugen, kein fremdes Material
* [ ] Tests: Ansicht, Platzhalter, Wiedergabe-Ende beim Verlassen

## Aufgabe 8: Video-Vorschau und Icon

* [ ] Skill `icons` laden, Icon für Video über den Agenten `icon-creator` in Hell und Dunkel erzeugen
* [ ] `MediaPreview`-Anbieter für Video in der Vorschau-Registry registrieren
* [ ] Dateiliste und Verlauf zeigen für Videos das Icon
* [ ] Test: Registry liefert den Anbieter für Video-Endungen

## Aufgabe 9: Texte, Tests und Dokumentation

* [ ] Nachrichtenschlüssel anlegen, Übersetzung nur über den Agenten `translator`
* [ ] README, MkDocs-Seite `main-window.md` und CHANGELOG anpassen
* [ ] KDoc der geänderten und neuen Klassen prüfen
* [ ] Jede Testmethode mit KDoc-Anwendungsfall

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken

## Feature-Abschluss

* [ ] Letzter Teilplan: Abschnitt „Feature Completion“ von `.claude/commands/feature-plan.md` anwenden
* [ ] Feature-Plan FP-003 zuerst in die komprimierte Form umschreiben
* [ ] Status-Datei des Feature-Plans mit `git rm` entfernen
* [ ] Alle übrigen Dateien von FP-003 unter `.claude/plans/implementation` mit `git rm` entfernen, auch die Übersicht
