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

package org.pcsoft.app.hocal.externaltools

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.TimeUnit

/** Runs programs of the system. */
internal object Processes {

    /**
     * Runs [command] like [run] and collects what it writes.
     *
     * @return what the program has written, or `null` if it does not end with exit code 0 in time
     * @throws IOException if what it writes cannot be collected
     */
    fun output(command: List<String>, timeout: Duration): String? {
        val file = Files.createTempFile("hocal-external-tools", ".log")
        try {
            return if (run(command, timeout, file) == 0) Files.readString(file, Charsets.ISO_8859_1) else null
        } finally {
            Files.deleteIfExists(file)
        }
    }

    /**
     * Runs [command] and waits for its end.
     *
     * @param timeout how long it may take; a program that takes longer is ended
     * @param output the file that takes what the program writes; it is discarded without one
     * @return the exit code, or `null` if the program cannot be started or did not end in time
     */
    fun run(command: List<String>, timeout: Duration, output: Path? = null): Int? {
        val builder = ProcessBuilder(command)
            .redirectErrorStream(true)
            .redirectOutput(output?.let { ProcessBuilder.Redirect.to(it.toFile()) } ?: ProcessBuilder.Redirect.DISCARD)
        val process = try {
            builder.start()
        } catch (_: IOException) {
            return null
        }
        try {
            process.outputStream.close()
            return if (process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) process.exitValue() else null
        } finally {
            process.destroyForcibly()
        }
    }
}
