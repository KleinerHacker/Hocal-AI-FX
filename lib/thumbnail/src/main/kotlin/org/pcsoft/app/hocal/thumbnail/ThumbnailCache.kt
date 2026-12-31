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

import java.util.UUID

/**
 * Keeps thumbnails in memory, addressed by the id of their history entry, up to [maxSize] bytes in total. If
 * there is no room left, the thumbnails that were not asked for the longest are dropped.
 *
 * Several threads may use a cache at once. The thumbnails are handed out as they are held.
 *
 * @property maxSize Largest number of bytes held; a single thumbnail larger than that is not kept.
 */
class ThumbnailCache(val maxSize: Long = DEFAULT_MAX_SIZE) {

    // In the order of the last access, the oldest first.
    private val entries = LinkedHashMap<UUID, Thumbnail>(16, 0.75f, true)

    init {
        require(maxSize > 0) { "The cache needs a positive size" }
    }

    /** Number of bytes held at the moment. */
    @get:Synchronized
    var size: Long = 0
        private set

    /**
     * The thumbnail kept under [id], or the one [create] returns, which is kept from then on. If [create] fails,
     * nothing is kept. [create] runs outside of the lock, so a slow one does not hold up other threads; two threads
     * that miss the same thumbnail at the same time may both create it.
     */
    fun getOrCreate(id: UUID, create: () -> Thumbnail): Thumbnail = get(id) ?: create().also { put(id, it) }

    /** Drops the thumbnail kept under [id], if there is any. */
    @Synchronized
    fun remove(id: UUID) {
        entries.remove(id)?.let { size -= it.content.size }
    }

    /** Drops every thumbnail. */
    @Synchronized
    fun clear() {
        entries.clear()
        size = 0
    }

    @Synchronized
    private fun get(id: UUID): Thumbnail? = entries[id]

    @Synchronized
    private fun put(id: UUID, thumbnail: Thumbnail) {
        remove(id)
        if (thumbnail.content.size > maxSize) return
        entries[id] = thumbnail
        size += thumbnail.content.size
        val oldest = entries.values.iterator()
        while (size > maxSize) {
            size -= oldest.next().content.size
            oldest.remove()
        }
    }

    /** The default bound. */
    companion object {
        /** Default of [maxSize]: 32 MiB. */
        const val DEFAULT_MAX_SIZE: Long = 32L * 1024 * 1024
    }
}
