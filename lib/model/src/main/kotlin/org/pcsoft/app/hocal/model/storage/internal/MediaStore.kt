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

package org.pcsoft.app.hocal.model.storage.internal

import java.util.UUID
import org.pcsoft.app.hocal.thumbnail.Thumbnail

/**
 * Holds the media content of one open project, addressed by the UUID of the history entry. Every opened or
 * newly created project has its own store, and [close] discards it with everything in it.
 *
 * Beside its content an entry may have a thumbnail. It belongs to exactly this content: it cannot be stored without
 * it, goes along when the content is copied, and is gone when the content is replaced or removed.
 *
 * A store is not thread safe.
 */
interface MediaStore : AutoCloseable {

    /**
     * Stores [content] under [id], replacing what was stored there before, the thumbnail included.
     */
    fun write(id: UUID, content: ByteArray)

    /**
     * The content stored under [id].
     *
     * @throws NoSuchElementException if nothing is stored under [id].
     */
    fun read(id: UUID): ByteArray

    /**
     * Whether content is stored under [id].
     */
    operator fun contains(id: UUID): Boolean

    /**
     * Number of bytes of the content stored under [id].
     *
     * @throws NoSuchElementException if nothing is stored under [id].
     */
    fun size(id: UUID): Long

    /**
     * CRC-32 of the content stored under [id].
     *
     * @throws NoSuchElementException if nothing is stored under [id].
     */
    fun crc(id: UUID): Long

    /**
     * Stores the content of [source] under [target] as well, together with its thumbnail if it has one, replacing what
     * was stored there before.
     *
     * @throws NoSuchElementException if nothing is stored under [source].
     */
    fun copy(source: UUID, target: UUID)

    /**
     * Stores [thumbnail] as the thumbnail of the content under [id], replacing the previous one.
     *
     * @throws NoSuchElementException if nothing is stored under [id].
     */
    fun writeThumbnail(id: UUID, thumbnail: Thumbnail)

    /**
     * The thumbnail of the content under [id], or `null` if there is none.
     *
     * @throws org.pcsoft.app.hocal.model.storage.ProjectFileException if the stored thumbnail is damaged or lost.
     */
    fun readThumbnail(id: UUID): Thumbnail?

    /**
     * Whether a thumbnail is stored for the content under [id].
     */
    fun hasThumbnail(id: UUID): Boolean

    /**
     * Removes the content stored under [id] and its thumbnail, if there are any.
     */
    fun remove(id: UUID)

    /**
     * Removes all content.
     */
    fun clear()

    /**
     * Discards the store and its content.
     */
    override fun close()
}
