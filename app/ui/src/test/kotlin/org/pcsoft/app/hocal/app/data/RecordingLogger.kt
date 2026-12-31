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

package org.pcsoft.app.hocal.app.data

import org.slf4j.Marker
import org.slf4j.event.Level
import org.slf4j.helpers.AbstractLogger
import org.slf4j.helpers.MessageFormatter

/**
 * A logger for tests that keeps every message it receives, with its level, so a test can prove what was logged.
 */
class RecordingLogger : AbstractLogger() {

    /**
     * One logged message.
     *
     * @property level the level of the message
     * @property message the message with its arguments filled in
     * @property throwable the throwable that came with the message, if any
     */
    data class Entry(val level: Level, val message: String, val throwable: Throwable?)

    /** All messages in the order they were logged. */
    val entries: MutableList<Entry> = mutableListOf()

    init {
        name = "RecordingLogger"
    }

    /**
     * The messages of one level.
     *
     * @param level the level to filter by
     * @return the messages of that level, in order
     */
    fun messages(level: Level): List<String> = entries.filter { it.level == level }.map { it.message }

    override fun getFullyQualifiedCallerName(): String? = null

    override fun handleNormalizedLoggingCall(
        level: Level,
        marker: Marker?,
        messagePattern: String?,
        arguments: Array<out Any?>?,
        throwable: Throwable?,
    ) {
        entries += Entry(level, MessageFormatter.arrayFormat(messagePattern, arguments).message.orEmpty(), throwable)
    }

    override fun isTraceEnabled(): Boolean = true

    override fun isTraceEnabled(marker: Marker?): Boolean = true

    override fun isDebugEnabled(): Boolean = true

    override fun isDebugEnabled(marker: Marker?): Boolean = true

    override fun isInfoEnabled(): Boolean = true

    override fun isInfoEnabled(marker: Marker?): Boolean = true

    override fun isWarnEnabled(): Boolean = true

    override fun isWarnEnabled(marker: Marker?): Boolean = true

    override fun isErrorEnabled(): Boolean = true

    override fun isErrorEnabled(marker: Marker?): Boolean = true
}
