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

package org.pcsoft.app.hocal.app.ui

import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.HocalIcons
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Tests of [HocalIcon], the icon node an FXML file can name.
 */
@ExtendWith(ApplicationExtension::class)
class HocalIconTest {

    /**
     * Starts the toolkit the nodes need.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
    }

    /**
     * Use case: an FXML file names an icon; the node shows the 32 px file of that name at 16 px.
     */
    @Test
    fun namedIconIsLoadedAndShownAtSmallSize() {
        val icon = HocalIcon().apply { name = "open" }
        assertEquals("open", icon.name)
        assertEquals(HocalIcons.image("open", 32).width, icon.image.width)
        assertEquals(16.0, icon.fitWidth)
        assertEquals(16.0, icon.fitHeight)
    }

    /**
     * Use case: an FXML file names a large icon with its size before its name; the node loads the file of that size and
     * shows it at that size, although the icon has no 32 px file.
     */
    @Test
    fun sizedIconIsLoadedAndShownAtItsSize() {
        val icon = HocalIcon().apply {
            size = 64
            name = "browse"
        }
        assertEquals(64.0, icon.image.width)
        assertEquals(64.0, icon.fitWidth)
        assertEquals(64.0, icon.fitHeight)
    }

    /**
     * Use case: a node without a name shows nothing, and clearing the name removes the image again.
     */
    @Test
    fun withoutNameThereIsNoImage() {
        val icon = HocalIcon()
        assertNull(icon.image)
        icon.name = "save"
        icon.name = null
        assertNull(icon.image)
    }

    /**
     * Use case: a name without a file is reported at once instead of showing an empty icon.
     */
    @Test
    fun unknownNameIsReported() {
        assertThrows(IllegalArgumentException::class.java) { HocalIcon().apply { name = "sample-missing" } }
    }
}
