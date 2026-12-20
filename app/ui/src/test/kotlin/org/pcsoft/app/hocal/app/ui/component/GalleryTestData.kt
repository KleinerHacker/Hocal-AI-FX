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

package org.pcsoft.app.hocal.app.ui.component

import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Label
import javafx.scene.image.ImageView
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.Project
import org.pcsoft.app.hocal.model.project.ProjectFolder
import org.pcsoft.app.hocal.model.project.ProjectInfo
import org.pcsoft.app.hocal.model.project.ProjectMedia
import java.time.Instant

/** Fixed test data and node helpers shared by the tests of the gallery and the gallery item. */
internal object GalleryTestData {
    private val stamp: Instant = Instant.parse("2026-01-01T10:00:00Z")

    /** A name far too long for a tile. */
    const val LONG_NAME = "A very long medium name that can never fit into one single tile of the gallery wall"

    /** Creates a folder with fixed id holding the given media and sub folders. */
    fun folder(n: Long, name: String, media: List<ProjectMedia> = emptyList(), folders: List<ProjectFolder> = emptyList()): ProjectFolder =
        ProjectFolder(MediaPreviewTestData.id(n), name, folders.toMutableList(), media.toMutableList())

    /** Creates the property model of a project with the given media in the root and the given folders. */
    fun project(media: List<ProjectMedia>, folders: List<ProjectFolder> = emptyList()): ProjectProperty =
        ProjectProperty(Project(ProjectInfo("Sample Project", stamp, stamp), folders.toMutableList(), media.toMutableList()))

    /** All nodes below [node] and [node] itself, including the nodes of skins. */
    fun descendants(node: Node): Sequence<Node> = sequence {
        yield(node)
        if (node is Parent) node.childrenUnmodifiable.forEach { yieldAll(descendants(it)) }
    }

    /** The name label inside [item]. */
    fun nameLabel(item: GalleryItem): Label = item.lookup("#lblName") as Label

    /** The preview inside [item]. */
    fun preview(item: GalleryItem): MediaPreview = descendants(item).filterIsInstance<MediaPreview>().first()

    /** The user data of the icon the preview of [item] shows, `null` if it shows none. */
    fun icon(item: GalleryItem): Any? = (preview(item).center as? ImageView)?.userData
}
