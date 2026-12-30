---
name: fx-model
description: Mirroring rule between the plain model POJOs in lib/model and their Java FX models in lib/fx-model - holder vs. fixed wrapper, nested change propagation, templates, mandatory tests. Load before a POJO under lib/model is added, renamed, removed or changed in its fields, before an FX model is created or changed, and whenever a POJO has no counterpart in lib/fx-model yet.
---

# FX Model

## Template

* A simplified template of the pattern is bundled with this skill under `templates/`
  * `TemplatePojo.kt` - the plain objects, including a shared sealed interface
  * `TemplateProperty.kt` - the holder of the root object
  * `TemplatePartModel.kt` - a nested model with one field of every kind
  * `TemplateContainerModel.kt` - the model of a shared type
  * `TemplatePartModelTest.kt`, `ChangeRecorder.kt` - the tests of a model and their helper
* Their design and architecture MUST be adopted; names and content are replaced for the new model
* The templates omit the license header; every real source file carries it, and every public member and
  test method is documented

## Mirroring Rule

* EVERY POJO in module `hocal-model` (`lib/model`) MUST have a counterpart in module
  `hocal-fx-model` (`lib/fx-model`)
  * The counterpart is built on Java FX properties and wraps the POJO - it MUST NOT copy its data
  * The POJO stays the single source of truth, the FX model is only the property view on it
* Enums, value objects without fields and pure marker types need NO counterpart
* Immutable value objects need NO counterpart either: every field is `val`, and the object is replaced as a whole and
  never changed (the kinds of `HistoryEntryData`, e.g. `CropEntryData`); the model of the owner keeps it in a
  `reference` field
* Adding, renaming, removing or re-typing a field of a POJO REQUIRES the same change in its FX model
  in the SAME change set

## Holder And Model

* There are exactly two kinds of counterpart, told apart by their name
  * `<PojoName>Property` - the HOLDER of the root object; a real property that can be exchanged
    (`ProjectProperty`: "New" and a later loading set another `Project` into it)
  * `<PojoName>Model` - the FIXED WRAPPER of every other POJO; it wraps exactly one object for its whole life
* A model is NEVER exchanged and has no `set`
  * Whoever needs another object creates another model - a list adds and removes entries, a nested field
    gets a new model, the holder of the root takes another object
  * Nothing outside the module builds a model; there is no model without its parent
* A model is not an `ObservableValue` and no property; it is a `javafx.beans.Observable`, so a user
  interface can keep it in a property of its own without a "property in property"

## Package And Naming

* The package sub structure of `lib/model` MUST be mirrored under `org.pcsoft.app.hocal.fx.model`
  * `org.pcsoft.app.hocal.model.template.TemplatePart`
    -> `org.pcsoft.app.hocal.fx.model.template.TemplatePartModel`
  * `org.pcsoft.app.hocal.model.template.Template` (the root)
    -> `org.pcsoft.app.hocal.fx.model.template.TemplateProperty`
* A storage of `lib/model` gets NO counterpart: it only reads and writes and keeps nothing; whoever holds the
  loaded object holds it in the holder of `lib/fx-model`, which is bound by the view models

## Structure Of An FX Model

* The holder extends `SimpleObjectProperty<Pojo?>` directly; its only constructor parameter is the initial
  object, which is mandatory
* A model extends `ProjectPartModel<Pojo>` from `org.pcsoft.app.hocal.fx.model.project`
  * Its `internal constructor` takes the POJO and hands it to the base; any other parameter is FORBIDDEN
  * The base offers `fireChanged()` and the listener handling; `pojo` is `internal`, a user interface never
    reaches the plain object
* NO custom property base classes besides `ProjectPartModel` - a field is a plain `Simple*Property` from JavaFX
* The connection to the POJO is made by `BeanFields<Pojo>` from `org.pcsoft.app.hocal.fx.model.internal`
  * `BeanFields` is `internal` and MUST NOT leave the module
* EVERY field property is declared in the class and registered in `BeanFields` exactly once, the
  property always as first argument
  * `string`, `integer`, `boolean` for the matching field types
  * `list` for a list field whose entries have no FX model
  * `modelList` for a list field whose entries have an FX model, see "Lists"
  * `model` for every field whose value is a POJO with an FX model of its own, see "Nested Models"
  * `reference` ONLY for an object field without an own FX model, an enum constant for instance
  * Using `reference` where `model` belongs compiles and binds correctly, but a change INSIDE the
    nested object is then never picked up by `refresh()`
* Registration MUST stand in `init`, in field declaration order
  * A model ends `init` with `fields.rebind(pojo)`, once; it has no rebinding listener
  * The holder adds `addListener { fields.rebind(get()) }` followed by `fields.rebind(get())`
* For every field expose
  * `val <field>Property` - the property itself, typed as the JavaFX interface (`StringProperty`,
    `ListProperty<T>`, ...)
  * `var <field>` - delegating getter and setter onto the property
  * A field `name` gets JVM names naming the object (`getFolderName`, `setFolderName`), because
    `getName` belongs to the holder itself
* A change of a field MUST fire the change event of its parent, up to the root
* Listeners on a model or holder - in `BeanFields` and in every consumer - are `InvalidationListener`s or bindings;
  a `ChangeListener` is FORBIDDEN: it compares with `equals`, so it misses the exchange against an equal object and
  a change inside the wrapped object

## State Beside The Fields

* A model MAY carry a read-only property that is no field of its POJO: a state of the running application about exactly
  that object, e.g. `HistoryEntryModel.thumbnailStateProperty`
  * A `ReadOnlyObjectWrapper` of the model with a `var` whose setter is `internal`; only this module writes it
  * NOT registered in `BeanFields`, never saved and not read by `refresh()`
  * Its change reports NOTHING on the model, because it is no change of the project
  * Its default holds for a model nothing has written yet; whoever owns the state writes it for every new model too
  * A test proves that writing it leaves the model quiet

## Nested Models

* A field with a single nested POJO that has a model of its own (`Project.info`) is exposed as
  `val <field>Property: ReadOnlyObjectProperty<<Name>Model?>` and `val <field>: <Name>Model?`
  * The property belongs to the parent: it is the holder of the nested model and the only place where the
    model is replaced; it is `null` without a wrapped parent object
* Registered with `fields.model(<wrapper>, "<field>", ::<Name>Model)`; the wrapper is a private
  `ReadOnlyObjectWrapper` of the parent
  * Reading the field keeps the model while the POJO is the same instance and refreshes it; another
    instance creates a new model
  * The field is read only; the parent writes the plain object through the `ProjectManager`

## Lists

* `<field>Property: ListProperty<Pojo>` is an observable view onto the list of the POJO itself
  * It is the write side of the list, used by the `ProjectManager` and the tests; a user interface binds the
    `<singular>Models` and never needs it
  * It is never `null` and stays the same instance for the life of the model
  * Without a wrapped object (holder without value) it is empty and drops what is written to it
* `var <field>: List<Pojo>` - the setter calls `setAll(ArrayList(value))`, so the entries land in the
  list of the POJO and assigning a list to itself keeps it
* Entries with an FX model of their own
  * A member `ModelList(<field>Property, ::<Name>Model)`, registered with `fields.modelList(list, "<field>")`
  * A read-only `<singular>Models: ObservableList<<Name>Model>` in the same order (`folders` ->
    `folderModels`, `history` -> `historyModels`); the only public view of the list
  * A user interface binds these models; an entry model belongs to its entry by identity, never by
    `equals`, and stays as long as the entry is in the list
  * An entry replaced by another object gets a new model, the old one is dropped

## Shared Types

* A sealed interface of `lib/model` over several POJOs gets a sealed interface `<Name>Model` in the
  mirrored package, implemented by the FX models and holders of those POJOs
* It extends `javafx.beans.Observable` and offers the shared model lists and the list properties of the
  plain entries

## Reflection And Field Names

* `BeanFields` resolves a field through the builders of `javafx.beans.property.adapter`, which look
  up `get<Name>()` and `set<Name>()` on the POJO by the registered name
  * The name registered MUST be the POJO property name, spelled exactly; a wrong name compiles and only fails at
    runtime when the object is bound
* No `opens` directive is needed: the POJOs are public types in exported packages
* A field declared `val` on the POJO (a `version` for instance) has NO setter and MUST NOT be registered
* A field property never writes `null` into the POJO

## Reading The POJO Again

* An adapter reads its field when it is told to, NOT when the field changes; a write made on the POJO past the FX
  model is therefore only picked up by `refresh()`
* `refresh()` reports the reading ONCE on the model itself, so a view bound to the whole object follows as
  well - the single field properties stay quiet towards the parent while reading
* EVERY FX model and holder MUST offer `refresh()`
  * Its body is EXACTLY `fields.refresh()` - nothing else
  * The descent into a nested model is NOT written here; it comes from registering that model with
    `fields.model(...)` or `fields.modelList(...)`, so a nested model can never be forgotten
  * `ProjectPartModel.refresh()` is `open` and MUST be overridden by a model with own fields

## Visibility

* An FX model used by `app/ui` MUST be public AND its package MUST be exported in
  `lib/fx-model/src/main/java/module-info.java`; without the export the module system rejects the type, although
  Kotlin resolves it
* An FX model nobody outside the module reaches stays `internal`
* A public FX model MUST NOT expose a member of an `internal` type; such a member stays `internal`, and what the
  user interface needs is offered as a short accessor of a public type next to it
* The wrapped object stays hidden: `pojo` is `internal`, a user interface reads and binds models only
* The operations on the project (see `architecture.md`) are NOT part of the user interface API of `lib/model`
  * The `ProjectManager` is the only caller; every change a user interface makes goes through it, so
    the models are read again and the project counts as changed
  * Kotlin `internal` does not reach across Gradle modules; the qualified export in the module
    descriptor is what protects these packages

## Project Manager

* `ProjectManager` is a Kotlin `object` (singleton) in the package `org.pcsoft.app.hocal.fx.model` of `lib/fx-model`,
  public and exported; view models use it directly, there is no injector and no registry
* `projectProperty` is the ONE `ProjectProperty` of the run, created with the manager and never replaced
  * `reset()` ("New") sets a fresh empty `Project` (current time as creation and modification time) into it; a later loading does the same
  * Components take the property once and are never bound again
* `projectFileProperty` / `projectFile` - the file of the open project as read-only `Path?`; `null` until a later
  feature loads or saves, which sets it through an entry point of its own
* Tests of the user interface start on the empty project with `ProjectManager.reset()`; the tests of the library
  also reset it afterwards, because the singleton lives for the whole test run

## Thread

* Every operation of the `ProjectManager` belongs to the FX thread; it recognizes that thread itself with
  `javafx.application.Platform.isFxApplicationThread()` - the only toolkit class `lib/fx-model` may use
  * Its `threadCheck` is `internal`: only the tests of the library replace it, because they run without a
    toolkit; the application and its tests NEVER set it
* Code that works on a background thread - loading previews for instance - MUST NOT call the `ProjectManager`
  directly; it moves the call to the FX thread and waits for the answer

## Testing

* Load the `testing` skill before writing the tests
* The tests of the library create no thumbnails in the background: the extension `NoThumbnailCreation` is registered for
  all of them; a test about the creation sets `ProjectManager.thumbnails.generator` itself and restores it
* EVERY FX model and holder gets a test class of its own, watched through bindings the way a view watches it
* For EVERY FX model a test MUST prove for ALL fields
  * The value is read from the wrapped POJO
  * A write through the property reaches the POJO
  * A write through a binding reaches the POJO
  * The change fires on the model and on ALL parents up to the root
  * A change on the POJO itself is visible through the properties after `refresh()`, which reports once
* For a list of entry models a test MUST prove
  * Adding an entry creates its model, removing it drops the model, the models of the others stay the same
  * An entry replaced by another object gets a new model
* For the holder a test MUST prove, because only it is exchanged
  * Exchanging the wrapped object updates every field property and fires up to the root
  * Exchanging the wrapped object against one with equal values keeps the field properties quiet
  * An exchanged nested object (`info`) gets a new model, the same instance keeps its model
* A nested tree MUST be tested through the root as well, not only per level
