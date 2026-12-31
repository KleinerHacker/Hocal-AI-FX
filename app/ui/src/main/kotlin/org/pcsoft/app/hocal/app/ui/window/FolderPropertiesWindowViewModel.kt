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

import de.saxsys.mvvmfx.InjectResourceBundle
import de.saxsys.mvvmfx.ViewModel
import javafx.beans.binding.Bindings
import javafx.beans.binding.ObjectBinding
import javafx.beans.binding.StringBinding
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleObjectProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import org.pcsoft.app.hocal.app.util.toFileSize
import org.pcsoft.app.hocal.fx.model.FolderStatistics
import org.pcsoft.app.hocal.fx.model.TypeStatistics
import java.text.MessageFormat
import java.util.ResourceBundle

/** Holds what the window of the folder properties shows. */
class FolderPropertiesWindowViewModel : ViewModel {
    @InjectResourceBundle
    private lateinit var resources: ResourceBundle

    /** The name of the folder, handed in from outside. */
    val name: StringProperty = SimpleStringProperty(this, "name", "")

    /** What the folder holds, handed in from outside. */
    val statistics: ObjectProperty<FolderStatistics?> = SimpleObjectProperty(this, "statistics")

    /** The title of the window. Built on first use, because the bundle is injected after the view model was created. */
    val title: StringBinding by lazy {
        Bindings.createStringBinding(
            { MessageFormat.format(resources.getString("window.folderProperties.title"), name.get().orEmpty()) },
            name,
        )
    }

    /** The number of folders below the folder. */
    val folderCount: StringBinding = text { it.folderCount.toString() }

    /** The number of media files. */
    val mediaCount: StringBinding = text { it.mediaCount.toString() }

    /** The number of versions of all media files. */
    val versionCount: StringBinding = text { it.versionCount.toString() }

    /** The rough size of the current versions. */
    val currentSize: StringBinding = text { it.currentSize.toFileSize() }

    /** The rough size of all versions. */
    val totalSize: StringBinding = text { it.totalSize.toFileSize() }

    /** The media files by the type of their current version. */
    val currentTypes: ObjectBinding<ObservableList<TypeStatistics>> = types { it.currentTypes }

    /** All versions by their type. */
    val versionTypes: ObjectBinding<ObservableList<TypeStatistics>> = types { it.versionTypes }

    private fun text(value: (FolderStatistics) -> String): StringBinding =
        Bindings.createStringBinding({ statistics.get()?.let(value).orEmpty() }, statistics)

    private fun types(value: (FolderStatistics) -> List<TypeStatistics>): ObjectBinding<ObservableList<TypeStatistics>> =
        Bindings.createObjectBinding(
            { FXCollections.observableArrayList(statistics.get()?.let(value).orEmpty()) },
            statistics,
        )
}
