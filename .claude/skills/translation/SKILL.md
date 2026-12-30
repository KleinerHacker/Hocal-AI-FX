---
name: translation
description: Rules for the UI message bundles of app/ui - keys, languages, file format, and how every translation is made. Load whenever a message bundle key is added, renamed, removed or its English text changes, and before any translation content is written or reviewed.
---

# Translation

## Bundles

* The base bundle `app/ui/src/main/resources/messages/bundle.properties` is ENGLISH and is the single
  source of truth for all keys
* The following translations MUST be present, one file per language, next to the base bundle:
  * `bundle_de.properties` - German
* Adding, renaming or removing a key in the base bundle MUST be applied to EVERY translation in the same change; base
  bundle and translations carry exactly the same keys
* Every file MUST be UTF-8; `\uXXXX` escapes are FORBIDDEN
* MessageFormat placeholders (`{0}`, `{1}`, ...) MUST be kept identical to the base bundle and in the same logical
  position, including the doubled apostrophes of `''{0}''`
* Adding another language MUST be confirmed with the user first

## Who translates

* The `translator` agent MUST carry out every translation, for a new key, a changed English text or a review;
  translating inline in the main session is FORBIDDEN
  * The main session writes the English keys of the base bundle itself and hands the changed ones to the agent
* For each key the agent MUST be handed: the key name, the exact English text including any placeholders, and short
  context (which screen, dialog or control the text appears on)
* When the correct translation is ambiguous or depends on a product decision, the agent asks the main
  session instead of guessing, and the main session asks the user

## Translations outside of the message bundles

* The built-in project templates hold translations of their own: the `translations` blocks of the YAML files in
  `app/ui/src/main/resources/org/pcsoft/app/hocal/app/data/templates` (name and description of a template, names of
  its folders); the text outside of `translations` is the English original
  * The same rules apply; the agent is handed the file, the changed English texts and what they name
  * Every language of the bundles, a new one included, MUST be present in every built-in template, also where the text
    stays the same
  * Template files of users are not translated by the project

## Language quality

* Terminology MUST stay consistent across the whole German bundle: the same domain word (e.g. "Ordner",
  "Medium", "Projekt") is translated the same way everywhere
* Tone MUST match the existing bundle: direct, factual, no marketing language, addressing the user
  formally ("Sie") unless the existing bundle already established otherwise for that area
* A translation MUST fit the control it appears on at a glance - a button label or a menu item
  stays short; a message or a tooltip may be a full sentence
