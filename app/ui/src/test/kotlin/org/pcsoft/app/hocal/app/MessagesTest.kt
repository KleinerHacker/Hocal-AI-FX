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

package org.pcsoft.app.hocal.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.util.Properties

/**
 * Tests of the message bundles: the base bundle is the single source of truth, every translation carries exactly
 * its keys.
 */
class MessagesTest {

    private fun text(file: String): String =
        checkNotNull(MessagesTest::class.java.getResourceAsStream("/messages/$file")) { "Missing bundle $file" }
            .use { String(it.readAllBytes(), Charsets.UTF_8) }

    private fun keys(file: String): Set<String> =
        Properties().apply { load(text(file).reader()) }.stringPropertyNames()

    /**
     * Use case: a user starts the application in German. The German bundle has neither a missing key (the user
     * would see the English text) nor a surplus key (a leftover of a removed text).
     */
    @Test
    fun germanBundleHasExactlyTheKeysOfTheBaseBundle() {
        assertEquals(keys("bundle.properties"), keys("bundle_de.properties"))
    }

    /**
     * Use case: the bundles are read as UTF-8, so no text may be written as a `\uXXXX` escape.
     */
    @Test
    fun bundlesContainNoUnicodeEscapes() {
        listOf("bundle.properties", "bundle_de.properties").forEach {
            assertFalse(text(it).contains("\\u"), "Escape found in $it")
        }
    }
}
