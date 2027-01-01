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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.pcsoft.app.hocal.fx.model.ImportFailure
import org.pcsoft.app.hocal.fx.model.ImportFailureReason
import java.nio.file.Path
import java.util.Locale
import java.util.ResourceBundle

/**
 * Tests of the text helpers of the user interface. The base bundle is English, so the expected texts are English.
 */
class FxTest {

    private val bundle: ResourceBundle = ResourceBundle.getBundle("messages/bundle", Locale.ROOT)

    /**
     * Use case: files that were not imported are listed one per line, each with the reason of its kind.
     */
    @Test
    fun errorTextListsEveryFileWithItsReason() {
        val failed = listOf(
            ImportFailure(Path.of("folder", "notes.png"), ImportFailureReason.NOT_SUPPORTED),
            ImportFailure(Path.of("clip.mp4"), ImportFailureReason.VIDEO_UNAVAILABLE),
            ImportFailure(Path.of("huge.png"), ImportFailureReason.TOO_LARGE),
            ImportFailure(Path.of("gone.png"), ImportFailureReason.UNREADABLE),
        )

        assertEquals(
            "These files could not be imported:\n" +
                "notes.png: The file is no image or video in a supported format.\n" +
                "clip.mp4: Videos cannot be imported, because FFmpeg is not available.\n" +
                "huge.png: The file is too large.\n" +
                "gone.png: The file could not be read or stored.",
            failed.toErrorText(bundle),
        )
    }
}
