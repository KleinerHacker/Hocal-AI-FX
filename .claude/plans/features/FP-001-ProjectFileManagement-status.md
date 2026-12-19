# Feature Status: Project File Management

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | YAML Structure And JSON Schema | COMPLETED |
| IP-02 | Kotlin Data Classes And Codec | COMPLETED |
| IP-03 | Project File Storage And Crypto | NOT_STARTED |
| IP-04 | FX Property Models | NOT_STARTED |

## Overall Progress

50%

## Notes

IP-01 abgeschlossen: YAML-Struktur, JSON Schema, Beispieldateien und `ProjectSchemaTest` stehen; Build und Lizenzen
geprüft. IP-02 abgeschlossen: Datenklassen, Änderungstypen, YAML-Codec (`@JsonCreator`-Bindung statt reiner Setter,
eigener Deserialisierer für `Instant`) und alle Tests stehen; Build inklusive `koverVerify` grün.

Nachtrag zu IP-01 und IP-02: Die Hülle `root` ist aus Schema, Beispieldateien und Modell entfernt. `project.yaml`
trägt `folders` und `media` jetzt direkt neben `info`, `Project` ist selbst die Baumwurzel. Damit entfallen
`ProjectRootSerializer`, `ProjectRootDeserializer` und `ProjectFormat.NIL_ID`; Jackson bindet `Project` ohne
Sonderbehandlung. Gemeinsam ist beiden das versiegelte Interface `ProjectContainer` (`folders`, `media`),
implementiert nur von `Project` und `ProjectFolder`, so dass ein `when` darüber erschöpfend ist und kein
Verbraucher den Wurzelfall vergessen kann; für Jackson ist es unsichtbar, da immer konkret gebunden wird.
IP-03 und IP-04 sind als nächstes dran, beide hängen nur von IP-02 ab.
