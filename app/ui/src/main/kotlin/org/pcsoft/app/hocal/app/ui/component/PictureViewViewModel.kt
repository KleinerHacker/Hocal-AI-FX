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
import javafx.scene.image.Image
import org.pcsoft.app.hocal.app.ui.component.provider.preview.PreviewFit

/** View model of the picture view: what is written from outside, the picture and how it is laid into its space. */
class PictureViewViewModel : ViewModel {

    /** The picture shown; writable from outside, `null` for none. */
    val image: ObjectProperty<Image?> = SimpleObjectProperty(this, "image")

    /** How the picture is laid into the space; writable and bindable from outside. */
    val fit: ObjectProperty<PreviewFit> = SimpleObjectProperty(this, "fit", PreviewFit.COVER)
}
