# FP-003 IP-09: Asynchronous Load

## Aufgabe 1: Vorbereitung

* [ ] Skills `fx-model`, `dialog`, `ui-async`, `ui-tooling`, `ui-styling`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-09 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-03 und IP-08 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Festlegen: `load(file[, password])` liest im Hintergrund und kehrt sofort zurück
* [ ] Festlegen: Projekt, gehaltene Datei und Geändert-Flag werden in einem Schritt auf dem FX-Thread ersetzt
* [ ] Festlegen: nur lesbare Eigenschaft `loading`; die Ausnahme aus IP-08 deckt auch laufendes Laden ab
* [ ] Festlegen: die Prüfung, ob eine Datei ein Passwort braucht, bleibt synchron, weil sie nur den Kopf liest
* [ ] Festlegen: Pop-up ist eine undekorierte, fenstermodale Bühne des Hauptfensters ohne Titelleiste, Rahmen und Schaltflächen
* [ ] Festlegen: Pop-up zeigt Endlos-Anzeige und den Text „Projekt wird geladen“; der Nutzer kann es nicht schließen
* [ ] Festlegen: Schließen-Anfrage des Hauptfensters wird während des Ladens zurückgehalten
* [ ] Festlegen: offene Editor-Fenster werden erst nach dem Ersetzen geschlossen, nicht beim Start des Ladens

## Aufgabe 3: ProjectManager

* [ ] Agent `model-explore` starten; `load` und die Hintergrund-Vorrichtung aus IP-08 erfassen
* [ ] Eigenschaft `loading` anlegen; nur auf dem FX-Thread änderbar
* [ ] Lesevorgang in den Hintergrund-Thread verlegen; er verändert das gehaltene Projekt nicht
* [ ] Ersetzen von Projekt, Datei und Geändert-Flag nach erfolgreichem Lesen in einem Schritt auf dem FX-Thread ausführen
* [ ] `load`, `save`, `reset` und `import` während eines laufenden Ladens mit der Ausnahme aus IP-08 abweisen
* [ ] Fehler beim Lesen melden; Projekt, gehaltene Datei und Geändert-Flag bleiben unverändert
* [ ] Passwort nach dem Ende des Hintergrund-Vorgangs löschen; altes Media-Store wie bisher freigeben

## Aufgabe 4: Pop-up

* [ ] Agent `dialog-explore` starten; Dialoge aus IP-02 und IP-04 als Vorlage untersuchen
* [ ] Agent `dialog-creator` starten; Pop-up mit View, ViewModel und FXML anlegen
* [ ] Bühne undekoriert und fenstermodal mit dem Hauptfenster als Besitzer; mittig über dem Fenster platzieren
* [ ] Endlos-Fortschrittsanzeige und Text anzeigen; Schließen-Anfragen und Tastenereignisse verbrauchen
* [ ] Message-Schlüssel anlegen; Agent `translator` für die Übersetzungen starten; nichts inline übersetzen
* [ ] Demo des Pop-ups im Quellsatz `demo` anlegen

## Aufgabe 5: Verdrahtung

* [ ] „Öffnen“ ruft nach Dateiauswahl und Passwortabfrage den asynchronen `load` auf
* [ ] Pop-up öffnet beim Start des Ladens und schließt, sobald das Laden mit Erfolg oder Fehler endet
* [ ] Fehler schließt das Pop-up, zeigt den bestehenden Fehlerdialog und lässt das alte Projekt stehen
* [ ] Schließen-Anfrage des Hauptfensters während des Ladens zurückhalten und danach wieder zulassen
* [ ] Offene Editor-Fenster nach dem Ersetzen schließen, falls FP-004 schon umgesetzt ist

## Aufgabe 6: Tests

* [ ] Laden kehrt sofort zurück; `loading` ist währenddessen wahr und danach falsch
* [ ] Erfolg ersetzt Projekt, Datei und Geändert-Flag in einem Schritt
* [ ] Fehler lässt Projekt, Datei und Geändert-Flag unverändert und meldet den Fehler
* [ ] Zweites Laden, Speichern, Zurücksetzen und Import während des Ladens werfen die Ausnahme
* [ ] Pop-up erscheint nur während des Ladens und sperrt das Fenster darunter
* [ ] Pop-up schließt bei Erfolg und bei Fehler
* [ ] Pop-up lässt sich nicht schließen; Schließen-Anfrage des Hauptfensters wird zurückgehalten
* [ ] Passwortgeschützte Datei lädt asynchron mit richtigem und scheitert mit falschem Passwort
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Build über einen Agenten mit den voll qualifizierten Gradle-Zielen `:lib:hocal-fx-model:build` und `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-09 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-09 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-09 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
