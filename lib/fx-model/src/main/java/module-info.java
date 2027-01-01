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
 * The Java FX property models of the Hocal AI model: observable views onto the plain objects of
 * `org.pcsoft.app.hocal.model`, which stay the single source of truth.
 */
module org.pcsoft.app.hocal.fx.model {
    requires kotlin.stdlib;
    // The property types are part of the public signatures.
    requires transitive javafx.base;
    // Only javafx.application.Platform is used, to recognize the FX thread; nothing else of the toolkit.
    requires javafx.graphics;
    // The builders of javafx.beans.property.adapter are based on java.beans.
    requires java.desktop;
    requires transitive org.pcsoft.app.hocal.model;
    // Creates the missing thumbnails; a Thumbnail is part of the public signatures.
    requires transitive org.pcsoft.app.hocal.thumbnail;
    // The asynchronous actions; its tasks are part of the public signatures.
    requires transitive org.pcsoft.app.hocal.async;
    // Checks imported videos; its VideoTools and ContentSource are part of the public signatures.
    requires transitive org.pcsoft.app.hocal.video;

    exports org.pcsoft.app.hocal.fx.model;
    exports org.pcsoft.app.hocal.fx.model.project;
    exports org.pcsoft.app.hocal.fx.model.project.history;
}
