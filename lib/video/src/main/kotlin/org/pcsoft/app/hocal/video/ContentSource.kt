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

package org.pcsoft.app.hocal.video

import java.nio.channels.SeekableByteChannel

/**
 * Content FFmpeg can read that is not a file, for instance because it is encrypted on disk and must never be written
 * there in the clear.
 */
interface ContentSource {

    /** Number of bytes of the content. */
    val size: Long

    /**
     * Opens the content for reading from any position. It is called for every reader, possibly from several threads at
     * once; each caller closes its channel.
     */
    fun open(): SeekableByteChannel
}
