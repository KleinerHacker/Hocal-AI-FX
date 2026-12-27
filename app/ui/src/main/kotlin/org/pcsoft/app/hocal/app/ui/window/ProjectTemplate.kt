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

package org.pcsoft.app.hocal.app.ui.window

import java.util.ResourceBundle

/**
 * The templates a new project can be started from on the page "New" of the "File" menu. Their icon, name and
 * description are declared with their entries in `MainWindowView.fxml`; a template itself knows the folders it creates.
 *
 * @property folderKeys the bundle keys of the names of the folders in the project root, in their order
 */
internal enum class ProjectTemplate(val folderKeys: List<String>) {
    /** A project without any folder. */
    EMPTY(emptyList()),

    /** A project with one folder per media type. */
    MEDIA_TYPES(listOf("window.main.template.folder.images", "window.main.template.folder.videos"));

    /** The names of the folders in the language of [bundle], in their order. */
    fun folderNames(bundle: ResourceBundle): List<String> = folderKeys.map(bundle::getString)
}
