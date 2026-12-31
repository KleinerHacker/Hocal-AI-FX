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

package org.pcsoft.app.hocal.app.ui.util

import javafx.beans.binding.BooleanBinding
import javafx.scene.Scene
import javafx.scene.layout.Pane
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.api.FxRobot
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start

/**
 * Tests of [showingBinding]: the binding is `true` only while the node is really on screen, for all three ways
 * off screen, and a listener on it notices every change.
 */
@ExtendWith(ApplicationExtension::class)
class FxNodesTest {

    private lateinit var stage: Stage
    private lateinit var root: StackPane
    private lateinit var node: Pane

    // Kept as a field: a garbage collected binding stops notifying.
    private lateinit var showing: BooleanBinding
    private val events = mutableListOf<Boolean>()

    /**
     * Shows a stage with a node in it and registers a recording listener on the binding of that node.
     *
     * @param stage the stage the test framework provides
     */
    @Start
    fun start(stage: Stage) {
        this.stage = stage
        node = Pane()
        root = StackPane(node)
        showing = node.showingBinding()
        showing.addListener { _, _, onScreen -> events += onScreen }
        stage.scene = Scene(root, 200.0, 100.0)
        stage.show()
    }

    /**
     * Use case: a node in a scene of a shown window knows that window, so a dialog can use it as its owner.
     */
    @Test
    fun nodeInShownWindowKnowsItsWindow() {
        assertSame(stage, node.window)
    }

    /**
     * Use case: a node that belongs to no scene has no window.
     */
    @Test
    fun nodeWithoutSceneHasNoWindow() {
        assertNull(Pane().window)
    }

    /**
     * Use case: a component that is shown in a visible window is on screen, and the listener has been told.
     */
    @Test
    fun nodeInShownWindowIsOnScreen() {
        assertTrue(showing.get())
        assertEquals(true, events.last())
    }

    /**
     * Use case: the component is set invisible. It is off screen, and when it becomes visible again the
     * registration is restored, which is proven by the listener noticing the next change.
     *
     * @param robot the robot that runs the change on the Java FX thread
     */
    @Test
    fun invisibleNodeIsOffScreen(robot: FxRobot) {
        robot.interact { node.isVisible = false }
        assertFalse(showing.get())
        assertEquals(false, events.last())

        robot.interact { node.isVisible = true }
        assertTrue(showing.get())
        assertEquals(true, events.last())
    }

    /**
     * Use case: the component is removed from its scene. It is off screen, and putting it back restores the
     * registration, proven by the listener noticing the next change.
     *
     * @param robot the robot that runs the change on the Java FX thread
     */
    @Test
    fun removedNodeIsOffScreen(robot: FxRobot) {
        robot.interact { root.children.remove(node) }
        assertFalse(showing.get())
        assertEquals(false, events.last())

        robot.interact { root.children.add(node) }
        assertTrue(showing.get())
        assertEquals(true, events.last())
    }

    /**
     * Use case: the window is hidden while the component itself stays visible and in its scene. It is off screen,
     * and showing the window again restores the registration, proven by the listener noticing the next change.
     *
     * @param robot the robot that runs the change on the Java FX thread
     */
    @Test
    fun hiddenWindowLeavesNodeOffScreen(robot: FxRobot) {
        robot.interact { stage.hide() }
        assertTrue(node.isVisible)
        assertFalse(showing.get())
        assertEquals(false, events.last())

        robot.interact { stage.show() }
        assertTrue(showing.get())
        assertEquals(true, events.last())
    }
}
