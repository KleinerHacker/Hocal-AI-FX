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

package org.pcsoft.app.hocal.app.ui.component

import javafx.application.Platform
import javafx.scene.Node
import javafx.scene.control.Label
import javafx.scene.control.ProgressIndicator
import javafx.scene.layout.StackPane
import org.pcsoft.app.hocal.app.ui.HocalIcon
import org.pcsoft.app.hocal.fx.model.ProjectManager
import org.pcsoft.app.hocal.fx.model.project.history.HistoryEntryModel
import org.testfx.util.WaitForAsyncUtils
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Callable
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/** Test data and node helpers shared by the tests of everything that shows thumbnails. */
internal object ThumbnailTestData {

    /**
     * What a thumbnail shows.
     *
     * @property icon the name of the shown icon, `null` if no icon is shown
     * @property picture whether the picture of a thumbnail is shown
     * @property indicator whether the progress indicator is shown
     */
    data class Shown(val icon: String?, val picture: Boolean, val indicator: Boolean)

    /** What the thumbnail inside [node] shows. */
    fun shown(node: Node): Shown = Shown(
        icon(node),
        (node.lookup("#pnlContent") as StackPane).children.any { it is PictureView },
        (node.lookup("#prgPending") as ProgressIndicator).isVisible,
    )

    /** The name of the icon the thumbnail inside [node] shows, `null` if it shows none. */
    fun icon(node: Node): String? = ((node.lookup("#lblType") as Label?)?.graphic as HocalIcon?)?.name

    /** The bytes of a small picture in PNG. */
    fun pictureBytes(): ByteArray {
        val bytes = ByteArrayOutputStream()
        check(ImageIO.write(BufferedImage(32, 24, BufferedImage.TYPE_INT_RGB), "png", bytes))
        return bytes.toByteArray()
    }

    /** Writes a picture into [directory]; a [broken] one is imported like a picture but cannot be decoded. */
    fun picture(directory: Path, name: String, broken: Boolean = false): Path {
        val bytes = pictureBytes()
        return Files.write(directory.resolve(name), if (broken) bytes.copyOf(40) else bytes)
    }

    /** The current version of the medium imported last. */
    fun lastImported(): HistoryEntryModel = ProjectManager.projectProperty.mediaModels.last().historyModels.last()

    /** Runs [action] on the FX thread and returns its result. */
    fun <T> onFx(action: () -> T): T = WaitForAsyncUtils.asyncFx(Callable { action() }).get(30, TimeUnit.SECONDS)

    /** Waits until no thumbnail is pending any more and the user interface has followed. */
    fun awaitThumbnails() {
        WaitForAsyncUtils.waitFor(30, TimeUnit.SECONDS) { onFx { ProjectManager.entriesWithPendingThumbnail.isEmpty() } }
        WaitForAsyncUtils.waitForFxEvents()
    }

    /**
     * Imports [file] and runs [action] in the very step the medium arrives, so no thumbnail can have been stored yet;
     * returns its result.
     */
    fun <T> onImported(file: Path, action: () -> T): T {
        val outcome = CompletableFuture<T>()
        Platform.runLater {
            ProjectManager.import(ProjectManager.projectProperty, listOf(file)) { result ->
                runCatching { result.getOrThrow(); action() }.fold(outcome::complete, outcome::completeExceptionally)
            }
        }
        return outcome.get(30, TimeUnit.SECONDS)
    }
}
