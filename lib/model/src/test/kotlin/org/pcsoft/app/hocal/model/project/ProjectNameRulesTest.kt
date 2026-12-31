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

package org.pcsoft.app.hocal.model.project

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Tests of [ProjectNameRules].
 */
class ProjectNameRulesTest {

    /**
     * Use case: ordinary names, names with inner spaces and dots and names of the maximum length are valid.
     */
    @ParameterizedTest
    @ValueSource(strings = ["A", "Summer Holiday", "v1.2", "Ünïcode"])
    fun `valid names`(name: String) {
        assertTrue(ProjectNameRules.isValidName(name))
        assertTrue(ProjectNameRules.isValidName("x".repeat(255)))
    }

    /**
     * Use case: empty, padded, too long names and names with reserved characters or line breaks are invalid.
     */
    @ParameterizedTest
    @ValueSource(
        strings = ["", " a", "a ", "a/b", "a\\b", "a:b", "a*b", "a?b", "a\"b", "a<b", "a>b", "a|b", "a\nb"],
    )
    fun `invalid names`(name: String) {
        assertFalse(ProjectNameRules.isValidName(name))
        assertFalse(ProjectNameRules.isValidName("x".repeat(256)))
    }

    /**
     * Use case: an extension is 1 to 16 lower case letters and digits without a dot.
     */
    @Test
    fun extensions() {
        assertTrue(ProjectNameRules.isValidExtension("png"))
        assertTrue(ProjectNameRules.isValidExtension("mp4"))
        listOf("", "PNG", ".png", "a".repeat(17)).forEach { assertFalse(ProjectNameRules.isValidExtension(it)) }
    }

    /**
     * Use case: names that differ in their case only are compared as equal.
     */
    @Test
    fun `comparison ignores case`() {
        assertEquals(ProjectNameRules.comparisonKey("Anna"), ProjectNameRules.comparisonKey("ANNA"))
    }
}
