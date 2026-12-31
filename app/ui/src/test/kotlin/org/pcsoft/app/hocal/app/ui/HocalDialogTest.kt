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

package org.pcsoft.app.hocal.app.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

/**
 * Tests of the parts of [HocalDialog] that need no window: the system file choosers cannot be operated headless, so
 * only the rules for the file name and the start folder are tested.
 */
class HocalDialogTest {

    /** Folder of the test, in which the existing folders lie. */
    @TempDir
    lateinit var directory: Path

    /**
     * Use case: "Save As" is started from a chosen folder; the chooser starts there and not in the folder of the file
     * of the project.
     */
    @Test
    fun chosenFolderWinsOverFolderOfFile() {
        val chosen = Files.createDirectory(directory.resolve("chosen"))
        val current = directory.resolve("sample.hai")

        assertEquals(chosen.toFile(), HocalDialog.saveStartDirectory(current, chosen))
    }

    /**
     * Use case: no folder is chosen, or the chosen one does not exist any more; the chooser starts in the folder of the
     * file of the project, and without such a folder nothing is given to it.
     */
    @Test
    fun missingFolderFallsBackToFolderOfFile() {
        val current = directory.resolve("sample.hai")

        assertEquals(directory.toFile(), HocalDialog.saveStartDirectory(current, null))
        assertEquals(directory.toFile(), HocalDialog.saveStartDirectory(current, directory.resolve("missing")))
        assertNull(HocalDialog.saveStartDirectory(null, directory.resolve("missing")))
    }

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
