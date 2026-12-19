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
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.manifest.ManifestReader
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Regression test of the project file of version 1 against the reference files `plain.hai` and
 * `encrypted.hai`, which were built from the format description alone, independently of this library.
 */
class ProjectFileRT {

    /** Magic, version and mode; the hash follows. */
    private val prefixLength = 11
    private val headerLength = prefixLength + 64

    private fun reference(name: String): ByteArray =
        ProjectFileRT::class.java.getResourceAsStream(name)!!.use { it.readBytes() }

    /** The ZIP entries of a plain file: name, method and content, `manifest.yaml` as the project it describes. */
    private fun entries(file: ByteArray): List<Triple<String, Int, Any>> =
        ZipInputStream(file.inputStream(headerLength, file.size - headerLength)).use { zip ->
            generateSequence { zip.nextEntry }.map { entry ->
                val bytes = zip.readBytes()
                val content: Any =
                    if (entry.name == "manifest.yaml") ManifestReader.read(bytes.inputStream()) else bytes.toList()
                Triple(entry.name, entry.method, content)
            }.toList()
        }

    private fun assertReads(name: String, password: String?) {
        val store = MemoryMediaStore()

        val project = ProjectFileReader().read(reference(name).inputStream(), store, password?.toCharArray())

        assertEquals(TestProjects.project(), project)
        assertEquals(TestProjects.contents.keys, store.ids)
        TestProjects.contents.forEach { (id, text) -> assertEquals(text, String(store.read(id))) }
    }

    /**
     * Use case: a plain file of version 1 stays readable.
     */
    @Test
    fun `plain reference file is read`() {
        assertReads("plain.hai", null)
    }

    /**
     * Use case: an encrypted file of version 1 stays readable.
     */
    @Test
    fun `encrypted reference file is read`() {
        assertReads("encrypted.hai", "reference password")
    }

    /**
     * Use case: the writer produces the structure of the format. The compressed bytes of `manifest.yaml` are
     * not compared, since they depend on the zlib of the platform.
     */
    @Test
    fun `plain output matches the reference file`() {
        val expected = reference("plain.hai")
        val written = TestProjects.fileBytes()

        assertArrayEquals(expected.copyOf(prefixLength), written.copyOf(prefixLength))
        assertArrayEquals(
            MessageDigest.getInstance("SHA-512").digest(written.copyOfRange(headerLength, written.size)),
            written.copyOfRange(prefixLength, headerLength),
        )
        assertEquals(entries(expected), entries(written))
    }
}
