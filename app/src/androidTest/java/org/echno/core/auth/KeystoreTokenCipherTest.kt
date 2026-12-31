package org.echno.core.auth

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.security.GeneralSecurityException
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Against the device's own Keystore, which JVM tests don't have. */
@RunWith(AndroidJUnit4::class)
class KeystoreTokenCipherTest {
    private val cipher = KeystoreTokenCipher()
    private val plain = "tokens".toByteArray()

    @After
    fun removeKey() = cipher.destroyKey()

    @Test
    fun destroyingTheKey_makesWhatItEncryptedUnreadable() {
        val sealed = cipher.encrypt(plain)
        assertArrayEquals(plain, cipher.decrypt(sealed))

        cipher.destroyKey()

        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(sealed) }
    }

    @Test
    fun afterDestroyingTheKey_aNewOneWorks() {
        cipher.encrypt(plain)
        cipher.destroyKey()

        assertArrayEquals(plain, cipher.decrypt(cipher.encrypt(plain)))
    }

    @Test
    fun destroyingAKeyThatIsNotThere_isFine() {
        cipher.destroyKey()
        cipher.destroyKey()
    }
}
