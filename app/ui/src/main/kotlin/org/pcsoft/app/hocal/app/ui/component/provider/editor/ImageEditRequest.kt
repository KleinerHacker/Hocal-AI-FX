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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import javafx.scene.image.Image
import org.pcsoft.app.hocal.async.AsyncTaskBuilder

/**
 * An edit of an image the user asked for and that is computed later, in the background. It holds what is fixed when the
 * user asks for it - the name and the settings - and the steps that compute it from the picture that is there when they
 * run. Every kind of [ImageOperation] ends in one.
 *
 * @property kind The kind of the task that computes it, see `TaskKinds`.
 * @property name The name of the history entry, in the language of the user interface.
 * @param steps Adds the steps to a task; they get the picture from `input` and hand the edit to `result`.
 */
class ImageEditRequest(
    val kind: String,
    val name: String,
    private val steps: AsyncTaskBuilder.(input: () -> Image, result: (ImageEdit) -> Unit) -> Unit,
) {
    /**
     * Adds the steps of this edit to [task].
     *
     * @param input Gives the picture the edit works on; only the steps call it, when they run.
     * @param result Takes the computed edit, called by the last step.
     */
    fun addTo(task: AsyncTaskBuilder, input: () -> Image, result: (ImageEdit) -> Unit) = task.steps(input, result)
}
