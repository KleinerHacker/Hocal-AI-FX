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

package org.pcsoft.app.hocal.crypto

import java.io.IOException

/**
 * Base of every error of this module. It is an [IOException], because the ciphers report their errors
 * out of streams.
 */
sealed class CryptoException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * The password does not belong to the parameters it was checked against. It is detected through the
 * check value, before any encrypted block is read.
 */
class WrongPasswordException : CryptoException("Wrong password")

/**
 * Encrypted data fails its authentication: a byte was changed, blocks were swapped, the data was cut,
 * the authenticated header differs or the key is not the one the data was encrypted with.
 */
class TamperedDataException(message: String, cause: Throwable? = null) : CryptoException(message, cause)

/**
 * The crypto parameters name a key derivation this module does not know, or a value outside of the
 * accepted limits.
 */
class UnsupportedCryptoParametersException(message: String) : CryptoException(message)
