# FP-001 IP-03: Project File Storage And Crypto

## Aufgabe 1: Vorbereitung

* [ ] Skills `testing`, `ci-pipeline`, `project-docs` und `fx-model` laden
* [ ] Status von IP-03 in der Statusdatei des Feature Plans auf `IN_PROGRESS` setzen
* [ ] Der Teil `lib/crypto` (Aufgaben 2 bis 5) darf vor Abschluss von IP-02 beginnen
* [ ] Prüfen, ob das Header-Ergebnisobjekt nach Skill `fx-model` ein Gegenstück braucht; Annahme: nein, Ergebnis des Speichers

## Aufgabe 2: Modul `lib/crypto`

* [ ] `include(":lib:crypto")` mit Projektnamen `hocal-crypto` in `settings.gradle.kts` eintragen
* [ ] `lib/crypto/build.gradle.kts` nach dem Muster von `lib/model` anlegen, Tests auf dem Klassenpfad
* [ ] `module-info.java` mit dem Modul `org.pcsoft.app.hocal.crypto` anlegen; keine Abhängigkeit zu anderen Modulen
* [ ] Paket `org.pcsoft.app.hocal.crypto` exportieren
* [ ] Prüfen, dass Lizenz-, Dokka- und Kover-Plugins aus dem Wurzel-Build greifen

## Aufgabe 3: Parameter und Schlüsselableitung

* [ ] `CryptoParameters` anlegen: Ableitungs-ID, Iterationen, Salt, Basis-IV, Blockgröße, Prüfwert
* [ ] Festes Binärformat des Parameterblocks mit Lesen und Schreiben festlegen
* [ ] `KeyDerivation` anlegen: PBKDF2-HMAC-SHA256, mindestens 600.000 Iterationen, Iterationen aus dem Header
* [ ] Prüfwert aus dem abgeleiteten Schlüssel bilden, der ein falsches Passwort vor dem ersten Block erkennt
* [ ] Salt und Basis-IV mit `SecureRandom` erzeugen, austauschbar für Tests
* [ ] Passwort als `CharArray` annehmen und nach Gebrauch überschreiben
* [ ] Typisierte Fehler anlegen: falsches Passwort, manipuliert, nicht unterstützte Parameter

## Aufgabe 4: Blockchiffre

* [ ] `BlockEncryptingOutputStream` anlegen: Blöcke zu 64 KiB, AES-256-GCM, eigener Tag je Block
* [ ] Block-IV aus Basis-IV und Blockzähler bilden
* [ ] Zusätzliche authentifizierte Daten: kompletter Klartext-Header und Kennzeichen des letzten Blocks
* [ ] `BlockDecryptingInputStream` anlegen: prüft jeden Block, bevor seine Daten ausgegeben werden
* [ ] Abgeschnittene Datei, vertauschte Blöcke und veränderter Header werden erkannt
* [ ] Der umschlossene Strom wird nicht geschlossen
* [ ] Leerer Inhalt und Inhalt in genauem Vielfachen der Blockgröße funktionieren

## Aufgabe 5: Tests von `lib/crypto`

* [ ] Entwicklertests für Rundlauf, falsches Passwort, geänderte Bytes, abgeschnittene Daten und vertauschte Blöcke
* [ ] Entwicklertests für leeren Inhalt, Blockgrenzen, Prüfwert und Überschreiben des Passworts
* [ ] Regressionstest `BlockCipherRT` mit festem Schlüssel, Salt und IV gegen eine abgelegte Referenzdatei
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 6: Header und öffentliche Fehler

* [ ] `lib/model` bindet `hocal-crypto` ein; Paket `org.pcsoft.app.hocal.model.storage` anlegen
* [ ] `ProjectFileHeader` (Version, verschlüsselt) als unveränderliches Ergebnisobjekt im Paket `storage` anlegen
* [ ] Typisierte Fehler anlegen: ungültig, beschädigt, neuere Version, Passwort nötig, falsches Passwort, manipuliert
* [ ] Paket `storage.internal` anlegen
* [ ] Header lesen und schreiben: Magic `HOCALPRJ`, Version `1`, Modus, bei Verschlüsselung der Parameterblock
* [ ] Header bleibt immer unverschlüsselt; die Header-Bytes werden den Blöcken als authentifizierte Daten übergeben
* [ ] `readHeader(Path)` liest nur den Header und braucht kein Passwort
* [ ] Fehler von `lib/crypto` auf die Fehler des Speichers abbilden

## Aufgabe 7: Validierung, Limits und Media Store

* [ ] `ProjectValidator` anlegen: UUIDs im ganzen Projekt eindeutig; die Wurzel ist `Project` und trägt keine UUID
* [ ] Validierung: Namensregeln, Namen unter einem Ordner ohne Beachtung der Groß-/Kleinschreibung eindeutig
* [ ] Validierung: Verlauf 1 bis 1000, Endungsregel, erster Eintrag ist `original`
* [ ] `StorageLimits` anlegen: Zahl der Einträge, Größe des YAML, Größe eines Eintrags
* [ ] Schnittstelle `MediaStore` anlegen: Inhalt je Verlaufs-UUID lesen, schreiben, prüfen, Größe, entfernen, leeren
* [ ] `DirectoryMediaStore` für einen temporären Ordner und `MemoryMediaStore` für Tests anlegen
* [ ] Die Beispiele aus `semantic/` (IP-01) werden vom Validator abgelehnt

## Aufgabe 8: ZIP-Writer

* [ ] `ProjectFileWriter` anlegen: Projekt, Media Store und optionales Passwort annehmen
* [ ] Zuerst validieren, ungültige Projekte werden nie geschrieben
* [ ] Header schreiben, danach bei Bedarf den verschlüsselnden Strom vorschalten
* [ ] `project.yaml` als erster Eintrag, komprimiert, über den Codec aus IP-02
* [ ] ZIP-Pfade aus dem Baum berechnen; Verzeichniseinträge `<uuid>/` schreiben
* [ ] Medien unkomprimiert als `<uuid>.<extension>` schreiben; Größe und CRC vorab aus dem Media Store bestimmen
* [ ] Feste Zeitstempel der Einträge verwenden
* [ ] Speichern in eine temporäre Datei und atomarer Austausch; ein Fehler lässt die alte Datei unberührt
* [ ] Strom-Variante schließt ihren Strom nicht

## Aufgabe 9: ZIP-Reader

* [ ] `ProjectFileReader` anlegen: Pfad oder Strom, optionales Passwort und Media Store annehmen
* [ ] Header prüfen: Magic, neuere Version und fehlendes Passwort werden abgelehnt
* [ ] Entschlüsselnden Strom vorschalten und den ZIP-Strom sequentiell lesen
* [ ] Erster Eintrag muss `project.yaml` sein; Eintragsnamen gegen Zip-Slip und `StorageLimits` prüfen
* [ ] YAML über den Codec lesen und mit `ProjectValidator` prüfen
* [ ] Jeden Medieneintrag mit dem aus dem Baum berechneten Pfad vergleichen und in den Media Store schreiben
* [ ] Nach dem ZIP den Reststrom verbrauchen und den letzten Block prüfen
* [ ] Fehlenden Inhalt eines Verlaufseintrags und unbekannte Einträge als ungültig ablehnen
* [ ] Bei einem Fehler den bereits geschriebenen Inhalt aus dem Media Store entfernen

## Aufgabe 10: Moduldeskriptor

* [ ] `lib/model/build.gradle.kts`: `implementation(project(":lib:hocal-crypto"))` ergänzen
* [ ] `module-info.java` von `lib/model`: `requires org.pcsoft.app.hocal.crypto` ergänzen
* [ ] Paket `storage` öffentlich exportieren
* [ ] Paket `storage.internal` nur an `org.pcsoft.app.hocal.fx.model` exportieren (qualifizierter Export)
* [ ] `ModuleEncapsulationTest` anlegen, der den Deskriptor liest und beide Exports prüft

## Aufgabe 11: Tests von `lib/model`

* [ ] Entwicklertests für Header, Validator, Limits und beide Media Stores
* [ ] Entwicklertests für Writer: Struktur der ZIP-Pfade, Reihenfolge, unkomprimierte Medien, atomares Speichern
* [ ] Entwicklertests für Reader: jeder Ablehnungsfall der Aufgabe 9, Passwortfälle, Zip-Slip
* [ ] Entwicklertests für manipulierte, abgeschnittene und vertauschte verschlüsselte Dateien
* [ ] Regressionstest `ProjectFileRT`: abgelegte unverschlüsselte und verschlüsselte `.hai`-Datei lesen und gegen das erwartete Projekt vergleichen
* [ ] Regressionstest: unverschlüsselte Ausgabe mit festen Zeitstempeln gegen die abgelegte Datei Byte für Byte vergleichen
* [ ] Jede Testmethode mit ausführlichem KDoc versehen, Testdaten in Englisch

## Aufgabe 12: Pipeline, Dokumentation, Build und Abschluss

* [ ] Skill `ci-pipeline` anwenden: Pipeline auf das neue Modul `lib/crypto` prüfen und bei Bedarf anpassen
* [ ] Skill `project-docs` anwenden; README (Funktionsliste, Modulstruktur), MkDocs, KDoc und CHANGELOG prüfen
* [ ] Build über einen Agenten mit dem voll qualifizierten Gradle-Ziel `build` ausführen
* [ ] Fehler beheben und das Ergebnis des Builds melden
* [ ] Statusdatei: IP-03 auf `COMPLETED`, Fortschritt und Gesamtstatus neu berechnen
* [ ] Feature Plan abhaken: Tabelle in Abschnitt 6, Überschrift in Abschnitt 7, Abhängigkeitsgraph in Abschnitt 8
* [ ] Abweichungen vom Plan im Abschnitt von IP-03 des Feature Plans vermerken
* [ ] Diese Plandatei mit `git rm` entfernen
* [ ] Ist IP-03 der letzte Plan: Feature Completion nach `.claude/commands/feature-plan.md` im selben Change Set ausführen
