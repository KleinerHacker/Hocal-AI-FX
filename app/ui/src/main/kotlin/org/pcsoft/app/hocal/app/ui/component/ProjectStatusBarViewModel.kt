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
import javafx.beans.binding.BooleanBinding
import javafx.beans.binding.IntegerBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.BooleanProperty
import javafx.beans.value.ObservableNumberValue
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import java.text.MessageFormat
import java.util.Locale
import java.util.ResourceBundle

/**
 * View model of the project status bar.
 *
 * Holds the model of the project, which the caller binds to [projectModel], and the selection, which the caller binds to
 * [selectedFolder]; it owns no state of its own. The counts are bindings derived from the selection and from a revision counter; the counter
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

    /**
     * The model of the project whose media are counted; written from outside, the caller binds it. The view model
     * registers at the model that it holds, while the component is on screen.
     */
    val projectModel: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "projectModel")

    /**
     * The selected container (project root or folder) whose own media are counted; `null` counts 0. It is written
     * from outside, the caller binds it to the owner of the selection, and it is no state of its own.
     */
    val selectedFolder: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "selectedFolder")

    /** `true` while a save runs; written from outside, the caller binds it. The bar shows an endless indicator with the text. */
    val saving: BooleanProperty = SimpleBooleanProperty(this, "saving")

    /** `true` while an import runs; written from outside, the caller binds it. */
    val importing: BooleanProperty = SimpleBooleanProperty(this, "importing")

    /** `true` while an export runs; written from outside, the caller binds it. */
    val exporting: BooleanProperty = SimpleBooleanProperty(this, "exporting")

    /** `false` without GPU acceleration, which shows the warning; written from outside, the caller binds it. */
    val gpuAvailable: BooleanProperty = SimpleBooleanProperty(this, "gpuAvailable", true)

    /** How many of the three operations run; derived from [saving], [importing] and [exporting]. */
    val runningCount: IntegerBinding =
        Bindings.createIntegerBinding({ listOf(saving, importing, exporting).count { it.get() } }, saving, importing, exporting)

    /** `true` while at least one operation runs, which shows the indicator in the bar. */
    val anyRunning: BooleanBinding = runningCount.greaterThan(0)

    /** `true` while more than one operation runs, which shows the number of the others next to the first one. */
    val moreVisible: BooleanBinding = runningCount.greaterThan(1)

    /**
     * The text of the operation the bar names itself: the first that runs in the order saving, importing, exporting;
     * empty while none runs. The others are counted by [moreText] and listed in the popup.
     */
    val currentText: StringBinding by lazy {
        Bindings.createStringBinding(
            {
                val key = when {
                    saving.get() -> "saving"
                    importing.get() -> "importing"
                    exporting.get() -> "exporting"
                    else -> return@createStringBinding ""
                }
                resources.getString("component.projectStatusBar.$key")
            },
            saving,
            importing,
            exporting,
        )
    }

    /** The number of the operations besides [currentText] with a plus sign, for instance `+1`; derived from [runningCount]. */
    val moreText: StringBinding by lazy { textOf("component.projectStatusBar.more", runningCount.subtract(1)) }

    private val revision: IntegerProperty = SimpleIntegerProperty(this, "revision", 0)

    /** The number of all media of the project, sub folders at any depth included; 0 until a project is bound. */
    val totalCount: IntegerBinding =
        Bindings.createIntegerBinding({ projectModel.get()?.let { countAll(it) } ?: 0 }, projectModel, revision)

    /** The number of media lying directly in the selected container, sub folders excluded; 0 without a selection. */
    val folderCount: IntegerBinding =
        Bindings.createIntegerBinding({ selectedFolder.get()?.mediaModels?.size ?: 0 }, selectedFolder, revision)

    /** The text for all media, derived from [totalCount]. */
    val totalText: StringBinding by lazy { textOf("component.projectStatusBar.total", totalCount) }

    /** The text for the media of the folder, derived from [folderCount]. */
    val folderText: StringBinding by lazy { textOf("component.projectStatusBar.folder", folderCount) }

    private var shown = false
    private var registeredAt: ProjectContainerModel? = null
    private var pending = false

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { touchLater() }

    init {
        projectModel.addListener { _, _, _ -> follow() }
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

    /** Moves the registration to the current model, while shown, and calculates the counts afresh. */
    private fun follow() {
        unregister()
        if (shown) register()
        touch()
    }

    private fun register() {
        val model = projectModel.get() ?: return
        model.addListener(modelListener)
        registeredAt = model
    }

    private fun unregister() {
        registeredAt?.removeListener(modelListener)
        registeredAt = null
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

    private fun countAll(container: ProjectContainerModel): Int =
        container.mediaModels.size + container.folderModels.sumOf { countAll(it) }

    private fun textOf(key: String, count: ObservableNumberValue): StringBinding =
        Bindings.createStringBinding(
            {
                // The bundle injected by the view loader may report no locale at all; the default one is used then.
                val locale: Locale = resources.locale ?: Locale.getDefault()
                MessageFormat(resources.getString(key), locale).format(arrayOf<Any>(count.intValue()))
            },
            count,
        )
}
