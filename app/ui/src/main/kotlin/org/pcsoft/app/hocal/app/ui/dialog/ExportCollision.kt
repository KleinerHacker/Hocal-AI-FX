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

/** The answer of the user to the question what happens with files that exist already in the folder of an export. */
enum class ExportCollision {
    /** Keep the existing files and give the exported ones another name, ` (2)`, ` (3)` and so on; the default. */
    RENAME,

    /** Replace the existing files with the exported ones. */
    OVERWRITE,

    /** Keep the existing files and do not export the media that would collide. */
    SKIP,

    /** Stop the export before anything is written; also the answer of ESC and the close button. */
    CANCEL,
}
