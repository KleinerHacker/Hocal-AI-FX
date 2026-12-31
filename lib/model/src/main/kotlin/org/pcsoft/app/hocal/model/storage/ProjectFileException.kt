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

package org.pcsoft.app.hocal.model.storage

import java.io.IOException

/**
 * Base of every error that concerns a project file or its content. Errors of the underlying file system
 * stay plain [IOException]s.
 */
sealed class ProjectFileException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * The file is no project file, or its content breaks the rules of the format: an unknown header, a
 * `manifest.yaml` that is missing or violates the rules, entries that do not match it, or an exceeded limit.
 * It is also reported for a project that must not be written.
 */
class InvalidProjectFileException(message: String, cause: Throwable? = null) : ProjectFileException(message, cause)

/**
 * The file is cut or its ZIP structure is broken.
 */
class DamagedProjectFileException(message: String, cause: Throwable? = null) : ProjectFileException(message, cause)

/**
 * The file was written with a newer file version than this application can read.
 *
 * @property version File version of the file.
 */
class NewerProjectFileException(val version: Int) :
    ProjectFileException("The project file has the newer file version $version")

/**
 * The file is encrypted and no password was given.
 */
class ProjectPasswordRequiredException : ProjectFileException("The project file needs a password")

/**
 * The given password does not open the file.
 */
class WrongProjectPasswordException(cause: Throwable? = null) : ProjectFileException("Wrong password", cause)

/**
 * The encrypted content fails its authentication: it was changed or cut after it was written.
 */
class TamperedProjectFileException(cause: Throwable? = null) :
    ProjectFileException("The encrypted project content was changed or cut", cause)
