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

import javafx.beans.NamedArg

/**
 * One tab of a [SideTabBar]. The content that belongs to a tab is not part of the bar.
 *
 * @property id the id of the tab, unique within its bar
 * @property icon the name of the icon as `HocalIcons` knows it
 * @property tooltipKey the key of the tooltip in the message bundle
 */
data class SideTab(
    @NamedArg("id") val id: String,
    @NamedArg("icon") val icon: String,
    @NamedArg("tooltipKey") val tooltipKey: String,
)
