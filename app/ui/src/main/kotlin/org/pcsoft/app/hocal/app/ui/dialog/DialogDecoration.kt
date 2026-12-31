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

package org.pcsoft.app.hocal.app.ui.dialog

import javafx.scene.control.Dialog
import javafx.stage.Stage
import org.pcsoft.app.hocal.app.HocalIcons

/**
 * Gives the window of a dialog the icon [name], as soon as the dialog is about to be shown, instead of the icon
 * Java FX would take over. The icon is resolved through [HocalIcons].
 *
 * @param name the name of the icon, without size and extension
 * @param size the edge length in pixels of the icon file to use
 * @throws IllegalArgumentException when the dialog is shown and no such icon exists
 */
internal fun Dialog<*>.useIcon(name: String, size: Int = 32) {
    setOnShowing { (dialogPane.scene.window as? Stage)?.icons?.setAll(HocalIcons.image(name, size)) }
}
