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

import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.folder
import org.pcsoft.app.hocal.app.ui.component.GalleryTestData.project
import org.pcsoft.app.hocal.app.ui.component.MediaPreviewTestData.medium
import org.pcsoft.app.hocal.fx.model.project.ProjectProperty
import org.pcsoft.app.hocal.model.project.ProjectMedia

/** Fixed test data shared by the tests of the project status bar. */
internal object ProjectStatusBarTestData {

    /** Creates [count] media with fixed ids starting at [from]. */
    fun media(from: Long, count: Int): List<ProjectMedia> = (0 until count).map { medium(from + it, "Medium ${from + it}") }

    /**
     * Creates a project with 2 media in the root, a folder "Alpha" with 3 media and a nested folder "Beta" with
     * 4 media, and an empty folder "Gamma": 9 media in total.
     */
    fun sampleProject(): ProjectProperty =
        project(
            media(1, 2),
            listOf(
                folder(100, "Alpha", media(10, 3), listOf(folder(101, "Beta", media(20, 4)))),
                folder(102, "Gamma"),
            ),
        )
}
