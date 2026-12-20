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
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.value.ObservableValue
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaProperty

/**
 * View model of the gallery item.
 *
 * Holds the medium written from outside. The name is derived from it: an observable that follows the name of the
 * current medium and moves along when the medium is exchanged. It holds the model weakly, so nothing has to be
 * registered or released along with the screen state.
 */
class GalleryItemViewModel : ViewModel {

    /** The medium shown; writable from outside, `null` for none. */
    val media: ObjectProperty<ProjectMediaProperty?> = SimpleObjectProperty(this, "media")

    /** The name of the current medium as stored; `null` if there is no medium or it has no name. */
    val name: ObservableValue<String> = media.flatMap<String> { it?.nameProperty }
}
