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

package org.pcsoft.app.hocal.model.project.manifest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import org.pcsoft.app.hocal.model.project.history.HistoryEntry
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant

/**
 * Checks [ManifestReader] and [ManifestWriter]: reading, writing, the round trip between them, timezone
 * normalization, that
 * neither call closes its stream, and that every structural fault among the invalid examples of this
 * package becomes a [ManifestException]. Name, limit and uniqueness faults are not checked here;
 * the reader does not enforce them, the model validation of the storage does.
 */
class ManifestReaderWriterTest {

    private fun resource(path: String): InputStream =
        ManifestReaderWriterTest::class.java.getResourceAsStream("/org/pcsoft/app/hocal/model/project/$path")
            ?: error("Resource '$path' not found on the classpath")

    /**
     * Use case: the simplest valid project, with neither folders nor media files, reads into a
     * [Project] whose info and empty tree match the file.
     */
    @Test
    fun `read parses a minimal project`() {
        val project = ManifestReader.read(resource("valid/empty-project.yaml"))
        assertEquals("Empty Project", project.info.name)
        assertTrue(project.folders.isEmpty())
        assertTrue(project.media.isEmpty())
    }

    /**
     * Use case: a [Project] written out produces YAML that reads back into an equal [Project].
     */
    @Test
    fun `write produces YAML that reads back equal`() {
        val now = Instant.parse("2026-01-01T10:00:00Z")
        val project = Project(info = ProjectInfo(name = "Sample", created = now, modified = now))

        val yaml = ManifestWriter.writeString(project)
        val roundTripped = ManifestReader.readString(yaml)

        assertEquals(project, roundTripped)
    }

    /**
     * Use case: reading and immediately writing a file back changes nothing of substance - the project
     * read from `empty-project.yaml` and the one read back from its own rewritten YAML are equal.
     */
    @Test
    fun `round trip through read and write is stable`() {
        val project = ManifestReader.read(resource("valid/empty-project.yaml"))
        val roundTripped = ManifestReader.readString(ManifestWriter.writeString(project))
        assertEquals(project, roundTripped)
    }

    /**
     * Use case: a timestamp written with a non-UTC offset is read as the correct instant and always
     * written back in UTC with the `Z` suffix, never with the original offset.
     */
    @Test
    fun `timestamps are normalized to UTC on write`() {
        val yaml = """
            info:
              name: Timezone Sample
              created: "2026-01-01T12:00:00+02:00"
              modified: "2026-01-01T12:00:00+02:00"
            folders: []
            media: []
        """.trimIndent()

        val project = ManifestReader.readString(yaml)
        assertEquals(Instant.parse("2026-01-01T10:00:00Z"), project.info.created)

        val rewritten = ManifestWriter.writeString(project)
        assertTrue(rewritten.contains("2026-01-01T10:00:00Z")) { "Expected UTC Z timestamp, got: $rewritten" }
        assertFalse(rewritten.contains("+02:00"))
    }

    /**
     * Use case: [ManifestReader.read] never closes the stream it is given.
     */
    @Test
    fun `read leaves the stream open`() {
        val input = TrackingInputStream(resource("valid/empty-project.yaml"))
        ManifestReader.read(input)
        assertFalse(input.closed)
    }

    /**
     * Use case: [ManifestWriter.write] never closes the stream it is given.
     */
    @Test
    fun `write leaves the stream open`() {
        val output = TrackingOutputStream(ByteArrayOutputStream())
        ManifestWriter.write(Project(), output)
        assertFalse(output.closed)
    }

    /**
     * Use case: a missing required top-level property is a structural fault and becomes a [ManifestException].
     */
    @Test
    fun `missing required property is rejected`() {
        assertThrows(ManifestException::class.java) { ManifestReader.read(resource("invalid/missing-info.yaml")) }
    }

    /**
     * Use case: a malformed UUID is a structural fault and becomes a [ManifestException].
     */
    @Test
    fun `malformed UUID is rejected`() {
        assertThrows(ManifestException::class.java) { ManifestReader.read(resource("invalid/invalid-uuid.yaml")) }
    }

    /**
     * Use case: a numeric value where a timestamp string is required is a structural fault and becomes
     * a [ManifestException], instead of being silently read as an epoch value.
     */
    @Test
    fun `numeric timestamp is rejected`() {
        assertThrows(ManifestException::class.java) { ManifestReader.read(resource("invalid/wrong-type.yaml")) }
    }

    /**
     * Use case: `data` without its required `type` is a structural fault and becomes a [ManifestException].
     */
    @Test
    fun `data without type is rejected`() {
        assertThrows(ManifestException::class.java) { ManifestReader.read(resource("invalid/missing-data-type.yaml")) }
    }

    /**
     * Use case: a property outside of `data` that this format does not know is a structural fault and
     * becomes a [ManifestException].
     */
    @Test
    fun `unknown property outside data is rejected`() {
        assertThrows(ManifestException::class.java) { ManifestReader.read(resource("invalid/unknown-field.yaml")) }
    }

    /**
     * Use case: [OriginalEntryData] round-trips through the codec unchanged.
     */
    @Test
    fun `OriginalEntryData round trips`() {
        val project = Project().apply {
            media.add(
                ProjectMedia(
                    name = "Anna",
                    history = mutableListOf(HistoryEntry(extension = "png", data = OriginalEntryData)),
                ),
            )
        }

        val read = ManifestReader.readString(ManifestWriter.writeString(project))

        assertEquals(OriginalEntryData, read.media.first().history.first().data)
    }

    private class TrackingInputStream(private val delegate: InputStream) : InputStream() {
        var closed = false
            private set

        override fun read(): Int = delegate.read()
        override fun read(b: ByteArray, off: Int, len: Int): Int = delegate.read(b, off, len)
        override fun close() {
            closed = true
            delegate.close()
        }
    }

    private class TrackingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var closed = false
            private set

        override fun write(b: Int) = delegate.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = delegate.write(b, off, len)
        override fun close() {
            closed = true
            delegate.close()
        }
    }
}
