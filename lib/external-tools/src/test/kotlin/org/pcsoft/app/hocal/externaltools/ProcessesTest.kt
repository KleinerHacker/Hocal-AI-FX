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

package org.pcsoft.app.hocal.externaltools

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import java.time.Duration

/** Tests of running programs, with the shell of Linux. */
@EnabledOnOs(OS.LINUX)
class ProcessesTest {

    private val timeout = Duration.ofSeconds(10)

    /** Use case: the exit code of a program is told. */
    @Test
    fun exitCodeIsTold() {
        assertEquals(0, Processes.run(listOf("sh", "-c", "exit 0"), timeout))
        assertEquals(3, Processes.run(listOf("sh", "-c", "exit 3"), timeout))
    }

    /** Use case: a program that does not end in time, and one that cannot be started, have no exit code. */
    @Test
    fun noExitCodeWithoutAnEnd() {
        assertNull(Processes.run(listOf("sleep", "30"), Duration.ofMillis(200)))
        assertNull(Processes.run(listOf("/does/not/exist"), timeout))
    }

    /** Use case: what a program writes is collected, but only of a successful run. */
    @Test
    fun outputIsCollected() {
        assertEquals("version 1.0", Processes.output(listOf("sh", "-c", "printf 'version 1.0'"), timeout))
        assertNull(Processes.output(listOf("sh", "-c", "echo broken; exit 1"), timeout))
    }
}
