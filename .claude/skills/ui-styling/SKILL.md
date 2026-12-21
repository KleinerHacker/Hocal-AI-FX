---
name: ui-styling
description: Rules for the Java FX UI module app/ui - MVVM FX architecture pattern, properties vs. bindings, and I18N resource bundles. Load before creating or changing anything under app/ui, any FXML, view model or message bundle.
---

# Architecture Pattern

* Always use MVVM based on MVVM FX framework

# Properties And Bindings

* A value that follows from other observables (an enabled state, a text built from input, a title built from the
  resource bundle) is a BINDING, never a read-only property that a listener or a method writes afterwards
  * The tools are `Bindings.isEmpty(list)`, `property.isNull`, `property.not()`, `Bindings.createStringBinding`,
    `Bindings.createBooleanBinding` and `observableValue.flatMap { }` / `map { }`
  * The view binds to it (`bind`); it does not copy the value with a listener
* A property stays a property only if it cannot be derived
  * A plain value written from outside (a text, a number, a flag), or a state that an action of the user or an
    operation sets, kept read-only from outside through a `ReadOnly...Wrapper`
* A listener whose only job is `other.set(f(this))` is the sign of a property that should be a binding

# I18N

* ALWAYS use I18N for UI

## Languages

* The base bundle `app/ui/src/main/resources/messages/bundle.properties` is ENGLISH and is the single
  source of truth for all keys
* The following translations MUST be present, one file per language, next to the base bundle:
  * `bundle_de.properties` - German
* Adding, renaming or removing a key in the base bundle MUST be applied to EVERY translation in the
  same change
  * FORBIDDEN: a translation carrying a key the base bundle does not have
  * FORBIDDEN: a translation missing a key of the base bundle
* Every file MUST be UTF-8; `\uXXXX` escapes are FORBIDDEN
* MessageFormat placeholders (`{0}`, `{1}`, ...) MUST be kept identical to the base bundle, including
  the doubled apostrophes of `''{0}''`
* Adding another language MUST be confirmed with the user first
