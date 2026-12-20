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

package org.pcsoft.app.hocal.app.ui.window

import de.saxsys.mvvmfx.FluentViewLoader
import de.saxsys.mvvmfx.ViewTuple
import javafx.stage.Stage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.testfx.framework.junit5.ApplicationExtension
import org.testfx.framework.junit5.Start
import java.util.ListResourceBundle
import java.util.ResourceBundle

/**
 * Tests of [MainWindowViewModel], loaded through MVVM FX together with its view, because the bundle is injected
 * by the loader.
 */
@ExtendWith(ApplicationExtension::class)
class MainWindowViewModelTest {

    private lateinit var tuple: ViewTuple<MainWindowView, MainWindowViewModel>

    /**
     * Loads the view with a bundle of its own, so the test does not depend on the shipped texts.
     *
     * @param stage the stage the test framework provides; unused
     */
    @Start
    @Suppress("UNUSED_PARAMETER")
    fun start(stage: Stage) {
        val bundle = object : ListResourceBundle() {
            override fun getContents(): Array<Array<Any>> = arrayOf(arrayOf("window.main.title", "Sample Title"))
        }
        tuple = FluentViewLoader.fxmlView(MainWindowView::class.java).resourceBundle(bundle).load()
    }

    /**
     * Use case: the view model provides the window title from the bundle the view was loaded with, not a fixed text.
     */
    @Test
    fun titleComesFromTheLoadedBundle() {
        assertEquals("Sample Title", tuple.viewModel.title.get())
    }

    /**
     * Use case: the shipped English bundle gives the title `Hocal AI`.
     */
    @Test
    fun shippedBundleGivesProductName() {
        val bundle = ResourceBundle.getBundle("messages/bundle", java.util.Locale.ROOT)
        assertEquals("Hocal AI", bundle.getString("window.main.title"))
    }
}
