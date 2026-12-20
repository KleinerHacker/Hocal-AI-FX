package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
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
}
