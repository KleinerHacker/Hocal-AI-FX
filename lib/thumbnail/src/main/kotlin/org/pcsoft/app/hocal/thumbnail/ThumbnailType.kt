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

package org.pcsoft.app.hocal.thumbnail

/**
 * The kinds of thumbnails. The kind decides how a thumbnail is shown; a new kind needs a [ThumbnailCreator] of its own.
 *
 * How the content of a kind is encoded is a matter of its creator and its renderer alone.
 *
 * @property key the name, in lower case letters and digits, the kind is stored under.
 */
enum class ThumbnailType(val key: String) {

    /** A still picture. */
    IMAGE("image"),

    /** An animated preview of a video. */
    VIDEO("video");

    /** Finds a kind by its name. */
    companion object {
        /** The kind stored under [key], `null` if none is. */
        fun forKey(key: String): ThumbnailType? = entries.firstOrNull { it.key == key }
    }
}
