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

import java.io.InputStream

/**
 * Creates the thumbnails of one kind of media and tells which stored ones are usable. A new kind needs an implementation
 * of this interface, its [ThumbnailType] if there is none yet, and an entry in the list of creators.
 *
 * All creators of the same [type] accept the same thumbnails. A creator holds no state, so several threads may use it at
 * once.
 */
interface ThumbnailCreator {

    /** The kind of the thumbnails this creator makes. */
    val type: ThumbnailType

    /**
     * Whether this creator reads files with [extension], given without the dot; capitals do not matter.
     */
    fun supports(extension: String): Boolean

    /**
     * Creates the thumbnail of the media file in [content]. The stream is read, but left open.
     *
     * @throws ThumbnailException if [content] cannot be decoded.
     * @throws java.io.IOException if [content] cannot be read.
     */
    fun create(content: InputStream): Thumbnail

    /**
     * Whether [thumbnail], of the kind of this creator and read from somewhere, can be shown. One that cannot has to be
     * created again.
     */
    fun isUsable(thumbnail: Thumbnail): Boolean

    /** The known creators. */
    companion object {
        private val creators: List<ThumbnailCreator> = listOf(ImageThumbnailCreator())

        /**
         * The creator for files with [extension], given without the dot, or `null` if media of this type get no
         * thumbnail.
         */
        fun forExtension(extension: String): ThumbnailCreator? = creators.firstOrNull { it.supports(extension) }

        /**
         * The thumbnail that was stored as [content] with [format], or `null` if the format is unknown or the content
         * cannot be shown.
         */
        fun restore(format: String, content: ByteArray): Thumbnail? {
            val type = ThumbnailType.forFormat(format) ?: return null
            val thumbnail = Thumbnail(type, format, content)
            return thumbnail.takeIf { creators.any { it.type == type && it.isUsable(thumbnail) } }
        }
    }
}
