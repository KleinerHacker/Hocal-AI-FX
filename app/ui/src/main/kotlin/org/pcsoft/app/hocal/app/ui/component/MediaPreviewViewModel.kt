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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import org.pcsoft.app.hocal.app.ui.component.provider.preview.MediaPreviewProvider
import org.pcsoft.app.hocal.app.ui.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaProperty

/**
 * View model of the media preview.
 *
 * Holds the medium written from outside and chooses the provider of its preview: the first provider that handles
 * the extension of the last history entry; a medium without history has the extension "", and no medium has no
 * provider. The view model holds no node, the view builds it from the provider. While the component is on screen
 * the view model listens to the medium and chooses again on every change; it moves the registration when the
 * medium is exchanged.
 */
class MediaPreviewViewModel : ViewModel {

    /** The medium shown; writable from outside, `null` for none. */
    val media: ObjectProperty<ProjectMediaProperty?> = SimpleObjectProperty(this, "media")

    private val providerWrapper = ReadOnlyObjectWrapper<MediaPreviewProvider?>(this, "provider")

    /** The provider chosen for the current medium, `null` if there is no medium; read-only. */
    val provider: ReadOnlyObjectProperty<MediaPreviewProvider?> = providerWrapper.readOnlyProperty

    private lateinit var providers: List<MediaPreviewProvider>
    private var shown = false
    private var registeredAt: ProjectMediaProperty? = null

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val modelListener = InvalidationListener { runOnFxThread { update() } }

    init {
        media.addListener { _, _, _ ->
            unregister()
            if (shown) register()
            update()
        }
    }

    /**
     * Hands over the providers once, in the order they are asked.
     *
     * @param providers the providers; the last one has to handle every extension
     */
    fun bindMediaPreviewProviders(providers: List<MediaPreviewProvider>) {
        this.providers = providers
    }

    /** The component came on screen: registers at the medium and chooses again, because it may have changed. */
    fun onShow() {
        runOnFxThread {
            shown = true
            register()
            update()
        }
    }

    /** The component left the screen: releases the registration at the medium. */
    fun onHide() {
        runOnFxThread {
            shown = false
            unregister()
        }
    }

    private fun register() {
        val medium = media.get()
        if (registeredAt == null && medium != null) {
            medium.addListener(modelListener)
            registeredAt = medium
        }
    }

    private fun unregister() {
        registeredAt?.removeListener(modelListener)
        registeredAt = null
    }

    private fun update() {
        val medium = media.get()
        providerWrapper.set(
            medium?.let { m ->
                val extension = m.history.lastOrNull()?.extension ?: ""
                providers.first { it.handles(extension) }
            },
        )
    }
}
