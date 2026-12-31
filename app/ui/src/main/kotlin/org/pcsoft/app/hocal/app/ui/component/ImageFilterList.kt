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

import org.pcsoft.app.hocal.app.ui.component.provider.editor.ImageFilter

/**
 * The list of the image filters inside [ImageFilterPanel]: an [ImageOperationPanel] without preselection. It is empty
 * at first, so it can be declared in an FXML file, and gets its filters through [showFilters].
 */
class ImageFilterList : ImageOperationPanel<ImageFilter>(emptyList(), preselected = false) {

    /** Shows [filters] in the order given; called once. */
    fun showFilters(filters: List<ImageFilter>) {
        showOperations(filters)
    }
}
