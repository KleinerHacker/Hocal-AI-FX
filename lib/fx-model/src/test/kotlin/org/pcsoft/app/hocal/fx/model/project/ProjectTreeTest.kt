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

package org.pcsoft.app.hocal.fx.model.project

import javafx.beans.Observable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ChangeRecorder
import org.pcsoft.app.hocal.fx.model.Counter
import org.pcsoft.app.hocal.model.project.history.FilterEntryData
import org.pcsoft.app.hocal.model.project.history.NegativeFilterSettings
import org.pcsoft.app.hocal.model.project.history.OriginalEntryData

/**
 * Tests of the whole model tree, always watched through the root.
 */
class ProjectTreeTest {

    private val pojo = project()
    private val model = ProjectProperty(pojo)

    /** Watches every model of [chain] through the plain object it wraps; the last one is the root. */
    private fun watch(vararg chain: Pair<Observable, () -> Any?>) = ChangeRecorder().also { recorder ->
        chain.forEachIndexed { index, (model, describe) -> recorder.watch("level $index", model, describe) }
    }

    /**
     * Use case: every field of the info reports up to the project.
     */
    @Test
    fun `info fields report to the root`() {
        val info = model.info!!
        val chain = watch(info to { pojo.info }, model to { pojo })
        chain.assertField(info.createdProperty, { pojo.info.created }, LATER, LATEST)
        chain.assertField(info.modifiedProperty, { pojo.info.modified }, LATER, LATEST)
    }

    /**
     * Use case: every field of a subfolder reports up through its parent folder to the project.
     */
    @Test
    fun `folder fields report to the root`() {
        val parent = model.folderModels[0]
        val child = parent.folderModels[0]
        val target = pojo.folders[0].folders[0]
        val chain = watch(child to { target }, parent to { pojo.folders[0] }, model to { pojo })
        chain.assertField(child.idProperty, { target.id }, uuid(200), uuid(201))
        chain.assertField(child.nameProperty, { target.name }, "First", "Second")
    }

    /**
     * Use case: every field of a media file in a subfolder reports up to the project.
     */
    @Test
    fun `media fields report to the root`() {
        val parent = model.folderModels[0]
        val child = parent.folderModels[0]
        val media = child.mediaModels[0]
        val target = pojo.folders[0].folders[0].media[0]
        val chain = watch(
            media to { target },
            child to { pojo.folders[0].folders[0] },
            parent to { pojo.folders[0] },
            model to { pojo },
        )
        chain.assertField(media.idProperty, { target.id }, uuid(200), uuid(201))
        chain.assertField(media.nameProperty, { target.name }, "First", "Second")
    }

    /**
     * Use case: every field of a history entry reports up through media and folders to the project.
     */
    @Test
    fun `history entry fields report to the root`() {
        val folder = model.folderModels[0]
        val media = folder.mediaModels[0]
        val entry = media.historyModels[0]
        val target = pojo.folders[0].media[0].history[0]
        val chain = watch(
            entry to { target },
            media to { pojo.folders[0].media[0] },
            folder to { pojo.folders[0] },
            model to { pojo },
        )
        chain.assertField(entry.idProperty, { target.id }, uuid(200), uuid(201))
        chain.assertField(entry.extensionProperty, { target.extension }, "jpg", "webp")
        chain.assertField(entry.createdProperty, { target.created }, LATER, LATEST)
        chain.assertField(entry.dataProperty, { target.data }, FilterEntryData(NegativeFilterSettings), OriginalEntryData)
        chain.assertField(entry.nameProperty, { target.name }, "Negative", "Crop")
    }

    /**
     * Use case: adding and removing entries deep in the tree reports up to the project, again and again.
     */
    @Test
    fun `list changes deep in the tree report to the root`() {
        val child = model.folderModels[0].folderModels[0]
        val root = Counter(model)
        child.foldersProperty.add(folder(210))
        child.mediaProperty.add(media(220))
        child.mediaModels[0].historyProperty.add(edit(230))
        child.mediaModels[0].historyProperty.removeAt(0)
        assertEquals(4, root.count)
        assertEquals(1, pojo.folders[0].folders[0].folders.size)
        assertEquals(2, pojo.folders[0].folders[0].media.size)
        assertEquals(uuid(230), pojo.folders[0].folders[0].media[0].history.single().id)
    }

    /**
     * Use case: a write deep in the plain tree becomes visible by refreshing the root.
     */
    @Test
    fun `refresh of the root reaches the deepest entry`() {
        val entry = model.folderModels[0].folderModels[0].mediaModels[0].historyModels[0]
        val root = Counter(model)
        pojo.folders[0].folders[0].media[0].history[0].extension = "gif"
        model.refresh()
        assertEquals("gif", entry.extension)
        assertEquals(1, root.count)
    }
}
