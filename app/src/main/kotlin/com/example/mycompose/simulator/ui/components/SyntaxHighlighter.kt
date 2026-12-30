package com.example.mycompose.simulator.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

object ArduinoSyntaxHighlighter {

    private val keywords = setOf(
        "void", "int", "long", "short", "byte", "char", "float", "double",
        "bool", "boolean", "String", "const", "unsigned", "signed", "static",
        "volatile", "if", "else", "for", "while", "do", "switch", "case",
        "default", "break", "continue", "return", "true", "false"
    )

    private val builtins = setOf(
        "setup", "loop", "pinMode", "digitalWrite", "digitalRead",
        "analogRead", "analogWrite", "ledcWrite", "tone", "noTone",
        "pulseIn", "delay", "delayMicroseconds", "millis", "micros",
        "map", "constrain", "min", "max", "abs", "pow", "sqrt", "sin", "cos",
        "random", "Serial", "Wire", "Stepper", "Servo", "LiquidCrystal",
        "LiquidCrystal_I2C", "Adafruit_SSD1306", "Adafruit_ILI9341", "TFT_eSPI",
        "TM1637Display", "Adafruit_NeoPixel", "LedControl", "DHT", "Adafruit_BMP085"
    )

    private val constants = setOf(
        "HIGH", "LOW", "INPUT", "OUTPUT", "INPUT_PULLUP", "LED_BUILTIN",
        "WHITE", "BLACK", "PI", "HALF_PI", "TWO_PI", "DHT11", "DHT22",
        "SSD1306_SWITCHCAPVCC", "A0", "A1", "A2", "A3", "A4", "A5", "A6", "A7"
    )

    private val keywordColor = Color(0xFF00838F)
    private val builtinColor = Color(0xFF1565C0)
    private val constantColor = Color(0xFF00897B)
    private val preprocColor = Color(0xFF7B1FA2)
    private val stringColor = Color(0xFF2E7D32)
    private val numberColor = Color(0xFFE65100)
    private val commentColor = Color(0xFF78909C)
    private val defaultColor = Color(0xFF0F172A)

    fun highlight(code: String): AnnotatedString = buildAnnotatedString {
        append(code)
        val n = code.length
        var i = 0
        while (i < n) {
            val c = code[i]
            when {
                // Line comment
                c == '/' && i + 1 < n && code[i + 1] == '/' -> {
                    val start = i
                    while (i < n && code[i] != '\n') i++
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), start, i)
                }
                // Block comment
                c == '/' && i + 1 < n && code[i + 1] == '*' -> {
                    val start = i
                    i += 2
                    while (i + 1 < n && !(code[i] == '*' && code[i + 1] == '/')) i++
                    i = (i + 2).coerceAtMost(n)
                    addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), start, i)
                }
                // Preprocessor directive (#include, #define)
                c == '#' -> {
                    val start = i
                    while (i < n && !code[i].isWhitespace()) i++
                    addStyle(SpanStyle(color = preprocColor, fontWeight = FontWeight.Bold), start, i)
                }
                // String literal
                c == '"' -> {
                    val start = i
                    i++
                    while (i < n && code[i] != '"' && code[i] != '\n') {
                        if (code[i] == '\\' && i + 1 < n) i++
                        i++
                    }
                    if (i < n && code[i] == '"') i++
                    addStyle(SpanStyle(color = stringColor), start, i)
                }
                // Char literal
                c == '\'' -> {
                    val start = i
                    i++
                    while (i < n && code[i] != '\'' && code[i] != '\n') {
                        if (code[i] == '\\' && i + 1 < n) i++
                        i++
                    }
                    if (i < n && code[i] == '\'') i++
                    addStyle(SpanStyle(color = stringColor), start, i)
                }
                // Numbers (dec, hex, bin, float)
                c.isDigit() -> {
                    val start = i
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '.')) i++
                    addStyle(SpanStyle(color = numberColor), start, i)
                }
                // Identifiers / Keywords
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    val word = code.substring(start, i)
                    when (word) {
                        in keywords -> addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold), start, i)
                        in builtins -> addStyle(SpanStyle(color = builtinColor, fontWeight = FontWeight.SemiBold), start, i)
                        in constants -> addStyle(SpanStyle(color = constantColor, fontWeight = FontWeight.Bold), start, i)
                        else -> addStyle(SpanStyle(color = defaultColor), start, i)
                    }
                }
                else -> i++
            }
        }
    }
}

class ArduinoSyntaxVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = ArduinoSyntaxHighlighter.highlight(text.text),
            offsetMapping = OffsetMapping.Identity
        )
    }
}
