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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import javafx.application.Platform
import javafx.beans.property.ObjectProperty
import javafx.stage.WindowEvent
import org.pcsoft.app.hocal.app.HocalIcons
import org.pcsoft.app.hocal.app.data.AppHome
import org.pcsoft.app.hocal.app.data.VideoEditorWindowStatus
import org.pcsoft.app.hocal.app.ui.util.NormalBounds
import org.pcsoft.app.hocal.app.ui.util.useChromeFrame
import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Path
import java.util.ResourceBundle

/**
 * The window of one video medium (Window, View, ViewModel, Controller): the video in the middle with a bar to play it,
 * the tools on its left, filters, AI functions and the history of the medium on its right. The ribbon above them has the
 * tab "View" without any group and no "File" tab. The status bar below names resolution, length and size of the video,
 * the number and the size of its versions and lists the background actions of the medium.
 *
 * The window shows the newest version of the medium; the video opens paused and does not loop. The space key plays and
 * pauses from anywhere in the window. The timeline of the bar marks a range with Ctrl and two clicks: the video can be
 * limited to it, and the tool "Trim" keeps only this range as a new version. It has no owner and is not modal, so it has an entry of its own in the task bar.
 * The [media] is set before the window is shown; a medium that is moved within the project is given to it again as its
 * new model, which does not restart the video.
 *
 * Position, size, maximized state, the three dividers, the chosen tab, the open group of filters, the volume, the loop
 * and whether only the marked range is played are remembered, see [VideoEditorWindowStatus]: the window reads them when it is built and writes them when it is closed.
 * There is one state for all video windows, so the one closed last wins. Without a remembered state the window is
 * 1200 x 800.
 *
 * Its content lives in `VideoEditorWindowView.fxml`.
 *
 * @param statusFile the file the state of the window is read from and written to; tests give a file of their own
 */
class VideoEditorWindow(statusFile: Path = AppHome.statusFile) : EditorWindow() {
    private val viewModel: VideoEditorWindowViewModel

    // The bounds of the window in its normal state; a maximized window comes back to them.
    override val normalBounds: NormalBounds

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        val tuple = FluentViewLoader.fxmlView(VideoEditorWindowView::class.java).resourceBundle(bundle).load()
        viewModel = tuple.viewModel
        viewModel.useFiles(statusFile)
        val view = tuple.codeBehind
        // The frame of PaneliumFX draws the window itself; this has to happen before the window is shown.
        view.registerShortcuts(useChromeFrame(tuple.view))
        titleProperty().bind(viewModel.title)
        minWidth = VideoEditorWindowStatus.MIN_WIDTH
        minHeight = VideoEditorWindowStatus.MIN_HEIGHT
        isResizable = true
        icons.setAll(HocalIcons.application())

        val status = viewModel.loadStatus()
        normalBounds = NormalBounds(
            this,
            status.bounds,
            status.maximized,
            VideoEditorWindowStatus.MIN_WIDTH,
            VideoEditorWindowStatus.MIN_HEIGHT,
        )
        view.restore(status)
        // Event handlers, so that a caller can still use `onShown` and `onHidden`.
        // The split panes keep the widths of their sides while they are resized, so the remembered positions are set
        // once the window is shown with its final size.
        addEventHandler(WindowEvent.WINDOW_SHOWN) { Platform.runLater { view.restoreDividers(status.dividers) } }
        addEventHandler(WindowEvent.WINDOW_HIDDEN) {
            viewModel.saveStatus(view.status(normalBounds.current(), isMaximized))
        }
    }

    /** The video medium of the window; set before the window is shown and again when the medium is moved. */
    val mediaProperty: ObjectProperty<ProjectMediaModel?> get() = viewModel.media

    /** Value of [mediaProperty]. */
    override var media: ProjectMediaModel?
        get() = mediaProperty.get()
        set(value) = mediaProperty.set(value)
}
