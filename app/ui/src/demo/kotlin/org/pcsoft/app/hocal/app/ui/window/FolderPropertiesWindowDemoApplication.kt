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

package org.pcsoft.app.hocal.app.ui.window

import javafx.application.Application
import javafx.geometry.Insets
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.layout.VBox
import javafx.stage.Stage
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import org.pcsoft.app.hocal.fx.model.MediaCategory
import org.pcsoft.app.hocal.fx.model.TypeStatistics

/**
 * Demo of the [FolderPropertiesWindow]: it opens the window over its own stage with fixed statistics, one button per
 * variant (empty folder, two kinds of media, all kinds). Texts are plain English, because a demo is a tool of the
 * developer.
 */
class FolderPropertiesWindowDemoApplication : Application() {
    override fun start(stage: Stage) {
        val controls = VBox(
            8.0,
            button("Empty folder") { open(stage, "Videos", empty()) },
            button("Folder with images and videos") { open(stage, "Images", few()) },
            button("Folder with all kinds of media and large sizes") { open(stage, "Archive", many()) },
        )
        controls.padding = Insets(12.0)
        stage.title = "FolderPropertiesWindow demo"
        stage.scene = Scene(controls, 640.0, 520.0)
        stage.show()
    }

    private fun open(owner: Stage, name: String, statistics: FolderStatistics) {
        val window = FolderPropertiesWindow()
        window.initOwner(owner)
        window.nameProperty.set(name)
        window.statisticsProperty.set(statistics)
        window.show()
    }

    private fun empty() = FolderStatistics(0, 0, 0, 0, 0, emptyList(), emptyList())

    private fun few() = FolderStatistics(
        2,
        6,
        9,
        4_300_000,
        7_900_000,
        listOf(TypeStatistics(MediaCategory.IMAGE, 4, 3_100_000), TypeStatistics(MediaCategory.VIDEO, 2, 1_200_000)),
        listOf(TypeStatistics(MediaCategory.IMAGE, 6, 5_500_000), TypeStatistics(MediaCategory.VIDEO, 3, 2_400_000)),
    )

    private fun many(): FolderStatistics {
        val current = MediaCategory.entries.map {
            TypeStatistics(it, 100 + it.ordinal, 900_000_000L * (it.ordinal + 1))
        }
        val all = current.map { TypeStatistics(it.category, it.count * 3, it.size * 3) }
        return FolderStatistics(
            147,
            current.sumOf { it.count },
            all.sumOf { it.count },
            current.sumOf { it.size },
            all.sumOf { it.size },
            current,
            all,
        )
    }

    private fun button(text: String, action: () -> Unit): Button =
        Button(text).also {
            it.maxWidth = Double.MAX_VALUE
            it.setOnAction { action() }
        }
}
