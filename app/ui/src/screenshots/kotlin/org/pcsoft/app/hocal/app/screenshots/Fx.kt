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

import javafx.application.Platform
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.image.PixelFormat
import javafx.stage.Window
import java.awt.image.BufferedImage
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * The way of the tour to the FX thread, and the pictures it takes there.
 *
 * @property output the folder of the pictures
 */
internal class Fx(private val output: Path) {
    private var count = 0

    /** Runs [action] on the FX thread and returns its result; an error of the action is thrown here. */
    fun <T> run(action: () -> T): T {
        val result = CompletableFuture<T>()
        Platform.runLater {
            try {
                result.complete(action())
            } catch (e: Throwable) {
                result.completeExceptionally(e)
            }
        }
        return result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    /** Waits until [condition], asked on the FX thread, is true. */
    fun await(what: String, condition: () -> Boolean) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS)
        while (!run(condition)) {
            check(System.nanoTime() < end) { "Timed out waiting for $what" }
            Thread.sleep(50)
        }
    }

    /** Gives the toolkit the time to lay out and to follow up on what was just done. */
    fun settle() {
        repeat(3) {
            run { }
            Thread.sleep(200)
        }
    }

    /** The element of [scene] with the `fx:id` [id]. */
    fun node(scene: Scene, id: String): Node = run {
        scene.root.applyCss()
        scene.root.layout()
        checkNotNull(scene.lookup("#$id")) { "No element with the id $id" }
    }

    /** Opens something with [open] that may block the FX thread until it is closed, and returns its window. */
    fun openWindow(open: () -> Unit): Window {
        val before = run { Window.getWindows().toSet() }
        Platform.runLater(open)
        await("a new window") { Window.getWindows().any { it.isShowing && it !in before } }
        return run { Window.getWindows().first { it.isShowing && it !in before } }
    }

    /** Writes the content of [window] as the next picture, named after [name]. */
    fun picture(window: Window, name: String) {
        settle()
        val image = run {
            val snapshot = window.scene.snapshot(null)
            val width = snapshot.width.toInt()
            val height = snapshot.height.toInt()
            val pixels = IntArray(width * height)
            snapshot.pixelReader.getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width)
            BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also { it.setRGB(0, 0, width, height, pixels, 0, width) }
        }
        count++
        val file = output.resolve("${count.toString().padStart(2, '0')}-$name.png")
        check(ImageIO.write(image, "png", file.toFile())) { "No writer for $file" }
        println("Screenshot $file")
    }

    /** Starting and stopping of the toolkit. */
    companion object {
        private const val TIMEOUT_SECONDS = 30L

        /** Starts the toolkit, which then runs until [stop]. */
        fun start() {
            val started = CompletableFuture<Unit>()
            Platform.startup { started.complete(Unit) }
            started.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            Platform.setImplicitExit(false)
        }

        /** Stops the toolkit. */
        fun stop() {
            Platform.exit()
        }
    }
}
