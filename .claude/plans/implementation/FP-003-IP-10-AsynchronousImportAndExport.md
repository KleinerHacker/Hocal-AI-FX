# FP-003 IP-10: Asynchronous Import And Export

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `ui-async`, `ui-tooling`, `ui-styling`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-10 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-06, IP-07 und IP-08 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Festlegen: Import ist „ändernd“, Export „nicht ändernd“, im Sinne des Skills `ui-async`
* [ ] Festlegen: `import(target, files)` und `export` kehren sofort zurück; die Arbeit läuft im Hintergrund
* [ ] Festlegen: Ergebnis und Fehler kommen auf dem FX-Thread an, über `runOnFxThread`
* [ ] Festlegen: nur lesbare Eigenschaften `importing` und `exporting`, nur auf dem FX-Thread änderbar
* [ ] Festlegen: Import sperrt Neu, Öffnen, Speichern, Speichern unter, Import und Löschen; Export bleibt nutzbar
* [ ] Festlegen: laufendes Speichern sperrt Import wie bisher; Export bleibt nutzbar
* [ ] Festlegen: Export sperrt nur Export, Neu, Öffnen und Löschen, weil diese das gelesene Projekt ersetzen oder dessen Medien entfernen
* [ ] Festlegen: Schließen-Anfrage des Nutzers wird bei Import und Export zurückgehalten; vom Nutzer bestätigt
* [ ] Festlegen: Namenskollision beim Ordner-Export wie in IP-07 festgelegt

## Aufgabe 3: Medien-Speicher und ProjectManager

* [ ] Agent `model-explore` starten; `import`, Sperre und Ausnahme aus IP-08 sowie `resolveContent` erfassen
* [ ] Prüfen, ob der Medien-Speicher gleichzeitig lesen und schreiben darf; nötigenfalls absichern und testen
* [ ] Eigenschaften `importing` und `exporting` anlegen; nur auf dem FX-Thread änderbar
* [ ] Sperre aus IP-08 zur Matrix des Skills `ui-async` erweitern; jede verbotene Kombination wirft dieselbe Ausnahme
* [ ] Eigenschaften nach jedem Ende zurücksetzen, auch nach einem Fehler oder einer Ausnahme

## Aufgabe 4: Import

* [ ] `import` in zwei Phasen teilen: Hintergrund liest, prüft und legt die Inhalte im Medien-Speicher ab
* [ ] Zweite Phase auf dem FX-Thread: Namen vergeben, Modelle anlegen, Medien einfügen, `markModified()` aufrufen
* [ ] Einzelne fehlerhafte Dateien brechen den Import nicht ab; `ImportResult` meldet sie wie bisher
* [ ] Bei einem Fehler bereits abgelegte Inhalte der betroffenen Datei wieder verwerfen
* [ ] Ergebnis auf dem FX-Thread übergeben
* [ ] Hauptfenster: Aktion „Import“ ruft den asynchronen `import` auf; Fehler im bestehenden Fehlerdialog

## Aufgabe 5: Export

* [ ] `ProjectManager.export` anlegen; das Kopieren aus IP-07 wandert aus dem ViewModel dorthin
* [ ] Ein Medium: Ziel ist die Datei; mehrere Medien: Ziel ist der Ordner, Name und Endung wie gespeichert
* [ ] Inhalt jedes Mediums über den FX-Thread anfordern (`resolveContent`, wartend); Kopieren im Hintergrund
* [ ] Ein fehlgeschlagenes Medium bricht die übrigen nicht ab; halb geschriebene Zieldatei wird entfernt
* [ ] Ergebnis (geschriebene Dateien, Fehler je Medium) auf dem FX-Thread übergeben
* [ ] Export ruft `markModified()` nicht auf
* [ ] Hauptfenster: Aktion „Export“ ruft `export` auf; Fehler gesammelt in einem Fehlerdialog

## Aufgabe 6: Statuszeile

* [ ] `ProjectStatusBar` um von außen gebundene Eigenschaften für Import und Export erweitern
* [ ] Endlos-Anzeige mit „Importieren“ bzw. „Exportieren“ an der Stelle der Anzeige „Speichern“
* [ ] Laufen mehrere Vorgänge zugleich, stehen ihre Anzeigen nebeneinander
* [ ] Hauptfenster bindet die Eigenschaften von `ProjectManager` an die Statuszeile
* [ ] Message-Schlüssel anlegen; Agent `translator` für die Übersetzungen starten; nichts inline übersetzen
* [ ] Demo `ProjectStatusBarDemo` um „Import läuft“, „Export läuft“ und beides zugleich ergänzen

## Aufgabe 7: Menü, Werkzeugleiste und Ablauf

* [ ] Zwei Bindungen im ViewModel: „Änderndes läuft“ (`saving`, `importing`, `loading`) und „Ersetzen gesperrt“ (zusätzlich `exporting`)
* [ ] „Speichern“, „Speichern unter“ und „Import“ sind deaktiviert, solange Änderndes läuft
* [ ] „Neu“, „Öffnen“ und „Löschen“ (Menü und Kontextmenü) sind deaktiviert, solange Änderndes oder ein Export läuft
* [ ] „Export“ ist deaktiviert ohne Auswahl und während eines Exports, nicht während Import oder Speichern
* [ ] Menü und Werkzeugleiste nutzen dieselben Bindungen
* [ ] Schließen-Anfrage des Nutzers bei laufendem Import oder Export zurückhalten und danach wieder zulassen
* [ ] Das Schließen, das die Abfrage nach ungespeicherten Änderungen fortsetzt, bleibt durchgelassen

## Aufgabe 8: Tests der Bibliothek

* [ ] Import und Export kehren sofort zurück; die Eigenschaft ist währenddessen wahr, danach falsch, auch nach Fehlern
* [ ] Medien eines Imports erscheinen in einem Schritt; eine fehlerhafte Datei stoppt die übrigen nicht
* [ ] Export eines und mehrerer Medien schreibt die Dateien; ein fehlgeschlagenes Medium wird gemeldet, Rest geschrieben
* [ ] Während eines Imports werfen zweiter Import, Speichern, `load` und `reset` die Ausnahme; Export läuft
* [ ] Während eines Exports werfen zweiter Export, `load` und `reset` die Ausnahme; Import und Speichern laufen
* [ ] Während eines Speicherns wirft Import die Ausnahme; Export läuft
* [ ] Export und Speichern zugleich liefern beide ein vollständiges, richtiges Ergebnis
* [ ] Import und Export zugleich liefern beide ein vollständiges, richtiges Ergebnis
* [ ] Medien-Speicher: Lesen während des Schreibens liefert vollständigen Inhalt

## Aufgabe 9: Tests der Oberfläche

* [ ] Statuszeile zeigt Anzeige und Text nur während des jeweiligen Vorgangs; mehrere stehen nebeneinander
* [ ] Jede Zelle der Matrix in Menü UND Werkzeugleiste: Eintrag deaktiviert oder aktiv
* [ ] „Export“ ist ohne Auswahl deaktiviert, auch wenn nichts anderes läuft
* [ ] Schließen-Anfrage wird bei laufendem Import oder Export zurückgehalten und danach zugelassen
* [ ] Warten auf das Ende nur über Eigenschaft oder Ergebnis, nie mit fester Wartezeit
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 10: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit `:lib:hocal-model:build`, `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-10 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-10 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-10 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
