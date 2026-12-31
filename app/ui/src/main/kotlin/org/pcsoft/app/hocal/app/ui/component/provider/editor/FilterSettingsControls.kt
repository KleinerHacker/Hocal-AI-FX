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

package org.pcsoft.app.hocal.app.ui.component.provider.editor

import javafx.beans.value.ObservableValue
import javafx.scene.Node
import org.pcsoft.app.hocal.model.project.history.FilterSettings

/**
 * The controls of the settings of one [ImageFilter] together with what is chosen in them, see
 * [ImageFilter.createSettings].
 */
interface FilterSettingsControls<S : FilterSettings> {
    /** The controls the user sets the filter with. */
    val node: Node

    /**
     * The settings as chosen at the moment, as the kernels and the history entry take them; it changes with every change
     * of the controls and is never `null`.
     */
    val valueProperty: ObservableValue<S>
}
