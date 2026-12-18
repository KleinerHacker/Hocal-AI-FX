package org.pcsoft.app.hocal.app.ui

import javafx.beans.binding.Bindings
import javafx.beans.binding.BooleanBinding
import javafx.scene.Node

/**
 * Returns a binding that is `true` exactly while this node is really on screen: visible itself,
 * belonging to a scene, and that scene belonging to a window that is being shown.
 *
 * Every call creates a new binding; the caller MUST keep it in a field for as long as the component
 * lives, see "Memory leak" in the skill.
 */
fun Node.showingBinding(): BooleanBinding =
    Bindings.selectBoolean(sceneProperty(), "window", "showing").and(visibleProperty())
