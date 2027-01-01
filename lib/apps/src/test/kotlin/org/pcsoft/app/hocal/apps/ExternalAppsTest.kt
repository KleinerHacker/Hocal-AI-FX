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

package org.pcsoft.app.hocal.apps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Tests of the definitions of the software and of the platforms. */
class ExternalAppsTest {

    /** Use case: every software has a pinned download with a checksum and programs for every platform. */
    @Test
    fun definitionsAreComplete() {
        ExternalApps.all.forEach { app ->
            assertEquals(AppPlatform.entries.toSet(), app.downloads.keys, app.name)
            app.downloads.values.forEach {
                assertEquals("https", it.url.scheme)
                assertTrue(Regex("[0-9a-f]{64}").matches(it.sha256), it.sha256)
                assertTrue(it.executables.isNotEmpty())
            }
        }
    }

    /** Use case: the platforms of the releases are recognized, others are not supported. */
    @Test
    fun platformsAreRecognized() {
        assertEquals(AppPlatform.LINUX_X64, AppPlatform.of("Linux", "amd64"))
        assertEquals(AppPlatform.WINDOWS_X64, AppPlatform.of("Windows 11", "amd64"))
        assertEquals(AppPlatform.LINUX_X64, AppPlatform.of("Linux", "x86_64"))
        assertNull(AppPlatform.of("Mac OS X", "x86_64"))
        assertNull(AppPlatform.of("Linux", "aarch64"))
    }
}
