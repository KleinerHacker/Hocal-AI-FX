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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.ReadOnlyObjectWrapper
import javafx.beans.property.SimpleObjectProperty
import javafx.event.EventHandler
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.ui.component.provider.editor.FilterRuntime
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter

/**
 * View model of the image filter panel: the chosen filter, the picture and the application of the one to the other.
 */
class ImageFilterPanelViewModel : ViewModel {

    /** Applies the filters; set by the component right after loading. */
    lateinit var runtime: FilterRuntime

    /** The filter the user has chosen. */
    val selectedFilter: ReadOnlyObjectWrapper<ImageFilter?> = ReadOnlyObjectWrapper(this, "selectedFilter")

    /** The picture the filters are applied to. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** What happens with the result of a filter. */
    val onApply: ObjectProperty<EventHandler<ImageEditEvent>?> = SimpleObjectProperty(this, "onApply")

    /**
     * Applies the selected filter to the picture and reports the result; needs both. It is called on the FX thread.
     *
     * @param name The name of the history entry, in the language of the user interface.
     */
    fun apply(name: String) {
        val filter = checkNotNull(selectedFilter.get()) { "No filter is selected" }
        val source = checkNotNull(image.get()) { "There is no picture" }
        val edit = runtime.apply(filter, source, name)
        onApply.get()?.handle(ImageEditEvent(edit))
    }
}
