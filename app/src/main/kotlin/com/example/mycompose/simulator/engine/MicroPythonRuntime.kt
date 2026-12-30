package com.example.mycompose.simulator.engine

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lightweight offline MicroPython interpreter for ESP32, ESP32-CAM & Raspberry Pi Pico.
 * Executes `machine.Pin`, `machine.PWM`, `machine.ADC`, `time.sleep`, `print`, loops & functions
 * directly against [HardwareBridge].
 */
class MicroPythonRuntime(
    private val code: String,
    val hardware: HardwareBridge,
    private val onDelayStep: suspend (Long) -> Unit,
    private val onSyncState: () -> Unit
) {
    private sealed interface PyObj {
        data class PinObj(val pin: Int, val mode: Int = 0) : PyObj
        data class PwmObj(val pin: Int, var freq: Int = 1000, var duty1023: Int = 0) : PyObj
        data class AdcObj(val pin: Int) : PyObj
    }

    private data class PyFunc(val name: String, val params: List<String>, val body: List<PyLine>)
    private data class PyLine(val indent: Int, val text: String)

    private class PyBreak : RuntimeException(null, null, false, false)
    private class PyContinue : RuntimeException(null, null, false, false)
    private class PyReturn(val value: Any?) : RuntimeException(null, null, false, false)

    private val globals = mutableMapOf<String, Any?>()
    private val localsStack = mutableListOf<MutableMap<String, Any?>>()
    private val functions = mutableMapOf<String, PyFunc>()

    @Volatile
    var stopped = false

    companion object {
        fun isMicroPython(code: String): Boolean {
            val trimmed = code.trim()
            if (trimmed.contains("void setup(") || trimmed.contains("void loop(")) return false
            return trimmed.contains("from machine import") ||
                trimmed.contains("import machine") ||
                trimmed.contains("import time") ||
                Regex("""(?m)^def\s+\w+\s*\(""").containsMatchIn(trimmed) ||
                Regex("""(?m)^while\s+True\s*:""").containsMatchIn(trimmed)
        }
    }

    suspend fun run() {
        globals["True"] = true
        globals["False"] = false
        globals["None"] = null
        globals["Pin.OUT"] = 1L
        globals["Pin.IN"] = 0L
        globals["Pin.PULL_UP"] = 2L

        if (hardware.isEsp32) {
            hardware.emitSerial("MicroPython v1.23.0 on ESP32; Type \"help()\" for more info.\n")
        } else {
            hardware.emitSerial("MicroPython v1.23.0 on Raspberry Pi Pico (RP2040)\n")
        }
        hardware.logProtocol("PY> MicroPython VM booted")

        val lines = parseLines(code)
        val topStmts = extractFunctions(lines)
        execBlock(topStmts)
        onSyncState()
    }

    private fun parseLines(src: String): List<PyLine> {
        val out = mutableListOf<PyLine>()
        for (raw in src.lines()) {
            val stripped = stripComment(raw).trimEnd()
            if (stripped.isBlank()) continue
            val indent = stripped.indexOfFirst { it != ' ' && it != '\t' }.let { if (it < 0) 0 else it }
            out.add(PyLine(indent, stripped.trim()))
        }
        return out
    }

    private fun stripComment(line: String): String {
        var inSingle = false
        var inDouble = false
        for (i in line.indices) {
            val c = line[i]
            if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '#' && !inSingle && !inDouble) return line.substring(0, i)
        }
        return line
    }

    private fun extractFunctions(lines: List<PyLine>): List<PyLine> {
        val top = mutableListOf<PyLine>()
        var i = 0
        while (i < lines.size) {
            val l = lines[i]
            if (l.text.startsWith("def ") && l.text.endsWith(":")) {
                val sig = l.text.removePrefix("def ").removeSuffix(":").trim()
                val name = sig.substringBefore("(").trim()
                val params = sig.substringAfter("(", "").substringBeforeLast(")")
                    .split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val bodyIndent = lines.getOrNull(i + 1)?.indent ?: (l.indent + 4)
                val body = mutableListOf<PyLine>()
                i++
                while (i < lines.size && lines[i].indent > l.indent) {
                    body.add(lines[i])
                    i++
                }
                functions[name] = PyFunc(name, params, body)
            } else {
                top.add(l)
                i++
            }
        }
        return top
    }

    private suspend fun execBlock(block: List<PyLine>) {
        var i = 0
        while (i < block.size) {
            if (stopped) throw SimulationStopSignal()
            val cur = block[i]
            val t = cur.text

            if (t.startsWith("import ") || t.startsWith("from ")) {
                i++
                continue
            }
            if (t == "break") throw PyBreak()
            if (t == "continue") throw PyContinue()
            if (t == "pass") {
                i++
                continue
            }
            if (t.startsWith("return")) {
                val expr = t.removePrefix("return").trim()
                throw PyReturn(if (expr.isEmpty()) null else evalExpr(expr))
            }

            if (t.startsWith("if ") && t.endsWith(":")) {
                val branches = mutableListOf<Pair<String?, List<PyLine>>>()
                var condExpr: String? = t.removePrefix("if ").removeSuffix(":").trim()
                var j = i + 1
                var curBody = mutableListOf<PyLine>()
                while (j < block.size && block[j].indent > cur.indent) {
                    curBody.add(block[j])
                    j++
                }
                branches.add(condExpr to curBody)
                while (j < block.size && block[j].indent == cur.indent &&
                    (block[j].text.startsWith("elif ") || block[j].text.startsWith("else:"))
                ) {
                    val hdr = block[j].text
                    condExpr = if (hdr.startsWith("elif ")) hdr.removePrefix("elif ").removeSuffix(":").trim() else null
                    j++
                    curBody = mutableListOf()
                    while (j < block.size && block[j].indent > cur.indent) {
                        curBody.add(block[j])
                        j++
                    }
                    branches.add(condExpr to curBody)
                }
                for ((c, b) in branches) {
                    if (c == null || toBool(evalExpr(c))) {
                        execBlock(b)
                        break
                    }
                }
                i = j
                continue
            }

            if (t.startsWith("while ") && t.endsWith(":")) {
                val cond = t.removePrefix("while ").removeSuffix(":").trim()
                var j = i + 1
                val body = mutableListOf<PyLine>()
                while (j < block.size && block[j].indent > cur.indent) {
                    body.add(block[j])
                    j++
                }
                while (!stopped && toBool(evalExpr(cond))) {
                    val tBefore = hardware.virtualMillis
                    try {
                        execBlock(body)
                    } catch (_: PyBreak) {
                        break
                    } catch (_: PyContinue) {
                    }
                    onSyncState()
                    if (hardware.virtualMillis == tBefore) {
                        cooperativeDelay(15L)
                    }
                }
                i = j
                continue
            }

            if (t.startsWith("for ") && t.endsWith(":")) {
                val hdr = t.removePrefix("for ").removeSuffix(":").trim()
                val varName = hdr.substringBefore(" in ").trim()
                val iterExpr = hdr.substringAfter(" in ", "").trim()
                var j = i + 1
                val body = mutableListOf<PyLine>()
                while (j < block.size && block[j].indent > cur.indent) {
                    body.add(block[j])
                    j++
                }
                val items = evalIterable(iterExpr)
                for (item in items) {
                    if (stopped) throw SimulationStopSignal()
                    setVar(varName, item)
                    try {
                        execBlock(body)
                    } catch (_: PyBreak) {
                        break
                    } catch (_: PyContinue) {
                    }
                }
                i = j
                continue
            }

            execSimple(t)
            i++
        }
    }

    private suspend fun evalIterable(expr: String): List<Any?> {
        if (expr.startsWith("range(") && expr.endsWith(")")) {
            val args = splitArgs(expr.removePrefix("range(").removeSuffix(")")).map { toInt(evalExpr(it)) }
            val start = if (args.size >= 2) args[0] else 0
            val stop = if (args.size >= 2) args[1] else (args.getOrNull(0) ?: 0)
            val step = args.getOrNull(2)?.takeIf { it != 0 } ?: 1
            val out = mutableListOf<Any?>()
            var k = start
            while ((step > 0 && k < stop) || (step < 0 && k > stop)) {
                out.add(k.toLong())
                k += step
                if (out.size > 5000) break
            }
            return out
        }
        val v = evalExpr(expr)
        return (v as? List<*>) ?: emptyList()
    }

    private suspend fun execSimple(stmt: String) {
        if (findTopLevelChar(stmt, ';') >= 0) {
            var start = 0; var depth = 0; var inS = false; var inD = false
            for (i in stmt.indices) {
                val c = stmt[i]
                if (c == '\'' && !inD) inS = !inS
                else if (c == '"' && !inS) inD = !inD
                else if (!inS && !inD) {
                    if (c == '(' || c == '[') depth++
                    else if (c == ')' || c == ']') depth--
                    else if (c == ';' && depth == 0) {
                        val sub = stmt.substring(start, i).trim()
                        if (sub.isNotEmpty()) execSimple(sub)
                        start = i + 1
                    }
                }
            }
            val tail = stmt.substring(start).trim()
            if (tail.isNotEmpty()) execSimple(tail)
            return
        }
        for (op in listOf("+=", "-=", "*=", "/=")) {
            val idx = findTopLevelOp(stmt, op)
            if (idx > 0) {
                val lhs = stmt.substring(0, idx).trim()
                val rhs = evalExpr(stmt.substring(idx + 2).trim())
                val cur = getVar(lhs)
                val updated: Any? = when (op) {
                    "+=" -> if (cur is Double || rhs is Double) toDouble(cur) + toDouble(rhs) else toLong(cur) + toLong(rhs)
                    "-=" -> if (cur is Double || rhs is Double) toDouble(cur) - toDouble(rhs) else toLong(cur) - toLong(rhs)
                    "*=" -> if (cur is Double || rhs is Double) toDouble(cur) * toDouble(rhs) else toLong(cur) * toLong(rhs)
                    else -> if (toDouble(rhs) == 0.0) 0L else toDouble(cur) / toDouble(rhs)
                }
                setVar(lhs, updated)
                return
            }
        }
        val eqIdx = findTopLevelAssign(stmt)
        if (eqIdx > 0) {
            val lhs = stmt.substring(0, eqIdx).trim()
            val rhs = evalExpr(stmt.substring(eqIdx + 1).trim())
            setVar(lhs, rhs)
            return
        }
        evalExpr(stmt)
    }

    private suspend fun evalExpr(raw: String): Any? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) {
            return s.substring(1, s.length - 1)
        }
        if ((s.startsWith("f\"") && s.endsWith("\"")) || (s.startsWith("f'") && s.endsWith("'"))) {
            val body = s.substring(2, s.length - 1)
            return Regex("""\{([^}]+)\}""").replace(body) { m -> formatPyVal(evalExprBlocking(m.groupValues[1])) }
        }
        if (s == "True") return true
        if (s == "False") return false
        if (s == "None") return null
        if (s.startsWith("[") && s.endsWith("]")) {
            val inner = s.substring(1, s.length - 1).trim()
            if (inner.isEmpty()) return mutableListOf<Any?>()
            return splitArgs(inner).map { evalExpr(it) }.toMutableList()
        }
        s.toLongOrNull()?.let { return it }
        s.toDoubleOrNull()?.let { return it }

        if (s.startsWith("(") && s.endsWith(")") && matchingParen(s, 0) == s.lastIndex) {
            return evalExpr(s.substring(1, s.length - 1))
        }

        // Python conditional expression: a if cond else b
        val ifIdx = findTopLevelKeyword(s, "if")
        if (ifIdx > 0) {
            val elseIdx = findTopLevelKeyword(s.substring(ifIdx + 2), "else")
            if (elseIdx > 0) {
                val truePart = s.substring(0, ifIdx).trim()
                val condPart = s.substring(ifIdx + 2, ifIdx + 2 + elseIdx).trim()
                val falsePart = s.substring(ifIdx + 2 + elseIdx + 4).trim()
                return if (toBool(evalExpr(condPart))) evalExpr(truePart) else evalExpr(falsePart)
            }
        }

        // Logical / comparison / arithmetic operators (lowest precedence first)
        val orIdx = findTopLevelKeyword(s, "or")
        if (orIdx > 0) return toBool(evalExpr(s.substring(0, orIdx))) || toBool(evalExpr(s.substring(orIdx + 2)))
        val andIdx = findTopLevelKeyword(s, "and")
        if (andIdx > 0) return toBool(evalExpr(s.substring(0, andIdx))) && toBool(evalExpr(s.substring(andIdx + 3)))
        if (s.startsWith("not ")) return !toBool(evalExpr(s.removePrefix("not ")))

        for (cmp in listOf("==", "!=", ">=", "<=", ">", "<")) {
            val idx = findTopLevelOp(s, cmp)
            if (idx > 0) {
                val a = toDouble(evalExpr(s.substring(0, idx)))
                val b = toDouble(evalExpr(s.substring(idx + cmp.length)))
                return when (cmp) {
                    "==" -> a == b
                    "!=" -> a != b
                    ">=" -> a >= b
                    "<=" -> a <= b
                    ">" -> a > b
                    else -> a < b
                }
            }
        }

        for (op in listOf("+", "-")) {
            val idx = findTopLevelLast(s, op[0])
            if (idx > 0) {
                val l = evalExpr(s.substring(0, idx))
                val r = evalExpr(s.substring(idx + 1))
                if (op == "+" && (l is String || r is String)) return "${formatPyVal(l)}${formatPyVal(r)}"
                return if (l is Double || r is Double) {
                    if (op == "+") toDouble(l) + toDouble(r) else toDouble(l) - toDouble(r)
                } else {
                    if (op == "+") toLong(l) + toLong(r) else toLong(l) - toLong(r)
                }
            }
        }

        for (op in listOf("//", "*", "/", "%")) {
            val idx = findTopLevelLastStr(s, op)
            if (idx > 0) {
                val l = evalExpr(s.substring(0, idx))
                val r = evalExpr(s.substring(idx + op.length))
                return when (op) {
                    "*" -> if (l is Double || r is Double) toDouble(l) * toDouble(r) else toLong(l) * toLong(r)
                    "//" -> if (toLong(r) == 0L) 0L else toLong(l) / toLong(r)
                    "/" -> if (toDouble(r) == 0.0) 0.0 else toDouble(l) / toDouble(r)
                    else -> if (toLong(r) == 0L) 0L else toLong(l) % toLong(r)
                }
            }
        }

        // Function / method call: foo(...) or obj.bar(...)
        val parenIdx = findTopLevelChar(s, '(')
        if (parenIdx > 0 && s.endsWith(")")) {
            val callee = s.substring(0, parenIdx).trim()
            val argStr = s.substring(parenIdx + 1, s.length - 1)
            val args = if (argStr.isBlank()) emptyList() else splitArgs(argStr).map { arg ->
                val kwIdx = findTopLevelAssign(arg)
                val expr = if (kwIdx > 0 && arg.substring(0, kwIdx).trim().matches(Regex("[A-Za-z_]\\w*"))) {
                    arg.substring(kwIdx + 1).trim()
                } else {
                    arg.trim()
                }
                evalExpr(expr)
            }
            val dotIdx = callee.lastIndexOf('.')
            if (dotIdx > 0) {
                val targetName = callee.substring(0, dotIdx).trim()
                val method = callee.substring(dotIdx + 1).trim()
                val target = if (targetName in listOf("time", "utime", "Pin")) targetName else evalExpr(targetName)
                return callMethod(target, method, args)
            }
            return callFunc(callee, args)
        }

        return getVar(s)
    }

    private fun evalExprBlocking(raw: String): Any? =
        kotlinx.coroutines.runBlocking { evalExpr(raw) }

    private suspend fun callFunc(name: String, args: List<Any?>): Any? {
        functions[name]?.let { fn ->
            val scope = mutableMapOf<String, Any?>()
            fn.params.forEachIndexed { idx, p -> scope[p] = args.getOrNull(idx) }
            localsStack.add(scope)
            return try {
                execBlock(fn.body)
                null
            } catch (r: PyReturn) {
                r.value
            } finally {
                localsStack.removeAt(localsStack.lastIndex)
            }
        }
        return when (name) {
            "Pin" -> {
                val pinNum = toInt(args.getOrNull(0))
                val mode = toInt(args.getOrNull(1) ?: 0L)
                hardware.setPinMode(pinNum, mode)
                if (args.size >= 4) {
                    hardware.digitalWrite(pinNum, toInt(args[3]))
                }
                onSyncState()
                PyObj.PinObj(pinNum, mode)
            }
            "PWM" -> {
                val pinArg = args.getOrNull(0)
                val pinNum = if (pinArg is PyObj.PinObj) pinArg.pin else toInt(pinArg)
                hardware.setPinMode(pinNum, 1)
                PyObj.PwmObj(pinNum)
            }
            "ADC" -> {
                val pinArg = args.getOrNull(0)
                val pinNum = if (pinArg is PyObj.PinObj) pinArg.pin else toInt(pinArg)
                PyObj.AdcObj(pinNum)
            }
            "print" -> {
                hardware.emitSerial(args.joinToString(" ") { formatPyVal(it) } + "\n")
                0L
            }
            "int" -> toLong(args.getOrNull(0))
            "float" -> toDouble(args.getOrNull(0))
            "str" -> formatPyVal(args.getOrNull(0))
            "len" -> (args.getOrNull(0) as? List<*>)?.size?.toLong() ?: (args.getOrNull(0) as? String)?.length?.toLong() ?: 0L
            "sleep" -> {
                val ms = (toDouble(args.getOrNull(0)) * 1000.0).roundToInt().toLong().coerceAtLeast(1L)
                onSyncState()
                cooperativeDelay(ms)
                0L
            }
            "sleep_ms" -> {
                val ms = toLong(args.getOrNull(0)).coerceAtLeast(1L)
                onSyncState()
                cooperativeDelay(ms)
                0L
            }
            "time_pulse_us" -> {
                val pinArg = args.getOrNull(0)
                val pinNum = if (pinArg is PyObj.PinObj) pinArg.pin else toInt(pinArg)
                val dist = hardware.ultrasonicByPin[hardware.resolvePinName(pinNum)] ?: hardware.ultrasonicDistanceCm
                (dist * 58.2f).toLong().coerceIn(100L, 25000L)
            }
            "abs" -> {
                val v = args.getOrNull(0)
                if (v is Double) abs(v) else abs(toLong(v))
            }
            "min" -> minOf(toDouble(args.getOrNull(0)), toDouble(args.getOrNull(1)))
            "max" -> maxOf(toDouble(args.getOrNull(0)), toDouble(args.getOrNull(1)))
            "round" -> toDouble(args.getOrNull(0)).roundToInt().toLong()
            else -> 0L
        }
    }

    private suspend fun callMethod(target: Any?, method: String, args: List<Any?>): Any? {
        return when (target) {
            "time", "utime" -> when (method) {
                "sleep" -> callFunc("sleep", args)
                "sleep_ms" -> callFunc("sleep_ms", args)
                "ticks_ms" -> hardware.virtualMillis
                else -> 0L
            }
            is PyObj.PinObj -> when (method) {
                "on", "high" -> {
                    hardware.digitalWrite(target.pin, 1)
                    onSyncState()
                    1L
                }
                "off", "low" -> {
                    hardware.digitalWrite(target.pin, 0)
                    onSyncState()
                    0L
                }
                "toggle" -> {
                    val cur = hardware.digitalOut[hardware.resolvePinName(target.pin)] == true
                    hardware.digitalWrite(target.pin, if (cur) 0 else 1)
                    onSyncState()
                    0L
                }
                "value" -> {
                    if (args.isNotEmpty()) {
                        hardware.digitalWrite(target.pin, toInt(args[0]))
                        onSyncState()
                        toLong(args[0])
                    } else {
                        hardware.digitalRead(target.pin).toLong()
                    }
                }
                else -> 0L
            }
            is PyObj.PwmObj -> when (method) {
                "freq" -> {
                    if (args.isNotEmpty()) target.freq = toInt(args[0]).coerceAtLeast(50)
                    target.freq.toLong()
                }
                "duty" -> {
                    val d = toInt(args.getOrNull(0)).coerceIn(0, 1023)
                    target.duty1023 = d
                    hardware.analogWrite(target.pin, (d * 255) / 1023)
                    onSyncState()
                    0L
                }
                "duty_u16" -> {
                    val d = toInt(args.getOrNull(0)).coerceIn(0, 65535)
                    target.duty1023 = (d * 1023) / 65535
                    hardware.analogWrite(target.pin, (d * 255) / 65535)
                    onSyncState()
                    0L
                }
                "deinit" -> {
                    hardware.analogWrite(target.pin, 0)
                    0L
                }
                else -> 0L
            }
            is PyObj.AdcObj -> when (method) {
                "read" -> {
                    val v1023 = hardware.analogRead(target.pin)
                    if (hardware.isEsp32) (v1023 * 4095L) / 1023L else v1023.toLong()
                }
                "read_u16" -> (hardware.analogRead(target.pin) * 65535L) / 1023L
                else -> 0L
            }
            else -> 0L
        }
    }

    private suspend fun cooperativeDelay(ms: Long) {
        if (stopped) throw SimulationStopSignal()
        onDelayStep(ms)
        hardware.virtualMillis += ms
        if (stopped) throw SimulationStopSignal()
    }

    private fun getVar(name: String): Any? {
        for (i in localsStack.lastIndex downTo 0) {
            if (localsStack[i].containsKey(name)) return localsStack[i][name]
        }
        return globals[name] ?: 0L
    }

    private fun setVar(name: String, v: Any?) {
        val top = localsStack.lastOrNull()
        if (top != null && (!globals.containsKey(name) || top.containsKey(name))) {
            top[name] = v
        } else {
            globals[name] = v
        }
    }

    private fun splitArgs(s: String): List<String> {
        val res = mutableListOf<String>()
        var depth = 0
        var inS = false
        var inD = false
        var start = 0
        for (i in s.indices) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (c == ',' && depth == 0) {
                    res.add(s.substring(start, i).trim())
                    start = i + 1
                }
            }
        }
        val tail = s.substring(start).trim()
        if (tail.isNotEmpty()) res.add(tail)
        return res
    }

    private fun findTopLevelChar(s: String, target: Char): Int {
        var depth = 0; var inS = false; var inD = false
        for (i in s.indices) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == target && depth == 0) return i
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
            }
        }
        return -1
    }

    private fun matchingParen(s: String, openIdx: Int): Int {
        var depth = 0
        for (i in openIdx until s.length) {
            if (s[i] == '(') depth++
            else if (s[i] == ')') {
                depth--
                if (depth == 0) return i
            }
        }
        return -1
    }

    private fun findTopLevelAssign(s: String): Int {
        var depth = 0; var inS = false; var inD = false
        for (i in s.indices) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (c == '=' && depth == 0) {
                    val prev = s.getOrNull(i - 1)
                    val next = s.getOrNull(i + 1)
                    if (prev !in listOf('=', '!', '<', '>', '+', '-', '*', '/') && next != '=') return i
                }
            }
        }
        return -1
    }

    private fun findTopLevelOp(s: String, op: String): Int {
        var depth = 0; var inS = false; var inD = false
        for (i in 0..s.length - op.length) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(op, i)) return i
            }
        }
        return -1
    }

    private fun findTopLevelLast(s: String, op: Char): Int {
        var depth = 0; var inS = false; var inD = false
        for (i in s.lastIndex downTo 1) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == ')' || c == ']') depth++
                else if (c == '(' || c == '[') depth--
                else if (depth == 0 && c == op) return i
            }
        }
        return -1
    }

    private fun findTopLevelLastStr(s: String, op: String): Int {
        var depth = 0; var inS = false; var inD = false
        for (i in (s.length - op.length) downTo 1) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == ')' || c == ']') depth++
                else if (c == '(' || c == '[') depth--
                else if (depth == 0 && s.startsWith(op, i)) return i
            }
        }
        return -1
    }

    private fun findTopLevelKeyword(s: String, kw: String): Int {
        var depth = 0; var inS = false; var inD = false
        for (i in 0..s.length - kw.length) {
            val c = s[i]
            if (c == '\'' && !inD) inS = !inS
            else if (c == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(kw, i)) {
                    val beforeOk = i == 0 || !s[i - 1].isLetterOrDigit()
                    val afterOk = i + kw.length >= s.length || !s[i + kw.length].isLetterOrDigit()
                    if (beforeOk && afterOk) return i
                }
            }
        }
        return -1
    }

    private fun toLong(v: Any?): Long = when (v) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is Boolean -> if (v) 1L else 0L
        else -> v?.toString()?.toLongOrNull() ?: 0L
    }

    private fun toInt(v: Any?): Int = toLong(v).toInt()

    private fun toDouble(v: Any?): Double = when (v) {
        is Double -> v
        is Long -> v.toDouble()
        is Int -> v.toDouble()
        is Boolean -> if (v) 1.0 else 0.0
        else -> v?.toString()?.toDoubleOrNull() ?: 0.0
    }

    private fun toBool(v: Any?): Boolean = when (v) {
        is Boolean -> v
        is Long -> v != 0L
        is Int -> v != 0
        is Double -> v != 0.0
        is String -> v.isNotEmpty()
        else -> v != null
    }

    private fun formatPyVal(v: Any?): String = when (v) {
        null -> "None"
        is Double -> "%.2f".format(v)
        else -> v.toString()
    }
}
