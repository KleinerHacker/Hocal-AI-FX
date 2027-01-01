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

package org.pcsoft.app.hocal.app.ui.window

import javafx.scene.image.Image
import javafx.scene.input.Clipboard
import javafx.scene.input.ClipboardContent
import org.pcsoft.app.hocal.app.ui.component.DragFormats
import org.pcsoft.app.hocal.app.util.MediaFiles
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

/**
 * What the application puts onto the clipboard of the system and what it takes from it.
 *
 * Every cut and copy of the application marks that clipboard with a mark of this run, with the files of a copy beside it.
 * What carries the mark is the application's own and is pasted from the clipboard of the project; everything else is from
 * outside: image and video files, or else the picture another application holds.
 *
 * Has to be used on the FX thread.
 */
internal class SystemClipboard {
    private val mark = UUID.randomUUID().toString()

    private var copy: DragExport.Drag? = null

    private val board: Clipboard get() = Clipboard.getSystemClipboard()

    private val isOwn: Boolean get() = board.getContent(DragFormats.OWN) == mark

    /**
     * Marks the clipboard as the application's own after a cut or a copy.
     *
     * @param files the filled files of the copy, `null` to put none; the files of the copy before are removed
     */
    fun putOwn(files: DragExport.Drag?) {
        val content = ClipboardContent()
        content[DragFormats.OWN] = mark
        val existing = files?.files.orEmpty().filter(Files::exists)
        if (existing.isNotEmpty()) content.putFiles(existing.map { it.toFile() })
        board.setContent(content)
        copy?.discard()
        copy = files
    }

    /** The files another application put onto the clipboard, empty without any. */
    fun externalFiles(): List<Path> = if (isOwn) emptyList() else board.files.orEmpty().map { it.toPath() }

    /** The picture another application put onto the clipboard without a file, `null` without one. */
    fun externalImage(): Image? = if (isOwn || board.hasFiles() || !board.hasImage()) null else board.image

    /** Whether there is something from outside to paste: an image or video file, or a picture. */
    fun hasExternalContent(): Boolean = when {
        isOwn -> false
        board.hasFiles() -> externalFiles().any(MediaFiles::isSupported)
        else -> board.hasImage()
    }

    /** Empties the clipboard if it still offers the files of this run, which are removed when the application ends. */
    fun release() {
        if (copy != null && isOwn && board.hasFiles()) board.clear()
        copy = null
    }
}
