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
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

/** Tests of where the application is installed. */
class InstallDirectoryTest {

    @TempDir
    lateinit var folder: Path

    private val javaHome: Path get() = folder.resolve("image")
    private val working: Path get() = folder.resolve("work")

    private fun resolve(override: String?, code: Path?) =
        InstallDirectory.resolve(override, code?.toUri()?.toURL(), javaHome, working)

    /** Use case: the system property replaces the directory for development and tests. */
    @Test
    fun propertyWins() {
        val own = folder.resolve("own")

        assertEquals(own, resolve(own.toString(), folder.resolve("app/libs/tools.jar")))
    }

    /** Use case: a release has its JARs in `libs`; the folder above is the installation directory. */
    @Test
    fun folderAboveLibs() {
        assertEquals(folder.resolve("app"), resolve(null, folder.resolve("app/libs/tools.jar")))
    }

    /** Use case: a `jlink` image holds the classes in its runtime; its folder is the installation directory. */
    @Test
    fun imageOfJlink() {
        // The `jrt` protocol has its handler in the JDK.
        val code = java.net.URI.create("jrt:/org.pcsoft.app.hocal.externaltools").toURL()

        assertEquals(javaHome, InstallDirectory.resolve(" ", code, javaHome, working))
    }

    /** Use case: a start from class folders, as from the IDE, takes the working directory. */
    @Test
    fun workingDirectoryOtherwise() {
        assertEquals(working, resolve(null, folder.resolve("build/classes/main")))
        assertEquals(working, resolve(null, null))
    }
}
