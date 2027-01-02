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

import javafx.event.Event
import javafx.scene.Node
import javafx.scene.input.MouseButton
import javafx.scene.input.MouseEvent

/** Marks on a video timeline as the mouse does with the shortcut key. Call it on the FX thread. */
object TimelineSupport {

    /**
     * Presses, releases and clicks the primary button with Ctrl on [target].
     *
     * @param x where in [target], in its own coordinates
     */
    fun mark(target: Node, x: Double) {
        val y = target.layoutBounds.height / 2
        val scene = target.localToScene(x, y)
        val screen = target.localToScreen(x, y)
        listOf(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED).forEach { type ->
            val pressed = type == MouseEvent.MOUSE_PRESSED
            Event.fireEvent(
                target,
                MouseEvent(
                    type, scene.x, scene.y, screen.x, screen.y, MouseButton.PRIMARY, 1,
                    false, true, false, false, pressed, false, false, false, false, true, null,
                ),
            )
        }
    }
}
