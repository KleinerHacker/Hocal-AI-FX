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

package org.pcsoft.app.hocal.fx.model.internal

import org.pcsoft.app.hocal.model.storage.internal.MediaStore
import org.pcsoft.app.hocal.video.ContentSource
import java.nio.channels.SeekableByteChannel
import java.util.UUID

/**
 * The content of the entry [id] of [store] as a source that can be read from any position, on any thread, as long as the
 * store holds the entry.
 *
 * @throws NoSuchElementException if the store holds no content for the entry.
 */
internal class StoredContent(
    private val store: MediaStore,
    private val id: UUID,
) : ContentSource {
    override val size: Long = store.size(id)

    override fun open(): SeekableByteChannel = store.open(id)
}
