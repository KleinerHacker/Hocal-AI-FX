/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app.ui.component.provider.preview

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Tests of the preview providers: which extensions each one handles and the order of the standard list.
 */
class MediaPreviewProviderTest {

    /**
     * Use case: the image provider handles the extensions `ImageIO` can read, in any letter case.
     */
    @Test
    fun imageProviderHandlesReadableExtensions() {
        val provider = ImageMediaPreviewProvider()

        assertTrue(provider.handles("png"))
        assertTrue(provider.handles("jpg"))
        assertTrue(provider.handles("PNG"))
        assertTrue(provider.handles("Jpg"))
    }

    /**
     * Use case: an extension `ImageIO` cannot read, and an empty one, are not handled by the image provider.
     */
    @Test
    fun imageProviderRejectsOtherExtensions() {
        val provider = ImageMediaPreviewProvider()

        assertFalse(provider.handles("mp4"))
        assertFalse(provider.handles(""))
    }

    /**
     * Use case: the fallback provider answers for every extension, the empty one included.
     */
    @Test
    fun unsupportedProviderHandlesEverything() {
        val provider = UnsupportedMediaPreviewProvider()

        assertTrue(provider.handles("mp4"))
        assertTrue(provider.handles("png"))
        assertTrue(provider.handles(""))
    }

    /**
     * Use case: the standard list asks the image provider first and the fallback provider last.
     */
    @Test
    fun standardListEndsWithFallback() {
        val providers = MediaPreviewProvider.standard()

        assertEquals(2, providers.size)
        assertInstanceOf(ImageMediaPreviewProvider::class.java, providers[0])
        assertInstanceOf(UnsupportedMediaPreviewProvider::class.java, providers[1])
    }
}
