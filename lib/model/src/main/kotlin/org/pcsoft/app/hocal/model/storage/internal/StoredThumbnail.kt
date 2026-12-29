/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.model.storage.internal

import org.pcsoft.app.hocal.model.project.ProjectNameRules

/**
 * A thumbnail as the storage keeps it: the bytes of one file and the extension that tells what they are. The storage does
 * not look into it.
 *
 * @property format the file extension, without the dot.
 * @property content the bytes of the file.
 * @throws IllegalArgumentException if the format is no valid extension.
 */
class StoredThumbnail(val format: String, val content: ByteArray) {

    init {
        require(ProjectNameRules.isValidExtension(format)) { "Invalid format: '$format'" }
    }
}
