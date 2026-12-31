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
import javafx.beans.property.DoubleProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleDoubleProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * View model of the entry button: the plain values written from outside, with the defaults of the list variant.
 */
class EntryButtonViewModel : ViewModel {

    /** The name of the icon; `null` for none. */
    val icon: StringProperty = SimpleStringProperty(this, "icon")

    /** The edge length of the icon in pixels. */
    val iconSize: IntegerProperty = SimpleIntegerProperty(this, "iconSize", DEFAULT_ICON_SIZE)

    /** The title. */
    val title: StringProperty = SimpleStringProperty(this, "title")

    /** The description. */
    val description: StringProperty = SimpleStringProperty(this, "description")

    /** The explanation of what the entry does, shown in the tooltip. */
    val hint: StringProperty = SimpleStringProperty(this, "hint")

    /** The height of the button. */
    val entryHeight: DoubleProperty = SimpleDoubleProperty(this, "entryHeight", DEFAULT_ENTRY_HEIGHT)

    /** The font size of the title. */
    val titleSize: DoubleProperty = SimpleDoubleProperty(this, "titleSize", DEFAULT_TITLE_SIZE)

    /** Whether the description wraps. */
    val wrapDescription: BooleanProperty = SimpleBooleanProperty(this, "wrapDescription")

    private companion object {
        const val DEFAULT_ICON_SIZE = 48
        const val DEFAULT_ENTRY_HEIGHT = 64.0
        const val DEFAULT_TITLE_SIZE = 14.0
    }
}
