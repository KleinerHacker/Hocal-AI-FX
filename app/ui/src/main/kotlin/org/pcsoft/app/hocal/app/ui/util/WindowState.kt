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

import javafx.application.Platform
import javafx.stage.Stage

/**
 * Keeps this stage in the normal state: a maximized or minimized state is taken back at once. For a window that offers
 * no caption button for either, but that the window system or a double click on the caption bar may still ask for it.
 */
fun Stage.keepNormalState() {
    maximizedProperty().addListener { _, _, maximized -> if (maximized) Platform.runLater { isMaximized = false } }
    iconifiedProperty().addListener { _, _, iconified -> if (iconified) Platform.runLater { isIconified = false } }
}
