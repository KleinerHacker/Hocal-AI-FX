---
name: ui-styling
description: Look and feel of the Java FX UI module app/ui - what the user sees and reads, among it I18N of every text. Load before changing how something looks or what it says (FXML, stylesheet, message bundle). How the classes are built is in the `ui-architecture` skill.
---

# Look And Feel

* This skill describes how the user interface looks and reads; how its source code is divided is in `ui-architecture`
* Icons follow the `icons` skill, the frame of a window the `window` skill

# I18N

* EVERY text of the UI comes from the resource bundle `messages/bundle`: `%key` in the FXML, `@InjectResourceBundle` in the
  view model
* The keys, the languages and every translation follow the `translation` skill
