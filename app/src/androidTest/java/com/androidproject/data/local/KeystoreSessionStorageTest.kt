package com.androidproject.data.local

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// NFR-S2 check: the Keystore only exists on a device, so this cannot be a plain unit test
@RunWith(AndroidJUnit4::class)
class KeystoreSessionStorageTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val session = Session("secret-token-123", "demo-1", "Demo User", "demo@student.sdu.dk")
    private lateinit var storage: KeystoreSessionStorage

    @Before
    fun setUp() {
        storage = KeystoreSessionStorage(context)
        storage.clear()
    }

    @After
    fun tearDown() {
        storage.clear()
    }

    @Test
    fun savedSession_canBeReadBack() {
        storage.save(session)

        // a new instance reads from disk, like after the app was restarted
        assertEquals(session, KeystoreSessionStorage(context).load())
    }

    @Test
    fun tokenAndEmail_areNotInThePrefsFileAsPlainText() {
        storage.save(session)

        val raw = context.getSharedPreferences("secure_session", Context.MODE_PRIVATE)
            .all.values.joinToString()
        assertFalse(raw.contains(session.token))
        assertFalse(raw.contains(session.email))
    }

    @Test
    fun clear_removesSession() {
        storage.save(session)
        storage.clear()

        assertNull(storage.load())
    }
}
