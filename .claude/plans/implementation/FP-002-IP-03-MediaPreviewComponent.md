# FP-002 IP-03: Media Preview Component

## Aufgabe 1: Vorbereitung

* [ ] Skills `ui-styling`, `component`, `fx-component-lifecycle`, `icons`, `translation`, `testing` und `project-docs` laden
* [ ] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Prüfen, dass IP-01 abgeschlossen ist
* [ ] Agenten starten nur aus der Hauptsitzung, nie aus einem Agenten heraus

## Aufgabe 2: Erkundung

* [ ] Agent `component-explore` starten; Muster der Komponenten aus IP-02 verwenden, falls IP-02 schon fertig ist
* [ ] Festlegen: die Komponente erhält `ProjectMediaProperty?` über eine einzige Eigenschaft von außen
* [ ] Festlegen: Schnittstelle des Vorschau-Anbieters mit „behandle ich diese Endung“ und „erzeuge den Knoten“
* [ ] Festlegen, wo Anbieter registriert werden und in welcher Reihenfolge sie gefragt werden

## Aufgabe 3: Anbieter

* [ ] Schnittstelle `MediaPreviewProvider` im Paket `ui.component` anlegen, je Klasse eine Datei
* [ ] `ImageMediaPreviewProvider` anlegen: Endungen aus `ImageIO.getReaderFileSuffixes()`, Groß-/Kleinschreibung ignorieren
* [ ] `UnsupportedMediaPreviewProvider` als letzten Anbieter anlegen, er antwortet für alles
* [ ] Beide Anbieter zeigen nur ein Icon, es wird kein Medieninhalt gelesen
* [ ] Endung stammt aus dem letzten Eintrag des Verlaufs; ohne Verlauf gilt der Ersatzanbieter

## Aufgabe 4: Komponente

* [ ] Agent `component-creator` starten; nichts davon inline schreiben
* [ ] `MediaPreview`, `MediaPreviewView` und `MediaPreviewViewModel` im Paket `ui.component` anlegen
* [ ] FXML mit `fx:root` in dasselbe Ressourcenverzeichnis legen
* [ ] Eigenschaft `mediaProperty()` anbieten; ohne Medium bleibt die Vorschau leer
* [ ] Änderung des aktuellen Verlaufseintrags im Modell tauscht den Anbieter und das Icon

## Aufgabe 5: Icons und Texte

* [ ] Agent `icon-creator` starten: Icons `media-image@32.png` und `media-unsupported@32.png`
* [ ] Dark-Varianten nur bei Kontrastbedarf anlegen lassen
* [ ] Icons über `git add` aufnehmen und in `HocalIcons` registrieren
* [ ] I18N-Schlüssel für den Tooltip „Inhalt kann nicht angezeigt werden“ im Basispaket anlegen
* [ ] Agent `translator` für die neuen Schlüssel starten; nichts inline übersetzen

## Aufgabe 6: Tests

* [ ] Anbieterwahl: `png` und `jpg` gehören dem Bildanbieter, `PNG` ebenfalls
* [ ] Anbieterwahl: `mp4`, leere Endung und Medium ohne Verlauf gehören dem Ersatzanbieter
* [ ] Komponente am echten Knoten: Bild-Icon, Ersatz-Icon und Tooltip
* [ ] Änderung des Verlaufs im Modell ändert die Vorschau; Austausch des Mediums ebenso
* [ ] Weiterer Anbieter lässt sich ohne Änderung der Komponente hinzufügen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch
* [ ] Demo `MediaPreviewDemo` im Source Set `demo` anlegen, Start mit `runDemo -Pdemo=MediaPreview`; Abschnitt Demo des Skills `component`

## Aufgabe 7: Dokumentation, Build und Abschluss

* [ ] Skill `project-docs` anwenden; README, MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `:app:hocal-ui:build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-03 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
