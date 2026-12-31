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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * Tests of [StorageLimits].
 */
class StorageLimitsTest {

    /**
     * Use case: without further settings a file holds 100,000 entries, 16 MiB YAML, 512 MiB per version and 1 MiB per
     * thumbnail.
     */
    @Test
    fun `default limits`() {
        val limits = StorageLimits()

        assertEquals(100_000, limits.maxEntries)
        assertEquals(16 * 1024 * 1024, limits.maxManifestSize)
        assertEquals(512 * 1024 * 1024, limits.maxMediaSize)
        assertEquals(1024 * 1024, limits.maxThumbnailSize)
    }

    /**
     * Use case: a limit that is not positive, or larger than what a reader can handle, is refused.
     */
    @Test
    fun `impossible limits are refused`() {
        assertThrows(IllegalArgumentException::class.java) { StorageLimits(maxEntries = 0) }
        assertThrows(IllegalArgumentException::class.java) { StorageLimits(maxManifestSize = -1) }
        assertThrows(IllegalArgumentException::class.java) { StorageLimits(maxManifestSize = 16 * 1024 * 1024 + 1) }
        assertThrows(IllegalArgumentException::class.java) { StorageLimits(maxMediaSize = Int.MAX_VALUE) }
        assertThrows(IllegalArgumentException::class.java) { StorageLimits(maxThumbnailSize = 0) }
    }
}
