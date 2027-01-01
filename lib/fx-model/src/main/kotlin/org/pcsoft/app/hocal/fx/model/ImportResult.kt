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

package org.pcsoft.app.hocal.fx.model

import org.pcsoft.app.hocal.fx.model.project.ProjectMediaModel
import java.nio.file.Path

/**
 * Why a file was not imported by [ProjectManager.import].
 */
enum class ImportFailureReason {

    /**
     * The content is neither a picture an image reader of the Java runtime recognizes nor a video, or the file name has
     * no usable file extension.
     */
    NOT_SUPPORTED,

    /** The file is a video by its extension, and there is no FFmpeg that could check it. */
    VIDEO_UNAVAILABLE,

    /** The file is larger than a version of a medium may be. */
    TOO_LARGE,

    /** The file could not be read or its content not be stored: it is gone, it is no file or the file system failed. */
    UNREADABLE,
}

/**
 * A file that [ProjectManager.import] did not import.
 *
 * @property file The file that was chosen.
 * @property reason Why it was not imported.
 */
data class ImportFailure(val file: Path, val reason: ImportFailureReason)

/**
 * The outcome of [ProjectManager.import]: every file is either imported or failed, none is dropped silently.
 *
 * @property imported The models of the new media, in the order of the chosen files; they are part of the target.
 * @property failed The files that were not imported, in the order of the chosen files.
 */
data class ImportResult(val imported: List<ProjectMediaModel>, val failed: List<ImportFailure>)
