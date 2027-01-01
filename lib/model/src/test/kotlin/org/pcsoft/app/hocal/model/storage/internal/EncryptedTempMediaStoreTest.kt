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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.zip.CRC32
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType

/**
 * Tests of [EncryptedTempMediaStore].
 */
class EncryptedTempMediaStoreTest {

    @TempDir
    lateinit var parent: Path

    private val id = UUID.randomUUID()
    private val content = "clear media content that must never reach the disk".toByteArray()

    /**
     * Use case: content is stored, read back and described by the size and CRC of its clear form; writing
     * again replaces it.
     */
    @Test
    fun `content is stored and replaced`() {
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, content)

            assertTrue(id in store)
            assertArrayEquals(content, store.read(id))
            assertEquals(content.size.toLong(), store.size(id))
            assertEquals(CRC32().apply { update(content) }.value, store.crc(id))

            store.write(id, "other".toByteArray())
            assertArrayEquals("other".toByteArray(), store.read(id))
        }
    }

    /**
     * Use case: no file of the store holds the content in the clear.
     */
    @Test
    fun `nothing is written in the clear`() {
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, content)

            val files = Files.list(store.directory).use { it.toList() }

            assertEquals(1, files.size)
            assertFalse(String(Files.readAllBytes(files[0]), Charsets.ISO_8859_1).contains("clear media"))
        }
    }

    /**
     * Use case: a large content is streamed into the store and read again from any position, and no part of it stands
     * in the clear on disk.
     */
    @Test
    fun `a large content is read from any position`() {
        val large = ByteArray(300_000) { (it % 251).toByte() }
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, large.inputStream())

            store.open(id).use { channel ->
                assertEquals(large.size.toLong(), channel.size())
                val part = ByteBuffer.allocate(10)
                channel.position(200_000).read(part)
                assertArrayEquals(large.copyOfRange(200_000, 200_010), part.array())
                part.clear()
                channel.position(5).read(part)
                assertArrayEquals(large.copyOfRange(5, 15), part.array())
            }
            val file = Files.readAllBytes(store.directory.resolve(id.toString()))
            assertFalse(String(file, Charsets.ISO_8859_1).contains(String(large.copyOfRange(0, 64), Charsets.ISO_8859_1)))
        }
    }

    /**
     * Use case: a stream that fails while it is stored leaves neither content nor a file behind.
     */
    @Test
    fun `a failing stream stores nothing`() {
        EncryptedTempMediaStore(parent).use { store ->
            val failing = object : InputStream() {
                private var count = 0

                override fun read(): Int = if (count++ < 100_000) 1 else throw IOException("disk failure")
            }

            assertThrows(IOException::class.java) { store.write(id, failing) }

            assertFalse(id in store)
            assertFalse(Files.exists(store.directory.resolve(id.toString())))
        }
    }

    /**
     * Use case: a changed or cut temporary file of a content is reported as tampered with, when it is opened or when the
     * changed part is read.
     */
    @Test
    fun `a changed content file is reported`() {
        EncryptedTempMediaStore(parent).use { store ->
            val file = store.directory.resolve(id.toString())
            store.write(id, ByteArray(200_000) { 7 })
            val original = Files.readAllBytes(file)

            Files.write(file, original.copyOf(original.size - 1))
            assertThrows(TamperedProjectFileException::class.java) { store.open(id).close() }

            Files.write(file, original.copyOf().also { it[100] = (it[100] + 1).toByte() })
            assertThrows(TamperedProjectFileException::class.java) { store.read(id) }
        }
    }

    /**
     * Use case: every store has its own directory and its own one time password, so a file of one project
     * cannot be read by the store of another.
     */
    @Test
    fun `another store cannot read a file`() {
        EncryptedTempMediaStore(parent).use { first ->
            EncryptedTempMediaStore(parent).use { second ->
                assertNotEquals(first.directory, second.directory)
                first.write(id, content)
                second.write(id, content)

                Files.write(second.directory.resolve(id.toString()), Files.readAllBytes(first.directory.resolve(id.toString())))

                assertThrows(TamperedProjectFileException::class.java) { second.read(id) }
            }
        }
    }

    /**
     * Use case: a temporary file that disappeared is reported.
     */
    @Test
    fun `a missing file is reported`() {
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, content)
            Files.delete(store.directory.resolve(id.toString()))

            assertThrows(DamagedProjectFileException::class.java) { store.read(id) }
        }
    }

    /**
     * Use case: removed and cleared content is gone, from the disk as well.
     */
    @Test
    fun `content is removed and cleared`() {
        EncryptedTempMediaStore(parent).use { store ->
            val other = UUID.randomUUID()
            store.write(id, content)
            store.write(other, content)

            store.remove(id)
            assertFalse(id in store)
            assertFalse(Files.exists(store.directory.resolve(id.toString())))
            assertThrows(NoSuchElementException::class.java) { store.read(id) }

            store.clear()
            assertFalse(other in store)
            assertEquals(0L, Files.list(store.directory).use { it.count() })
        }
    }

    /**
     * Use case: closing deletes the directory with every file, an unknown leftover included; a second close
     * does nothing and the store cannot be used any more.
     */
    @Test
    fun `closing discards everything`() {
        val store = EncryptedTempMediaStore(parent)
        store.write(id, content)
        Files.createFile(store.directory.resolve("leftover"))

        store.close()
        store.close()

        assertFalse(Files.exists(store.directory))
        assertThrows(IllegalStateException::class.java) { store.read(id) }
        assertThrows(IllegalStateException::class.java) { store.write(id, content) }
    }

    /**
     * Use case: a save or an export reads the store while an import writes it. Several threads write content of their own
     * and read content that is there already, all at once; every read returns the complete content and nothing is lost.
     */
    @Test
    fun `reading while writing returns complete content`() {
        EncryptedTempMediaStore(parent).use { store ->
            val existing = (0 until 20).associate { UUID.randomUUID() to ByteArray(2_000) { index -> (index % 251).toByte() } }
            existing.forEach { (key, bytes) -> store.write(key, bytes) }
            val added = (0 until 40).associate { UUID.randomUUID() to ByteArray(3_000) { index -> (index % 241).toByte() } }
            val failures = java.util.concurrent.ConcurrentLinkedQueue<Throwable>()
            val start = java.util.concurrent.CountDownLatch(1)

            val writers = added.entries.chunked(10).map { part ->
                Thread {
                    start.await()
                    runCatching { part.forEach { (key, bytes) -> store.write(key, bytes) } }.onFailure(failures::add)
                }
            }
            val readers = (0 until 4).map {
                Thread {
                    start.await()
                    runCatching {
                        repeat(10) {
                            existing.forEach { (key, bytes) -> assertArrayEquals(bytes, store.read(key)) }
                        }
                    }.onFailure(failures::add)
                }
            }
            (writers + readers).forEach(Thread::start)
            start.countDown()
            (writers + readers).forEach { it.join(30_000) }

            assertTrue(failures.isEmpty(), failures.joinToString { it.toString() })
            added.forEach { (key, bytes) -> assertArrayEquals(bytes, store.read(key)) }
        }
    }

    /**
     * Use case: content is copied under a second id; both can be read, and removing the original leaves the copy.
     */
    @Test
    fun `content is copied`() {
        EncryptedTempMediaStore(parent).use { store ->
            val copy = UUID.randomUUID()
            store.write(id, content)

            store.copy(id, copy)
            store.copy(id, id)
            store.remove(id)

            assertFalse(id in store)
            assertArrayEquals(content, store.read(copy))
            assertEquals(content.size.toLong(), store.size(copy))
            assertEquals(CRC32().apply { update(content) }.value, store.crc(copy))
        }
    }

    /**
     * Use case: a copy of content the store does not hold is refused.
     */
    @Test
    fun `copy of unknown content is refused`() {
        EncryptedTempMediaStore(parent).use { store ->
            assertThrows(NoSuchElementException::class.java) { store.copy(id, UUID.randomUUID()) }
        }
    }

    /**
     * Use case: a lost temporary file is reported as a damaged project while it is copied.
     */
    @Test
    fun `copy of a lost file is reported`() {
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, content)
            Files.delete(store.directory.resolve(id.toString()))

            assertThrows(DamagedProjectFileException::class.java) { store.copy(id, UUID.randomUUID()) }
        }
    }

    /**
     * Use case: content gets a thumbnail beside it, which is read back and can be replaced; the content itself is
     * untouched. Before that the store says that there is none.
     */
    @Test
    fun `a thumbnail is stored beside the content`() {
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, content)
            assertFalse(store.hasThumbnail(id))
            assertNull(store.readThumbnail(id))

            store.writeThumbnail(id, image("first".toByteArray()))
            store.writeThumbnail(id, image("second".toByteArray()))

            assertTrue(store.hasThumbnail(id))
            assertArrayEquals("second".toByteArray(), store.readThumbnail(id)!!.content)
            assertArrayEquals(content, store.read(id))
        }
    }

    /**
     * Use case: a thumbnail shows what the content is, so it is protected like the content and no file of the store
     * holds it in the clear.
     */
    @Test
    fun `no thumbnail is written in the clear`() {
        EncryptedTempMediaStore(parent).use { store ->
            store.write(id, content)
            store.writeThumbnail(id, image("clear thumbnail".toByteArray()))

            val files = Files.list(store.directory).use { it.toList() }

            assertEquals(2, files.size)
            files.forEach { assertFalse(String(Files.readAllBytes(it), Charsets.ISO_8859_1).contains("clear")) }
        }
    }

    /**
     * Use case: a thumbnail never exists without its content; one for an unknown id is refused.
     */
    @Test
    fun `a thumbnail needs content`() {
        EncryptedTempMediaStore(parent).use { store ->
            assertThrows(NoSuchElementException::class.java) { store.writeThumbnail(id, image(content)) }
            assertFalse(store.hasThumbnail(id))
        }
    }

    /**
     * Use case: a thumbnail belongs to one content. It is gone, from the disk as well, when the content is replaced,
     * removed or cleared, so an outdated one is never shown.
     */
    @Test
    fun `a thumbnail goes with its content`() {
        EncryptedTempMediaStore(parent).use { store ->
            val steps = listOf<() -> Unit>({ store.write(id, content) }, { store.remove(id) }, { store.clear() })
            for (step in steps) {
                store.write(id, content)
                store.writeThumbnail(id, image(content))

                step()

                assertFalse(store.hasThumbnail(id))
                assertNull(store.readThumbnail(id))
                assertFalse(Files.exists(store.directory.resolve("$id.thumb")))
            }
        }
    }

    /**
     * Use case: copied content takes its thumbnail along, and content without one gives the copy none, even if the target
     * had one before.
     */
    @Test
    fun `a thumbnail is copied with its content`() {
        EncryptedTempMediaStore(parent).use { store ->
            val copy = UUID.randomUUID()
            store.write(id, content)
            store.writeThumbnail(id, image("thumbnail".toByteArray()))

            store.copy(id, copy)
            store.copy(id, id)
            assertArrayEquals("thumbnail".toByteArray(), store.readThumbnail(copy)!!.content)
            assertEquals(ThumbnailType.IMAGE, store.readThumbnail(copy)!!.type)
            assertArrayEquals("thumbnail".toByteArray(), store.readThumbnail(id)!!.content)

            store.write(id, content)
            store.copy(id, copy)
            assertFalse(store.hasThumbnail(copy))
        }
    }

    /**
     * Use case: the temporary file of a thumbnail disappeared or was changed. Reading it reports that, while the content
     * can still be read and copied; the copy has no thumbnail.
     */
    @Test
    fun `a broken thumbnail does not touch the content`() {
        EncryptedTempMediaStore(parent).use { store ->
            val copy = UUID.randomUUID()
            val file = store.directory.resolve("$id.thumb")
            store.write(id, content)
            store.writeThumbnail(id, image(content))

            Files.write(file, ByteArray(100))
            assertThrows(TamperedProjectFileException::class.java) { store.readThumbnail(id) }
            Files.delete(file)
            assertThrows(DamagedProjectFileException::class.java) { store.readThumbnail(id) }

            store.copy(id, copy)
            assertArrayEquals(content, store.read(copy))
            assertFalse(store.hasThumbnail(copy))
        }
    }

    /**
     * Use case: without a given directory the store lives in the temporary directory of the system.
     */
    @Test
    fun `default parent is the temporary directory`() {
        EncryptedTempMediaStore().use { store ->
            assertEquals(Path.of(System.getProperty("java.io.tmpdir")), store.directory.parent)
        }
    }

    private fun image(bytes: ByteArray): Thumbnail = Thumbnail(ThumbnailType.IMAGE, bytes)
}
