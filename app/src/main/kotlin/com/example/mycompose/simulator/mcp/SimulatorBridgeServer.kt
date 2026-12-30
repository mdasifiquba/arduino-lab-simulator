package com.example.mycompose.simulator.mcp

import android.os.Handler
import android.os.Looper
import com.example.mycompose.simulator.data.CurriculumRepository
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.SimulationSnapshot
import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.WireConnection
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Live state hook registered by MainActivity & SimulatorScreen so the local
 * HTTP/JSON bridge (and external MCP server) can inspect and control the app.
 */
interface SimulatorBridgeHooks {
    fun getStatusJson(): String
    fun getSerialText(): String
    fun openItemOrBoard(itemId: String?, boardName: String?): Boolean
    fun addComponent(typeName: String, id: String?, x: Float, y: Float): String
    fun connectWire(fromPart: String, fromPin: String, toPart: String, toPin: String, color: String): String
    fun setSketch(code: String): Boolean
    fun controlSim(action: String): String
    fun setInput(
        partId: String,
        analogLevel: Float?,
        airLeak: Boolean?,
        pressed: Boolean?,
        switchOn: Boolean?,
        distanceCm: Float?,
        tempC: Float?,
        motion: Boolean?
    ): Boolean
    fun removeComponent(partId: String): Boolean = false
    fun removeWire(fromPart: String, fromPin: String, toPart: String, toPin: String): Boolean = false
    fun moveComponent(partId: String, x: Float, y: Float): Boolean = false
    fun autoFixCircuit(): String = "Not in simulator"
    fun saveProjectNamed(name: String): Boolean = false
    fun getDisplaySummaryJson(): String = """{"ok":false}"""
}

object SimulatorBridgeServer {
    private const val PORT = 18432
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    @Volatile
    var hooks: SimulatorBridgeHooks? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun start() {
        if (!running.compareAndSet(false, true)) return
        Thread({
            try {
                val ss = ServerSocket(PORT, 16, InetAddress.getByName("127.0.0.1"))
                serverSocket = ss
                while (running.get()) {
                    val client = ss.accept()
                    Thread { handleClient(client) }.start()
                }
            } catch (_: Throwable) {
                running.set(false)
            }
        }, "ArduinoLab-MCP-Bridge").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        try {
            serverSocket?.close()
        } catch (_: Throwable) {}
        serverSocket = null
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            try {
                s.soTimeout = 4000
                val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0) ?: "GET"
                val path = parts.getOrNull(1)?.substringBefore("?") ?: "/"

                var contentLength = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Content-Length:", ignoreCase = true)) {
                        contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                    }
                }

                val body = if (contentLength > 0) {
                    val buf = CharArray(contentLength.coerceAtMost(256_000))
                    var total = 0
                    while (total < buf.size) {
                        val r = reader.read(buf, total, buf.size - total)
                        if (r <= 0) break
                        total += r
                    }
                    String(buf, 0, total)
                } else ""

                val responseJson = dispatch(method, path, body)
                val bytes = responseJson.toByteArray(Charsets.UTF_8)
                val header = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json; charset=utf-8\r\n" +
                    "Content-Length: ${bytes.size}\r\n" +
                    "Connection: close\r\n\r\n"
                val out = s.getOutputStream()
                out.write(header.toByteArray(Charsets.US_ASCII))
                out.write(bytes)
                out.flush()
            } catch (_: Throwable) {
            }
        }
    }

    private fun dispatch(method: String, path: String, body: String): String {
        val h = hooks
        return when {
            path == "/health" -> """{"ok":true,"app":"Arduino Lab Simulator","port":$PORT,"attached":${h != null}}"""
            path == "/parts" -> buildPartsJson()
            path == "/curriculum" -> buildCurriculumJson()
            h == null -> """{"ok":false,"error":"Simulator UI not attached"}"""
            method == "GET" && path == "/status" -> h.getStatusJson()
            method == "GET" && path == "/serial" -> """{"ok":true,"serial":"${esc(h.getSerialText())}"}"""
            method == "POST" && path == "/open" -> runOnMain {
                val itemId = extractJsonStr(body, "itemId")
                val board = extractJsonStr(body, "board")
                val ok = h.openItemOrBoard(itemId, board)
                """{"ok":$ok}"""
            }
            method == "POST" && path == "/circuit/add" -> runOnMain {
                val type = extractJsonStr(body, "type") ?: "LED"
                val id = extractJsonStr(body, "id")
                val x = extractJsonNum(body, "x") ?: 200f
                val y = extractJsonNum(body, "y") ?: 80f
                val res = h.addComponent(type, id, x, y)
                """{"ok":true,"result":"${esc(res)}"}"""
            }
            method == "POST" && path == "/circuit/wire" -> runOnMain {
                val fp = extractJsonStr(body, "fromPart") ?: ""
                val fpin = extractJsonStr(body, "fromPin") ?: ""
                val tp = extractJsonStr(body, "toPart") ?: ""
                val tpin = extractJsonStr(body, "toPin") ?: ""
                val col = extractJsonStr(body, "color") ?: "green"
                val res = h.connectWire(fp, fpin, tp, tpin, col)
                """{"ok":true,"result":"${esc(res)}"}"""
            }
            method == "POST" && path == "/sketch" -> runOnMain {
                val code = extractJsonStr(body, "code") ?: ""
                val ok = h.setSketch(code)
                """{"ok":$ok}"""
            }
            method == "POST" && path == "/sim/control" -> runOnMain {
                val action = extractJsonStr(body, "action") ?: "start"
                val res = h.controlSim(action)
                """{"ok":true,"state":"${esc(res)}"}"""
            }
            method == "POST" && path == "/sim/input" -> runOnMain {
                val partId = extractJsonStr(body, "partId") ?: ""
                val ok = h.setInput(
                    partId = partId,
                    analogLevel = extractJsonNum(body, "analogLevel"),
                    airLeak = extractJsonBool(body, "airLeak"),
                    pressed = extractJsonBool(body, "pressed"),
                    switchOn = extractJsonBool(body, "switchOn"),
                    distanceCm = extractJsonNum(body, "distanceCm"),
                    tempC = extractJsonNum(body, "tempC"),
                    motion = extractJsonBool(body, "motionDetected")
                )
                """{"ok":$ok}"""
            }
            method == "POST" && path == "/circuit/remove" -> runOnMain {
                val pid = extractJsonStr(body, "partId") ?: ""
                """{"ok":${h.removeComponent(pid)}}"""
            }
            method == "POST" && path == "/circuit/unwire" -> runOnMain {
                val ok = h.removeWire(
                    extractJsonStr(body, "fromPart") ?: "",
                    extractJsonStr(body, "fromPin") ?: "",
                    extractJsonStr(body, "toPart") ?: "",
                    extractJsonStr(body, "toPin") ?: ""
                )
                """{"ok":$ok}"""
            }
            method == "POST" && path == "/circuit/move" -> runOnMain {
                val ok = h.moveComponent(
                    extractJsonStr(body, "partId") ?: "",
                    extractJsonNum(body, "x") ?: 100f,
                    extractJsonNum(body, "y") ?: 100f
                )
                """{"ok":$ok}"""
            }
            method == "POST" && path == "/circuit/autofix" -> runOnMain {
                """{"ok":true,"result":"${esc(h.autoFixCircuit())}"}"""
            }
            method == "POST" && path == "/project/save" -> runOnMain {
                val name = extractJsonStr(body, "name") ?: "MCP Saved Project"
                """{"ok":${h.saveProjectNamed(name)}}"""
            }
            method == "GET" && path == "/display" -> h.getDisplaySummaryJson()
            else -> """{"ok":false,"error":"Unknown route $method $path"}"""
        }
    }

    private fun runOnMain(block: () -> String): String {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        var out = """{"ok":false}"""
        val lock = Object()
        var done = false
        mainHandler.post {
            try {
                out = block()
            } finally {
                synchronized(lock) {
                    done = true
                    lock.notifyAll()
                }
            }
        }
        synchronized(lock) {
            if (!done) {
                try { lock.wait(2500) } catch (_: InterruptedException) {}
            }
        }
        return out
    }

    private fun buildPartsJson(): String {
        val items = ComponentType.entries.joinToString(",") { t ->
            val dummy = CircuitComponent("x", t, 0f, 0f)
            val pins = dummy.getPins().joinToString(",") { "\"${esc(it.id)}\"" }
            """{"type":"${t.name}","name":"${esc(t.displayName)}","category":"${t.category.name}","pins":[$pins]}"""
        }
        return """{"ok":true,"count":${ComponentType.entries.size},"components":[$items]}"""
    }

    private fun buildCurriculumJson(): String {
        val items = CurriculumRepository.allItems.joinToString(",") { it ->
            """{"id":"${esc(it.id)}","label":"${esc(it.numberLabel)}","title":"${esc(it.title)}"}"""
        }
        return """{"ok":true,"items":[$items]}"""
    }

    fun formatStatusJson(
        screen: String,
        title: String,
        runningState: String,
        diagram: CircuitDiagram,
        snapshot: SimulationSnapshot,
        serialText: String
    ): String {
        val partsJson = diagram.parts.joinToString(",") { p ->
            """{"id":"${esc(p.id)}","type":"${p.type.name}","x":${p.x.toInt()},"y":${p.y.toInt()}}"""
        }
        val wiresJson = diagram.wires.joinToString(",") { w ->
            """{"from":"${esc(w.fromPartId)}:${esc(w.fromPin)}","to":"${esc(w.toPartId)}:${esc(w.toPin)}","color":"${esc(w.colorName)}"}"""
        }
        val voltsJson = snapshot.pinVoltages.entries.joinToString(",") { (k, v) ->
            "\"${esc(k)}\":${"%.2f".format(v)}"
        }
        val warnJson = snapshot.safetyWarnings.joinToString(",") { "\"${esc(it)}\"" }
        val protoJson = snapshot.protocolEvents.takeLast(5).joinToString(",") { "\"${esc(it)}\"" }
        return """{"ok":true,"screen":"${esc(screen)}","title":"${esc(title)}","simState":"${esc(runningState)}","virtualMillis":${snapshot.virtualMillis},"totalCurrentMa":${"%.1f".format(snapshot.totalCurrentMa)},"parts":[$partsJson],"wires":[$wiresJson],"pinVoltages":{$voltsJson},"safetyWarnings":[$warnJson],"protocolEvents":[$protoJson],"serialTail":"${esc(serialText.takeLast(800))}"}"""
    }

    private fun esc(s: String): String =
        s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")

    private fun extractJsonStr(json: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val raw = regex.find(json)?.groupValues?.getOrNull(1) ?: return null
        return raw.replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }

    private fun extractJsonNum(json: String, key: String): Float? {
        val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toFloatOrNull()
    }

    private fun extractJsonBool(json: String, key: String): Boolean? {
        val regex = Regex("\"$key\"\\s*:\\s*(true|false)")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toBooleanStrictOrNull()
    }
}
