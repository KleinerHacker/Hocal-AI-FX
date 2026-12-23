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
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel

/**
 * View model of the media preview.
 *
 * Holds the medium written from outside and chooses the provider of its preview: the first provider that handles
 * the extension of the last history entry; a medium without history has the extension "", and no medium has no
 * provider. The view model holds no node, the view builds it from the provider and the current version, see
 * [selection]. While the component is on screen
 * the view model listens to the medium and chooses again on every change; it moves the registration when the
 * medium is exchanged.
 */
class MediaPreviewViewModel : ViewModel {

    /** The medium shown; writable from outside, `null` for none. */
    val media: ObjectProperty<ProjectMediaModel?> = SimpleObjectProperty(this, "media")

    /** How a picture is laid into the space of the preview; written from outside, [PreviewFit.COVER] by default. */
    val fit: ObjectProperty<PreviewFit> = SimpleObjectProperty(this, "fit", PreviewFit.COVER)

    private val providerWrapper = ReadOnlyObjectWrapper<MediaPreviewProvider?>(this, "provider")

    /** The provider chosen for the current medium, `null` if there is no medium; read-only. */
    val provider: ReadOnlyObjectProperty<MediaPreviewProvider?> = providerWrapper.readOnlyProperty

    private val entryWrapper = ReadOnlyObjectWrapper<HistoryEntryModel?>(this, "entry")

    /** The current version of the medium, its last history entry; `null` if there is no medium or it has no history. */
    val entry: ReadOnlyObjectProperty<HistoryEntryModel?> = entryWrapper.readOnlyProperty

    private val selectionWrapper = ReadOnlyObjectWrapper<Selection?>(this, "selection")

    /**
     * What the view builds the node from; it changes exactly when the provider or the current version changes, and
     * stays the same object while a change of the medium keeps both. `null` if there is no medium; read-only.
     */
    val selection: ReadOnlyObjectProperty<Selection?> = selectionWrapper.readOnlyProperty

    /**
     * The provider chosen for the medium together with its current version.
     *
     * @property provider the provider that builds the preview
     * @property entry the current version, `null` if the medium has no history
     */
    class Selection(val provider: MediaPreviewProvider, val entry: HistoryEntryModel?)

    private lateinit var providers: List<MediaPreviewProvider>
    private var shown = false
    private var registeredAt: ProjectMediaModel? = null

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
        val entry = medium?.historyModels?.lastOrNull()
        val provider = medium?.let { providers.first { p -> p.handles(entry?.extension ?: "") } }
        if (provider === providerWrapper.get() && entry === entryWrapper.get()) return
        providerWrapper.set(provider)
        entryWrapper.set(entry)
        selectionWrapper.set(provider?.let { Selection(it, entry) })
    }
}
