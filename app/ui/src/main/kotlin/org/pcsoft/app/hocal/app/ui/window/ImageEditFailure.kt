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

/** Why [ImageEditorWindowController] could not store an edit of an image. */
internal sealed class ImageEditFailure {

    /** The medium has as many versions as a medium may have. */
    data object Full : ImageEditFailure()

    /**
     * The edit could not be computed or written.
     *
     * @property reason the message of the error
     */
    data class NotStored(val reason: String) : ImageEditFailure()
}
