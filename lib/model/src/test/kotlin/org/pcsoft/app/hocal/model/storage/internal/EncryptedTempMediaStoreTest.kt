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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.pcsoft.app.hocal.model.storage.DamagedProjectFileException
import org.pcsoft.app.hocal.model.storage.TamperedProjectFileException
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.zip.CRC32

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
     * Use case: without a given directory the store lives in the temporary directory of the system.
     */
    @Test
    fun `default parent is the temporary directory`() {
        EncryptedTempMediaStore().use { store ->
            assertEquals(Path.of(System.getProperty("java.io.tmpdir")), store.directory.parent)
        }
    }
}
