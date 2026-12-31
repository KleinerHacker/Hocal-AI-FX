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
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.event.ActionEvent
import javafx.event.EventHandler
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperation

/**
 * View model of the image filter button: the values written from outside.
 */
class ImageFilterButtonViewModel : ViewModel {

    /** The operation the button stands for; `null` for none. */
    val operation: ObjectProperty<ImageOperation?> = SimpleObjectProperty(this, "operation")

    /** What happens when the button is pressed. */
    val onAction: ObjectProperty<EventHandler<ActionEvent>?> = SimpleObjectProperty(this, "onAction")
}
