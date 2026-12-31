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

module org.pcsoft.app.hocal.model {
    requires kotlin.stdlib;
    requires tools.jackson.databind;
    requires tools.jackson.dataformat.yaml;
    requires org.snakeyaml.engine;
    requires org.pcsoft.app.hocal.crypto;
    requires org.pcsoft.app.hocal.resources;
    // The thumbnail the storage keeps beside the content.
    requires transitive org.pcsoft.app.hocal.thumbnail;

    exports org.pcsoft.app.hocal.model.project;
    exports org.pcsoft.app.hocal.model.project.manifest;
    exports org.pcsoft.app.hocal.model.project.history;
    exports org.pcsoft.app.hocal.model.storage;
    // Operations on the project are reached through the property model library only.
    exports org.pcsoft.app.hocal.model.storage.internal to org.pcsoft.app.hocal.fx.model;
    exports org.pcsoft.app.hocal.model.project.internal to org.pcsoft.app.hocal.fx.model;

    opens org.pcsoft.app.hocal.model.project to tools.jackson.databind;
    opens org.pcsoft.app.hocal.model.project.manifest to tools.jackson.databind;
    opens org.pcsoft.app.hocal.model.project.history to tools.jackson.databind;
}
