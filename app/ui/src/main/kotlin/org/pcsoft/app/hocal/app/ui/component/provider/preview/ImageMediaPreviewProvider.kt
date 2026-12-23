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

import javafx.scene.Node
import javafx.scene.image.ImageView
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import java.awt.image.BufferedImage
import java.util.ResourceBundle
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

/**
 * Preview of the image files: shows the stored picture, scaled to the space of the preview with its proportions kept.
 * It handles every extension the image reader of the Java runtime knows, regardless of case.
 *
 * The content comes from the `ProjectManager`, which hands out the decoded bytes of the version as a stream; the image
 * reader of the Java runtime decodes it, on every call, without a cache and without a cache file. Content that cannot be decoded shows the
 * fallback icon "content cannot be displayed". A version without any stored content - the project holds none, as in a
 * project that was built in memory - shows the image icon as a placeholder, like a medium without a version does.
 */
class ImageMediaPreviewProvider : MediaPreviewProvider {
    private val extensions: Set<String> = ImageIO.getReaderFileSuffixes().map { it.lowercase() }.toSet()

    override fun handles(extension: String): Boolean = extension.lowercase() in extensions

    override fun createNode(resources: ResourceBundle): Node =
        ImageView(HocalIcons.image(ICON, ICON_SIZE)).apply { userData = ICON }

    override fun createNode(resources: ResourceBundle, entry: HistoryEntryModel?): Node {
        if (entry == null) return createNode(resources)
        val image: BufferedImage? = try {
            // The memory based stream keeps the image reader from writing the content to a cache file in the clear.
            ProjectManager.resolveContent(entry).use { ImageIO.read(MemoryCacheImageInputStream(it)) }
        } catch (_: NoSuchElementException) {
            return createNode(resources)
        } catch (_: Exception) {
            null
        }
        return if (image == null) UnsupportedMediaPreviewProvider().createNode(resources) else contentNode(image)
    }

    // The picture in a pane of its own: the picture is fitted to the size of the pane, and the pane asks for no size
    // itself, so the picture never keeps the preview from becoming smaller.
    private fun contentNode(image: BufferedImage): Node {
        val width = image.width
        val height = image.height
        val picture = WritableImage(width, height)
        picture.pixelWriter.setPixels(
            0, 0, width, height, PixelFormat.getIntArgbInstance(), image.getRGB(0, 0, width, height, null, 0, width), 0, width,
        )
        val view = ImageView(picture).apply {
            isPreserveRatio = true
            isSmooth = true
        }
        return StackPane(view).apply {
            userData = CONTENT
            setMinSize(0.0, 0.0)
            setPrefSize(0.0, 0.0)
            view.fitWidthProperty().bind(widthProperty())
            view.fitHeightProperty().bind(heightProperty())
        }
    }

    /** Names the nodes this provider builds in their `userData`. */
    companion object {
        /** `userData` of the pane that shows the stored picture. */
        const val CONTENT = "image-content"

        private const val ICON = "media-image"
        private const val ICON_SIZE = 32
    }
}
