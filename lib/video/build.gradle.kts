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
    archivesName.set("hocal-video")
}

dependencies {
    // The clock that paces videos without sound.
    implementation(project(":lib:resources"))
    // Starts FFmpeg and ffprobe as processes; no type of Jaffree appears in the public API.
    implementation("com.github.kokorin.jaffree:jaffree:2024.08.29")
    // Jaffree logs against SLF4J and leaves its version to its user.
    implementation("org.slf4j:slf4j-api:2.0.20")
}

// Like the other libraries, the tests run on the classpath.
tasks.named<Test>("test") {
    extensions.getByType(org.javamodularity.moduleplugin.extensions.TestModuleOptions::class.java)
        .runOnClasspath = true
}
