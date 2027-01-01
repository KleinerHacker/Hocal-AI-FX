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
import javafx.beans.property.BooleanProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.event.EventHandler
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter

/**
 * View model of the image filter panel: the picture and the report of the chosen filter.
 */
class ImageFilterPanelViewModel : ViewModel {

    /** The picture the filters are applied to. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** Whether a filter can only be chosen with a picture, written from outside. */
    val requiresImage: BooleanProperty = SimpleBooleanProperty(this, "requiresImage", true)

    /** What happens when the user chooses a filter. */
    val onOpenFilter: ObjectProperty<EventHandler<ImageFilterEvent>?> = SimpleObjectProperty(this, "onOpenFilter")

    /** Reports that the user has chosen [filter]. */
    fun open(filter: ImageFilter<*>) {
        onOpenFilter.get()?.handle(ImageFilterEvent(filter))
    }
}
