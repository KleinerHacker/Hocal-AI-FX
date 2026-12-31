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

package org.pcsoft.app.hocal.app.ui

import javafx.geometry.Point2D
import javafx.scene.Scene
import javafx.scene.Node
import javafx.scene.control.Label
import javafx.scene.input.ClipboardContent
import javafx.scene.input.MouseButton
import javafx.scene.input.TransferMode
import org.testfx.api.FxRobot
import org.testfx.util.WaitForAsyncUtils
import java.nio.file.Path

/**
 * Drags as the headless toolkit needs them, and a node that hands files over the way another application does.
 */
object DragSupport {
    /**
     * The component of type [T] that the node with [id] of its FXML belongs to. A component of a window cannot be looked
     * up by the id the window gives it: its own FXML has set one already.
     */
    inline fun <reified T : Node> componentOf(scene: Scene, id: String): T =
        generateSequence(scene.lookup("#$id")) { it.parent }.filterIsInstance<T>().first()

    /**
     * A node that starts a drag carrying the files of its user data. Without files it only drags a text, which nothing
     * accepts. It has to be put into the scene of the node the files are dropped onto.
     */
    fun fileSource(): Label = Label("files").apply {
        id = "dragSource"
        setOnDragDetected { event ->
            val files = (userData as? List<*>).orEmpty().filterIsInstance<Path>()
            val content = ClipboardContent()
            content.putString("files")
            if (files.isNotEmpty()) content.putFiles(files.map { it.toFile() })
            startDragAndDrop(TransferMode.COPY, TransferMode.MOVE).setContent(content)
            event.consume()
        }
    }

    /** A node that takes files the way another application does; see [taken]. */
    fun fileTarget(): Label = Label("target").apply {
        id = "dragTarget"
        setMinSize(80.0, 30.0)
        setOnDragOver {
            if (it.dragboard.hasFiles()) it.acceptTransferModes(TransferMode.COPY)
            it.consume()
        }
        setOnDragDropped {
            userData = it.dragboard.files.map { file -> file.toPath() }
            it.isDropCompleted = true
            it.consume()
        }
    }

    /** The files of the last drop onto a node of [fileTarget], empty without one. */
    fun taken(target: Label): List<Path> = (target.userData as? List<*>).orEmpty().filterIsInstance<Path>()

    /**
     * Makes Monocle forget the window of an earlier mouse drag that started no drag and drop: it reports a
     * NullPointerException for it at the next drag and drop in another window. Only a drag and drop that ends does that,
     * so one is made from [source] onto where it lies, and what it reports is dropped.
     */
    fun clear(source: Node) {
        val robot = FxRobot()
        runCatching { robot.drag(source).moveBy(12.0, 0.0).moveBy(12.0, 0.0).moveBy(12.0, 0.0) }
        WaitForAsyncUtils.clearExceptions()
        robot.release(MouseButton.PRIMARY)
        WaitForAsyncUtils.waitForFxEvents()
        WaitForAsyncUtils.clearExceptions()
    }

    /**
     * Drags [source] and releases it over [target]. The pointer moves on after the start and again at the target, so even
     * a short drag is over the target before the button is released.
     */
    fun drag(source: Node, target: Node) {
        FxRobot().drag(source).moveBy(12.0, 0.0).moveBy(12.0, 0.0).moveTo(target).moveBy(4.0, 0.0).moveBy(-4.0, 0.0).drop()
        WaitForAsyncUtils.waitForFxEvents()
    }

    /**
     * Drags [source] and releases it at [point] of the screen, also outside of its window. The pointer moves as in [drag].
     */
    fun dragTo(source: Node, point: Point2D) {
        FxRobot().drag(source).moveBy(12.0, 0.0).moveBy(12.0, 0.0).moveTo(point).moveBy(4.0, 0.0).moveBy(-4.0, 0.0).drop()
        WaitForAsyncUtils.waitForFxEvents()
    }

    /** Drags [files] from [source], a node of [fileSource], onto [target]. */
    fun dropFiles(source: Label, files: List<Path>, target: Node) {
        source.userData = null
        clear(source)
        source.userData = files
        drag(source, target)
    }
}
