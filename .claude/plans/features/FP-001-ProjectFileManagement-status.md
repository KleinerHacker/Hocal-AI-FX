# Feature Status: Project File Management

Status: IN_PROGRESS

## Implementation Plans

| ID | Implementation Plan | Status |
|----|---------------------|--------|
| IP-01 | YAML Structure And JSON Schema | COMPLETED |
| IP-02 | Kotlin Data Classes And Codec | COMPLETED |
| IP-03 | Project File Storage And Crypto | COMPLETED |
| IP-04 | FX Property Models | NOT_STARTED |

## Overall Progress

75%

## Notes

IP-01 abgeschlossen: YAML-Struktur, JSON Schema, Beispieldateien und `ManifestSchemaTest` stehen; Build und Lizenzen
geprüft. IP-02 abgeschlossen: Datenklassen, Änderungstypen, YAML-Codec (`@JsonCreator`-Bindung statt reiner Setter,
eigener Deserialisierer für `Instant`) und alle Tests stehen; Build inklusive `koverVerify` grün.

Nachtrag zu IP-01 und IP-02: Die Hülle `root` ist aus Schema, Beispieldateien und Modell entfernt. `manifest.yaml`
trägt `folders` und `media` jetzt direkt neben `info`, `Project` ist selbst die Baumwurzel. Damit entfallen
`ProjectRootSerializer`, `ProjectRootDeserializer` und `ProjectFileFormat.NIL_ID`; Jackson bindet `Project` ohne
Sonderbehandlung. Gemeinsam ist beiden das versiegelte Interface `ProjectContainer` (`folders`, `media`),
implementiert nur von `Project` und `ProjectFolder`, so dass ein `when` darüber erschöpfend ist und kein
Verbraucher den Wurzelfall vergessen kann; für Jackson ist es unsichtbar, da immer konkret gebunden wird.
IP-03 und IP-04 sind als nächstes dran, beide hängen nur von IP-02 ab.

IP-03 abgeschlossen: Modul `lib/crypto`, Header, ZIP-Writer und -Reader, Validierung, Limits und der
verschlüsselte Media Store stehen; Build inklusive `koverVerify` und Lizenzprüfung grün. Offen ist nur IP-04.

Nachtrag zu IP-03: Der Header enthält zusätzlich den SHA-512-Hash des Inhalts zur Erkennung von Schäden.
