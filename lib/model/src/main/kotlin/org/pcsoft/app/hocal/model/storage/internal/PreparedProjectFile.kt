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

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * A project file that is completely written into a temporary file beside its target, but does not replace the target
 * yet. [commit] replaces the target atomically, [discard] drops the temporary file.
 *
 * The two steps are split so that a caller can run the long writing on a thread it may interrupt, and the short
 * replacing on a thread that must not be cut off.
 */
class PreparedProjectFile internal constructor(private val temporary: Path, private val target: Path) {

    /**
     * Replaces the target by the temporary file atomically; the temporary file is gone afterwards, whatever the outcome.
     * Call it once, after which the object is spent.
     *
     * @throws java.io.IOException if the file system refuses the replacement; the previous target is as it was then.
     */
    fun commit() {
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    /**
     * Drops the temporary file and leaves the target untouched; harmless if the file is gone already.
     *
     * @throws java.io.IOException if the file system refuses to delete it.
     */
    fun discard() {
        Files.deleteIfExists(temporary)
    }
}
