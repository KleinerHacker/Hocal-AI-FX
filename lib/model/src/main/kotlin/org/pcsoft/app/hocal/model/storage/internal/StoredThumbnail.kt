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
 * A thumbnail as the storage keeps it: the bytes of one file and the name of its kind, which ends the name of the file.
 * The storage neither looks into the bytes nor knows the kinds.
 *
 * @property kind the name of the kind, formed like a file extension.
 * @property content the bytes of the file.
 * @throws IllegalArgumentException if the kind cannot be a file extension.
 */
class StoredThumbnail(val kind: String, val content: ByteArray) {

    init {
        require(ProjectNameRules.isValidExtension(kind)) { "Invalid kind: '$kind'" }
    }
}
