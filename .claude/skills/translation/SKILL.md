---
name: translation
description: Rules for translating the UI message bundles of app/ui. Load whenever a message bundle key is added, renamed, removed or its English text changes, and before any translation content is written or reviewed.
---

# Translation

* The structural rules for the bundles (file names, UTF-8, placeholder identity, key parity, confirmation of a new
  language) live in the `ui-styling` skill and stay binding here
* The `translator` agent MUST carry out every translation, for a new key, a changed English text or a review;
  translating inline in the main session is FORBIDDEN
  * The main session prepares the English base bundle keys itself (ordinary `app/ui` work under `ui-styling`),
    then hands the exact set of changed keys to the `translator` agent
* For each key the `translator` agent MUST be handed: the key name, the exact English text including any
  `MessageFormat` placeholders, and short context (which screen, dialog or control the text appears on) - a
  translation decided without context is not acceptable

## Translations outside of the message bundles

* The built-in project templates hold translations of their own: the `translations` blocks of the YAML files in
  `app/ui/src/main/resources/org/pcsoft/app/hocal/app/data/templates` (name and description of a template, names of
  its folders)
  * The text outside of `translations` is the English original
  * The `translator` agent MUST create and review these translations as well, under the same rules; it is handed the
    file, the changed English texts and what they name
  * Every language of the bundles MUST be present in every built-in template, also where the text stays the same
  * A new language of the application is added to these files too
  * Template files of users are not translated by the project

## Language quality

* Terminology MUST stay consistent across the whole German bundle: the same domain word (e.g. "Ordner",
  "Medium", "Projekt") is translated the same way everywhere
* Tone MUST match the existing bundle: direct, factual, no marketing language, addressing the user
  formally ("Sie") unless the existing bundle already established otherwise for that area
* A `MessageFormat` placeholder (`{0}`, `{1}`, ...) MUST stand in the same logical position it carries in
  English; its doubled apostrophes (`''{0}''`) MUST stay doubled
* A translation MUST fit the control it appears on at a glance - a button label or a menu item
  stays short; a message or a tooltip may be a full sentence
* When the correct translation is ambiguous or depends on a product decision, the `translator` agent asks the main
  session instead of guessing, and the main session asks the user
