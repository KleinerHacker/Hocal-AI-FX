# FP-004 IP-04: Filter Panel Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `ui-tooling`, `component`, `icons`, `testing` und `project-docs` laden
* [ ] Status von IP-04 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-02 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Agent `component-explore` starten; `ImageToolPanel` aus IP-03 und bestehende Komponenten untersuchen
* [ ] Festlegen: Filter hat Kennung, Text-Schlüssel, Icon, Gruppe, optionale Einstellungen und eine Anwendung auf ein Bild
* [ ] Festlegen: Einstellungen werden als Text-Map gehalten, passend zu `FilterEntryData`
* [ ] Festlegen: Anwenden meldet Ergebnisbild, Namen und `FilterEntryData` nach außen; Speichern übernimmt das Fenster
* [ ] Festlegen: ein Filter kann nicht ohne Eintragsdaten angewendet werden; jede Bildänderung erzeugt einen History-Eintrag
* [ ] Festlegen: erste Fassung rechnet auf dem FX-Thread; Verschiebung in den Hintergrund ist offen

## Aufgabe 3: Abstraktion

* [ ] Gruppe und Filter als Schnittstellen anlegen; ein Filter ohne Gruppe ist nicht möglich
* [ ] Registrierungsstelle für Gruppen und Filter anlegen
* [ ] Optionalen Einstellungs-Knoten und Einstellungs-Map pro Filter vorsehen

## Aufgabe 4: Komponente

* [ ] Agent `component-creator` starten; `ImageFilterPanel` mit View, ViewModel und FXML anlegen
* [ ] `Accordion` mit Gruppen aufbauen; Auswahl eines Filters zeigt darunter dessen Einstellungen
* [ ] Schaltfläche „Anwenden“ unter den Einstellungen; ohne Auswahl ist sie nicht aktiv
* [ ] Ergebnis von „Anwenden“ mit Namen und Eintragsdaten als Ereignis nach außen melden

## Aufgabe 5: Negativ-Filter

* [ ] `NegativeFilter` in Gruppe „Allgemein“ ohne Einstellungen anlegen
* [ ] Farbkanäle invertieren; Alphakanal bleibt unverändert

## Aufgabe 6: Icons, Texte, Demo

* [ ] Icons und Texte anlegen; Übersetzungen über `translator`
* [ ] Demo `ImageFilterPanelDemo` im Quellsatz `demo` anlegen

## Aufgabe 7: Tests

* [ ] Gruppe „Allgemein“ zeigt den Negativ-Filter
* [ ] Auswahl blendet „Anwenden“ ein; ohne Auswahl ist es inaktiv
* [ ] Negativ-Filter invertiert RGB und lässt Alpha unverändert
* [ ] Zweimaliges Anwenden ergibt wieder das Original
* [ ] Anwenden meldet Ergebnis, Namen und `FilterEntryData` mit Kennung des Filters
* [ ] Ein Filter mit Einstellungen zeigt deren Knoten unter der Auswahl
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 8: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-04 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
