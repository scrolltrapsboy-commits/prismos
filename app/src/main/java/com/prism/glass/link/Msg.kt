package com.prism.glass.link

import org.json.JSONArray
import org.json.JSONObject

/** Builders for the PRISM link messages (newline-delimited JSON). Mirrors prism/applink.py in the OS project. */
object Msg {
    fun hello(code: String) = JSONObject().put("op", "hello").put("token", code)
    fun time(epochMs: Long, tzMin: Int) = JSONObject().put("op", "time").put("epoch_ms", epochMs).put("tz_min", tzMin)
    fun ping() = JSONObject().put("op", "ping")
    fun frame() = JSONObject().put("op", "frame")
    fun tap(x: Int, y: Int, frame: Boolean = true) = JSONObject().put("op", "tap").put("x", x).put("y", y).put("frame", frame)
    fun swipe(dir: String) = JSONObject().put("op", "swipe").put("dir", dir).put("frame", true)
    fun back() = JSONObject().put("op", "back").put("frame", true)
    fun goto(screen: String) = JSONObject().put("op", "goto").put("screen", screen).put("frame", true)
    fun setting(key: String, value: Any) = JSONObject().put("op", "setting").put("key", key).put("value", value)
    fun notify(app: String, title: String, body: String) = JSONObject().put("op", "notify").put("app", app).put("title", title).put("body", body)
    fun flash(on: Boolean) = JSONObject().put("op", "flash").put("on", on)
    fun music(action: String) = JSONObject().put("op", "music").put("action", action)
    fun toast(text: String) = JSONObject().put("op", "toast").put("text", text)
    fun sampleHealth() = JSONObject().put("op", "sample_health")
    fun clearSample() = JSONObject().put("op", "clear_sample")

    fun metric(name: String, value: JSONObject?) = JSONObject().put("op", "metric").put("name", name).put("value", value ?: JSONObject.NULL)

    fun weather(temp: Int, cond: String, hi: Int, lo: Int, humidity: Int, wind: Int, pressure: Int, sunrise: String, sunset: String,
                days: List<Triple<String, Int, Int>>): JSONObject {
        val d = JSONArray()
        for (x in days) d.put(JSONArray().put(x.first).put(x.second).put(x.third))
        return metric("weather", JSONObject().put("temp", temp).put("cond", cond).put("hi", hi).put("lo", lo).put("humidity", humidity)
            .put("wind", wind).put("pressure", pressure).put("sunrise", sunrise).put("sunset", sunset).put("days", d))
    }

    fun sports(a: String, sa: String, b: String, sb: String, status: String) =
        metric("sports", JSONObject().put("a", a).put("sa", sa).put("b", b).put("sb", sb).put("status", status))

    fun navigation(turn: String, dist: String, street: String, remaining: String, eta: String) =
        metric("navigation", JSONObject().put("turn", turn).put("dist", dist).put("street", street).put("remaining", remaining).put("eta", eta))

    fun steps(steps: Int, goal: Int, km: Double, kcal: Int) =
        metric("steps", JSONObject().put("steps", steps).put("goal", goal).put("km", km).put("kcal", kcal))
}
