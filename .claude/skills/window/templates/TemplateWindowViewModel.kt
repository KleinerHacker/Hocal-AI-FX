package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import java.util.ResourceBundle

/** Holds what the window's controls and components are bound to. */
class TemplateWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /**
     * The localized window title; it follows from the bundle, so it is a binding and not a property. It is built on
     * first use, because the bundle is injected after the constructor.
     */
    val title: StringBinding by lazy { Bindings.createStringBinding({ resources.getString("window.template.title") }) }

    private val model = Any()

    /**
     * A model that never changes, as the components take it; a binding without dependencies, NOT a property that holds
     * the model. The view binds the property of a component to it.
     */
    val modelBinding: ObjectBinding<Any?> = Bindings.createObjectBinding<Any?>({ model })

    /** What the user chooses; a state, so it is a property. The view binds the components to it. */
    val selection: ObjectProperty<Any?> = SimpleObjectProperty(this, "selection")
}
