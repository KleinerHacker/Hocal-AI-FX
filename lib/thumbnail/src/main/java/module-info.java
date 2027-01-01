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

/**
 * Creates the small preview images of media and keeps them in memory, as bytes and free of any user interface.
 */
module org.pcsoft.app.hocal.thumbnail {
    requires kotlin.stdlib;
    // ImageIO reads, scales and writes the pictures.
    requires java.desktop;
    // The content a thumbnail is created from, and the previews of videos; ContentSource is part of the signatures.
    requires transitive org.pcsoft.app.hocal.video;

    exports org.pcsoft.app.hocal.thumbnail;
}
