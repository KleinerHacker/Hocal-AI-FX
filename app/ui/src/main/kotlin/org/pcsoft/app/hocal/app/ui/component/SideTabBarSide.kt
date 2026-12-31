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

/**
 * The place of a [SideTabBar] in its window. Every side is a vertical bar; the side changes the arrangement only,
 * never the behaviour.
 */
enum class SideTabBarSide {
    /** At the left edge of a window, the tabs aligned at the top, the border on the right. */
    LEFT,

    /** At the right edge of a window, the tabs aligned at the top, the border on the left. */
    RIGHT,

    /** In the lower part of the right edge, the tabs aligned at the bottom, the border on the left. */
    BOTTOM,
}
