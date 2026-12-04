package com.prism.glass

import com.prism.glass.link.Msg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MsgTest {
    @Test fun hello() {
        val j = Msg.hello("abc123")
        assertEquals("hello", j.getString("op")); assertEquals("abc123", j.getString("token"))
    }

    @Test fun weatherShape() {
        val j = Msg.weather(31, "Clear", 34, 25, 50, 9, 1009, "06:40", "17:50", listOf(Triple("Fri", 34, 25), Triple("Sat", 33, 24)))
        assertEquals("metric", j.getString("op")); assertEquals("weather", j.getString("name"))
        val v = j.getJSONObject("value")
        assertEquals(31, v.getInt("temp")); assertEquals(2, v.getJSONArray("days").length())
        assertEquals("Fri", v.getJSONArray("days").getJSONArray(0).getString(0))
    }

    @Test fun navigationAndClear() {
        val n = Msg.navigation("left", "120 m", "Main St", "5.2 km", "18 min").getJSONObject("value")
        assertEquals("left", n.getString("turn")); assertEquals("18 min", n.getString("eta"))
        assertTrue(Msg.metric("navigation", null).isNull("value"))
    }

    @Test fun tapCarriesFrameRequest() {
        val j = Msg.tap(10, 20)
        assertEquals(10, j.getInt("x")); assertTrue(j.getBoolean("frame"))
    }
}
