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
 * Everything Hocal AI does with videos. FFmpeg does the decoding as a process of its own; only this module talks to it.
 */
module org.pcsoft.app.hocal.video {
    requires kotlin.stdlib;
    requires com.github.kokorin.jaffree;
    // The server FFmpeg reads content from that is not on disk.
    requires jdk.httpserver;
    // javax.sound, the sound device of the player.
    requires java.desktop;
    // The clock that paces videos without sound.
    requires org.pcsoft.app.hocal.resources;

    exports org.pcsoft.app.hocal.video;
    exports org.pcsoft.app.hocal.video.player;
}
