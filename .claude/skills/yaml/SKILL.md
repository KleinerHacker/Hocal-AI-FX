---
name: yaml
description: Rules for YAML files - every structure is mapped by data classes and described by a JSON Schema, never handled as a raw YAML tree. Load before a YAML file format, the data classes it is read into or written from, or its JSON Schema is created or changed, and before any code reads or writes YAML.
---

# YAML

## Data Classes

* EVERY YAML structure MUST be represented by data classes: the file, each of its mappings and each entry of its lists
* Reading and writing goes from and into these data classes directly, through Jackson
* FORBIDDEN in production code: handling a raw YAML structure
  * `JsonNode`, `ObjectNode`, `ArrayNode`, `readTree`, `valueToTree`, `treeToValue`
  * `Map<String, Any>` or `List<Any>` standing for a part of a document
  * an own class that looks a value up by its key and interprets it
* A `Map` is allowed only where the keys of the document are data, not names of fields (the language codes of
  `translations`), and its values are typed
* A special rule for a SINGLE VALUE is a `ValueDeserializer` of its field or type
  (`StrictTextDeserializer`, `NumberDeserializer`, `StrictInstantDeserializer`); it never interprets a structure

## Reading

* Classes are bound through `@JsonCreator` and an explicit `@JsonProperty` on every parameter; no Kotlin module of
  Jackson is used
* The package of the data classes is opened to `tools.jackson.databind` in `module-info.java`
* A file that is read tolerantly (settings, status) has data classes of their own for reading (`SettingsDocument`,
  `StatusDocument`): every field nullable and with a `LenientDeserializer` or `SectionDeserializer`; defaults and limits
  are applied when they are carried over into the data classes of the application
* A file that is taken completely or not at all (project templates) is read into its classes directly and checked while
  they are created

## JSON Schema

* EVERY YAML structure MUST have a JSON Schema (draft 2020-12) among the resources of its module, named
  `<name>.schema.json`
* The schema is changed in the SAME change set as the data classes, and the other way round
* A test MUST prove that the schema and the data classes name exactly the same keys on every level
  (`SchemaKeysTest`), and that the files the application writes or brings along pass the schema
* A new structure is added to that test in the same change set

## Exception

* Tests may read a document as a tree to validate it against its schema (`SchemaSupport`) or to compare two documents
