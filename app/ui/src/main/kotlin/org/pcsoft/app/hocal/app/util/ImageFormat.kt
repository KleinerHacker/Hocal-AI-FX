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

package org.pcsoft.app.hocal.app.util

import java.awt.image.BufferedImage

/**
 * Every image format the application supports: what it reads and what it can write.
 *
 * @property formatName The name ImageIO knows the format by.
 * @property extensions The file extensions of the format, without the dot and in lower case; the first one is the usual
 * one.
 * @property imageType The type of [BufferedImage] the writer of the format takes. Only a type with transparency keeps it.
 */
internal enum class ImageFormat(val formatName: String, val extensions: List<String>, val imageType: Int) {
    BMP("bmp", listOf("bmp"), BufferedImage.TYPE_INT_RGB),
    GIF("gif", listOf("gif"), BufferedImage.TYPE_INT_ARGB),
    JPEG("jpeg", listOf("jpg", "jpeg"), BufferedImage.TYPE_INT_RGB),
    PNG("png", listOf("png"), BufferedImage.TYPE_INT_ARGB),
    TIFF("tiff", listOf("tif", "tiff"), BufferedImage.TYPE_INT_ARGB),
    WBMP("wbmp", listOf("wbmp"), BufferedImage.TYPE_BYTE_BINARY),
}
