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

package org.pcsoft.app.hocal.app.util

import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import org.pcsoft.app.hocal.fx.model.MediaCategory
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * Which files the application takes as media: images, see [ImageFiles], and videos, see
 * [MediaCategory.videoExtensions]. The file chooser of the import and the files dropped or pasted from outside ask
 * here. Whether a file really holds what its extension says is decided by the import.
 */
internal object MediaFiles {
    /** The file extensions of all images and videos, in lower case. */
    val extensions: Set<String> = ImageFiles.extensions + MediaCategory.videoExtensions

    /** Whether [file] is an existing file, not a directory, with the extension of a medium. */
    fun isSupported(file: Path): Boolean {
        val extension = file.fileName?.toString().orEmpty().substringAfterLast('.', "")
        return extension.lowercase(Locale.ROOT) in extensions && Files.isRegularFile(file)
    }

    /**
     * Divides [files] into those to import and the failures of the others, both in the order of [files]. A directory or
     * a missing file counts as unreadable, any other unsupported one as not supported.
     */
    fun split(files: List<Path>): Pair<List<Path>, List<ImportFailure>> {
        val (supported, others) = files.partition(::isSupported)
        val failures = others.map {
            val reason = if (Files.isRegularFile(it)) ImportFailureReason.NOT_SUPPORTED else ImportFailureReason.UNREADABLE
            ImportFailure(it, reason)
        }
        return supported to failures
    }
}
