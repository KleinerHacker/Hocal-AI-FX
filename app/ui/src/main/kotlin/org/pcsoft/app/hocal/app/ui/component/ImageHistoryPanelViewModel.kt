/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import javafx.util.Duration
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel

/**
 * View model of the history list.
 *
 * Holds the medium written from outside and its own list of versions, newest first, which follows the history of the
 * medium. The long-lived model sees a listener only between [onShow] and [onHide]. The list changes entry by entry,
 * so a selected version stays selected when a new one arrives.
 */
class ImageHistoryPanelViewModel : ViewModel {

    /** The medium whose history is shown; writable from outside, `null` for none. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** How often the rows bring the age of their version up to date; writable from outside. */
    val refreshInterval: ObjectProperty<Duration> =
        SimpleObjectProperty(this, "refreshInterval", Duration.seconds(30.0))

    /** When the previews of videos move; handed in from outside. */
    val videoPreviewMode: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "videoPreviewMode", VideoPreviewMode.HOVER)

    /** The versions shown, newest first. */
    val entries: ObservableList<HistoryEntryModel> = FXCollections.observableArrayList()

    /** The selected version; the view writes it. */
    val selectedEntry: ReadOnlyObjectWrapper<HistoryEntryModel?> = ReadOnlyObjectWrapper(this, "selectedEntry")

    private var shown = false
    private var registeredAt: ObservableList<HistoryEntryModel>? = null

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { runOnFxThread { resync() } }

    init {
        media.addListener { _, _, _ -> follow() }
    }

    /** The component came on screen: registers at the history of the medium and takes over its current state. */
    fun onShow() {
        runOnFxThread {
            shown = true
            follow()
        }
    }

    /** The component left the screen: releases the registration at the history. */
    fun onHide() {
        runOnFxThread {
            shown = false
            unregister()
        }
    }

    /** Moves the registration to the current medium, while shown, and takes over its current state. */
    private fun follow() {
        unregister()
        if (shown) register()
        resync()
    }

    private fun register() {
        val history = media.get()?.historyModels ?: return
        history.addListener(modelListener)
        registeredAt = history
    }

    private fun unregister() {
        registeredAt?.removeListener(modelListener)
        registeredAt = null
    }

    // A history only grows and shrinks, it is never reordered. A model is equal to itself only.
    private fun resync() {
        val wanted = media.get()?.historyModels?.asReversed().orEmpty()
        entries.removeIf { it !in wanted }
        wanted.forEachIndexed { index, entry ->
            if (index >= entries.size || entries[index] !== entry) entries.add(index, entry)
        }
    }
}
