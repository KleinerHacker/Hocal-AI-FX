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

package org.pcsoft.app.hocal.app.ui.util

import javafx.stage.Screen
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.data.WindowBounds
import org.pcsoft.app.hocal.app.ui.window.WindowPlacement

/**
 * The remembered place of a [Stage]: it gives the stage its bounds and maximized state before it is shown and follows
 * the bounds it has in its normal state from then on. A maximized, minimized or full screen window does not replace the
 * bounds it comes back to.
 *
 * The size is limited to the screens. The position is used only if the window can be reached there, otherwise the stage
 * is centered.
 *
 * @param stage the stage that is not shown yet
 * @param bounds the remembered bounds
 * @param maximized whether the window was maximized
 * @param minWidth the smallest width of the window
 * @param minHeight the smallest height of the window
 */
class NormalBounds(
    private val stage: Stage,
    bounds: WindowBounds,
    maximized: Boolean,
    minWidth: Double,
    minHeight: Double,
) {
    /** `true` if the stage stands at the remembered position. */
    val positionRestored: Boolean

    private var x = 0.0
    private var y = 0.0
    private var width = 0.0
    private var height = 0.0

    init {
        val screens = Screen.getScreens().map { it.visualBounds }
        val (limitedWidth, limitedHeight) =
            WindowPlacement.limitSize(bounds.width, bounds.height, minWidth, minHeight, screens)
        stage.width = limitedWidth
        stage.height = limitedHeight

        val left = bounds.x
        val top = bounds.y
        positionRestored =
            left != null && top != null && WindowPlacement.isReachable(left, top, limitedWidth, screens)
        if (positionRestored) {
            stage.x = checkNotNull(left)
            stage.y = checkNotNull(top)
        } else {
            stage.centerOnScreen()
        }
        stage.isMaximized = maximized

        x = stage.x
        y = stage.y
        width = stage.width
        height = stage.height

        stage.xProperty().addListener { _, _, value -> if (isNormal()) x = value.toDouble() }
        stage.yProperty().addListener { _, _, value -> if (isNormal()) y = value.toDouble() }
        stage.widthProperty().addListener { _, _, value -> if (isNormal()) width = value.toDouble() }
        stage.heightProperty().addListener { _, _, value -> if (isNormal()) height = value.toDouble() }
    }

    /** The bounds the window has in its normal state. */
    fun current() = WindowBounds(x = x, y = y, width = width, height = height)

    private fun isNormal() = !stage.isMaximized && !stage.isIconified && !stage.isFullScreen
}
