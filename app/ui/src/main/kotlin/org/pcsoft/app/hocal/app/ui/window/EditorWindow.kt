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

package org.pcsoft.app.hocal.app.ui.window

import javafx.stage.Screen
import javafx.stage.Stage
import javafx.stage.Window
import org.pcsoft.app.hocal.app.ui.util.NormalBounds
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel

/**
 * A window that shows and edits one medium. It has no owner and is not modal, so it has an entry of its own in the task
 * bar. The [EditorWindows] of a main window hold at most one per medium.
 */
abstract class EditorWindow : Stage() {

    /** The medium of the window; set before the window is shown and again when the medium is moved. */
    abstract var media: ProjectMediaModel?

    /** The bounds of the window in its normal state, set up by the window itself. */
    internal abstract val normalBounds: NormalBounds

    /**
     * Places the window over the middle of [anchor] without making [anchor] its owner; called before the window is
     * shown. A window with a remembered position stays there, and if it could not be reached over [anchor], it keeps
     * its default place.
     */
    fun centerOver(anchor: Window) {
        if (normalBounds.positionRestored) return
        val left = anchor.x + (anchor.width - width) / 2
        val top = anchor.y + (anchor.height - height) / 2
        if (WindowPlacement.isReachable(left, top, width, Screen.getScreens().map { it.visualBounds })) {
            x = left
            y = top
        }
    }
}
