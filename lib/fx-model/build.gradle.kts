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

import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `java-library`
    id("org.openjfx.javafxplugin") version "0.1.0"
}

// The property and binding system of javafx.base is what this module is made of. From javafx.graphics it uses
// only javafx.application.Platform, to recognize the FX thread - nothing else of the toolkit (architecture rule).
javafx {
    version = "25.0.1"
    modules = listOf("javafx.base", "javafx.graphics")
}

dependencies {
    // The plain model types appear in the signatures of the observable wrappers, so they are part of the API.
    api(project(":lib:hocal-model"))
    // Creates the missing thumbnails; its Thumbnail is what the ProjectManager hands out, so it is part of the API.
    api(project(":lib:hocal-thumbnail"))
    // Runs the operations of the ProjectManager and the thumbnails; its tasks are what AsyncTasks takes, part of the API.
    api(project(":lib:async"))
    // Tells whether a file to import is a video; its VideoTools and ContentSource are part of the API.
    api(project(":lib:video"))
}

// The module descriptor is the only Java source, while the classes it exports are written in Kotlin.
// javac only sees them as part of the module when both compilers write into the same output
// directory - otherwise the exported package is reported as empty.
val compileKotlin = tasks.named<KotlinCompile>("compileKotlin")

tasks.named<JavaCompile>("compileJava") {
    destinationDirectory.set(compileKotlin.flatMap { it.destinationDirectory })
}
