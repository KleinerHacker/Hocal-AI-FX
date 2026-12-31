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

import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.paint.Color
import javafx.stage.Stage
import javafx.stage.StageStyle
import org.pcsoft.framework.panelium.chrome.ChromePane

/**
 * Gives this stage the window frame of PaneliumFX: [root] becomes the root of a transparent scene on a transparent,
 * undecorated stage, and draws caption bar, border and shadow itself. Every window of the application is set up this way,
 * so that the frame can be styled like the rest. Has to be called before the stage is shown.
 *
 * @param root the root of the FXML of the window, a [ChromePane]
 * @return the new scene of the stage
 * @throws IllegalArgumentException if the root is no [ChromePane].
 */
fun Stage.useChromeFrame(root: Parent): Scene {
    val chrome = requireNotNull(root as? ChromePane) { "The root of a window must be a ChromePane, not $root" }
    initStyle(StageStyle.TRANSPARENT)
    val framed = Scene(chrome).apply { fill = Color.TRANSPARENT }
    scene = framed
    chrome.attachStage(this)
    return framed
}
