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

package org.pcsoft.app.hocal.model.project.yaml

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.model.project.HistoryEntry
import org.pcsoft.app.hocal.model.project.OriginalChange
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant

/**
 * Checks [ProjectYaml]: reading, writing, the round trip between them, timezone normalization, that
 * neither call closes its stream, and that every structural fault among the invalid examples of this
 * package becomes a [ProjectYamlException]. Name, limit and uniqueness faults are not checked here;
 * [ProjectYaml] does not enforce them, IP-03's model validation does.
 */
class ProjectYamlTest {

    private fun resource(path: String): InputStream =
        ProjectYamlTest::class.java.getResourceAsStream("/org/pcsoft/app/hocal/model/project/$path")
            ?: error("Resource '$path' not found on the classpath")

    /**
     * Use case: the simplest valid project, with neither folders nor media files, reads into a
     * [Project] whose info and empty tree match the file.
     */
    @Test
    fun `read parses a minimal project`() {
        val project = ProjectYaml.read(resource("valid/empty-project.yaml"))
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

        val yaml = ProjectYaml.writeString(project)
        val roundTripped = ProjectYaml.readString(yaml)

        assertEquals(project, roundTripped)
    }

    /**
     * Use case: reading and immediately writing a file back changes nothing of substance - the project
     * read from `empty-project.yaml` and the one read back from its own rewritten YAML are equal.
     */
    @Test
    fun `round trip through read and write is stable`() {
        val project = ProjectYaml.read(resource("valid/empty-project.yaml"))
        val roundTripped = ProjectYaml.readString(ProjectYaml.writeString(project))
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

        val project = ProjectYaml.readString(yaml)
        assertEquals(Instant.parse("2026-01-01T10:00:00Z"), project.info.created)

        val rewritten = ProjectYaml.writeString(project)
        assertTrue(rewritten.contains("2026-01-01T10:00:00Z")) { "Expected UTC Z timestamp, got: $rewritten" }
        assertFalse(rewritten.contains("+02:00"))
    }

    /**
     * Use case: [ProjectYaml.read] never closes the stream it is given.
     */
    @Test
    fun `read leaves the stream open`() {
        val input = TrackingInputStream(resource("valid/empty-project.yaml"))
        ProjectYaml.read(input)
        assertFalse(input.closed)
    }

    /**
     * Use case: [ProjectYaml.write] never closes the stream it is given.
     */
    @Test
    fun `write leaves the stream open`() {
        val output = TrackingOutputStream(ByteArrayOutputStream())
        ProjectYaml.write(Project(), output)
        assertFalse(output.closed)
    }

    /**
     * Use case: a missing required top-level property is a structural fault and becomes a [ProjectYamlException].
     */
    @Test
    fun `missing required property is rejected`() {
        assertThrows(ProjectYamlException::class.java) { ProjectYaml.read(resource("invalid/missing-info.yaml")) }
    }

    /**
     * Use case: a malformed UUID is a structural fault and becomes a [ProjectYamlException].
     */
    @Test
    fun `malformed UUID is rejected`() {
        assertThrows(ProjectYamlException::class.java) { ProjectYaml.read(resource("invalid/invalid-uuid.yaml")) }
    }

    /**
     * Use case: a numeric value where a timestamp string is required is a structural fault and becomes
     * a [ProjectYamlException], instead of being silently read as an epoch value.
     */
    @Test
    fun `numeric timestamp is rejected`() {
        assertThrows(ProjectYamlException::class.java) { ProjectYaml.read(resource("invalid/wrong-type.yaml")) }
    }

    /**
     * Use case: a `change` without its required `type` is a structural fault and becomes a [ProjectYamlException].
     */
    @Test
    fun `change without type is rejected`() {
        assertThrows(ProjectYamlException::class.java) { ProjectYaml.read(resource("invalid/missing-change-type.yaml")) }
    }

    /**
     * Use case: a property outside of `change` that this format does not know is a structural fault and
     * becomes a [ProjectYamlException].
     */
    @Test
    fun `unknown property outside change is rejected`() {
        assertThrows(ProjectYamlException::class.java) { ProjectYaml.read(resource("invalid/unknown-field.yaml")) }
    }

    /**
     * Use case: [OriginalChange] round-trips through the codec unchanged.
     */
    @Test
    fun `OriginalChange round trips`() {
        val project = Project().apply {
            media.add(
                ProjectMedia(
                    name = "Anna",
                    history = mutableListOf(HistoryEntry(extension = "png", change = OriginalChange)),
                ),
            )
        }

        val read = ProjectYaml.readString(ProjectYaml.writeString(project))

        assertEquals(OriginalChange, read.media.first().history.first().change)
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
