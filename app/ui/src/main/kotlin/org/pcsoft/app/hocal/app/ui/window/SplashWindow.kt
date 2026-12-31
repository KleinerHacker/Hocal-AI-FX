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
import de.saxsys.mvvmfx.ViewTuple
import javafx.animation.FadeTransition
import javafx.beans.property.DoubleProperty
import javafx.beans.property.StringProperty
import javafx.scene.Scene
import javafx.scene.paint.Color
import javafx.stage.Screen
import javafx.stage.Stage
import javafx.stage.StageStyle
import javafx.stage.WindowEvent
import javafx.util.Duration
import org.pcsoft.app.hocal.app.HocalIcons
import java.util.ResourceBundle

/**
 * The splash shown while the application starts (Component, View, ViewModel): the picture of the application with a
 * drop shadow, a dotted circle turning in its right ear as long as the window is on screen, and below it a text and a
 * progress bar with its percentage, see [messageProperty] and [progressProperty].
 *
 * A transparent window without any frame, so only its content is seen. It stays above all windows,
 * is not modal and is centered on the primary screen. It does no work itself; [fadeOut] ends it. Its content lives in
 * `SplashWindowView.fxml`.
 */
class SplashWindow : Stage(StageStyle.TRANSPARENT) {
    // Kept as a field: without it the view and its binding to the screen state would be collected.
    private val tuple: ViewTuple<SplashWindowView, SplashWindowViewModel>

    init {
        val bundle = ResourceBundle.getBundle("messages/bundle")
        tuple = FluentViewLoader.fxmlView(SplashWindowView::class.java).resourceBundle(bundle).load()
        scene = Scene(tuple.view, Color.TRANSPARENT)
        titleProperty().bind(tuple.viewModel.title)
        icons.setAll(HocalIcons.application())
        isAlwaysOnTop = true
        isResizable = false
        addEventHandler(WindowEvent.WINDOW_SHOWN) { centerOnPrimaryScreen() }
    }

    /** What the start is doing at the moment, shown below the picture; written from outside. */
    val messageProperty: StringProperty get() = tuple.viewModel.message

    /**
     * How far the running step is, from 0 to 1; written from outside. The bar and the percentage glide to it. While it
     * is negative, as at the beginning, the bar runs without telling how far and there is no percentage.
     */
    val progressProperty: DoubleProperty get() = tuple.viewModel.progress

    /** Fades the content out and closes the window. */
    fun fadeOut() {
        val fade = FadeTransition(FADE_DURATION, tuple.view)
        fade.toValue = 0.0
        fade.setOnFinished { close() }
        fade.play()
    }

    private fun centerOnPrimaryScreen() {
        val screen = Screen.getPrimary().visualBounds
        x = screen.minX + (screen.width - width) / 2
        y = screen.minY + (screen.height - height) / 2
    }

    private companion object {
        private val FADE_DURATION = Duration.millis(300.0)
    }
}
