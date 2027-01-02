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

package org.pcsoft.app.hocal.app.ui.component.provider.videoeditor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.app.HocalIcons
import java.util.ResourceBundle

/** Tests of the video operations the application offers. */
class VideoOperationTest {

    /** Use case: the tools and filters come in the order they are shown, each in its group. */
    @Test
    fun offersToolsAndFiltersInTheirGroups() {
        assertEquals(listOf("trim"), VideoTool.standard().map { it.id })
        assertEquals(listOf(GeneralVideoOperationGroup), VideoTool.standard().map { it.group }.distinct())
        assertEquals(listOf("negative", "blackWhite", "grayscale"), VideoFilter.standard().map { it.id })
        assertEquals(listOf(ColorFilterVideoOperationGroup), VideoFilter.standard().map { it.group }.distinct())
    }

    /** Use case: every operation and group has its text in the bundle and every operation its icon. */
    @Test
    fun everyOperationHasTextsAndAnIcon() {
        val bundle = ResourceBundle.getBundle("messages/bundle")

        (VideoTool.standard() + VideoFilter.standard()).forEach {
            assertEquals(true, bundle.containsKey(it.textKey), it.textKey)
            assertEquals(true, bundle.containsKey(it.group.titleKey), it.group.titleKey)
            assertEquals(32.0, HocalIcons.image(it.icon, 32).width, it.icon)
        }
    }
}
