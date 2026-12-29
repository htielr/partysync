package com.karthick.partysync.ui.browse

import com.karthick.partysync.data.local.prefs.ServerProfile
import com.karthick.partysync.data.remote.CopyPartyApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppendToZipTest {
    private fun add(response: MockResponse, out: ByteArrayOutputStream = ByteArrayOutputStream()): Boolean = runBlocking {
        MockWebServer().use { web ->
            web.enqueue(response)
            ZipOutputStream(out).use { CopyPartyApi(OkHttpClient()).appendToZip(ServerProfile(1, "t", web.url("/").toString(), "pw"), "a/f.txt", "f.txt", it) }
        }
    }

    @Test fun `file goes into the zip whole`() {
        val out = ByteArrayOutputStream()
        assertTrue(add(MockResponse().setBody("hello"), out))
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use {
            assertEquals("f.txt", it.nextEntry.name)
            assertEquals("hello", it.readBytes().decodeToString())
        }
    }

    @Test fun `missing or refused file is reported`() {
        for (code in listOf(403, 404, 500)) assertFalse(add(MockResponse().setResponseCode(code)), "HTTP $code")
    }

    @Test fun `connection lost halfway is reported`() {
        assertFalse(add(MockResponse().setBody("x".repeat(200_000)).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)))
    }
}
