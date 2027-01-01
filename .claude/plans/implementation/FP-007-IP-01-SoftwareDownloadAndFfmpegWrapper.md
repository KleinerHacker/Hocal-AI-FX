# FP-007 IP-01: Software Download And FFmpeg Wrapper

## Aufgabe 1: Vorbereitung

* [ ] Skills `startup`, `ui-architecture`, `ui-styling`, `translation`, `testing`, `ci-pipeline`, `project-docs` laden
* [ ] Status von IP-01 und Gesamtstatus in der Statusdatei auf `IN_PROGRESS` setzen
* [ ] Agenten nur aus der Hauptsitzung starten

## Aufgabe 2: Freigaben durch den Nutzer

* [ ] Nutzer um Freigabe bitten, den Jaffree-Quellcode vollständig auf native Bindungen zu prüfen
* [ ] Lizenzen von Jaffree und `nanojson` prüfen und dem Nutzer nennen
* [ ] Nutzer bitten, fehlende Lizenzen in der Liste der erlaubten Lizenzen zu ergänzen
* [ ] Nutzer bitten, Doku-Links für Jaffree und FFmpeg in `external-docs.md` freizugeben
* [ ] Abhängigkeit Jaffree erst nach diesen Punkten eintragen

## Aufgabe 3: Neues Modul `lib/apps`

* [ ] Modul `lib/apps` anlegen: JAR `hocal-apps`, Modul `org.pcsoft.app.hocal.apps`, ohne JavaFX
* [ ] `ExternalApp` beschreibt Ordnername, Version, je Plattform Adresse, SHA-256, Archivart, Programme, Funktionsprüfung
* [ ] `InstallDirectory` liefert den Ordner über `libs`, per System-Property ersetzbar
* [ ] Prüfung: Versionsmarke passt, Programme vorhanden, Probeaufruf endet mit Erfolg innerhalb einer Zeitgrenze
* [ ] Download per `java.net.http` mit Weiterleitungen, Zeitgrenzen und gemessenem Fortschritt
* [ ] SHA-256 vor dem Entpacken prüfen, bei Abweichung alles verwerfen
* [ ] ZIP mit dem JDK entpacken, `tar.xz` mit `tar` des Systems, keine Pfade außerhalb
* [ ] In Zwischenordner entpacken, dann tauschen; Reste abgebrochener Läufe löschen
* [ ] Nicht unterstützte Plattform und schreibgeschütztes Verzeichnis als eigene Ergebnisse melden

## Aufgabe 4: FFmpeg-Definition

* [ ] Monats-Build eines Release-Zweigs der LGPL-Variante von BtbN für Linux x64 und Windows x64 wählen
* [ ] Adressen und Prüfsummen beider Archive festschreiben, Programme `ffmpeg` und `ffprobe`
* [ ] Prüfen, dass der Build den Encoder `libwebp_anim` enthält

## Aufgabe 5: Neues Modul `lib/video`

* [ ] Modul `lib/video` anlegen: JAR `hocal-video`, Modul `org.pcsoft.app.hocal.video`, ohne JavaFX
* [ ] `VideoTools` erhält das FFmpeg-Verzeichnis und ist der einzige Zugang zu Jaffree
* [ ] `probe(Datei)` liefert Auflösung, Dauer, Bildrate, Tonspur und Art der Bildspur als eigene Typen
* [ ] Fehler von FFmpeg als eigene Ausnahme mit Ausgabe des Prozesses melden
* [ ] Kein Jaffree-Typ in der öffentlichen Schnittstelle

## Aufgabe 6: Start und Oberfläche

* [ ] Schritt `PrepareExternalAppsStep` arbeitet die Liste aller Programme ab und wirft nie
* [ ] Splash zeigt je Programm Prüfen, Herunterladen mit Fortschritt und Entpacken
* [ ] Schritt übergibt Zustand und Verzeichnisse als einen eigenen Typ in den `StartupContext`
* [ ] `Startup.steps` und Listentest in `StartupTest` ergänzen
* [ ] Statusleiste des Hauptfensters zeigt Warnung mit Tooltip, wenn Videofunktionen fehlen
* [ ] Englische Schlüssel anlegen, Deutsch ausschließlich per `translator`-Agent

## Aufgabe 7: Build und Pipeline

* [ ] Module in `settings.gradle.kts`, Dokka-Aggregation und Modulbeschreibungen eintragen
* [ ] `jlink` und `packageDist` mit Jaffree und `java.net.http` prüfen
* [ ] Pipeline lädt das festgelegte FFmpeg mit Cache für Tests und Screenshots
* [ ] Architekturregel um `lib/apps` und `lib/video` ergänzen

## Aufgabe 8: Tests

* [ ] Installation gegen lokalen Testserver: frisch, aktuell, veraltet, defekt, Abbruch, falsche Prüfsumme
* [ ] Entpacken beider Archivarten, auch mit Pfad außerhalb des Zielordners
* [ ] Startschritt ohne Netz und mit schreibgeschütztem Verzeichnis: Anwendung startet mit Warnung
* [ ] `probe` mit echtem FFmpeg; ohne FFmpeg werden diese Tests übersprungen
* [ ] Anwendungstests, Demos und Screenshots laden nie aus dem Netz
* [ ] Statusleiste zeigt Warnung nur bei fehlendem FFmpeg
* [ ] Jede Testmethode mit ausführlichem KDoc, Testdaten in Englisch

## Aufgabe 9: Dokumentation und Build

* [ ] README, MkDocs, KDoc prüfen; CHANGELOG-Eintrag ergänzen
* [ ] Screenshot der Statusleiste mit Warnung in der Tour ergänzen
* [ ] Build über einen Agenten: `:lib:apps:build`, `:lib:video:build`, `:app:hocal-ui:build`
* [ ] Fehler beheben und Ergebnis melden

## Aufgabe 10: Abschluss

* [ ] Statusdatei: IP-01 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Graph in Abschnitt 8
* [ ] Abweichungen im Abschnitt von IP-01 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Commit und Push auf den Branch des Features
