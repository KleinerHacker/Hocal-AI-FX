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
import org.pcsoft.app.hocal.async.AsyncScope

/**
 * An edit of an image the user asked for and that is computed later, in the background. It holds what is fixed when the
 * user asks for it - the name and the settings - and the computation that makes it from the picture that is there when
 * it runs. Every kind of [ImageOperation] ends in one.
 *
 * @property kind The kind of the task that computes it, see `TaskKinds`.
 * @property name The name of the history entry, in the language of the user interface.
 * @param computation Computes the edit from a picture, as steps of the task it runs in.
 */
class ImageEditRequest(
    val kind: String,
    val name: String,
    private val computation: AsyncScope.(image: Image) -> ImageEdit,
) {
    /**
     * Computes this edit from [image].
     *
     * @param scope The task the steps of the computation run in.
     * @param image The picture the edit works on; it stays as it is.
     */
    fun asyncApply(scope: AsyncScope, image: Image): ImageEdit = scope.computation(image)
}
