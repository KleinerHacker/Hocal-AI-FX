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

/** Why a piece of software cannot be used. */
enum class ToolUnavailableReason {
    /** There is no download for the platform the application runs on. */
    UNSUPPORTED_PLATFORM,

    /** The software is missing, outdated or broken, and downloading is switched off. */
    DOWNLOAD_DISABLED,

    /** The installation directory cannot be written. */
    NOT_WRITABLE,

    /** The archive cannot be downloaded completely. */
    DOWNLOAD_FAILED,

    /** The downloaded archive is not the expected one. */
    CHECKSUM_MISMATCH,

    /** The archive cannot be unpacked. */
    UNPACK_FAILED,

    /** The unpacked programs do not run or do not report the pinned version. */
    CHECK_FAILED,
}
