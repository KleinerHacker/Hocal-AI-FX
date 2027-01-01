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
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.colorOf
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.content
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.pictures
import org.testfx.framework.junit5.ApplicationExtension

/**
 * Tests of [AnimatedPicture].
 */
@ExtendWith(ApplicationExtension::class)
class AnimatedPictureTest {

    /** Use case: every picture of a preview can be read, in its order, the first one without asking. */
    @Test
    fun readsEveryPicture() {
        val preview = pictures()

        assertEquals(3, preview.count)
        assertEquals("red", colorOf(preview.first))
        assertSame(preview.first, preview.picture(0))
        assertEquals("green", colorOf(preview.picture(1)))
        assertEquals("blue", colorOf(preview.picture(2)))
    }

    /** Use case: a decoded picture is kept until it is released; the first one stays, the others are decoded anew. */
    @Test
    fun keepsPicturesUntilTheyAreReleased() {
        val preview = pictures()
        val first = preview.first
        val second = preview.picture(1)
        assertSame(second, preview.picture(1))

        preview.release()

        assertSame(first, preview.picture(0))
        val again = preview.picture(1)
        assertNotSame(second, again)
        assertEquals("green", colorOf(again))
    }

    /** Use case: content that is no picture, or a preview that is cut off, gives nothing. */
    @Test
    fun unreadableContentGivesNothing() {
        assertNull(AnimatedPicture.of(ByteArray(0)))
        assertNull(AnimatedPicture.of("no picture".toByteArray()))
        assertNull(AnimatedPicture.of(content().copyOf(60)))
        assertNull(AnimatedPicture.of(content().copyOf(content().size / 2)))
    }
}
