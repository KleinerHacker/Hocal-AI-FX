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

package org.pcsoft.app.hocal.app.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

/**
 * Tests of the helpers for [Path].
 */
class NioPathTest {

    /**
     * Use case: a path with a file is shown by the name of the file, without the folders in front of it.
     */
    @Test
    fun displayNameIsTheNameOfTheFile() {
        assertEquals("picture.png", Path.of("folder", "picture.png").displayName())
    }

    /**
     * Use case: the name of a project is the name of its file without the last extension; an earlier dot stays.
     */
    @Test
    fun baseNameCutsTheLastExtension() {
        assertEquals("Holiday", Path.of("folder", "Holiday.hai").baseName())
        assertEquals("Holiday.v2", Path.of("Holiday.v2.hai").baseName())
    }

    /**
     * Use case: a file without an extension keeps its whole name; a name that is only an extension stays whole.
     */
    @Test
    fun baseNameKeepsANameWithoutExtensionAndANameOfOnlyAnExtension() {
        assertEquals("Holiday", Path.of("Holiday").baseName())
        assertEquals(".hai", Path.of(".hai").baseName())
    }

    /**
     * Use case: a path without a file name, the root of a drive, is shown as the whole path.
     */
    @Test
    fun displayNameOfARootIsTheWholePath() {
        val root = Path.of(System.getProperty("user.dir")).root

        assertEquals(root.toString(), root.displayName())
    }
}
