# FP-007 IP-04: Animated Video Previews

## Aufgabe 1: Vorbereitung

* [ ] Skills `features`, `component`, `fx-component-lifecycle`, `window`, `yaml`, `ui-architecture` laden
* [ ] Skills `ui-styling`, `ui-tooling`, `translation`, `testing`, `ci-pipeline`, `project-docs` laden
* [ ] Prüfen, dass IP-03 abgeschlossen ist
* [ ] Status von IP-04 in der Statusdatei auf `IN_PROGRESS` setzen

## Aufgabe 2: WebP-Bibliothek

* [ ] Nutzer um Freigabe für `imageio-webp` von TwelveMonkeys und den Doku-Link bitten
* [ ] Nutzer bitten, BSD-3-Clause in den erlaubten Lizenzen zu ergänzen
* [ ] Vorab prüfen: alle Bilder der erzeugten Dateien lesbar, Teilbilder richtig zusammengesetzt
* [ ] Scheitert die Prüfung, Alternativen dem Nutzer vorlegen
* [ ] Nur aus dem Speicher lesen, über `MemoryCacheImageInputStream`
* [ ] `jlink` und Modulbeschreibung mit der Bibliothek prüfen

## Aufgabe 3: Einstellungen

* [ ] `appearance.galleryVideoPreview` und `appearance.historyVideoPreview`: `never`, `hover`, `always`
* [ ] Standard beider Einstellungen ist `hover`
* [ ] Datenklassen, tolerantes Lesen und JSON-Schema ergänzen
* [ ] Einstellungsfenster: zwei Auswahllisten auf der Seite „Darstellung“
* [ ] Englische Schlüssel anlegen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 4: Anzeige

* [ ] `VideoThumbnailRenderer` liefert ein Bild mit schaltbarer Animation
* [ ] In Ruhe nur das erste Bild dekodieren, weitere erst beim Animieren
* [ ] `EntryThumbnail` erhält Modus und Maus-darüber-Zustand als Eigenschaften
* [ ] Endlosschleife mit der festen Bildrate der Erzeugung
* [ ] Außerhalb des Bildschirms keine Animation, dekodierte Bilder freigeben

## Aufgabe 5: Verdrahtung

* [ ] Galerie gibt `galleryVideoPreview` und Maus über der Kachel weiter
* [ ] Verlaufsliste gibt `historyVideoPreview` und Maus über der Zeile weiter
* [ ] Geänderte Einstellung wirkt sofort in Hauptfenster und offenen Editorfenstern
* [ ] Bilder verhalten sich unverändert, Vergrößern beim Überfahren bleibt

## Aufgabe 6: Tests

* [ ] Je Modus: Ruhebild, Animation beim Überfahren, dauerhafte Animation, Rückkehr zum ersten Bild
* [ ] Galerie und Verlauf folgen jeweils nur ihrer Einstellung
* [ ] Einstellungsfenster: beide Richtungen, OK und Abbrechen
* [ ] Fehlende, falsche und unbekannte Werte in `settings.yaml` ergeben `hover`
* [ ] Nicht lesbares WebP zeigt das Video-Icon
* [ ] Keine Animation außerhalb des Bildschirms

## Aufgabe 7: Dokumentation und Build

* [ ] README, MkDocs, KDoc, CHANGELOG ergänzen
* [ ] Beschreibung von FP-004 um die beiden Einstellungen ergänzen
* [ ] Screenshot-Tour: Galerie mit Video und geänderte Einstellungsseite
* [ ] Build über einen Agenten: alle geänderten Module und `:app:hocal-ui:build`

## Aufgabe 8: Abschluss

* [ ] Statusdatei: IP-04 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-04 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
