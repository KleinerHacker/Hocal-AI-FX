# FP-001 Umsetzungspläne: Project File Management

## Feature Plan

* Name: Project File Management
* Pfad: `.claude/plans/features/FP-001-ProjectFileManagement.md`
* Status: `.claude/plans/features/FP-001-ProjectFileManagement-status.md`

## Pläne

* IP-01 - YAML Structure And JSON Schema - `FP-001-IP-01-YamlStructureAndJsonSchema.md`
* IP-02 - Kotlin Data Classes And Codec - `FP-001-IP-02-KotlinDataClassesAndCodec.md`
* IP-03 - Project File Storage And Crypto - `FP-001-IP-03-ProjectFileStorageAndCrypto.md`
* IP-04 - FX Property Models - `FP-001-IP-04-FxPropertyModels.md`

## Reihenfolge

* 1. IP-01 - Voraussetzung: keine
* 2. IP-02 - Voraussetzung: IP-01
* 3. IP-03 - Voraussetzung: IP-02; der Teil `lib/crypto` hat keine Voraussetzung und kann früher beginnen
* 3. IP-04 - Voraussetzung: IP-02; läuft parallel zu IP-03
* Der Plan, der als letzter fertig wird, führt die Feature Completion aus
