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
import javafx.beans.binding.Bindings
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.app.data.VideoPreviewMode
import org.pcsoft.app.hocal.app.ui.util.runOnFxThread
import org.pcsoft.app.hocal.app.util.ImageFiles
import org.pcsoft.app.hocal.fx.model.MediaCategory
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.ThumbnailState
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.pcsoft.app.hocal.model.storage.ProjectFileException
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.slf4j.LoggerFactory

/**
 * View model of the thumbnail of one version.
 *
 * Holds the version written from outside and derives the icon of its type from it. [thumbnail] and [pending] follow the
 * state of the thumbnail of that version between [onShow] and [onHide]; off screen both are empty.
 */
class EntryThumbnailViewModel : ViewModel {

    /** The version shown; writable from outside, `null` for none. */
    val entry: ObjectProperty<HistoryEntryModel?> = SimpleObjectProperty(this, "entry")

    /** The name of the icon of versions that are neither a picture nor a video; writable from outside. */
    val otherIcon: StringProperty = SimpleStringProperty(this, "otherIcon", UNSUPPORTED_ICON)

    /** Width and height of the progress indicator; writable from outside. */
    val indicatorSize: DoubleProperty = SimpleDoubleProperty(this, "indicatorSize", 48.0)

    /** When the preview of a video moves; writable from outside. */
    val videoPreviewMode: ObjectProperty<VideoPreviewMode> =
        SimpleObjectProperty(this, "videoPreviewMode", VideoPreviewMode.HOVER)

    /** Whether the mouse is over what shows the version; writable from outside. */
    val hovered: BooleanProperty = SimpleBooleanProperty(this, "hovered")

    /** Whether the preview of a video moves at the moment. */
    val animated: ObservableValue<Boolean> = Bindings.createBooleanBinding(
        {
            when (videoPreviewMode.get()) {
                VideoPreviewMode.ALWAYS -> true
                VideoPreviewMode.HOVER -> hovered.get()
                else -> false
            }
        },
        videoPreviewMode,
        hovered,
    )

    private val extension: ObservableValue<String> = entry.flatMap<String> { it?.extensionProperty }.orElse("")

    /** The name of the icon of the type of the version, shown where there is no thumbnail. */
    val icon: ObservableValue<String> = Bindings.createStringBinding(
        {
            when {
                ImageFiles.isImageExtension(extension.value) -> "media-image"
                MediaCategory.ofExtension(extension.value) == MediaCategory.VIDEO -> "media-video"
                else -> otherIcon.get()
            }
        },
        extension,
        otherIcon,
    )

    /** Whether the icon says that the content of the version cannot be displayed, which a tooltip explains. */
    val unsupported: ObservableValue<Boolean> = icon.map { it == UNSUPPORTED_ICON }

    private val shown = SimpleBooleanProperty(this, "shown")

    // The version while it is on screen, else none: what is derived from it lets go of the model off screen.
    private val shownEntry: ObservableValue<HistoryEntryModel?> =
        Bindings.createObjectBinding({ entry.get()?.takeIf { shown.get() } }, entry, shown)

    private val state: ObservableValue<ThumbnailState> =
        shownEntry.flatMap<ThumbnailState> { it?.thumbnailStateProperty }

    /** The thumbnail of the version, `null` if there is none or the component is off screen. */
    val thumbnail: ObservableValue<Thumbnail?> = state.map<Thumbnail?> {
        if (it == ThumbnailState.AVAILABLE) shownEntry.value?.let(::read) else null
    }

    /** Whether the thumbnail of the version is still to come. */
    val pending: ObservableValue<Boolean> = state.map { it == ThumbnailState.PENDING }.orElse(false)

    /** The component came on screen: follows the state of the thumbnail and reads it. */
    fun onShow() {
        runOnFxThread { shown.set(true) }
    }

    /** The component left the screen: releases the model and the thumbnail. */
    fun onHide() {
        runOnFxThread { shown.set(false) }
    }

    private fun read(model: HistoryEntryModel): Thumbnail? = try {
        ProjectManager.thumbnail(model)
    } catch (e: ProjectFileException) {
        log.warn("The thumbnail of {} cannot be read", model.id, e)
        null
    }

    private companion object {
        const val UNSUPPORTED_ICON = "media-unsupported"

        val log = LoggerFactory.getLogger(EntryThumbnailViewModel::class.java)
    }
}
