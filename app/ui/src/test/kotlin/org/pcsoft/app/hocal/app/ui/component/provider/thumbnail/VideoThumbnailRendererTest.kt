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

package org.pcsoft.app.hocal.app.ui.component.provider.thumbnail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.pcsoft.app.hocal.app.ui.component.ThumbnailTestData.onFx
import org.pcsoft.app.hocal.app.ui.component.VideoPreview
import org.pcsoft.app.hocal.app.ui.component.VideoPreviewTestData.content
import org.pcsoft.app.hocal.thumbnail.Thumbnail
import org.pcsoft.app.hocal.thumbnail.ThumbnailType
import org.testfx.framework.junit5.ApplicationExtension

/**
 * Tests of [VideoThumbnailRenderer].
 */
@ExtendWith(ApplicationExtension::class)
class VideoThumbnailRendererTest {

    private val renderer = VideoThumbnailRenderer()

    /** Use case: the application shows the previews of videos with this renderer. */
    @Test
    fun isOneOfTheRenderersOfTheApplication() {
        assertEquals(ThumbnailType.VIDEO, renderer.type)
        assertTrue(ThumbnailRenderer.standard.any { it is VideoThumbnailRenderer })
    }

    /** Use case: a preview is shown as a component that stands still until it is told to move. */
    @Test
    fun showsAPreview() {
        val node = onFx { renderer.createNode(Thumbnail(ThumbnailType.VIDEO, content())) }

        assertTrue(node is VideoPreview)
        assertEquals(false, (node as VideoPreview).animated)
        assertEquals(3, node.picture?.count)
    }

    /** Use case: a preview that cannot be read is not shown, so the icon of a video stays. */
    @Test
    fun unreadablePreviewIsNotShown() {
        assertNull(onFx { renderer.createNode(Thumbnail(ThumbnailType.VIDEO, "broken".toByteArray())) })
    }
}
