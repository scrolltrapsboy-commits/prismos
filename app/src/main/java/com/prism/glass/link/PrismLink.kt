package com.prism.glass.link

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

enum class LinkState { IDLE, CONNECTING, CONNECTED, FAILED }

/** TCP client for the PRISM OS link server. One request in flight at a time. */
class PrismLink {
    private var socket: Socket? = null
    private var reader: BufferedReader? = null
    private var writer: OutputStreamWriter? = null
    private val lock = Mutex()

    val isOpen: Boolean get() = socket?.isConnected == true && socket?.isClosed == false

    /** Returns the server's hello reply or throws. */
    suspend fun open(host: String, port: Int, code: String): JSONObject = withContext(Dispatchers.IO) {
        close()
        val s = Socket()
        s.connect(InetSocketAddress(host, port), 5000)
        s.soTimeout = 10000
        s.tcpNoDelay = true
        socket = s
        reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8), 1 shl 16)
        writer = OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8)
        val r = exchange(Msg.hello(code))
        if (!r.optBoolean("ok")) {
            close()
            throw java.io.IOException(r.optString("error", "pairing refused"))
        }
        r
    }

    private fun exchange(m: JSONObject): JSONObject {
        val w = writer ?: throw java.io.IOException("not connected")
        val r = reader ?: throw java.io.IOException("not connected")
        w.write(m.toString()); w.write("\n"); w.flush()
        val line = r.readLine() ?: throw java.io.IOException("link closed")
        return JSONObject(line)
    }

    suspend fun call(m: JSONObject): JSONObject = lock.withLock {
        withContext(Dispatchers.IO) { exchange(m) }
    }

    fun close() {
        try { socket?.close() } catch (_: Exception) {}
        socket = null; reader = null; writer = null
    }
}
