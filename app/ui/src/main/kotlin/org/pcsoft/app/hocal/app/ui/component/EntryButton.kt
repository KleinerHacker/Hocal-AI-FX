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

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.beans.property.BooleanProperty
import javafx.beans.property.DoubleProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.StringProperty
import javafx.scene.control.Button
import java.util.ResourceBundle

/**
 * A large button for one entry of a list, for instance a project template or a recently used file or folder
 * (Component, View, ViewModel): an icon on the left, a bold title above a description on the right.
 *
 * Action, keyboard, focus and hover are those of [Button]. With the defaults, as the project templates and the recent
 * files and folders use them, the description stays on one line, is cut with an ellipsis and is shown completely in the
 * tooltip. A larger entry sets [iconSize], [entryHeight] and [titleSize]; with [wrapDescription] the description wraps
 * and is left out of the tooltip. The tooltip starts with the [hint], if there is one.
 *
 * The graphic, the tooltip and the height of the button belong to the component and must not be set from outside.
 * Its content lives in `EntryButtonView.fxml`.
 */
class EntryButton : Button() {
    private val viewModel: EntryButtonViewModel

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        // fx:root: this instance is both the node and the root of its own FXML file.
        viewModel = FluentViewLoader.fxmlView(EntryButtonView::class.java)
            .resourceBundle(bundle)
            .root(this)
            .load()
            .viewModel
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /**
     * The name of the icon as `HocalIcons` knows it; `null` shows none. No icon is shown either while no file of
     * that name exists in [iconSize].
     */
    var icon: String?
        get() = viewModel.icon.get()
        set(value) = viewModel.icon.set(value)

    /** The property of [icon]. */
    val iconProperty: StringProperty get() = viewModel.icon

    /** The edge length in pixels of the icon, 48 at first. */
    var iconSize: Int
        get() = viewModel.iconSize.get()
        set(value) = viewModel.iconSize.set(value)

    /** The property of [iconSize]. */
    val iconSizeProperty: IntegerProperty get() = viewModel.iconSize

    /** The title, shown bold on one line. */
    var title: String?
        get() = viewModel.title.get()
        set(value) = viewModel.title.set(value)

    /** The property of [title]. */
    val titleProperty: StringProperty get() = viewModel.title

    /** The description below the title. */
    var description: String?
        get() = viewModel.description.get()
        set(value) = viewModel.description.set(value)

    /** The property of [description]. */
    val descriptionProperty: StringProperty get() = viewModel.description

    /** What the entry does, shown in the tooltip above the description; `null` for none. */
    var hint: String?
        get() = viewModel.hint.get()
        set(value) = viewModel.hint.set(value)

    /** The property of [hint]. */
    val hintProperty: StringProperty get() = viewModel.hint

    /** The height of the button, 64 at first. */
    var entryHeight: Double
        get() = viewModel.entryHeight.get()
        set(value) = viewModel.entryHeight.set(value)

    /** The property of [entryHeight]. */
    val entryHeightProperty: DoubleProperty get() = viewModel.entryHeight

    /** The font size of the title in pixels, 14 at first. */
    var titleSize: Double
        get() = viewModel.titleSize.get()
        set(value) = viewModel.titleSize.set(value)

    /** The property of [titleSize]. */
    val titleSizeProperty: DoubleProperty get() = viewModel.titleSize

    /** Whether the description wraps; if not, it is cut with an ellipsis and shown in a tooltip. */
    var wrapDescription: Boolean
        get() = viewModel.wrapDescription.get()
        set(value) = viewModel.wrapDescription.set(value)

    /** The property of [wrapDescription]. */
    val wrapDescriptionProperty: BooleanProperty get() = viewModel.wrapDescription
}
