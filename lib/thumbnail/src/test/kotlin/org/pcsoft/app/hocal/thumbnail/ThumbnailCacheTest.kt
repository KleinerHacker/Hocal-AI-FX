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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.util.UUID

/**
 * Tests of [ThumbnailCache].
 */
class ThumbnailCacheTest {

    private val first = UUID.fromString("11111111-1111-4111-8111-111111111111")
    private val second = UUID.fromString("22222222-2222-4222-8222-222222222222")
    private val third = UUID.fromString("33333333-3333-4333-8333-333333333333")

    private var created = 0

    private fun ThumbnailCache.load(id: UUID, size: Int = 10): Thumbnail = getOrCreate(id) {
        created++
        Thumbnail(ThumbnailType.IMAGE, "png", ByteArray(size))
    }

    /**
     * Use case: a thumbnail asked for a second time comes from the cache and is not created again.
     */
    @Test
    fun `a thumbnail is created once`() {
        val cache = ThumbnailCache()

        val thumbnail = cache.load(first)

        assertSame(thumbnail, cache.load(first))
        assertEquals(1, created)
        assertEquals(10L, cache.size)
    }

    /**
     * Use case: the cache is full. The thumbnail not asked for the longest makes room, the others stay, and the bound
     * is never exceeded.
     */
    @Test
    fun `the oldest thumbnail makes room`() {
        val cache = ThumbnailCache(maxSize = 25)
        cache.load(first)
        cache.load(second)
        cache.load(first)

        cache.load(third)

        assertEquals(20L, cache.size)
        cache.load(first)
        cache.load(third)
        assertEquals(3, created)
        cache.load(second)
        assertEquals(4, created)
    }

    /**
     * Use case: a thumbnail larger than the whole cache is handed out, but not kept, and pushes nothing out.
     */
    @Test
    fun `a thumbnail larger than the cache is not kept`() {
        val cache = ThumbnailCache(maxSize = 25)
        cache.load(first)

        assertEquals(26, cache.load(second, 26).content.size)

        assertEquals(10L, cache.size)
        cache.load(first)
        assertEquals(2, created)
    }

    /**
     * Use case: a released thumbnail is gone and created again when it is needed; releasing an unknown one does nothing.
     */
    @Test
    fun `a removed thumbnail is created again`() {
        val cache = ThumbnailCache()
        cache.load(first)
        cache.load(second)

        cache.remove(first)
        cache.remove(third)

        assertEquals(10L, cache.size)
        cache.load(second)
        assertEquals(2, created)
        cache.load(first)
        assertEquals(3, created)
    }

    /**
     * Use case: another project is opened and nothing of the old one stays.
     */
    @Test
    fun `clearing drops everything`() {
        val cache = ThumbnailCache()
        cache.load(first)
        cache.load(second)

        cache.clear()

        assertEquals(0L, cache.size)
        cache.load(first)
        assertEquals(3, created)
    }

    /**
     * Use case: a failed creation reaches the caller and leaves nothing behind, so the next request tries again.
     */
    @Test
    fun `a failed creation is not kept`() {
        val cache = ThumbnailCache()

        assertThrows(ThumbnailException::class.java) { cache.getOrCreate(first) { throw ThumbnailException("damaged") } }

        assertEquals(0L, cache.size)
        cache.load(first)
        assertEquals(1, created)
    }

    /**
     * Use case: a cache without any room makes no sense and is refused.
     */
    @Test
    fun `a cache needs room`() {
        assertThrows(IllegalArgumentException::class.java) { ThumbnailCache(maxSize = 0) }
    }
}
