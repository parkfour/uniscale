package com.uniscale.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HubStatusTextTest {
    private val now = 1_000_000_000L
    private val twoHoursAgo = now - 2 * 3_600_000L

    @Test
    fun `failure keeps the last success age and gives a plain cause`() {
        assertEquals(
            "Hub synced 2h ago · last try failed: hub unreachable",
            hubStatusText(twoHoursAgo, "Unable to resolve host \"hub.local\": No address", now, true)
        )
        assertEquals("Hub sync failed: token rejected", hubStatusText(null, "HTTP 401", now, true))
    }

    @Test
    fun `plain states`() {
        assertEquals("Hub synced 2h ago", hubStatusText(twoHoursAgo, null, now, true))
        assertEquals("Hub pending", hubStatusText(null, null, now, true))
        assertEquals("Hub not configured", hubStatusText(null, "HTTP 500", now, false))
    }

    @Test
    fun `error mapping`() {
        assertEquals("hub server error", plainHubError("Upload HTTP 502"))
        assertEquals("hub refused the request", plainHubError("HTTP 404"))
        assertEquals("hub unreachable", plainHubError("timeout"))
        assertEquals("secure connection failed", plainHubError("javax.net.ssl.SSLHandshakeException: Chain validation failed"))
        assertEquals("hub request failed", plainHubError("something odd"))
    }
}
