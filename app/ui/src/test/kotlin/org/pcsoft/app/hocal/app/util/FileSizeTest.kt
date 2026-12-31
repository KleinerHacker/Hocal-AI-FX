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
import java.util.Locale

/** Tests of the rough file size. */
class FileSizeTest {

    /**
     * Use case: small content is named with its exact number of bytes.
     */
    @Test
    fun `bytes are exact`() {
        assertEquals("0 B", 0L.toFileSize(Locale.ENGLISH))
        assertEquals("1023 B", 1023L.toFileSize(Locale.ENGLISH))
    }

    /**
     * Use case: larger content is rounded to one decimal of the fitting unit and marked as approximate.
     */
    @Test
    fun `larger sizes are approximate`() {
        assertEquals("≈ 1.0 KB", 1024L.toFileSize(Locale.ENGLISH))
        assertEquals("≈ 1.5 KB", 1536L.toFileSize(Locale.ENGLISH))
        assertEquals("≈ 1.0 MB", (1024L * 1024).toFileSize(Locale.ENGLISH))
        assertEquals("≈ 2.0 GB", (2L * 1024 * 1024 * 1024).toFileSize(Locale.ENGLISH))
        assertEquals("≈ 3.0 TB", (3L * 1024 * 1024 * 1024 * 1024).toFileSize(Locale.ENGLISH))
    }

    /**
     * Use case: a size that rounds up to the next unit is named in that unit.
     */
    @Test
    fun `rounding moves to the next unit`() {
        assertEquals("≈ 1.0 MB", (1024L * 1024 - 1).toFileSize(Locale.ENGLISH))
    }

    /**
     * Use case: the decimal separator follows the locale.
     */
    @Test
    fun `separator follows the locale`() {
        assertEquals("≈ 1,5 KB", 1536L.toFileSize(Locale.GERMAN))
    }
}
