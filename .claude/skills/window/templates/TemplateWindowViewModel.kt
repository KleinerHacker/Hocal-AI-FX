package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel
import java.util.ResourceBundle

/**
 * View model of the window.
 *
 * Holds what the controls of the window are bound to: the window title and the selection, and offers what the menu
 * entries that work do. A model that never changes is NOT held here; the view binds it itself. Menu and toolbar
 * themselves, with their texts, shortcuts and enabled states, are defined in `TemplateWindowView.fxml`.
 */
class TemplateWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private val controller = TemplateWindowController()

    /**
     * The selected model; what the user chooses, so it is a property. The view binds the components to it.
     */
    val selection: ObjectProperty<TemplatePartModel?> = SimpleObjectProperty(this, "selection")

    /**
     * What the window does when the user chooses "Exit"; set by the window, which owns the stage. It does nothing
     * until then.
     */
    var onExit: () -> Unit = {}

    /**
     * The localized window title; a binding on the message bundle (bundle key `window.template.title`), so it is a
     * binding and not a property. It is built on first use, because the bundle is injected after the view model was
     * created.
     */
    val title: StringBinding by lazy { Bindings.createStringBinding({ resources.getString("window.template.title") }) }

    /** Removes the name of the selection; [confirm] is the question of the view. */
    fun clearName(confirm: () -> Boolean) {
        selection.get()?.let { controller.clearName(it, confirm) }
    }

    /** Asks the window to close, through the handler the window registered. */
    fun exit() {
        onExit()
    }
}
