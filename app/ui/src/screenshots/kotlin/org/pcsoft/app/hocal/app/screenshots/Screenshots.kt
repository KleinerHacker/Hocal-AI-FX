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

package org.pcsoft.app.hocal.app.screenshots

import java.nio.file.Path
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.system.exitProcess

/**
 * Takes the pictures of the user interface the pipeline offers for download, see the Gradle task `screenshots`.
 *
 * It needs no screen: the Gradle task starts Java FX on the headless platform Monocle with software rendering. The
 * pictures show the content of the windows as the application draws it; the title bars and the file choosers of an
 * operating system are not part of them.
 *
 * @param args the folder the pictures are written into, then the folder for the sample data; both are emptied first
 */
fun main(args: Array<String>) {
    require(args.size == 2) { "Expected the output folder and the work folder" }
    try {
        val output = emptied(Path.of(args[0]))
        val work = emptied(Path.of(args[1]))
        // The texts of the pictures are English, and nothing of the home directory of the user is read or written.
        Locale.setDefault(Locale.ENGLISH)
        System.setProperty("user.home", work.resolve("home").toString())
        // An error inside the toolkit, for instance in a listener, is only reported to the handler of its thread.
        val failures = ConcurrentLinkedQueue<Throwable>()
        Thread.setDefaultUncaughtExceptionHandler { _, error ->
            error.printStackTrace()
            failures.add(error)
        }
        Fx.start()
        ScreenshotTour(Fx(output), SampleData(work)).run()
        Fx.stop()
        check(failures.isEmpty()) { "${failures.size} errors occurred while the pictures were taken" }
    } catch (e: Throwable) {
        e.printStackTrace()
        exitProcess(1)
    }
    // Threads of the toolkit must not keep the build waiting.
    exitProcess(0)
}

private fun emptied(folder: Path): Path {
    val directory = folder.toFile()
    check(!directory.exists() || directory.deleteRecursively()) { "Cannot empty $folder" }
    check(directory.mkdirs()) { "Cannot create $folder" }
    return folder.toAbsolutePath()
}
