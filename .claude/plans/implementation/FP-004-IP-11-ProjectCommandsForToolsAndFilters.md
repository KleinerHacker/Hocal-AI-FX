# FP-004 IP-11: Project Commands For Tools And Filters

## Aufgabe 1: Vorbereitung

* [ ] Skill `project-docs` laden
* [ ] Status von IP-11 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-03 und IP-04 abgeschlossen sind
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Festlegungen

* [ ] Bestehende Kommandos unter `.claude/commands` und deren Aufbau lesen
* [ ] Festlegen: je ein Kommando `image-tool` und `image-filter`; Dateien Englisch, Konsolenausgabe Deutsch
* [ ] Festlegen: beide Kommandos nennen die Regel, dass jede Bildänderung einen History-Eintrag erzeugt
* [ ] Festlegen: Kommandos entstehen aus dem, was in IP-03 und IP-04 wirklich gebaut wurde

## Aufgabe 3: Kommando `image-tool`

* [ ] Beschreiben, was ein Werkzeug ist und wo es liegt
* [ ] Beschreiben, wie Gruppe und Registrierung deklariert werden
* [ ] Pflichten nennen: Icon, Message-Schlüssel, Übersetzung durch `translator`, Skills, Tests, Demo
* [ ] Regel nennen: Ergebnis nur mit Name und Eintragsdaten melden; `CropTool` als Beispiel nennen

## Aufgabe 4: Kommando `image-filter`

* [ ] Beschreiben, was ein Filter ist, wo er liegt und wie Einstellungen und Anwenden deklariert werden
* [ ] Pflichten wie beim Werkzeug nennen; History-Eintrag mit Namen über `FilterEntryData` erwähnen
* [ ] `NegativeFilter` als Beispiel nennen

## Aufgabe 5: Verweise

* [ ] Regeln und Skills prüfen, die Kommandos nennen sollten; nötige Verweise ergänzen

## Aufgabe 6: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs und CHANGELOG auf Erwähnung der Kommandos prüfen
* [ ] Statusdatei: IP-11 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-11 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-11 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
