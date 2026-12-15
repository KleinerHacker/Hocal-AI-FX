# FP-007-IP-03: Sende-Taste und Prompt-Absenden

## Voraussetzungen

* IP-02, FP-003 IP-04, FP-010 IP-01

## Aufgabe 1: Vorbereitung

* [ ] Skills `component`, `ui-styling`, `fx-component-lifecycle`, `icons` und `translation` laden
* [ ] Agent `component-explore` verwenden

## Aufgabe 2: Sende-Taste

* [ ] Sende-Taste und Icon `send` bestehen seit FP-002; Handler in beiden Hauptansichten anbinden, Tastenkürzel `Ctrl+Enter` ergänzen
* [ ] Aktivierung: nicht leerer Prompt, gewählte Referenz, geöffnetes Projekt, alle Modelle des Flows installiert, die Modelle von Optimierung und Upscaling nur bei eingeschaltetem Schalter
* [ ] Installiert-Prüfung aus FP-010 IP-01 nutzen, Hinweis nennt das fehlende Modell
* [ ] Sperre nicht während laufender Aufträge, Senden bleibt möglich

## Aufgabe 3: Parameterbereich

* [ ] Parameter der Modelle des Flows nach Stufen gruppiert anzeigen, Voreinstellungen des Flow-Schritts als Vorgabe
* [ ] Eingabe nach Typ: Text, Zahl oder Schieberegler, Auswahlliste, Schalter
* [ ] `editable` als Eingabe, `read-only` deaktiviert, `constant` nicht angezeigt
* [ ] Seed als Zahl mit Schalter „zufällig“, standardmäßig an
* [ ] Schalter „Prompt optimieren“ (beide Ansichten) und „Hochskalieren“ (Bild-Ansicht), standardmäßig an, deaktiviert mit Hinweis ohne Modell vom Typ `text` bzw. `upscale`; aus überspringt die Stufe

## Aufgabe 4: Absenden

* [ ] Daten sammeln: Prompt, Flow des Medientyps der Ansicht, Seed, Parameterwerte, Stellung der beiden Schalter
* [ ] Daten an den `GenerationService` übergeben, Textbox bleibt gefüllt
* [ ] Fehlerdialoge: Dienst nicht verfügbar, Workflow abgelehnt, keine Verbindung
* [ ] Bilder der Galerie werden nicht gesendet, die Taste `+` ist durch FP-003 IP-04 ausgeblendet

## Aufgabe 5: Texte, Tests und Doku

* [ ] Nachrichtenschlüssel anlegen, Übersetzung nur über den Agenten `translator`
* [ ] Tests: Aktivierungsregeln, Datensammlung, Parameterbereich, Tastenkürzel, Fehlerdialog
* [ ] KDoc und README prüfen

## Abschluss

* [ ] Gradle `build` über einen Agenten mit vollem Pfad ausführen
* [ ] Skill `project-docs`: README, MkDocs, KDoc prüfen, CHANGELOG nur bei sichtbarer Änderung
* [ ] Plan-Datei mit `git rm` entfernen, Feature-Plan und Feature-Status im selben Änderungssatz abhaken
