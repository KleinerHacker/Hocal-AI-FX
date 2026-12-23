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

import javafx.beans.InvalidationListener
import javafx.beans.WeakInvalidationListener
import javafx.beans.value.ObservableValue
import javafx.geometry.Rectangle2D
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
 * Preview of the image files: shows the stored picture in the space of the preview, as the [PreviewFit] says.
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

    override fun createNode(resources: ResourceBundle, entry: HistoryEntryModel?, fit: ObservableValue<PreviewFit>): Node {
        if (entry == null) return createNode(resources)
        val image: BufferedImage? = try {
            // The memory based stream keeps the image reader from writing the content to a cache file in the clear.
            ProjectManager.resolveContent(entry).use { ImageIO.read(MemoryCacheImageInputStream(it)) }
        } catch (_: NoSuchElementException) {
            return createNode(resources)
        } catch (_: Exception) {
            null
        }
        return if (image == null) UnsupportedMediaPreviewProvider().createNode(resources) else contentNode(image, fit)
    }

    // The picture in a pane of its own that asks for no size, so the picture never keeps the preview from becoming
    // smaller. The picture follows the size of the pane and the fit: [PreviewFit.COVER] shows the centered part of the
    // picture that has the proportions of the pane, [PreviewFit.CONTAIN] the whole picture.
    private fun contentNode(image: BufferedImage, fit: ObservableValue<PreviewFit>): Node {
        val width = image.width
        val height = image.height
        val picture = WritableImage(width, height)
        picture.pixelWriter.setPixels(
            0, 0, width, height, PixelFormat.getIntArgbInstance(), image.getRGB(0, 0, width, height, null, 0, width), 0, width,
        )
        val view = ImageView(picture).apply { isSmooth = true }
        val pane = StackPane(view).apply {
            userData = CONTENT
            setMinSize(0.0, 0.0)
            setPrefSize(0.0, 0.0)
        }
        val layout = InvalidationListener {
            val paneWidth = pane.width
            val paneHeight = pane.height
            if (paneWidth > 0.0 && paneHeight > 0.0) {
                view.fitWidth = paneWidth
                view.fitHeight = paneHeight
                if (fit.value == PreviewFit.COVER) {
                    view.isPreserveRatio = false
                    view.viewport = centeredPart(width.toDouble(), height.toDouble(), paneWidth, paneHeight)
                } else {
                    view.isPreserveRatio = true
                    view.viewport = null
                }
            }
        }
        // The pane holds the listener, the fit only weakly: the fit lives as long as the preview, the pane may be replaced.
        pane.properties[LAYOUT] = layout
        pane.widthProperty().addListener(layout)
        pane.heightProperty().addListener(layout)
        fit.addListener(WeakInvalidationListener(layout))
        layout.invalidated(null)
        return pane
    }

    // The part of the picture in the middle that has the proportions of the space and is scaled to fill it.
    private fun centeredPart(width: Double, height: Double, spaceWidth: Double, spaceHeight: Double): Rectangle2D {
        val scale = maxOf(spaceWidth / width, spaceHeight / height)
        val partWidth = spaceWidth / scale
        val partHeight = spaceHeight / scale
        return Rectangle2D((width - partWidth) / 2, (height - partHeight) / 2, partWidth, partHeight)
    }

    /** Names the nodes this provider builds in their `userData`. */
    companion object {
        /** `userData` of the pane that shows the stored picture. */
        const val CONTENT = "image-content"

        // Key of the property of the pane that holds its layout listener.
        private const val LAYOUT = "image-layout"

        private const val ICON = "media-image"
        private const val ICON_SIZE = 32
    }
}
