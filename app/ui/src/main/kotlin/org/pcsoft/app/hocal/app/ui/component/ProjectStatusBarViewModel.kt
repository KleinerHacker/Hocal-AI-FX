/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app.ui.component

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.application.Platform
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.binding.IntegerBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.app.ui.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerProperty
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/**
 * View model of the project status bar.
 *
 * Holds the property model of the project and the selection of the caller, both handed over once by [bind]; it owns
 * no state of its own. The counts are bindings derived from the selection and from a revision counter; the counter
 * is raised by ONE listener at the project root, which reports a change anywhere in the tree. That listener exists
 * only between [onShow] and [onHide]; coming back on screen raises the counter once, so the counts are calculated
 * afresh.
 *
 * A change reported by the model raises the counter in a deferred step on the FX thread, not inside the event: the
 * model reports while it is still being brought in step (lists of entries, nested models), and a count read at that
 * moment could be cached with a state that is already outdated. Several reports in a row raise it once.
 */
class ProjectStatusBarViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    private lateinit var project: ProjectProperty

    // Private and bound once to the selection of the caller: the view binds its labels while loading, before
    // bind() runs, so the bindings below need something to depend on from the start. It is no state of its own.
    private val selection: ObjectProperty<ProjectContainerProperty?> = SimpleObjectProperty(this, "selection")

    private val revision: IntegerProperty = SimpleIntegerProperty(this, "revision", 0)

    /** The number of all media of the project, sub folders at any depth included; 0 until the project is bound. */
    val totalCount: IntegerBinding =
        Bindings.createIntegerBinding({ if (::project.isInitialized) countAll(project) else 0 }, revision)

    /** The number of media lying directly in the selected container, sub folders excluded; 0 without a selection. */
    val folderCount: IntegerBinding =
        Bindings.createIntegerBinding({ selection.get()?.mediaModels?.size ?: 0 }, selection, revision)

    /** The text for all media, derived from [totalCount]. */
    val totalText: StringBinding by lazy { textOf("component.projectStatusBar.total", totalCount) }

    /** The text for the media of the folder, derived from [folderCount]. */
    val folderText: StringBinding by lazy { textOf("component.projectStatusBar.folder", folderCount) }

    private var shown = false
    private var registered = false
    private var pending = false

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { touchLater() }

    /**
     * Hands over the property model of the project, the root of the tree that stays the same for the whole run, and
     * the selection.
     *
     * @param project the property model of the project
     * @param selectedFolder the selected container; `null` for none
     * @throws IllegalStateException if a project was already bound
     */
    fun bind(project: ProjectProperty, selectedFolder: ObservableValue<ProjectContainerProperty?>) {
        check(!::project.isInitialized) { "The project is already bound" }
        this.project = project
        selection.bind(selectedFolder)
        touch()
    }

    /** The component came on screen: registers at the project and calculates the counts afresh. */
    fun onShow() {
        runOnFxThread {
            shown = true
            register()
            touch()
        }
    }

    /** The component left the screen: releases the registration at the project. */
    fun onHide() {
        runOnFxThread {
            shown = false
            unregister()
        }
    }

    private fun register() {
        if (!registered) {
            project.addListener(modelListener)
            registered = true
        }
    }

    private fun unregister() {
        if (registered) {
            project.removeListener(modelListener)
            registered = false
        }
    }

    private fun touch() {
        revision.set(revision.get() + 1)
    }

    private fun touchLater() {
        if (pending) return
        pending = true
        Platform.runLater {
            pending = false
            if (shown) touch()
        }
    }

    private fun countAll(container: ProjectContainerProperty): Int =
        container.mediaModels.size + container.folderModels.sumOf { countAll(it) }

    private fun textOf(key: String, count: IntegerBinding): StringBinding =
        Bindings.createStringBinding(
            {
                // The bundle injected by the view loader may report no locale at all; the default one is used then.
                val locale: Locale = resources.locale ?: Locale.getDefault()
                MessageFormat(resources.getString(key), locale).format(arrayOf<Any>(count.get()))
            },
            count,
        )
}
