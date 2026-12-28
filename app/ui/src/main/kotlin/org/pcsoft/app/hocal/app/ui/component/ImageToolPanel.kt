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

import javafx.beans.property.ReadOnlyObjectProperty
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool

/**
 * The panel of the image tools: an [ImageOperationPanel] of the tools used with the mouse on the image. Exactly one
 * tool is active, the first one at first.
 *
 * @param tools The tools in the order they are shown; only tests and demos pass it.
 */
class ImageToolPanel(tools: List<ImageTool> = ImageTool.standard()) : ImageOperationPanel<ImageTool>(tools) {

    /** The tool the user has chosen; `null` only without any tool. */
    val activeTool: ImageTool? get() = selectedOperation

    /** The property of [activeTool]. */
    val activeToolProperty: ReadOnlyObjectProperty<ImageTool?> get() = selectedOperationProperty
}
