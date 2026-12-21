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

package org.pcsoft.app.hocal.app.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

/**
 * Tests of the parts of [HocalDialog] that need no window: the system file choosers cannot be operated headless, so
 * only the rule for the file name is tested.
 */
class HocalDialogTest {

    /**
     * Use case: the user types a name without the extension in the "Save As" chooser. The extension `.hai` is appended
     * and the folder stays.
     */
    @Test
    fun nameWithoutExtensionGetsIt() {
        assertEquals(Path.of("folder", "sample.hai"), HocalDialog.withProjectExtension(Path.of("folder", "sample")))
    }

    /**
     * Use case: the user types a name that carries the extension, in upper case as well. It stays as it is.
     */
    @Test
    fun nameWithExtensionStaysUnchanged() {
        assertEquals(Path.of("sample.hai"), HocalDialog.withProjectExtension(Path.of("sample.hai")))
        assertEquals(Path.of("SAMPLE.HAI"), HocalDialog.withProjectExtension(Path.of("SAMPLE.HAI")))
    }

    /**
     * Use case: the user types a name with another extension. `.hai` is appended instead of replacing it, so no part of
     * the name is lost.
     */
    @Test
    fun otherExtensionIsKept() {
        assertEquals(Path.of("sample.txt.hai"), HocalDialog.withProjectExtension(Path.of("sample.txt")))
    }
}
