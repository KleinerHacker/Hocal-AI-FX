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

import java.util.UUID

/**
 * Holds the media content of one open project, addressed by the UUID of the history entry. Every opened or
 * newly created project has its own store, and [close] discards it with everything in it.
 *
 * A store is not thread safe.
 */
interface MediaStore : AutoCloseable {

    /**
     * Stores [content] under [id], replacing what was stored there before.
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
     * Stores the content of [source] under [target] as well, replacing what was stored there before.
     *
     * @throws NoSuchElementException if nothing is stored under [source].
     */
    fun copy(source: UUID, target: UUID)

    /**
     * Removes the content stored under [id], if there is any.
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
