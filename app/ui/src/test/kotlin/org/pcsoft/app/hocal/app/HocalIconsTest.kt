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

import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter
import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageTool
import org.pcsoft.app.hocal.fx.model.MediaCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension

/**
 * Tests of [HocalIcons].
 */
@ExtendWith(ApplicationExtension::class)
class HocalIconsTest {

    /**
     * Use case: the application icon exists in every size the object names, and every file has exactly the edge
     * length its name promises.
     */
    @Test
    fun applicationIconExistsInEverySize() {
        HocalIcons.appSizes.forEach {
            val image = HocalIcons.image("app", it)
            assertEquals(it.toDouble(), image.width, "Width of app@$it")
            assertEquals(it.toDouble(), image.height, "Height of app@$it")
        }
    }

    /**
     * Use case: the window asks for the whole set of application icons and gets one image per size, in the order
     * of the sizes.
     */
    @Test
    fun applicationReturnsOneImagePerSize() {
        assertEquals(HocalIcons.appSizes.map { it.toDouble() }, HocalIcons.application().map { it.width })
    }

    /**
     * Use case: a caller asks for an icon or a size that does not exist; this is reported at once instead of
     * showing an empty image.
     */
    @Test
    fun missingIconIsReported() {
        assertThrows(IllegalArgumentException::class.java) { HocalIcons.image("sample-missing", 32) }
        assertThrows(IllegalArgumentException::class.java) { HocalIcons.image("app", 7) }
    }

    /**
     * Use case: the context menu of the folder tree has an icon for every entry.
     */
    @Test
    fun folderMenuIconsExist() {
        listOf("folder-new", "rename", "cut", "copy", "paste", "delete", "properties").forEach {
            assertEquals(32.0, HocalIcons.image(it, 32).width, "Width of $it@32")
        }
    }

    /**
     * Use case: the folder properties show an icon for every kind of media.
     */
    @Test
    fun mediaCategoryIconsExist() {
        MediaCategory.entries.forEach {
            val name = "media-${it.name.lowercase()}"
            assertEquals(32.0, HocalIcons.image(name, 32).width, "Width of $name@32")
        }
    }

    /**
     * Use case: the side tab bars of the image editor have an icon for every tab: tools, filters, AI and history.
     */
    @Test
    fun sideTabIconsExist() {
        listOf("tool", "filter", "ai", "history").forEach {
            assertEquals(32.0, HocalIcons.image(it, 32).width, "Width of $it@32")
        }
    }

    /**
     * Use case: every tool of the image editor has its icon.
     */
    @Test
    fun imageToolIconsExist() {
        ImageTool.standard().forEach {
            assertEquals(32.0, HocalIcons.image(it.icon, 32).width, "Width of ${it.icon}@32")
        }
    }

    /**
     * Use case: every filter of the image editor and the warning of the status bar have their icon.
     */
    @Test
    fun imageFilterIconsExist() {
        ImageFilter.standard().forEach {
            assertEquals(48.0, HocalIcons.image(it.icon, 48).width, "Width of ${it.icon}@48")
        }
        assertEquals(32.0, HocalIcons.image("warning", 32).width, "Width of warning@32")
    }

    /** Use case: the button and the rows of the background actions have their icons. */
    @Test
    fun taskQueueIconsExist() {
        listOf("queue", "cancel").forEach {
            assertEquals(32.0, HocalIcons.image(it, 32).width, "Width of $it@32")
        }
    }
}
