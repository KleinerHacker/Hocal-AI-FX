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
import javafx.beans.property.ReadOnlyObjectProperty
import javafx.scene.control.Accordion
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageOperation

/**
 * A panel of image operations of one kind (Component, View, ViewModel): one [ImageOperationGroupPane] per group, one
 * [ImageOperationButton] per operation. At most one group is open, the first one at first.
 *
 * At most one operation is selected; choosing another one replaces it, and the selection cannot be taken back. A panel
 * that preselects starts with the first operation selected, otherwise none is selected until the user chooses one.
 * See [selectedOperation].
 *
 * The panes belong to the component and must not be changed from outside. Its content lives in
 * `ImageOperationPanelView.fxml`. Every kind of operations has a panel of its own that derives from this class,
 * see [ImageToolPanel].
 *
 * @param T The kind of the operations.
 * @param operations The operations in the order they are shown; the groups follow the order of their first operation.
 * @param preselected Whether the first operation is selected as soon as the operations are shown.
 */
abstract class ImageOperationPanel<T : ImageOperation>(
    operations: List<T>,
    private val preselected: Boolean = true,
) : Accordion() {

    private val view: ImageOperationPanelView

    /** The property of [selectedOperation]. */
    val selectedOperationProperty: ReadOnlyObjectProperty<T?>

    init {
        // fx:root: this instance is both the node and the root of its own FXML file.
        val tuple = FluentViewLoader.fxmlView(ImageOperationPanelView::class.java)
            .root(this)
            .load()
        view = tuple.codeBehind
        showOperations(operations)
        // Only buttons of [operations] can be selected, so the selection is always a T.
        @Suppress("UNCHECKED_CAST")
        val selection = tuple.viewModel.selectedOperation.readOnlyProperty as ReadOnlyObjectProperty<T?>
        selectedOperationProperty = selection
        // The loader took the fx:id of the root as the id; freed again, so the fx:id of a caller becomes the id.
        id = null
    }

    /** The operation the user has chosen; `null` without any operation and, without preselection, before a choice. */
    val selectedOperation: T? get() = selectedOperationProperty.get()

    /**
     * The id of the open group, `null` while all groups are closed. Writing the id of a group opens it, any other value
     * closes all.
     */
    var expandedGroup: String?
        get() = panes.firstOrNull { it.isExpanded }?.let { (it as ImageOperationGroupPane).group?.id }
        set(value) {
            val pane = panes.firstOrNull { (it as ImageOperationGroupPane).group?.id == value }
            panes.forEach { it.isExpanded = it === pane }
            expandedPane = pane
        }

    /** Shows [operations]; for a subclass that gets its operations after its construction, which does so once. */
    protected fun showOperations(operations: List<T>) {
        view.showOperations(operations, preselected)
    }
}
