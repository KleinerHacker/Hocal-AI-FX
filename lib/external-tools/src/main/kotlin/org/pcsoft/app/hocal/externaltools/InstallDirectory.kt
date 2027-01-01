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

import java.net.URL
import java.nio.file.Path

/**
 * The directory the application is installed in; downloaded software lies below it.
 *
 * It is the folder above `libs`, where the JARs of a release lie; of a `jlink` image it is the folder of the image.
 * [PROPERTY] replaces it for development and tests. A start from anything else, class folders for instance, takes the
 * working directory.
 */
object InstallDirectory {
    /** The system property that names the installation directory. */
    const val PROPERTY = "org.pcsoft.app.hocal.installDirectory"

    /** The installation directory of the running application. */
    val current: Path
        get() = resolve(
            System.getProperty(PROPERTY),
            InstallDirectory::class.java.protectionDomain.codeSource?.location,
            Path.of(System.getProperty("java.home")),
            Path.of(System.getProperty("user.dir")),
        )

    internal fun resolve(override: String?, code: URL?, javaHome: Path, workingDirectory: Path): Path {
        if (!override.isNullOrBlank()) return Path.of(override).toAbsolutePath()
        // The classes of a jlink image lie in the runtime itself.
        if (code?.protocol == "jrt") return javaHome
        val libs = code?.takeIf { it.protocol == "file" }?.let { Path.of(it.toURI()).parent }
        return libs?.takeIf { it.fileName?.toString() == "libs" }?.parent ?: workingDirectory
    }
}
