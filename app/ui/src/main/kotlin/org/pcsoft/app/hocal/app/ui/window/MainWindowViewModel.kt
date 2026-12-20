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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.StringBinding
import java.util.ResourceBundle

/**
 * View model of the main window.
 *
 * Holds what the controls of the main window are bound to; at the moment this is the window title,
 * which is read from the message bundle the view was loaded with.
 */
class MainWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /**
     * The localized window title (bundle key `window.main.title`); a binding on the message bundle. It is built on
     * first use, because the bundle is injected after the view model was created.
     */
    val title: StringBinding by lazy { Bindings.createStringBinding({ resources.getString("window.main.title") }) }
}
