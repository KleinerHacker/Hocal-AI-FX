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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.InvalidationListener
import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectContainerModel
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel

/**
 * View model of the gallery.
 *
 * Holds the container written from outside and its own list of tiles, which mirrors the media lying directly in
 * that container. The tiles follow this list, never the list of the model, so the long-lived model sees a
 * listener only between [onShow] and [onHide]; the registration moves when the container is exchanged. A model
 * wraps its medium for good and is equal to itself only, so the lists are compared with `==`.
 */
class GalleryViewModel : ViewModel {

    /** The container whose media are shown (project root or folder); writable from outside, `null` for none. */
    val folder: ObjectProperty<ProjectContainerModel?> = SimpleObjectProperty(this, "folder")

    /** The media shown, one tile each, in the order of the container. */
    val items: ObservableList<ProjectMediaModel> = FXCollections.observableArrayList()

    /** `true` while there is no container or it holds no media; derived from [items]. */
    val empty: BooleanBinding = Bindings.isEmpty(items)

    private var shown = false
    private var registeredAt: ObservableList<ProjectMediaModel>? = null

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { runOnFxThread { resync() } }

    init {
        folder.addListener { _, _, _ -> follow() }
    }

    /** The component came on screen: registers at the media of the container and takes over its current state. */
    fun onShow() {
        runOnFxThread {
            shown = true
            follow()
        }
    }

    /** The component left the screen: releases the registration at the media of the container. */
    fun onHide() {
        runOnFxThread {
            shown = false
            unregister()
        }
    }

    /** Moves the registration to the current container, while shown, and takes over its current state. */
    private fun follow() {
        unregister()
        if (shown) register()
        resync()
    }

    private fun register() {
        val list = folder.get()?.mediaModels ?: return
        list.addListener(modelListener)
        registeredAt = list
    }

    private fun unregister() {
        registeredAt?.removeListener(modelListener)
        registeredAt = null
    }

    private fun resync() {
        val source = folder.get()?.mediaModels ?: emptyList<ProjectMediaModel>()
        if (items != source) items.setAll(source)
    }
}
