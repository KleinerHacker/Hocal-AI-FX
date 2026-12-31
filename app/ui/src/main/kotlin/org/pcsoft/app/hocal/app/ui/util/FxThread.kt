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

/**
 * Runs [action] on the Java FX application thread.
 *
 * On that thread the action runs at once, so the caller sees its effect when the call returns; from any other thread
 * it is queued with [Platform.runLater] and runs later. A global registry may notify on any thread, while the
 * properties of a component belong to the FX thread, see the skill `fx-component-lifecycle`.
 *
 * @param action the work to do on the FX thread
 */
internal fun runOnFxThread(action: () -> Unit) {
    if (Platform.isFxApplicationThread()) action() else Platform.runLater(action)
}
