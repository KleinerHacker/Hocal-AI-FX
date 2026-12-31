package org.pcsoft.app.hocal.app.ui.window

import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel

/**
 * Controller of the window: what the window does with the project, files and background tasks. It shows nothing; what it
 * has to ask the user comes as a callback from the view. The view model owns it.
 *
 * Only a window with business logic of its own has one. Has to be used on the FX thread.
 */
internal class TemplateWindowController {

    /**
     * Removes the name of [part], if the user agrees.
     *
     * @param confirm asks the user; `false` if the user cancelled
     */
    fun clearName(part: TemplatePartModel, confirm: () -> Boolean) {
        if (confirm()) part.name = ""
    }
}
