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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.video.ContentSource
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.Executor
import javax.imageio.ImageIO

/**
 * Tests of [ThumbnailGenerator]. They collect the background work and run it themselves, so every state in between can
 * be looked at.
 */
class ThumbnailGeneratorTest {

    private val first = UUID.fromString("00000000-0000-4000-8000-000000000001")
    private val second = UUID.fromString("00000000-0000-4000-8000-000000000002")

    private val picture: ByteArray = ByteArrayOutputStream().also {
        check(ImageIO.write(BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB), "png", it))
    }.toByteArray()

    private val work = ArrayDeque<Runnable>()
    private val generator = ThumbnailGenerator(Executor { work.add(it) })
    private val results = ArrayList<Pair<UUID, Result<Thumbnail>>>()

    private fun request(id: UUID, extension: String = "png", read: () -> ByteArray = { picture }) =
        generator.request(id, extension, { read().asSource() }) { results += id to it }

    private fun finishWork() {
        while (work.isNotEmpty()) work.removeFirst().run()
    }

    /**
     * Use case: thumbnails of several pictures are requested. The request returns before anything is read; later every
     * picture gets its thumbnail, in the order of the requests.
     */
    @Test
    fun `requested thumbnails arrive later`() {
        var reads = 0
        val read = { reads++; picture }
        request(first, read = read)
        request(second, read = read)
        assertEquals(0, reads)
        assertTrue(results.isEmpty())

        finishWork()

        assertEquals(listOf(first, second), results.map { it.first })
        assertTrue(results.all { ImageThumbnailCreator().isUsable(it.second.getOrThrow()) })
    }

    /**
     * Use case: the same picture is requested again while it waits, after it was created and after it failed. It is created
     * once, and there is one result.
     */
    @Test
    fun `a picture is created once`() {
        request(first)
        request(first)
        request(second) { "no picture".toByteArray() }
        finishWork()
        request(first)
        request(second)

        assertTrue(work.isEmpty())
        assertEquals(listOf(first, second), results.map { it.first })
    }

    /**
     * Use case: a picture is damaged, one of an unknown type and one that cannot be read. Each is reported with its own
     * error, and the next one still gets its thumbnail.
     */
    @Test
    fun `a failure is reported and stops nothing`() {
        val failure = IOException("disk failure")
        request(UUID.fromString("00000000-0000-4000-8000-000000000003")) { "no picture".toByteArray() }
        request(UUID.fromString("00000000-0000-4000-8000-000000000004"), "mp4")
        request(first) { throw failure }
        request(second)

        finishWork()

        val errors = results.map { it.second.exceptionOrNull() }
        assertTrue(errors[0] is ThumbnailException)
        assertTrue(errors[1] is ThumbnailException)
        assertSame(failure, errors[2])
        assertTrue(results[3].second.isSuccess)
    }

    /**
     * Use case: the project is replaced while one picture is being created and another waits. The first is dropped, the
     * second is not even read, and both can be requested again afterwards.
     */
    @Test
    fun `cancelling drops what runs and what waits`() {
        var secondRead = false
        request(first) {
            generator.cancelAll()
            picture
        }
        request(second) {
            secondRead = true
            picture
        }

        finishWork()
        assertTrue(results.isEmpty())
        assertFalse(secondRead)

        request(first)
        request(second)
        finishWork()
        assertEquals(listOf(first, second), results.map { it.first })
    }

    /**
     * Use case: a creator that may be interrupted runs on the executor of its medium. An interrupted creation is no
     * result: run again, it creates the thumbnail and reports it once.
     */
    @Test
    fun `an interrupted creation is run again`() {
        val interruptible = ArrayList<Pair<UUID, Runnable>>()
        val generator = ThumbnailGenerator(Executor { work.add(it) }, { id -> Executor { interruptible += id to it } })
        var runs = 0
        generator.creators = listOf(
            object : ThumbnailCreator {
                override val type = ThumbnailType.VIDEO
                override val interruptible = true

                override fun supports(extension: String) = true

                override fun create(content: ContentSource): Thumbnail {
                    if (++runs == 1) throw InterruptedException()
                    return Thumbnail(type, ByteArray(1))
                }

                override fun isUsable(thumbnail: Thumbnail) = true
            },
        )

        generator.request(first, "mp4", { picture.asSource() }) { results += first to it }
        assertTrue(work.isEmpty())
        val (id, task) = interruptible.single()
        assertEquals(first, id)

        task.run()
        assertTrue(results.isEmpty())
        task.run()
        task.run()

        assertEquals(2, runs)
        assertTrue(results.single().second.isSuccess)
    }

    /** Use case: which types get a thumbnail follows the creators. */
    @Test
    fun `the creators decide what is supported`() {
        assertTrue(generator.supports("png"))
        assertFalse(generator.supports("mp4"))

        generator.creators = emptyList()

        assertFalse(generator.supports("png"))
    }
}
