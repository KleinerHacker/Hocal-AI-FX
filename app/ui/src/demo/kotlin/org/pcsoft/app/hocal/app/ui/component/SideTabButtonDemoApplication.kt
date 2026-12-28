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

package org.pcsoft.app.hocal.app.ui.component

import javafx.application.Application
import javafx.collections.FXCollections
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.control.ToggleGroup
import javafx.scene.layout.HBox
import javafx.scene.layout.VBox
import javafx.stage.Stage

/**
 * Demo of [SideTabButton]: two buttons of one toggle group, and controls that change the icon, the tooltip and the
 * state of the first one.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class SideTabButtonDemoApplication : Application() {

    override fun start(stage: Stage) {
        val first = button("tool", "window.imageEditor.tab.tools")
        val second = button("filter", "window.imageEditor.tab.filters")
        val group = ToggleGroup()
        first.toggleGroup = group
        second.toggleGroup = group
        first.isSelected = true

        val icon = ComboBox(FXCollections.observableArrayList("tool", "filter", "ai", "history"))
        icon.value = first.icon
        first.iconProperty.bind(icon.valueProperty())
        val tooltipKey = ComboBox(
            FXCollections.observableArrayList(
                "window.imageEditor.tab.tools",
                "window.imageEditor.tab.filters",
                "window.imageEditor.tab.ai",
                "window.imageEditor.tab.history",
            ),
        )
        tooltipKey.value = first.tooltipKey
        first.tooltipKeyProperty.bind(tooltipKey.valueProperty())
        val disabled = CheckBox("First button disabled")
        first.disableProperty().bind(disabled.selectedProperty())

        val root = VBox(8.0, HBox(8.0, first, second), Label("Icon"), icon, Label("Tooltip"), tooltipKey, disabled)
        root.padding = Insets(12.0)

        stage.title = "SideTabButton demo"
        stage.scene = Scene(root, 360.0, 260.0)
        stage.show()
    }

    private fun button(iconName: String, key: String): SideTabButton = SideTabButton().also {
        it.icon = iconName
        it.tooltipKey = key
    }
}
