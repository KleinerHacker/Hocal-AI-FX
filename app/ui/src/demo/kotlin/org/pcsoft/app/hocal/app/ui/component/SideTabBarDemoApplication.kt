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
import javafx.beans.binding.Bindings
import javafx.beans.property.SimpleObjectProperty
import javafx.collections.FXCollections
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Label
import javafx.scene.layout.BorderPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.util.StringConverter

/**
 * Demo of [SideTabBar]: one bar per side, and per bar controls that add, remove and clear tabs, select from outside and
 * hide the bar. The selection of every bar is bound both ways to a property of the demo.
 *
 * The texts are plain English, because a demo is a tool of the developer and no part of the application.
 */
class SideTabBarDemoApplication : Application() {
    private val templates = listOf(
        SideTab("tools", "tool", "window.imageEditor.tab.tools"),
        SideTab("filters", "filter", "window.imageEditor.tab.filters"),
        SideTab("ai", "ai", "window.imageEditor.tab.ai"),
        SideTab("history", "history", "window.imageEditor.tab.history"),
    )
    private var added = 0

    override fun start(stage: Stage) {
        val bars = SideTabBarSide.entries.map { side ->
            SideTabBar().also {
                it.side = side
                it.tabs.setAll(templates)
            }
        }
        val (left, right, bottom) = bars
        VBox.setVgrow(right, Priority.ALWAYS)
        VBox.setVgrow(bottom, Priority.ALWAYS)

        val controls = VBox(16.0, *bars.map(::controls).toTypedArray())
        controls.padding = Insets(12.0)

        stage.title = "SideTabBar demo"
        stage.scene = Scene(BorderPane().also {
            it.left = left
            it.center = controls
            it.right = VBox(right, bottom)
        }, 800.0, 600.0)
        stage.show()
    }

    private fun controls(bar: SideTabBar): VBox {
        val selection = SimpleObjectProperty<SideTab?>(bar.selectedTab)
        selection.bindBidirectional(bar.selectedTabProperty)

        val choice = ComboBox<SideTab>()
        choice.itemsProperty().bind(bar.tabsProperty)
        choice.converter = object : StringConverter<SideTab>() {
            override fun toString(tab: SideTab?): String = tab?.id.orEmpty()
            override fun fromString(text: String?): SideTab? = null
        }
        choice.promptText = "Select from outside"
        choice.setOnAction { choice.value?.let(selection::set) }

        val add = Button("Add")
        add.setOnAction {
            val template = templates[added % templates.size]
            added++
            bar.tabs.add(template.copy(id = "${template.id}-$added"))
        }
        val removeSelected = Button("Remove selected")
        removeSelected.setOnAction { bar.tabs.remove(bar.selectedTab) }
        val reverse = Button("Reverse")
        reverse.setOnAction { bar.tabs.setAll(bar.tabs.toList().asReversed().toList()) }
        val clear = Button("Clear")
        clear.setOnAction { bar.tabs.clear() }
        val exchange = Button("Exchange list")
        exchange.setOnAction { bar.tabsProperty.set(FXCollections.observableArrayList(templates)) }

        val visible = CheckBox("Visible")
        visible.isSelected = true
        bar.visibleProperty().bind(visible.selectedProperty())

        val shown = Label()
        shown.textProperty().bind(Bindings.createStringBinding({ "Selected: ${selection.get()?.id ?: "none"}" }, selection))

        return VBox(
            6.0,
            Label("Bar ${bar.side}"),
            HBox(6.0, add, removeSelected, reverse, clear, exchange),
            HBox(6.0, choice, visible),
            shown,
        )
    }
}
