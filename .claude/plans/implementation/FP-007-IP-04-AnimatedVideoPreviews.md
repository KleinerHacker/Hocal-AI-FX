# FP-007 IP-04: Animated Video Previews

## Aufgabe 1: Vorbereitung

* [x] Skills `features`, `component`, `fx-component-lifecycle`, `window`, `yaml`, `ui-architecture` laden
* [x] Skills `ui-styling`, `ui-tooling`, `translation`, `testing`, `ci-pipeline`, `project-docs` laden
* [x] Prüfen, dass IP-03 abgeschlossen ist
* [x] Status von IP-04 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: WebP-Bibliothek

* [x] Nutzer um Freigabe für `imageio-webp` von TwelveMonkeys und den Doku-Link bitten
* [x] Nutzer bitten, BSD-3-Clause in den erlaubten Lizenzen zu ergänzen
* [x] Vorab prüfen: alle Bilder der erzeugten Dateien lesbar, Teilbilder richtig zusammengesetzt
* [x] Scheitert die Prüfung, Alternativen dem Nutzer vorlegen
* [x] Nur aus dem Speicher lesen, über `MemoryCacheImageInputStream`
* [x] `jlink` und Modulbeschreibung mit der Bibliothek prüfen

## Aufgabe 3: Einstellungen

* [x] `appearance.galleryVideoPreview` und `appearance.historyVideoPreview`: `never`, `hover`, `always`
* [x] Standard beider Einstellungen ist `hover`
* [x] Datenklassen, tolerantes Lesen und JSON-Schema ergänzen
* [x] Einstellungsfenster: zwei Auswahllisten auf der Seite „Darstellung“
* [x] Englische Schlüssel anlegen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 4: Anzeige

* [x] `VideoThumbnailRenderer` liefert ein Bild mit schaltbarer Animation
* [x] In Ruhe nur das erste Bild dekodieren, weitere erst beim Animieren
* [x] `EntryThumbnail` erhält Modus und Maus-darüber-Zustand als Eigenschaften
* [x] Endlosschleife mit der festen Bildrate der Erzeugung
* [x] Außerhalb des Bildschirms keine Animation, dekodierte Bilder freigeben

## Aufgabe 5: Verdrahtung

* [x] Galerie gibt `galleryVideoPreview` und Maus über der Kachel weiter
* [x] Verlaufsliste gibt `historyVideoPreview` und Maus über der Zeile weiter
* [x] Geänderte Einstellung wirkt sofort in Hauptfenster und offenen Editorfenstern
* [x] Bilder verhalten sich unverändert, Vergrößern beim Überfahren bleibt

## Aufgabe 6: Tests

* [x] Je Modus: Ruhebild, Animation beim Überfahren, dauerhafte Animation, Rückkehr zum ersten Bild
* [x] Galerie und Verlauf folgen jeweils nur ihrer Einstellung
* [x] Einstellungsfenster: beide Richtungen, OK und Abbrechen
* [x] Fehlende, falsche und unbekannte Werte in `settings.yaml` ergeben `hover`
* [x] Nicht lesbares WebP zeigt das Video-Icon
* [x] Keine Animation außerhalb des Bildschirms

## Aufgabe 7: Dokumentation und Build

* [x] README, MkDocs, KDoc, CHANGELOG ergänzen
* [x] Beschreibung von FP-004 um die beiden Einstellungen ergänzen
* [x] Screenshot-Tour: Galerie mit Video und geänderte Einstellungsseite
* [ ] Build über einen Agenten: alle geänderten Module und `:app:hocal-ui:build`

## Aufgabe 8: Abschluss

* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
