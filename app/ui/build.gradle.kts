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
    application
    id("org.javamodularity.moduleplugin") version "2.0.1"
    id("org.openjfx.javafxplugin") version "0.1.0"
    id("org.beryx.jlink") version "4.2.0"
}

application {
    mainModule.set("org.pcsoft.app.hocal.ui")
    mainClass.set("org.pcsoft.app.hocal.app.LauncherKt")
    applicationName = "hocal-ui"

    // JavaFX loads its native graphics library through System::load. Since JDK 24 that is a restricted
    // call and the JVM warns about it unless the calling module is granted native access up front.
    // LWJGL (behind lib/gpu) loads its libraries the same way. Its natives live in a module nothing requires, so it is
    // added here.
    applicationDefaultJvmArgs = listOf(
        "--enable-native-access=javafx.graphics,org.lwjgl",
        "--add-modules=org.lwjgl.natives",
    )
}

javafx {
    version = "25.0.1"
    modules = listOf("javafx.controls", "javafx.fxml")
}

val testFxVersion = "4.0.18"
val log4jVersion = "2.26.1"
val monocleVersion = "21.0.2"

dependencies {
    // The property models of the project and the ProjectManager; the plain model comes along as an API dependency.
    implementation(project(":lib:hocal-fx-model"))

    // The asynchronous actions, in which the edits of the images run.
    implementation(project(":lib:async"))

    // YAML reading and writing of the status file and the settings file; Jackson itself comes with the model.
    implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.3.1")

    implementation("org.apache.commons:commons-lang3:3.21.0")

    // The image filters run on the GPU; everything native of it is behind this library.
    implementation(project(":lib:gpu"))

    // The software that is downloaded, FFmpeg, and everything done with videos.
    implementation(project(":lib:external-tools"))
    implementation(project(":lib:video"))

    // The clock of the application, which tells how long ago something happened.
    implementation(project(":lib:resources"))

    implementation("org.controlsfx:controlsfx:11.2.5")
    implementation("de.saxsys:mvvmfx:1.8.0")

    // Reads the animated WebP previews of videos; only javax.imageio is used in the code, which finds it as a service.
    runtimeOnly("com.twelvemonkeys.imageio:imageio-webp:3.15.3")
    // The window frame (ChromePane) and the ribbon (FXMenuPane) of the main window; the library has no module descriptor.
    implementation("org.pcsoft.framework:panelium:0.5.3")

    // The application logs against the SLF4J API only; Log4j 2 is the implementation behind it and
    // is bound through the SLF4J provider, so no code ever touches a Log4j type.
    implementation("org.slf4j:slf4j-api:2.0.20")
    runtimeOnly("org.apache.logging.log4j:log4j-core:${log4jVersion}")
    runtimeOnly("org.apache.logging.log4j:log4j-slf4j2-impl:${log4jVersion}")

    // JSON Schema validation of the written YAML files against their schemas in the tests.
    testImplementation("com.networknt:json-schema-validator:3.0.9")
    testImplementation("org.testfx:testfx-core:${testFxVersion}")
    // TestFX still pulls the JUnit artifacts of its own generation, which collide with the platform used here.
    testImplementation("org.testfx:testfx-junit5:${testFxVersion}") {
        exclude(group = "org.junit.jupiter")
        exclude(group = "org.junit.platform")
    }
    // Monocle provides the headless glass platform TestFX runs on, so no window is opened.
    testImplementation("org.testfx:openjfx-monocle:${monocleVersion}")
}

// Downloaded software lies below the installation directory. A start from Gradle has none, so it gets one in the build
// folder; tests, demos and screenshots never download anything.
val installationDirectory = layout.buildDirectory.dir("installation").get().asFile.absolutePath

fun JavaForkOptions.withoutDownloads() {
    systemProperty("org.pcsoft.app.hocal.installDirectory", installationDirectory)
    systemProperty("org.pcsoft.app.hocal.downloads", "false")
}

tasks.named<JavaExec>("run") {
    systemProperty("org.pcsoft.app.hocal.installDirectory", installationDirectory)
}

tasks.withType<Test> {
    withoutDownloads()
    // The UI tests must not open a window.
    systemProperty("testfx.robot", "glass")
    systemProperty("testfx.headless", "true")
    systemProperty("glass.platform", "Monocle")
    systemProperty("monocle.platform", "Headless")
    systemProperty("prism.order", "sw")
    systemProperty("java.awt.headless", "true")
}

// The module plugin only ever puts its own "test" task on the module path in the first place, so
// only that task carries the TestModuleOptions extension; a Test task registered by hand, like
// integrationTest below, already runs on the classpath and needs no override here.
tasks.named<Test>("test") {
    // Monocle reaches into internals of javafx.graphics, which the module path does not allow, and
    // ResourceBundle.Control is unsupported inside a named module - so the tests run on the classpath.
    extensions.getByType(org.javamodularity.moduleplugin.extensions.TestModuleOptions::class.java)
        .runOnClasspath = true

    // Integration tests ("...IT") cover a complete feature or aim at performance, per the `testing`
    // skill; they run apart from the plain developer tests so they can be re-run on their own, but
    // `check` - and with it `build` - always exercises them as well.
    filter { excludeTestsMatching("*IT") }
}

val integrationTest = tasks.register<Test>("integrationTest") {
    group = "verification"
    description = "Runs the integration tests (\"...IT\") of app/ui"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    filter { includeTestsMatching("*IT") }
}

// The demos of the windows and dialogs live in a source set of their own, neither "main" nor "test": they see
// the production code and its runtime classpath, but nothing depends on them and they never ship.
val demoSourceSet = sourceSets.create("demo") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

configurations.named("demoImplementation") { extendsFrom(configurations.implementation.get()) }
configurations.named("demoRuntimeOnly") { extendsFrom(configurations.runtimeOnly.get()) }

// A demo opens a window, so it is started by hand only. It runs on the class path like the tests, so the module
// descriptor does not apply to it.
// The packages of the demo source set, one per kind of demo: the dialogs and the windows. A
// component has no demo of its own; it is seen in the window it belongs to.
val demoPackages = listOf(
    "org.pcsoft.app.hocal.app.ui.dialog",
    "org.pcsoft.app.hocal.app.ui.window",
)

fun demoDirectory(demoPackage: String): File = file("src/demo/kotlin/" + demoPackage.replace('.', '/'))

// One task per demo, found from the files `<Name>Demo.kt` of the source set: the Gradle tool window of the IDE
// lists every demo in the group "demo" (for example runDemoMainWindow) and starts it with a double click.
// The name of a demo must be unique over all packages, because the task name carries no package.
val demos: Map<String, String> = linkedMapOf<String, String>().also { found ->
    demoPackages.forEach { demoPackage ->
        demoDirectory(demoPackage)
            .listFiles { file -> file.name.endsWith("Demo.kt") }
            .orEmpty()
            .map { it.name.removeSuffix("Demo.kt") }
            .sorted()
            .forEach { demo ->
                val clash = found.put(demo, demoPackage)
                if (clash != null) throw GradleException("The demo $demo exists in $clash and in $demoPackage")
            }
    }
}

demos.forEach { (demo, demoPackage) ->
    tasks.register<JavaExec>("runDemo$demo") {
        group = "demo"
        description = "Starts the demo of the ${demoPackage.substringAfterLast('.')} $demo"
        classpath = demoSourceSet.runtimeClasspath
        mainClass.set("$demoPackage.${demo}DemoKt")
        jvmArgs("--enable-native-access=ALL-UNNAMED")
        withoutDownloads()
    }
}

// The same by property for the command line: gradlew :app:hocal-ui:runDemo -Pdemo=MainWindow (window) or
// -Pdemo=PasswordPromptDialog (dialog); the package follows from the file `<Name>Demo.kt`.
tasks.register<JavaExec>("runDemo") {
    group = "demo"
    description = "Starts a demo of a window or dialog: -Pdemo=<Name>, for example -Pdemo=MainWindow"
    classpath = demoSourceSet.runtimeClasspath
    mainClass.set(
        providers.gradleProperty("demo")
            .map { name ->
                val demoPackage = demos[name] ?: throw GradleException("No demo named $name; known: ${demos.keys.joinToString()}")
                "$demoPackage.${name}DemoKt"
            }
            .orElse(provider { throw GradleException("Name the demo: -Pdemo=<Name>, or start runDemo<Name> instead") }),
    )
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    withoutDownloads()
}

// The program that takes the pictures of the user interface lives in a source set of its own like the demos. It runs
// headless, on the same platform as the UI tests, and is started by the pipeline or by hand, never by the build.
val screenshotSourceSet = sourceSets.create("screenshots") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

configurations.named("screenshotsImplementation") { extendsFrom(configurations.implementation.get()) }
configurations.named("screenshotsRuntimeOnly") { extendsFrom(configurations.runtimeOnly.get()) }

dependencies {
    "screenshotsRuntimeOnly"("org.testfx:openjfx-monocle:${monocleVersion}")
}

tasks.register<JavaExec>("screenshots") {
    group = "documentation"
    description = "Takes the pictures of the user interface into build/screenshots, without a screen"
    classpath = screenshotSourceSet.runtimeClasspath
    mainClass.set("org.pcsoft.app.hocal.app.screenshots.ScreenshotsKt")
    args(
        layout.buildDirectory.dir("screenshots").get().asFile.absolutePath,
        layout.buildDirectory.dir("screenshots-work").get().asFile.absolutePath,
    )
    systemProperty("glass.platform", "Monocle")
    systemProperty("monocle.platform", "Headless")
    systemProperty("prism.order", "sw")
    systemProperty("java.awt.headless", "true")
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    withoutDownloads()
}

// The example pictures of the image filters in the documentation. They are committed, so the task is started by hand
// after a filter was added or changed; a test fails if they are out of date.
tasks.register<JavaExec>("filterExamples") {
    group = "documentation"
    description = "Makes the example pictures of the image filters in docs/docs/assets/images/filters"
    classpath = screenshotSourceSet.runtimeClasspath
    mainClass.set("org.pcsoft.app.hocal.app.screenshots.FilterExamplesKt")
    args(rootProject.layout.projectDirectory.dir("docs/docs/assets/images/filters").asFile.absolutePath)
    systemProperty("java.awt.headless", "true")
}

// Demos and the screenshot program are no production code: they are neither measured for coverage nor part of the API
// documentation.
extensions.configure<kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension> {
    currentProject {
        sources {
            excludedSourceSets.add("demo")
            excludedSourceSets.add("screenshots")
        }
    }
}

extensions.configure<org.jetbrains.dokka.gradle.DokkaExtension> {
    dokkaSourceSets.configureEach {
        if (name == "demo" || name == "screenshots") suppress.set(true)
    }
}

tasks.named("check") {
    dependsOn(integrationTest)
    // The demos must keep compiling, although nothing runs them.
    dependsOn("compileDemoKotlin")
    dependsOn("compileScreenshotsKotlin")
}

jlink {
    // mvvmfx and typetools carry no module descriptor, so they are welded into one merged module
    // whose descriptor is generated and then compiled on its own. That compilation only sees the two
    // staging directories of the plugin, and neither JavaFX nor the Kotlin standard library is staged
    // there - the merged descriptor requires both and javac reports them as not found. Naming them
    // here copies their JARs into the staging directory, so the descriptor resolves.
    addExtraDependencies("javafx", "kotlin")

    // The generated descriptor provides the ImageIO services of the WebP reader but does not require the module that
    // declares them, so it is added to what the plugin derives.
    mergedModule {
        additive = true
        requires("java.desktop")
    }

    imageZip.set(layout.buildDirectory.file("/distributions/hocal-ui-image-${javafx.platform.classifier}.zip"))
    // Log4j 2 is found only through the service loader of SLF4J, so nothing requires its modules and jlink would
    // leave them out: the image would log into the void. They are named here to keep them in the image.
    options.set(
        listOf(
            "--strip-debug", "--compress", "zip-6", "--no-header-files", "--no-man-pages",
            "--add-modules",
            "org.apache.logging.log4j.core,org.apache.logging.log4j.slf4j2.impl,org.lwjgl.natives",
        )
    )
    launcher {
        name = "hocal-ui"
    }
}

// The shipped archive: every JAR below "libs". The layout the application plugin produces
// (bin/ + lib/, wrapped in a version folder) is not what we ship, so its archive tasks are
// disabled in favour of `packageDist`.
tasks.named("distZip") { enabled = false }
tasks.named("distTar") { enabled = false }

val packageDist = tasks.register<Zip>("packageDist") {
    group = "distribution"
    description = "Packs the application into a ZIP: all JARs in libs"

    archiveBaseName.set("hocal-ui")
    archiveVersion.set(project.version.toString())
    // JavaFX resolves to the classifier of the building host, so the archive names that host.
    archiveClassifier.set(javafx.platform.classifier)
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))

    // No version folder inside the archive.
    into("")

    into("libs") {
        from(tasks.named("jar"))
        from(configurations.named("runtimeClasspath"))
    }
}

tasks.named("assemble") {
    dependsOn(packageDist)
}
