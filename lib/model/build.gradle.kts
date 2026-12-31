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

dependencies {
    // The ciphers of the project file and of the temporary media files; no type of it appears in the public API.
    implementation(project(":lib:crypto"))
    // The thumbnail the storage keeps beside the content; part of the signatures of the internal packages.
    api(project(":lib:hocal-thumbnail"))
    // The clock the timestamps of new objects come from.
    implementation(project(":lib:resources"))
    // JSON handling of the project file; the POJOs are read and written through their getters and setters.
    // Part of the API: the module descriptor requires the Jackson annotations, so consumers need them too.
    api("tools.jackson.core:jackson-databind:3.3.1")
    // YAML reading and writing of manifest.yaml, the manifest of the project file.
    implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.3.1")
    // The YAML parser behind Jackson; used directly only to raise its document size limit of 3 MiB.
    implementation("org.snakeyaml:snakeyaml-engine:3.2")
    // JSON Schema validation of manifest.yaml against manifest.schema.json in the tests of this module.
    testImplementation("com.networknt:json-schema-validator:3.0.9")
}

// Like app/ui, the tests run on the classpath; the module plugin would otherwise patch them into the module.
tasks.named<Test>("test") {
    extensions.getByType(org.javamodularity.moduleplugin.extensions.TestModuleOptions::class.java)
        .runOnClasspath = true
}
