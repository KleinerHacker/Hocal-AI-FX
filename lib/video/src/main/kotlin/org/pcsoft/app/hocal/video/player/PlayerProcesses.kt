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

package org.pcsoft.app.hocal.video.player

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** The FFmpeg processes of all players and cuts; whatever still runs when the application ends is stopped then. */
internal object PlayerProcesses {
    private const val STOP_TIMEOUT_SECONDS = 5L

    private val running = ConcurrentHashMap.newKeySet<Process>()

    init {
        Runtime.getRuntime().addShutdownHook(Thread { running.forEach { it.destroyForcibly() } })
    }

    /** Starts [command]; its input is closed, its output and errors are private pipes to this process. */
    fun start(command: List<String>): Process {
        val process = ProcessBuilder(command).start()
        running.add(process)
        process.outputStream.close()
        return process
    }

    /** Ends [process] and waits for that. */
    fun stop(process: Process) {
        process.destroyForcibly()
        try {
            process.waitFor(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        running.remove(process)
    }
}
