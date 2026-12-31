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

plugins {
    `java-library`
    id("org.javamodularity.moduleplugin") version "2.0.1"
}

// The Gradle project is named after its directory; the JAR carries the product prefix like the other libraries.
base {
    archivesName.set("hocal-gpu")
}

val lwjglVersion = "3.4.3"

// The LWJGL libraries of the building host, like those of JavaFX.
val lwjglNatives: String = System.getProperty("os.name").lowercase().let { os ->
    val system = when {
        os.startsWith("linux") -> "natives-linux"
        os.startsWith("windows") -> "natives-windows"
        os.startsWith("mac") -> "natives-macos"
        else -> throw GradleException("No LWJGL natives for $os")
    }
    if (System.getProperty("os.arch") == "aarch64") "$system-arm64" else system
}

dependencies {
    // OpenCL itself comes with the graphics driver; no type of LWJGL appears in the public API.
    implementation("org.lwjgl:lwjgl:${lwjglVersion}")
    implementation("org.lwjgl:lwjgl-opencl:${lwjglVersion}")
    runtimeOnly("org.lwjgl:lwjgl:${lwjglVersion}:${lwjglNatives}")
}

// Like the other libraries, the tests run on the classpath.
tasks.named<Test>("test") {
    extensions.getByType(org.javamodularity.moduleplugin.extensions.TestModuleOptions::class.java)
        .runOnClasspath = true
}
