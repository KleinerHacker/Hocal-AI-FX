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
* [ ] Festlegen: Filter laufen als OpenCL-Kernel über die GPU mit LWJGL (Kern, OpenCL, Natives je Plattform); vom Nutzer freigegeben
* [ ] Festlegen: jeder Filter bringt zusätzlich eine CPU-Fassung mit gleichem Ergebnis; Bilder gehen als Float-Arrays hinein und heraus
* [ ] Festlegen: ohne OpenCL-Plattform oder Gerät läuft die CPU-Fassung
* [ ] Festlegen: CPU-Fassung teilt das Bild in Streifen und rechnet sie parallel auf allen verfügbaren Kernen
* [ ] Festlegen: Warnung steht in der Statusleiste des Hauptfensters, mit Symbol; Text und Tooltip aus dem Bundle
* [ ] Festlegen: erste Fassung ruft die GPU-Ausführung vom FX-Thread aus auf; Verschiebung in den Hintergrund ist offen

## Aufgabe 3: Abstraktion

* [ ] Gruppe und Filter als Schnittstellen anlegen; ein Filter ohne Gruppe ist nicht möglich
* [ ] Filter-Schnittstelle hat zwei abstrakte Mitglieder: Kernel für die GPU und CPU-Fassung; keines hat eine Standardimplementierung
* [ ] Ein Filter ohne beide Fassungen lässt sich nicht übersetzen; so kann kein späterer Filter eine Fassung vergessen
* [ ] Die Wahl zwischen GPU und CPU trifft allein die Laufzeit; ein Filter kann sie nicht umgehen
* [ ] Eingang und Ausgang beider Fassungen sind gleich: Float-Array, Breite, Höhe, Einstellungs-Map
* [ ] Laufzeitobjekt sucht einmal eine OpenCL-Plattform; Zustand „GPU verfügbar“ als lesbare Property anlegen
* [ ] CPU-Ausführung als gemeinsame Hilfe anlegen: Streifen je Kern, parallel gerechnet, Ergebnis zusammengesetzt
* [ ] Statusleiste des Hauptfensters zeigt Symbol und Text der Warnung, per `bind` an die Property gebunden
* [ ] Warnung ist nur ohne GPU sichtbar; Statusleiste des Hauptfensters und ihre Tests anpassen
* [ ] LWJGL in Gradle ergänzen; Lizenzprüfung des Builds beachten, fehlende Lizenz beim Nutzer melden
* [ ] Registrierungsstelle für Gruppen und Filter anlegen
* [ ] Optionalen Einstellungs-Knoten und Einstellungs-Map pro Filter vorsehen

## Aufgabe 4: Komponente

* [ ] Agent `component-creator` starten; `ImageFilterPanel` mit View, ViewModel und FXML anlegen
* [ ] `Accordion` mit Gruppen aufbauen; Auswahl eines Filters zeigt darunter dessen Einstellungen
* [ ] Schaltfläche „Anwenden“ unter den Einstellungen; ohne Auswahl ist sie nicht aktiv
* [ ] Ergebnis von „Anwenden“ mit Namen und Eintragsdaten als Ereignis nach außen melden

## Aufgabe 5: Negativ-Filter

* [ ] `NegativeFilter` in Gruppe „Allgemein“ ohne Einstellungen anlegen
* [ ] Farbkanäle invertieren, als Kernel und als CPU-Fassung; Alphakanal bleibt unverändert

## Aufgabe 6: Icons, Texte, Demo

* [ ] Icons (Filter, Warnsymbol für die Statusleiste) über `icon-creator`; Texte anlegen; Übersetzungen über `translator`
* [ ] Demo `ImageFilterPanelDemo` im Quellsatz `demo` anlegen

## Aufgabe 7: Tests

* [ ] Gruppe „Allgemein“ zeigt den Negativ-Filter
* [ ] Auswahl blendet „Anwenden“ ein; ohne Auswahl ist es inaktiv
* [ ] Negativ-Filter invertiert RGB und lässt Alpha unverändert
* [ ] Zweimaliges Anwenden ergibt wieder das Original
* [ ] Kernel und CPU-Fassung liefern für dasselbe Bild dasselbe Ergebnis
* [ ] Dieser Vergleich läuft über alle registrierten Filter, sodass jeder spätere Filter ihn ohne eigenen Test erhält
* [ ] Ohne OpenCL-Plattform läuft die CPU-Fassung; Symbol und Text stehen in der Statusleiste des Hauptfensters, mit Plattform fehlen sie
* [ ] CPU-Fassung verteilt das Bild auf mehrere Streifen; Ergebnis gleicht dem einer einzelnen Ausführung
* [ ] Test des Kernels wird ohne OpenCL-Plattform übersprungen (Assumption), nicht als Fehler gewertet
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
