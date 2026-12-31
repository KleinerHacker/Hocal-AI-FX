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

/**
 * Tests of [FileNames].
 */
class FileNamesTest {

    /**
     * Use case: a usable name stays as it is.
     */
    @Test
    fun usableNamesStay() {
        assertEquals("Holiday (2) - Ünïcode", FileNames.sanitize("Holiday (2) - Ünïcode"))
        assertEquals("console", FileNames.sanitize("console"))
    }

    /**
     * Use case: characters no file system takes and control characters become an underscore.
     */
    @Test
    fun forbiddenCharactersAreReplaced() {
        assertEquals("a_b_c_d", FileNames.sanitize("a/b:c\u0001d"))
    }

    /**
     * Use case: dots at the end are dropped, and names that are nothing but dots cannot leave their directory.
     */
    @Test
    fun dotsCannotLeaveTheDirectory() {
        assertEquals("name", FileNames.sanitize("name..."))
        assertEquals("_", FileNames.sanitize("."))
        assertEquals("_", FileNames.sanitize(".."))
    }

    /**
     * Use case: the device names of Windows get an underscore in front, also with an extension.
     */
    @Test
    fun deviceNamesAreChanged() {
        assertEquals("_con", FileNames.sanitize("con"))
        assertEquals("_LPT1.backup", FileNames.sanitize("LPT1.backup"))
    }

    /**
     * Use case: a long name is shortened to 200 bytes without cutting a character apart.
     */
    @Test
    fun longNamesAreShortened() {
        assertEquals("ä".repeat(100), FileNames.sanitize("ä".repeat(150)))
    }
}
