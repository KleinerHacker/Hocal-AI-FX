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

import javafx.geometry.Point2D
import javafx.stage.Stage
import org.testfx.api.FxRobot
import org.testfx.util.WaitForAsyncUtils

/**
 * Double clicks on a free spot of the caption bar of [window], as a user does who wants to maximize it. The frame puts a
 * margin of 12 around the window for its shadow, and its caption bar is 34 high.
 */
fun FxRobot.doubleClickCaption(window: Stage) {
    doubleClickOn(Point2D(window.x + window.width / 3, window.y + 29))
    WaitForAsyncUtils.waitForFxEvents()
}
