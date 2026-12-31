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

package org.pcsoft.app.hocal.model.project

/**
 * Fixed values and limits of the Hocal AI project file format (`*.hai`), independent of any single project.
 */
object ProjectFileFormat {

    /** Current file version of the project format. */
    const val FILE_VERSION: Int = 1

    /** Name of the manifest, the first entry of the project ZIP. */
    const val MANIFEST_ENTRY_NAME: String = "manifest.yaml"

    /**
     * What stands between the id of a history entry and the kind in the name of its thumbnail in the project ZIP, as in
     * `<id>.thumb.image`.
     */
    const val THUMBNAIL_INFIX: String = ".thumb."

    /** Maximum size of `manifest.yaml` in bytes. */
    const val MANIFEST_MAX_SIZE: Int = 16 * 1024 * 1024

    /** Maximum length of a folder or media display name. */
    const val NAME_MAX_LENGTH: Int = 255

    /** Minimum number of history entries a medium must have. */
    const val HISTORY_MIN_SIZE: Int = 1

    /** Maximum number of history entries a medium may have. */
    const val HISTORY_MAX_SIZE: Int = 1000

    /** Minimum length of a history entry's file extension. */
    const val EXTENSION_MIN_LENGTH: Int = 1

    /** Maximum length of a history entry's file extension. */
    const val EXTENSION_MAX_LENGTH: Int = 16
}
