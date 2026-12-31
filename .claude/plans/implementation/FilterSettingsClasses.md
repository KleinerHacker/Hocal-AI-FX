# Plan: FilterSettingsClasses

## 1. Data Classes (`lib/model`)

- [ ] Versiegelte Schnittstelle `FilterSettings` mit `filterId` im Paket `history`
- [ ] JEDER Filter hat eine eigene Einstellungsklasse, auch ein Filter ohne Einstellungen
- [ ] `NegativeFilterSettings` als leeres `data object`
- [ ] `BlackWhiteFilterSettings` mit Schwellwert, Invertieren, heller und dunkler Farbe
- [ ] Standardwerte und Prüfungen (Schwellwert 0–1, Farbe `#RRGGBB`) in der Data Class
- [ ] `FilterEntryData(settings: FilterSettings)`; `filterId` wird daraus abgeleitet

## 2. Projektdatei

- [ ] `filterId` bleibt; `settings` enthält die typisierten Felder der Data Class
- [ ] Leere Einstellungen werden nicht geschrieben; beim Lesen entsteht das leere Objekt
- [ ] Bestehende Einträge des Negativfilters ohne `settings` bleiben lesbar
- [ ] Schwellwert als Zahl, Invertieren als Wahrheitswert; falsche Typen werden abgelehnt
- [ ] Unbekannte `filterId` ist ein Lesefehler, wie heute ein unbekannter `type`
- [ ] `manifest.schema.json` je Filter anpassen, gültige und ungültige Beispiele ergänzen
- [ ] `docs/docs/project-file.md` anpassen

## 3. Filter (`app/ui`)

- [ ] `ImageFilter` über seine Data Class typisieren, `defaultSettings` ergänzen
- [ ] `cpuKernel`, `gpuKernel`, `FilterRuntime` und Executor nutzen die Data Class statt `Map`
- [ ] Bisherige UI-Schnittstelle `FilterSettings` in `FilterSettingsControls` umbenennen
- [ ] `BlackWhiteSettings`, Filterfenster und Beispielbilder anpassen

## 4. Tests

- [ ] `lib/model`: Hin- und Rückweg, fehlerhafte Werte, Schema
- [ ] `lib/fx-model`: Testdaten auf die Data Classes umstellen
- [ ] `app/ui`: Filter-, Laufzeit- und Fenstertests anpassen

## 5. Definition festhalten

- [ ] Skill `gpu`: Regel „JEDER Filter hat eine unveränderliche Einstellungsklasse in `lib/model`“
- [ ] Skill `gpu`: Regel „Ohne Einstellungen ist es ein leeres `data object`, nie `null`“
- [ ] Skill `gpu`: Kernel erhalten diese Data Class, nie eine `Map`
- [ ] Skill `gpu`: Untertyp registrieren, Schema und Lese-Schreib-Test sind je Filter Pflicht
- [ ] `image-filter.md` auf dieselbe Regel anpassen und auf den Skill verweisen
- [ ] `FP-005` auf den gebauten Stand korrigieren

## 6. Abschluss

- [ ] Plan nach `.claude/plans/implementation/FilterSettingsClasses.md` übernehmen und committen
- [ ] Auf den Branch von PR #64 pushen, gebaut wird nur auf GitHub
- [ ] CI beobachten und Fehler beheben, bis sie grün ist
- [ ] Plandatei mit `git rm` entfernen
