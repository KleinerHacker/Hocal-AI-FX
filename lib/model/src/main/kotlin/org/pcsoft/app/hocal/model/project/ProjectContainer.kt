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

package org.pcsoft.app.hocal.model.project

/**
 * Everything of the project tree that holds folders and media files: the [Project] itself, which is the root
 * of the tree and the ZIP root, and every [ProjectFolder] below it. These two are the only implementations,
 * so a `when` over a container is exhaustive and the root case can never be forgotten.
 *
 * The difference between the two stays where it belongs: a [ProjectFolder] carries an id and a display name
 * and becomes a ZIP directory of its own, the [Project] carries neither and is the ZIP root itself. Whoever
 * only needs "the folders and media below this point" - a tree view, a media count, an import target - works
 * against this type and never repeats that distinction.
 *
 * The interface carries no Jackson annotation and is never bound by the YAML codec: `manifest.yaml` is always
 * read into a [Project] and every nested folder into a [ProjectFolder], each as its own concrete type.
 *
 * @property folders Folders directly in this container.
 * @property media Media files directly in this container.
 */
sealed interface ProjectContainer {

    var folders: MutableList<ProjectFolder>

    var media: MutableList<ProjectMedia>
}
