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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Tests of [KeyDerivation].
 */
class KeyDerivationTest {

    private val wiped = CharArray(6)

    /**
     * Use case: the password opens the parameters it created, and two keys of the same password have their
     * own salt, base IV and check value.
     */
    @Test
    fun `every new key has fresh parameters that the password opens`() {
        val first = KeyDerivation.createKey("secret".toCharArray()).parameters
        val second = KeyDerivation.createKey("secret".toCharArray()).parameters

        assertEquals(CryptoParameters.MIN_ITERATIONS, first.iterations)
        assertEquals(CryptoParameters.BLOCK_SIZE, first.blockSize)
        assertFalse(first.salt.contentEquals(second.salt))
        assertFalse(first.baseIv.contentEquals(second.baseIv))
        assertFalse(first.checkValue.contentEquals(second.checkValue))
        assertArrayEquals(first.salt, KeyDerivation.openKey("secret".toCharArray(), first).parameters.salt)
    }

    /**
     * Use case: a wrong password is told by the check value, without any encrypted data.
     */
    @Test
    fun `a wrong password is refused`() {
        val parameters = KeyDerivation.createKey("secret".toCharArray()).parameters

        assertThrows(WrongPasswordException::class.java) {
            KeyDerivation.openKey("Secret".toCharArray(), parameters)
        }
    }

    /**
     * Use case: the password array is overwritten after a key was created, opened or refused.
     */
    @Suppress("KotlinMisorderedAssertEqualsArguments")
    @Test
    fun `the password is overwritten after use`() {
        val create = "secret".toCharArray()
        val parameters = KeyDerivation.createKey(create).parameters
        val open = "secret".toCharArray()
        KeyDerivation.openKey(open, parameters)
        val wrong = "wrong!".toCharArray()
        assertThrows(WrongPasswordException::class.java) { KeyDerivation.openKey(wrong, parameters) }

        assertArrayEquals(wiped, create)
        assertArrayEquals(wiped, open)
        assertArrayEquals(wiped, wrong)
    }

    /**
     * Use case: an empty password is not a password.
     */
    @Test
    fun `an empty password is refused`() {
        assertThrows(IllegalArgumentException::class.java) { KeyDerivation.createKey(CharArray(0)) }
    }

    /**
     * Use case: a key cannot be created with fewer iterations than required or with absurdly many, and the
     * password is overwritten nevertheless.
     */
    @Suppress("KotlinMisorderedAssertEqualsArguments")
    @ParameterizedTest
    @ValueSource(ints = [1, CryptoParameters.MIN_ITERATIONS - 1, CryptoParameters.MAX_ITERATIONS + 1])
    fun `iterations outside of the limits are refused`(iterations: Int) {
        val password = "secret".toCharArray()

        assertThrows(UnsupportedCryptoParametersException::class.java) {
            KeyDerivation.createKey(password, iterations)
        }
        assertArrayEquals(wiped, password)
    }
}
