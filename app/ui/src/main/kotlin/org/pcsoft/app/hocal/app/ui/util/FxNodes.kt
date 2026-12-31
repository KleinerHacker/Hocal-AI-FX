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

import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.scene.Node
import javafx.stage.Window

/**
 * The window this node is shown in, `null` while it belongs to no scene or its scene to no window. A dialog uses it as
 * its owner.
 */
val Node.window: Window?
    get() = scene?.window

/**
 * Returns a binding that is `true` exactly while this node is really on screen: visible itself,
 * belonging to a scene, and that scene belonging to a window that is being shown.
 *
 * Every call creates a new binding; the caller MUST keep it in a field for as long as the component
 * lives, because a garbage collected binding stops notifying and a registration bound to it would stay forever.
 */
fun Node.showingBinding(): BooleanBinding =
    Bindings.selectBoolean(sceneProperty(), "window", "showing").and(visibleProperty())
