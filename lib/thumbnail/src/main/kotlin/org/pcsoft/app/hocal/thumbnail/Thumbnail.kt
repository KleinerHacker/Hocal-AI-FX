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

package org.pcsoft.app.hocal.thumbnail

/**
 * A created thumbnail.
 *
 * @property type the kind, which decides how it is shown.
 * @property format the file extension that tells how [content] is encoded, one of the formats of [type].
 * @property content the bytes of the thumbnail; they are handed out without a copy and must not be changed.
 */
class Thumbnail(val type: ThumbnailType, val format: String, val content: ByteArray) {

    init {
        require(format in type.formats) { "'$format' is no format of $type" }
    }
}
