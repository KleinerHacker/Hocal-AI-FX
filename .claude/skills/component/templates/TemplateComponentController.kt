package org.pcsoft.app.hocal.app.ui.component

import org.pcsoft.app.hocal.fx.model.template.TemplatePartModel

/**
 * Controller of the component: what it does with the project, files and background tasks. It shows nothing; what it has
 * to ask the user comes as a callback from the view. The view model owns it.
 *
 * Only a component with business logic of its own has one. Has to be used on the FX thread.
 */
internal class TemplateComponentController {

    /**
     * Renames [part]; a blank name changes nothing.
     */
    fun rename(part: TemplatePartModel, name: String) {
        if (name.isBlank()) return
        part.name = name.trim()
    }
}
