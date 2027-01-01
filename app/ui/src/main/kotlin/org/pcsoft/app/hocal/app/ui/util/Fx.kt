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

package org.pcsoft.app.hocal.app.ui.util

import org.pcsoft.app.hocal.app.util.displayName
import org.pcsoft.app.hocal.fx.model.ExportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * The text of the error that lists the files an import did not take, one line per file: its name and the reason, in the
 * words of the [bundle].
 */
internal fun List<ImportFailure>.toErrorText(bundle: ResourceBundle): String {
    val lines = joinToString("\n") { failure ->
        val key = when (failure.reason) {
            ImportFailureReason.NOT_SUPPORTED -> "unsupported"
            ImportFailureReason.VIDEO_UNAVAILABLE -> "video"
            ImportFailureReason.TOO_LARGE -> "large"
            ImportFailureReason.UNREADABLE -> "unreadable"
        }
        "${failure.file.displayName()}: ${bundle.getString("window.main.error.import.reason.$key")}"
    }
    return MessageFormat.format(bundle.getString("window.main.error.import"), lines)
}
/**
 * The text of the error that lists the media an export did not write, one line per medium: its name and the reason, in
 * the words of the [bundle]; an error of the file system is reported as the system words it.
 */
internal fun List<ExportFailure>.toExportErrorText(bundle: ResourceBundle): String {
    val lines = joinToString("\n") { failure ->
        val reason = when (val cause = failure.cause) {
            is NoSuchElementException -> bundle.getString("window.main.error.export.reason.content")
            else -> MessageFormat.format(
                bundle.getString("window.main.error.reason.io"),
                cause.message ?: cause.javaClass.simpleName,
            )
        }
        "${failure.name}: $reason"
    }
    return MessageFormat.format(bundle.getString("window.main.error.export"), lines)
}
