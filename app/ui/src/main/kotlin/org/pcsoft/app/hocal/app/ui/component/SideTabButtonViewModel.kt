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

import de.saxsys.mvvmfx.ViewModel
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty

/**
 * View model of the side tab button: the plain values written from outside.
 */
class SideTabButtonViewModel : ViewModel {

    /** The name of the icon; `null` for none. */
    val icon: StringProperty = SimpleStringProperty(this, "icon")

    /** The key of the tooltip text in the message bundle; `null` for none. */
    val tooltipKey: StringProperty = SimpleStringProperty(this, "tooltipKey")
}
