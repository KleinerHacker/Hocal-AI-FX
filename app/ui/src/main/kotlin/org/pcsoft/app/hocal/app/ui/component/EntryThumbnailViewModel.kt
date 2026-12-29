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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyBooleanProperty
import javafx.beans.property.ReadOnlyBooleanWrapper
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.storage.ProjectFileException
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailCache
import org.slf4j.LoggerFactory

/**
 * View model of the thumbnail of one version.
 *
 * Holds the version written from outside and derives the icon of its type from it. Between [onShow] and [onHide] it
 * listens to the lists of the `ProjectManager` and keeps [thumbnail] and [pending] up to date; off screen both are
 * empty. Read thumbnails are kept in a cache all thumbnails of the application share.
 */
class EntryThumbnailViewModel : ViewModel {

    /** The version shown; writable from outside, `null` for none. */
    val entry: ObjectProperty<HistoryEntryModel?> = SimpleObjectProperty(this, "entry")

    /** The name of the icon of versions that are no picture; writable from outside. */
    val otherIcon: StringProperty = SimpleStringProperty(this, "otherIcon", "media-unsupported")

    /** Width and height of the progress indicator; writable from outside. */
    val indicatorSize: DoubleProperty = SimpleDoubleProperty(this, "indicatorSize", 48.0)

    private val extension: ObservableValue<String> = entry.flatMap<String> { it?.extensionProperty }.orElse("")

    /** The name of the icon of the type of the version, shown where there is no thumbnail. */
    val icon: ObservableValue<String> = Bindings.createStringBinding(
        { if (ImageFiles.isImageExtension(extension.value)) "media-image" else otherIcon.get() },
        extension,
        otherIcon,
    )

    private val thumbnailWrapper = ReadOnlyObjectWrapper<Thumbnail?>(this, "thumbnail")

    /** The thumbnail of the version, `null` if there is none or the component is off screen; read-only. */
    val thumbnail: ReadOnlyObjectProperty<Thumbnail?> = thumbnailWrapper.readOnlyProperty

    private val pendingWrapper = ReadOnlyBooleanWrapper(this, "pending")

    /** Whether the thumbnail of the version is still to come; read-only. */
    val pending: ReadOnlyBooleanProperty = pendingWrapper.readOnlyProperty

    private var shown = false

    // Kept as a field: a method reference would be a new instance per call and could not be removed again.
    private val listListener = InvalidationListener { runOnFxThread { update() } }

    init {
        entry.addListener { _, _, _ -> update() }
    }

    /** The component came on screen: registers at the `ProjectManager` and reads the thumbnail. */
    fun onShow() {
        runOnFxThread {
            if (!shown) {
                shown = true
                ProjectManager.entriesWithoutThumbnail.addListener(listListener)
                ProjectManager.entriesWithPendingThumbnail.addListener(listListener)
            }
            update()
        }
    }

    /** The component left the screen: releases the registration and the thumbnail. */
    fun onHide() {
        runOnFxThread {
            shown = false
            ProjectManager.entriesWithoutThumbnail.removeListener(listListener)
            ProjectManager.entriesWithPendingThumbnail.removeListener(listListener)
            update()
        }
    }

    // Reading both lists also asks them to report their next change.
    private fun update() {
        val model = entry.get().takeIf { shown }
        thumbnailWrapper.set(model?.let(::read))
        pendingWrapper.set(model != null && model in ProjectManager.entriesWithPendingThumbnail)
    }

    private fun read(model: HistoryEntryModel): Thumbnail? {
        val missing = model in ProjectManager.entriesWithoutThumbnail
        val id = model.id
        if (missing || id == null) return null
        return try {
            cache.getOrCreate(id) { ProjectManager.thumbnail(model) ?: throw NoSuchElementException("No thumbnail") }
        } catch (_: NoSuchElementException) {
            // A version that is none of the open project, or one whose thumbnail is not reported as missing yet.
            null
        } catch (e: ProjectFileException) {
            log.warn("The thumbnail of {} cannot be read", id, e)
            null
        }
    }

    private companion object {
        val log = LoggerFactory.getLogger(EntryThumbnailViewModel::class.java)

        // The bytes only; the decoded pictures belong to the components and are gone with them.
        val cache = ThumbnailCache()
    }
}
