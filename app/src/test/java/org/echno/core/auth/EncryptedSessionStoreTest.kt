package org.echno.core.auth

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.echno.core.network.NetworkJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// A real DataStore writing to a temp folder; only the Keystore cipher is faked.
class EncryptedSessionStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val tokens = AuthTokens("access", "refresh", "id", accessTokenExpiresAt = 1_800_000_000)

    @Test
    fun `tokens and organization survive a round trip`() = runTest {
        val store = EncryptedSessionStore(dataStore(), FakeTokenCipher(), NetworkJson)

        store.saveTokens(tokens)
        store.saveOrganization(5)

        assertEquals(StoredSession(tokens, 5), store.read())
    }

    @Test
    fun `tokens are not written in the clear`() = runTest {
        EncryptedSessionStore(dataStore(), FakeTokenCipher(), NetworkJson).saveTokens(tokens)

        assertFalse(String(file.readBytes()).contains("access"))
    }

    @Test
    fun `tokens that can't be decrypted count as signed out`() = runTest {
        val dataStore = dataStore()
        EncryptedSessionStore(dataStore, FakeTokenCipher(), NetworkJson).saveTokens(tokens)

        val afterKeyLoss = EncryptedSessionStore(dataStore, FakeTokenCipher(failDecrypt = true), NetworkJson)

        assertNull(afterKeyLoss.read().tokens)
    }

    @Test
    fun `a new sign-in leaves nothing of the session before it`() = runTest {
        val store = EncryptedSessionStore(dataStore(), FakeTokenCipher(), NetworkJson)
        store.saveTokens(tokens)
        store.saveOrganization(5)
        val next = tokens.copy(accessToken = "next")

        store.saveSignIn(next)

        assertEquals(StoredSession(next, null), store.read())
    }

    @Test
    fun `clear removes everything`() = runTest {
        val store = EncryptedSessionStore(dataStore(), FakeTokenCipher(), NetworkJson)
        store.saveTokens(tokens)
        store.saveOrganization(5)

        store.clear()

        assertEquals(StoredSession(null, null), store.read())
    }

    @Test
    fun `a session that can't be cleared reads as signed out, and the next sign-in is saved`() = runTest {
        val dataStore = UnreliableDataStore(dataStore())
        val store = EncryptedSessionStore(dataStore, FakeTokenCipher(), NetworkJson)
        store.saveTokens(tokens)

        dataStore.failWrites = true
        store.clear()
        assertNull(store.read().tokens)

        dataStore.failWrites = false
        store.saveTokens(tokens)
        assertEquals(tokens, store.read().tokens)
    }

    @Test
    fun `a damaged file counts as signed out, and the next sign-in is saved`() = runTest {
        file.writeBytes(ByteArray(64) { 0xFF.toByte() })
        val store = EncryptedSessionStore(createSessionDataStore(backgroundScope) { file }, FakeTokenCipher(), NetworkJson)

        assertEquals(StoredSession(null, null), store.read())
        store.saveTokens(tokens)

        assertEquals(tokens, store.read().tokens)
    }

    private val file by lazy { File(folder.root, "session.preferences_pb") }

    // backgroundScope is cancelled when the test ends, which closes the DataStore.
    private fun TestScope.dataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
}

/** Reversible stand-in for Android Keystore: XORs each byte, after one that says which key it was. */
class FakeTokenCipher(private val failDecrypt: Boolean = false) : TokenCipher {
    private var key: Byte = 1

    override fun encrypt(plain: ByteArray): ByteArray = byteArrayOf(key) + xor(plain)

    override fun decrypt(data: ByteArray): ByteArray {
        if (failDecrypt || data.first() != key) throw javax.crypto.AEADBadTagException("key changed")
        return xor(data.drop(1).toByteArray())
    }

    override fun destroyKey() {
        key++
    }

    private fun xor(bytes: ByteArray) = bytes.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
}

/** A real DataStore whose writes can be made to fail, as on a full disk. */
class UnreliableDataStore(private val dataStore: DataStore<Preferences>) : DataStore<Preferences> by dataStore {
    var failWrites = false

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        if (failWrites) throw IOException("No space left on device")
        return dataStore.updateData(transform)
    }
}
