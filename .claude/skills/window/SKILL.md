---
name: window
description: Basic architecture for a Java FX window component; required to create or edit Java FX windows.
---

# Java FX Windows

## Template

* Adopt the design and architecture (Component, View, ViewModel) of the templates under `templates/`:
  `TemplateWindow.kt`, `TemplateWindowView.kt`, `TemplateWindowViewModel.kt`, `TemplateWindowView.fxml`
* The first real window is the template as built: `MainWindow`, `MainWindowView`, `MainWindowViewModel` and
  `MainWindowView.fxml` in `app/ui` (`ui.window`)
  * The window loads its view with `FluentViewLoader` and the resource bundle `messages/bundle`
  * Every text of the window, its title included, comes from that bundle through the view model, which
    receives it by `@InjectResourceBundle`; the window only binds to the view model
  * The window sets size, minimum size, icons and position itself; the icons come from `HocalIcons`
  * MVVM FX creates views and view models through their constructor without parameters; there is no injector and
    no registry, because the one shared object, the `ProjectManager`, is a singleton the view models use directly
* The package of every new window MUST be opened in `module-info.java` to `javafx.fxml` and `de.saxsys.mvvmfx`
* A test of the window is an integration test (`...IT`) with `ApplicationExtension` that reads the properties
  from the real stage, see `MainWindowIT`

## Structure

* The FXML always contains the complete window content
* The window is assembled through the Stage class; integration always happens via the `scene`
* You MUST ask the user which properties apply to the window - ALL of them are relevant:
  * Window title
  * Modal?
  * Window size
  * Window position (relative to a parent?)
  * Fix the window size?
  * Is an icon required, and if so, which one or should a new one be generated?

## Properties And Bindings

* The rules of `ui-styling` apply; `TemplateWindowViewModel.title` shows it, `MainWindowViewModel.title` is the
  built example
  * The window binds to it (`titleProperty().bind(viewModel.title)`); it does not copy the value
  * A binding on the injected bundle is built lazily, because the bundle arrives after the constructor

## Location

* Window classes MUST be placed under the root package in `ui.window`, one class per file
* Window FXML MUST be placed in the same directory within the resource directory
