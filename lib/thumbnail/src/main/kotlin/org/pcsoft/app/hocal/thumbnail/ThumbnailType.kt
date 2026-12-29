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
 * The kinds of thumbnails. The kind decides how a thumbnail is shown; a new kind needs a [ThumbnailCreator] of its own.
 *
 * @property formats the file extensions, without the dot and in lower case, a thumbnail of this kind is stored with.
 */
enum class ThumbnailType(val formats: Set<String>) {

    /** A still picture. */
    IMAGE(setOf("png"));

    /** Finds a kind by a format. */
    companion object {
        /** The kind whose thumbnails are stored with [format], `null` if none is. */
        fun forFormat(format: String): ThumbnailType? = entries.firstOrNull { format in it.formats }
    }
}
