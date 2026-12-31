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

package org.pcsoft.app.hocal.model.storage.internal

import java.util.UUID

/**
 * What an entry of the project ZIP holds, `manifest.yaml` not included.
 */
internal sealed interface ZipContent {

    /** A folder or a medium; it has no content of its own. */
    data object Directory : ZipContent

    /** The content of the history entry [id]; it has to be there. */
    data class Version(val id: UUID) : ZipContent

    /** The thumbnail of the history entry [id]; it may be missing. */
    data class Thumbnail(val id: UUID) : ZipContent
}
