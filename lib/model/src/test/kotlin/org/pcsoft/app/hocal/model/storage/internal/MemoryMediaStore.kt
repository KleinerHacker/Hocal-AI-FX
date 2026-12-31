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
import java.util.zip.CRC32
import org.pcsoft.app.hocal.thumbnail.Thumbnail

/**
 * A [MediaStore] in memory, for the tests only.
 */
class MemoryMediaStore : MediaStore {

    private val contents = LinkedHashMap<UUID, ByteArray>()
    private val thumbnails = LinkedHashMap<UUID, Thumbnail>()

    /** The ids content is stored under. */
    val ids: Set<UUID> get() = contents.keys.toSet()

    /** The ids a thumbnail is stored for. */
    val thumbnailIds: Set<UUID> get() = thumbnails.keys.toSet()

    override fun write(id: UUID, content: ByteArray) {
        contents[id] = content.copyOf()
        thumbnails.remove(id)
    }

    override fun read(id: UUID): ByteArray = contents.getValue(id).copyOf()

    override fun contains(id: UUID): Boolean = id in contents

    override fun size(id: UUID): Long = contents.getValue(id).size.toLong()

    override fun crc(id: UUID): Long = CRC32().apply { update(contents.getValue(id)) }.value

    override fun copy(source: UUID, target: UUID) {
        write(target, contents.getValue(source))
        thumbnails[source]?.let { thumbnails[target] = Thumbnail(it.type, it.content.copyOf()) }
    }

    override fun writeThumbnail(id: UUID, thumbnail: Thumbnail) {
        if (id !in contents) throw NoSuchElementException("No media content for $id")
        thumbnails[id] = Thumbnail(thumbnail.type, thumbnail.content.copyOf())
    }

    override fun readThumbnail(id: UUID): Thumbnail? =
        thumbnails[id]?.let { Thumbnail(it.type, it.content.copyOf()) }

    override fun hasThumbnail(id: UUID): Boolean = id in thumbnails

    override fun remove(id: UUID) {
        contents.remove(id)
        thumbnails.remove(id)
    }

    override fun clear() {
        contents.clear()
        thumbnails.clear()
    }

    override fun close() = clear()
}
