package com.example.mycompose.simulator.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mycompose.simulator.engine.ComponentInputState
import com.example.mycompose.simulator.engine.ComponentOutputState
import com.example.mycompose.simulator.engine.OledDrawCmd
import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.PinSpec
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ArduinoLabLogo(modifier: Modifier = Modifier, size: Dp = 180.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = w * 0.085f
        val gradient = Brush.horizontalGradient(
            listOf(Color(0xFF00979D), Color(0xFF29B6F6), Color(0xFFFFB300), Color(0xFF00897B))
        )
        drawCircle(gradient, w * 0.22f, Offset(w * 0.30f, h * 0.45f), style = Stroke(width = strokeW))
        drawCircle(gradient, w * 0.22f, Offset(w * 0.70f, h * 0.45f), style = Stroke(width = strokeW))
        drawLine(Color(0xFF00897B), Offset(w * 0.64f, h * 0.45f), Offset(w * 0.76f, h * 0.45f), strokeW * 0.55f, StrokeCap.Round)
        drawLine(Color(0xFF00897B), Offset(w * 0.70f, h * 0.39f), Offset(w * 0.70f, h * 0.51f), strokeW * 0.55f, StrokeCap.Round)
        drawLine(Color(0xFF00979D), Offset(w * 0.24f, h * 0.45f), Offset(w * 0.36f, h * 0.45f), strokeW * 0.55f, StrokeCap.Round)

        drawRoundRect(Color(0xFFE91E63), Offset(w * 0.44f, h * 0.72f), Size(w * 0.12f, h * 0.14f), CornerRadius(w * 0.06f))
        drawLine(Color(0xFF78909C), Offset(w * 0.47f, h * 0.86f), Offset(w * 0.47f, h * 0.94f), strokeWidth = 4f)
        drawLine(Color(0xFF78909C), Offset(w * 0.53f, h * 0.86f), Offset(w * 0.53f, h * 0.94f), strokeWidth = 4f)
    }
}

@Composable
fun ComponentThumbnail(
    type: ComponentType,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val comp = CircuitComponent("thumb", type, 0f, 0f)
        val fitScale = minOf(this.size.width / type.defaultWidth, this.size.height / type.defaultHeight) * 0.86f
        val dx = (this.size.width - type.defaultWidth * fitScale) / 2f
        val dy = (this.size.height - type.defaultHeight * fitScale) / 2f
        translate(dx, dy) {
            scale(fitScale, fitScale, Offset.Zero) {
                drawHardwareComponent(
                    component = comp,
                    output = ComponentOutputState(ledBrightness = 0.85f),
                    input = ComponentInputState(),
                    builtinLed = true,
                    isSelected = false,
                    showPins = false
                )
            }
        }
    }
}

fun DrawScope.drawHardwareComponent(
    component: CircuitComponent,
    output: ComponentOutputState,
    input: ComponentInputState,
    builtinLed: Boolean,
    isSelected: Boolean,
    showPins: Boolean = true
) {
    val w = component.type.defaultWidth
    val h = component.type.defaultHeight

    rotate(degrees = component.rotation.toFloat(), pivot = Offset(w / 2f, h / 2f)) {
        if (isSelected) {
            drawRoundRect(
                color = Color(0xFF1E88E5).copy(alpha = 0.14f),
                topLeft = Offset(-7f, -7f),
                size = Size(w + 14f, h + 14f),
                cornerRadius = CornerRadius(10f)
            )
            drawRoundRect(
                color = Color(0xFF1E88E5),
                topLeft = Offset(-7f, -7f),
                size = Size(w + 14f, h + 14f),
                cornerRadius = CornerRadius(10f),
                style = Stroke(width = 2.2f)
            )
        }

        when (component.type) {
            ComponentType.ARDUINO_UNO -> drawArduinoUno(w, h, builtinLed)
            ComponentType.ARDUINO_MEGA -> drawArduinoMega(w, h, builtinLed)
            ComponentType.ARDUINO_NANO -> drawArduinoNano(w, h, builtinLed)
            ComponentType.ESP32_DEVKIT -> drawEsp32(w, h, builtinLed)
            ComponentType.RASPBERRY_PI_PICO -> drawRaspberryPiPico(w, h, builtinLed)
            ComponentType.RASPBERRY_PI_4 -> drawRaspberryPi4(w, h, builtinLed)
            ComponentType.ESP32_CAM -> drawEsp32Cam(w, h, output.cameraFlashOn || builtinLed)
            ComponentType.CAMERA_OV7670 -> drawOv7670Camera(w, h)
            ComponentType.LED -> drawLed(w, h, component.attrs["color"] ?: "red", output.ledBrightness)
            ComponentType.RGB_LED -> drawRgbLed(w, h, output)
            ComponentType.NEOPIXEL_RING -> drawNeoPixelRing(w, h, output)
            ComponentType.RESISTOR -> drawResistor(w, h, component.attrs["value"] ?: "330")
            ComponentType.PUSHBUTTON -> drawPushbutton(w, h, input.pressed)
            ComponentType.SLIDE_SWITCH -> drawSlideSwitch(w, h, input.switchOn)
            ComponentType.DIP_SWITCH_8 -> drawDipSwitch8(w, h, input.switchOn)
            ComponentType.POTENTIOMETER -> drawPotentiometer(w, h, input.analogLevel)
            ComponentType.ANALOG_JOYSTICK -> drawJoystick(w, h, input.analogLevel, input.analogLevelY, input.pressed)
            ComponentType.ROTARY_ENCODER -> drawRotaryEncoder(w, h, input.analogLevel, input.pressed)
            ComponentType.IR_RECEIVER -> drawIrReceiver(w, h, input.pressed)
            ComponentType.TOUCH_TTP223 -> drawTouchPad(w, h, input.pressed)
            ComponentType.KEYPAD_4X4 -> drawKeypad4x4(w, h, input.lastKeyPressed)
            ComponentType.LDR_SENSOR -> drawSensorModule(w, h, Color(0xFF0D47A1), "LDR", input.analogLevel, isLdr = true)
            ComponentType.SOIL_MOISTURE -> drawForkSensor(w, h, Color(0xFF0D47A1), "SOIL", input.analogLevel)
            ComponentType.RAIN_SENSOR -> drawRainSensor(w, h, input.analogLevel)
            ComponentType.SOUND_SENSOR -> drawSensorModule(w, h, Color(0xFFB71C1C), "MIC", input.analogLevel, isMic = true)
            ComponentType.FLAME_SENSOR -> drawSensorModule(w, h, Color(0xFF1A237E), "FLAME", input.analogLevel, isFlame = true)
            ComponentType.IR_OBSTACLE -> drawIrObstacle(w, h, input.switchOn)
            ComponentType.HALL_MAGNETIC -> drawSensorModule(w, h, Color(0xFF263238), "HALL", if (input.switchOn) 1f else 0f)
            ComponentType.VIBRATION_SW420 -> drawSensorModule(w, h, Color(0xFF1565C0), "SW420", if (input.pressed) 1f else 0f)
            ComponentType.MQ2_GAS -> drawMq2Gas(w, h, input.analogLevel)
            ComponentType.NTC_TEMP -> drawSensorModule(w, h, Color(0xFF0D47A1), "NTC", (input.tempC + 20f) / 100f)
            ComponentType.DHT22 -> drawDht22(w, h, input.tempC, input.humidity)
            ComponentType.DS18B20_TEMP -> drawDs18b20(w, h, input.tempC)
            ComponentType.ULTRASONIC_HCSR04 -> drawUltrasonic(w, h, input.distanceCm)
            ComponentType.PIR_MOTION -> drawPirSensor(w, h, input.motionDetected)
            ComponentType.MPU6050_IMU -> drawBreakoutChip(w, h, Color(0xFF0D47A1), "MPU6050", "GY-521")
            ComponentType.BMP180_PRESSURE -> drawBreakoutChip(w, h, Color(0xFF1565C0), "BMP180", "PRESS")
            ComponentType.AIR_PRESSURE_MPS20N -> drawAirPressureSensor(w, h, input.analogLevel, output.airFlowActive, output.airFlowLevel)
            ComponentType.MFRC522_RFID -> drawRfidMfrc522(w, h, input.rfidTagActive)
            ComponentType.DS1307_RTC -> drawRtcDs1307(w, h)
            ComponentType.HX711_LOAD_CELL -> drawBreakoutChip(w, h, Color(0xFF1B5E20), "HX711", "${(input.analogLevel * 5000).roundToInt()}g")
            ComponentType.COLOR_TCS3200 -> drawTcs3200(w, h)
            ComponentType.BUZZER -> drawBuzzer(w, h, output.buzzerActive, output.buzzerFreqHz)
            ComponentType.SERVO -> drawServo(w, h, output.servoAngle)
            ComponentType.STEPPER_28BYJ48 -> drawStepperAndDriver(w, h, output.stepperAngle)
            ComponentType.RELAY_MODULE -> drawRelayModule(w, h, output.relayActive)
            ComponentType.DC_MOTOR_L298N -> drawDcMotorL298N(w, h, output.motorRpm)
            ComponentType.DC_TT_MOTOR -> drawDcTtMotor(w, h, output.motorRpm)
            ComponentType.CAR_CHASSIS_4WD -> drawCarChassis4wd(w, h, output.motorRpm, output.servoAngle)
            ComponentType.HELI_BLDC_ROTOR -> drawHeliBldcRotor(w, h, output.motorRpm)
            ComponentType.QUAD_DRONE_FC -> drawQuadDroneFc(w, h, output.motorRpm)
            ComponentType.LOGIC_AND -> drawLogicGate(w, h, "AND", output.logicOutputHigh)
            ComponentType.LOGIC_OR -> drawLogicGate(w, h, "OR", output.logicOutputHigh)
            ComponentType.LOGIC_NOT -> drawLogicGate(w, h, "NOT", output.logicOutputHigh)
            ComponentType.LCD_16X2 -> drawLcd(w, h, output, rows = 2, cols = 16)
            ComponentType.LCD_20X4 -> drawLcd(w, h, output, rows = 4, cols = 20)
            ComponentType.OLED_SSD1306 -> drawOledSsd1306(w, h, output)
            ComponentType.TFT_ILI9341 -> drawTftIli9341(w, h, output)
            ComponentType.NOKIA_5110 -> drawNokia5110(w, h, output)
            ComponentType.LED_DOT_MATRIX -> drawDotMatrix(w, h, output)
            ComponentType.SEVEN_SEGMENT -> drawSevenSegment(w, h, output.sevenSegMask)
            ComponentType.FOUR_DIGIT_7SEG -> drawFourDigit7Seg(w, h, output)
            ComponentType.LED_BAR_GRAPH -> drawLedBarGraph(w, h, output.barGraphLevels)
            ComponentType.BATTERY_3V -> drawBattery3V(w, h)
            ComponentType.BATTERY_5V -> drawBattery5V(w, h)
            ComponentType.BATTERY_9V -> drawBattery9V(w, h)
            ComponentType.BATTERY_12V -> drawBattery12V(w, h)
            ComponentType.BREADBOARD -> drawBreadboard(w, h)
        }

        if (showPins) {
            drawRealisticPinsAndSilkscreen(component, w, h)
        }
    }
}

private fun DrawScope.drawMountingHole(cx: Float, cy: Float, r: Float = 4.2f) {
    drawCircle(Color(0xFFD4AF37), r + 1.8f, Offset(cx, cy))
    drawCircle(Color(0xFF1C2024), r, Offset(cx, cy))
}

private fun DrawScope.drawIcpHeader(x: Float, y: Float) {
    drawRoundRect(Color(0xFF1C2024), Offset(x, y), Size(16f, 22f), CornerRadius(2f))
    for (r in 0..2) {
        for (c in 0..1) {
            drawCircle(Color(0xFFFFD54F), 1.6f, Offset(x + 5f + c * 6f, y + 5f + r * 6f))
        }
    }
}

/**
 * Draws realistic gold/solder pin pads + crisp silkscreen labels next to every pin
 * so users immediately know GND, 5V, A0..A5, D0..D13, VCC, TRIG, ECHO, SDA, SCL, etc.
 */
private fun DrawScope.drawRealisticPinsAndSilkscreen(component: CircuitComponent, w: Float, h: Float) {
    val pins = component.getPins()
    val type = component.type
    if (type == ComponentType.BREADBOARD || type == ComponentType.RESISTOR) {
        for (pin in pins) {
            val px = pin.relX * w
            val py = pin.relY * h
            drawCircle(Color(0xFF263238), 3.4f, Offset(px, py))
            drawCircle(Color(0xFFFFD54F), 1.8f, Offset(px, py))
        }
        return
    }

    val isDarkPcb = type in setOf(
        ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_NANO, ComponentType.ARDUINO_MEGA,
        ComponentType.ESP32_DEVKIT, ComponentType.ESP32_CAM, ComponentType.CAMERA_OV7670,
        ComponentType.RASPBERRY_PI_PICO, ComponentType.RASPBERRY_PI_4,
        ComponentType.LDR_SENSOR, ComponentType.SOIL_MOISTURE, ComponentType.RAIN_SENSOR,
        ComponentType.SOUND_SENSOR, ComponentType.FLAME_SENSOR, ComponentType.IR_OBSTACLE,
        ComponentType.HALL_MAGNETIC, ComponentType.VIBRATION_SW420, ComponentType.MQ2_GAS,
        ComponentType.NTC_TEMP, ComponentType.MPU6050_IMU, ComponentType.BMP180_PRESSURE,
        ComponentType.MFRC522_RFID, ComponentType.DS1307_RTC, ComponentType.HX711_LOAD_CELL,
        ComponentType.COLOR_TCS3200, ComponentType.RELAY_MODULE, ComponentType.LCD_16X2,
        ComponentType.LCD_20X4, ComponentType.OLED_SSD1306, ComponentType.TFT_ILI9341,
        ComponentType.NOKIA_5110, ComponentType.ROTARY_ENCODER, ComponentType.ANALOG_JOYSTICK,
        ComponentType.IR_RECEIVER, ComponentType.TOUCH_TTP223, ComponentType.DIP_SWITCH_8,
        ComponentType.FOUR_DIGIT_7SEG, ComponentType.SEVEN_SEGMENT, ComponentType.LED_DOT_MATRIX,
        ComponentType.LED_BAR_GRAPH, ComponentType.ULTRASONIC_HCSR04, ComponentType.PIR_MOTION,
        ComponentType.POTENTIOMETER, ComponentType.STEPPER_28BYJ48,
        ComponentType.BATTERY_3V, ComponentType.BATTERY_5V,
        ComponentType.BATTERY_9V, ComponentType.BATTERY_12V,
        ComponentType.AIR_PRESSURE_MPS20N, ComponentType.DC_MOTOR_L298N,
        ComponentType.KEYPAD_4X4, ComponentType.LOGIC_AND,
        ComponentType.LOGIC_OR, ComponentType.LOGIC_NOT
    )

    val labelPaint = android.graphics.Paint().apply {
        color = if (isDarkPcb) android.graphics.Color.WHITE else 0xFF1E293B.toInt()
        textSize = when (type) {
            ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_MEGA, ComponentType.ARDUINO_NANO -> 5.4f
            ComponentType.ESP32_DEVKIT, ComponentType.ESP32_CAM, ComponentType.RASPBERRY_PI_PICO -> 5.5f
            ComponentType.RASPBERRY_PI_4 -> 4.6f
            ComponentType.LED_BAR_GRAPH, ComponentType.DIP_SWITCH_8 -> 5.2f
            else -> 6.2f
        }
        typeface = android.graphics.Typeface.MONOSPACE
        isFakeBoldText = true
        isAntiAlias = true
    }

    val canvas = drawContext.canvas.nativeCanvas
    for (pin in pins) {
        val px = pin.relX * w
        val py = pin.relY * h

        // Metallic gold pad + dark socket center
        drawCircle(Color(0xFFD4AF37), 3.4f, Offset(px, py))
        drawCircle(Color(0xFF1C2024), 1.9f, Offset(px, py))

        // Pin-specific highlight color for VCC/GND/Analog/Signal
        val txt = pin.label
        val textCol = when {
            txt.contains("GND", true) || txt == "-" || txt.startsWith("C") && type == ComponentType.LED ->
                if (isDarkPcb) 0xFFB0BEC5.toInt() else 0xFF37474F.toInt()
            txt == "5V" || txt == "3.3V" || txt == "3V3" || txt == "VCC" || txt == "V+" || txt == "VIN" || txt == "+" || txt.startsWith("+") ->
                if (isDarkPcb) 0xFFFF8A80.toInt() else 0xFFC62828.toInt()
            txt.startsWith("A") && txt.length <= 3 || txt == "AO" || txt == "SIG" || txt == "OUT" ->
                if (isDarkPcb) 0xFFFFE082.toInt() else 0xFFEF6C00.toInt()
            else ->
                if (isDarkPcb) android.graphics.Color.WHITE else 0xFF0F172A.toInt()
        }
        labelPaint.color = textCol

        // Position silkscreen label neatly inside the PCB away from edge
        when {
            pin.relX <= 0.14f && pin.relY in 0.12f..0.88f -> {
                // Left edge pin -> draw text to the right
                labelPaint.textAlign = android.graphics.Paint.Align.LEFT
                canvas.drawText(txt, px + 5.5f, py + 2.2f, labelPaint)
            }
            pin.relX >= 0.86f && pin.relY in 0.12f..0.88f -> {
                // Right edge pin -> draw text to the left
                labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
                canvas.drawText(txt, px - 5.5f, py + 2.2f, labelPaint)
            }
            pin.relY <= 0.20f -> {
                if (type == ComponentType.RASPBERRY_PI_4) {
                    canvas.save()
                    if (pin.relY < 0.10f) {
                        canvas.rotate(-90f, px, py - 5f)
                        labelPaint.textAlign = android.graphics.Paint.Align.LEFT
                        canvas.drawText(txt, px, py - 3.2f, labelPaint)
                    } else {
                        canvas.rotate(-90f, px, py + 6f)
                        labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
                        canvas.drawText(txt, px, py + 8f, labelPaint)
                    }
                    canvas.restore()
                } else if (type in setOf(ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_NANO, ComponentType.ARDUINO_MEGA)) {
                    canvas.save()
                    canvas.rotate(-90f, px, py + 7f)
                    labelPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    canvas.drawText(txt, px, py + 9.2f, labelPaint)
                    canvas.restore()
                } else {
                    labelPaint.textAlign = android.graphics.Paint.Align.CENTER
                    canvas.drawText(txt, px, py + 11f, labelPaint)
                }
            }
            else -> {
                // Bottom edge pin -> draw rotated -90 deg on dense Arduino headers, or horizontal above pin
                if (type in setOf(ComponentType.ARDUINO_UNO, ComponentType.ARDUINO_NANO, ComponentType.ARDUINO_MEGA)) {
                    canvas.save()
                    canvas.rotate(-90f, px, py - 7f)
                    labelPaint.textAlign = android.graphics.Paint.Align.LEFT
                    canvas.drawText(txt, px, py - 4.8f, labelPaint)
                    canvas.restore()
                } else {
                    labelPaint.textAlign = android.graphics.Paint.Align.CENTER
                    canvas.drawText(txt, px, py - 5.5f, labelPaint)
                }
            }
        }
    }
}

private fun DrawScope.drawArduinoUno(w: Float, h: Float, builtinLed: Boolean) {
    // Classic Arduino Uno R3 silhouette with notched right edge
    val boardPath = Path().apply {
        moveTo(4f, 0f)
        lineTo(w - 10f, 0f)
        lineTo(w, 10f)
        lineTo(w, h * 0.30f)
        lineTo(w - 6f, h * 0.34f)
        lineTo(w - 6f, h * 0.88f)
        lineTo(w, h * 0.92f)
        lineTo(w, h - 4f)
        lineTo(4f, h)
        lineTo(0f, h - 4f)
        lineTo(0f, 4f)
        close()
    }
    drawPath(boardPath, Color(0xFF007B8E))
    drawPath(boardPath, Color(0xFF005C6B), style = Stroke(1.5f))

    // Mounting holes
    drawMountingHole(14f, 10f)
    drawMountingHole(w - 16f, 10f)
    drawMountingHole(w * 0.28f, h - 10f)
    drawMountingHole(w - 16f, h - 10f)

    // Metallic USB-B port
    drawRoundRect(Color(0xFFB0BEC5), Offset(-10f, h * 0.14f), Size(34f, 36f), CornerRadius(2f))
    drawRect(Color(0xFF78909C), Offset(-10f, h * 0.14f), Size(34f, 36f), style = Stroke(1.2f))
    drawRect(Color(0xFF90A4AE), Offset(-8f, h * 0.18f), Size(14f, 22f))

    // DC Barrel Jack
    drawRoundRect(Color(0xFF1A1D21), Offset(-6f, h * 0.65f), Size(36f, 28f), CornerRadius(3f))
    drawCircle(Color(0xFF455A64), 5.5f, Offset(2f, h * 0.65f + 14f))

    // Voltage regulator + Capacitors
    drawRect(Color(0xFF90A4AE), Offset(32f, h * 0.56f), Size(12f, 18f))
    drawRect(Color(0xFF212121), Offset(35f, h * 0.59f), Size(9f, 12f))
    drawCircle(Color(0xFFB0BEC5), 7f, Offset(44f, h * 0.78f))
    drawCircle(Color(0xFFB0BEC5), 7f, Offset(60f, h * 0.78f))

    // 16MHz Metal Crystal
    drawRoundRect(Color(0xFFCFD8DC), Offset(52f, h * 0.32f), Size(20f, 8f), CornerRadius(4f))

    // Reset Tactile Button
    drawRoundRect(Color(0xFFE0E0E0), Offset(22f, 10f), Size(14f, 14f), CornerRadius(2f))
    drawCircle(Color(0xFFD32F2F), 4f, Offset(29f, 17f))

    // Black Female Pin Header Strips with individual pin socket holes
    drawRect(Color(0xFF15181C), Offset(w * 0.33f, 2f), Size(w * 0.64f, 13f))
    drawRect(Color(0xFF15181C), Offset(w * 0.33f, h - 15f), Size(w * 0.64f, 13f))
    for (i in 0..15) {
        val sx = w * 0.345f + i * ((w * 0.61f) / 15f)
        drawRect(Color(0xFF37474F), Offset(sx, 5f), Size(4.2f, 5f))
        drawRect(Color(0xFF37474F), Offset(sx, h - 11f), Size(4.2f, 5f))
    }

    // ATmega328P 28-pin DIP IC with silver pins & mold circles
    val icX = w * 0.41f
    val icY = h * 0.55f
    val icW = w * 0.48f
    val icH = 26f
    for (i in 0..13) {
        val px = icX + 4f + i * ((icW - 8f) / 13f)
        drawRect(Color(0xFFCFD8DC), Offset(px, icY - 3f), Size(2.5f, 3f))
        drawRect(Color(0xFFCFD8DC), Offset(px, icY + icH), Size(2.5f, 3f))
    }
    drawRoundRect(Color(0xFF21252B), Offset(icX, icY), Size(icW, icH), CornerRadius(2f))
    drawCircle(Color(0xFF37474F), 3.2f, Offset(icX + 10f, icY + icH / 2f))
    drawCircle(Color(0xFF37474F), 3.2f, Offset(icX + icW - 10f, icY + icH / 2f))
    drawArc(Color(0xFF455A64), -90f, 180f, false, Offset(icX - 4f, icY + 8f), Size(8f, 10f), style = Stroke(1.5f))

    // ICSP headers
    drawIcpHeader(w * 0.31f, 18f)
    drawIcpHeader(w - 22f, h * 0.44f)

    // SMD LEDs: L (Pin 13), TX, RX, ON
    drawRect(Color(0xFFCFD8DC), Offset(w * 0.40f, h * 0.25f - 2f), Size(8f, 4f))
    drawCircle(if (builtinLed) Color(0xFFFFB300) else Color(0xFF5D4037), 3.2f, Offset(w * 0.40f + 4f, h * 0.25f))
    if (builtinLed) drawCircle(Color(0xFFFFCA28).copy(alpha = 0.45f), 8f, Offset(w * 0.40f + 4f, h * 0.25f))
    drawRect(Color(0xFFCFD8DC), Offset(w * 0.40f, h * 0.34f), Size(8f, 4f))
    drawRect(Color(0xFFCFD8DC), Offset(w * 0.40f, h * 0.41f), Size(8f, 4f))
    drawRect(Color(0xFFCFD8DC), Offset(w * 0.80f, h * 0.41f), Size(8f, 4f))
    drawCircle(Color(0xFF4CAF50), 2.8f, Offset(w * 0.80f + 4f, h * 0.41f + 2f))

    // White Arduino Infinity Logo + UNO Badge
    val logoCx = w * 0.56f
    val logoCy = h * 0.38f
    drawCircle(Color.White, 8.5f, Offset(logoCx - 7.5f, logoCy), style = Stroke(2.4f))
    drawCircle(Color.White, 8.5f, Offset(logoCx + 7.5f, logoCy), style = Stroke(2.4f))
    drawLine(Color.White, Offset(logoCx - 10f, logoCy), Offset(logoCx - 5f, logoCy), 1.6f)
    drawLine(Color.White, Offset(logoCx + 5f, logoCy), Offset(logoCx + 10f, logoCy), 1.6f)
    drawLine(Color.White, Offset(logoCx + 7.5f, logoCy - 2.5f), Offset(logoCx + 7.5f, logoCy + 2.5f), 1.6f)

    // UNO rounded pill
    drawRoundRect(Color.White, Offset(w * 0.68f, h * 0.33f), Size(32f, 15f), CornerRadius(3f))
    drawRoundRect(Color(0xFF007B8E), Offset(w * 0.68f + 1.5f, h * 0.33f + 1.5f), Size(29f, 12f), CornerRadius(2f))

    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 10f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText("UNO", w * 0.68f + 4.5f, h * 0.33f + 11f, paint)
        paint.textSize = 7.5f
        drawText("ARDUINO", w * 0.48f, h * 0.49f, paint)
        paint.textSize = 5.8f; paint.isFakeBoldText = false
        drawText("L", w * 0.37f, h * 0.27f, paint)
        drawText("TX", w * 0.35f, h * 0.36f, paint)
        drawText("RX", w * 0.35f, h * 0.43f, paint)
        drawText("ON", w * 0.85f, h * 0.44f, paint)
        drawText("DIGITAL (PWM ~)", w * 0.56f, 34f, paint)
        drawText("POWER", w * 0.44f, h - 38f, paint)
        drawText("ANALOG IN", w * 0.72f, h - 38f, paint)
    }
}

private fun DrawScope.drawArduinoMega(w: Float, h: Float, builtinLed: Boolean) {
    drawRoundRect(Color(0xFF006A82), Offset.Zero, Size(w, h), CornerRadius(6f))
    drawRoundRect(Color(0xFF004D5F), Offset.Zero, Size(w, h), CornerRadius(6f), style = Stroke(1.5f))
    drawMountingHole(14f, 10f)
    drawMountingHole(w - 14f, 10f)
    drawMountingHole(w * 0.28f, h - 10f)
    drawMountingHole(w - 14f, h - 10f)

    // USB-B + Barrel Jack
    drawRoundRect(Color(0xFFCFD8DC), Offset(-10f, h * 0.14f), Size(32f, 34f), CornerRadius(2f))
    drawRoundRect(Color(0xFF212121), Offset(-6f, h * 0.65f), Size(34f, 26f), CornerRadius(3f))

    // Pin headers
    drawRect(Color(0xFF15181C), Offset(w * 0.27f, 2f), Size(w * 0.70f, 14f))
    drawRect(Color(0xFF15181C), Offset(w * 0.27f, h - 16f), Size(w * 0.70f, 14f))

    // Square ATmega2560 QFP chip with silver leads
    val cx = w * 0.42f
    val cy = h * 0.38f
    val sz = 38f
    for (i in 0..7) {
        val o = 4f + i * 4.2f
        drawRect(Color(0xFFCFD8DC), Offset(cx + o, cy - 3f), Size(2f, 3f))
        drawRect(Color(0xFFCFD8DC), Offset(cx + o, cy + sz), Size(2f, 3f))
        drawRect(Color(0xFFCFD8DC), Offset(cx - 3f, cy + o), Size(3f, 2f))
        drawRect(Color(0xFFCFD8DC), Offset(cx + sz, cy + o), Size(3f, 2f))
    }
    drawRoundRect(Color(0xFF1E2228), Offset(cx, cy), Size(sz, sz), CornerRadius(2f))
    drawCircle(Color(0xFF4CAF50), 3.4f, Offset(w * 0.78f, h * 0.44f))
    drawCircle(if (builtinLed) Color(0xFFFFB300) else Color(0xFF5D4037), 4.0f, Offset(w * 0.34f, h * 0.26f))

    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 13f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText("MEGA 2560", w * 0.58f, h * 0.48f, paint)
        paint.textSize = 6.2f; paint.isFakeBoldText = false
        drawText("DIGITAL PWM", w * 0.52f, 35f, paint)
        drawText("POWER / ANALOG IN", w * 0.46f, h - 38f, paint)
    }
}

private fun DrawScope.drawArduinoNano(w: Float, h: Float, builtinLed: Boolean) {
    drawRoundRect(Color(0xFF007B8E), Offset.Zero, Size(w, h), CornerRadius(5f))
    drawRoundRect(Color(0xFF005C6B), Offset.Zero, Size(w, h), CornerRadius(5f), style = Stroke(1.2f))
    // Mini-USB port
    drawRoundRect(Color(0xFFCFD8DC), Offset(-6f, h * 0.26f), Size(22f, h * 0.48f), CornerRadius(2f))
    drawRect(Color(0xFF78909C), Offset(-6f, h * 0.26f), Size(22f, h * 0.48f), style = Stroke(1f))

    // Top & bottom black header strips
    drawRect(Color(0xFF15181C), Offset(18f, 2f), Size(w - 24f, 10f))
    drawRect(Color(0xFF15181C), Offset(18f, h - 12f), Size(w - 24f, 10f))

    // 45° rotated ATmega328P TQFP chip
    rotate(45f, pivot = Offset(w * 0.48f, h * 0.50f)) {
        drawRect(Color(0xFF1E2228), Offset(w * 0.48f - 11f, h * 0.50f - 11f), Size(22f, 22f))
    }
    // Reset switch
    drawRoundRect(Color(0xFFE0E0E0), Offset(w * 0.64f, h * 0.36f), Size(14f, 14f), CornerRadius(2f))
    drawCircle(Color.White, 4f, Offset(w * 0.64f + 7f, h * 0.36f + 7f))
    // Built-in L LED
    drawCircle(if (builtinLed) Color(0xFFFFB300) else Color(0xFF5D4037), 3.2f, Offset(w * 0.25f, h * 0.42f))
    drawCircle(Color(0xFF4CAF50), 3.0f, Offset(w * 0.25f, h * 0.58f))

    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8.5f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText("NANO", w * 0.74f, h * 0.55f, p)
    }
}

private fun DrawScope.drawEsp32(w: Float, h: Float, builtinLed: Boolean) {
    // Matte black DevKit PCB
    drawRoundRect(Color(0xFF1A1D21), Offset.Zero, Size(w, h), CornerRadius(7f))
    drawRoundRect(Color(0xFF2E343B), Offset.Zero, Size(w, h), CornerRadius(7f), style = Stroke(1.2f))

    // ESP-WROOM-32 dark substrate extending slightly above PCB with meandering PCB trace antenna
    drawRoundRect(Color(0xFF2D3138), Offset(w * 0.21f, -12f), Size(w * 0.58f, 76f), CornerRadius(2f))
    val antPath = Path().apply {
        moveTo(w * 0.26f, 4f)
        lineTo(w * 0.26f, -6f)
        lineTo(w * 0.35f, -6f)
        lineTo(w * 0.35f, 3f)
        lineTo(w * 0.44f, 3f)
        lineTo(w * 0.44f, -6f)
        lineTo(w * 0.53f, -6f)
        lineTo(w * 0.53f, 3f)
        lineTo(w * 0.62f, 3f)
        lineTo(w * 0.62f, -6f)
        lineTo(w * 0.72f, -6f)
        lineTo(w * 0.72f, 4f)
    }
    drawPath(antPath, Color(0xFF6B7280), style = Stroke(width = 2.6f))
    drawCircle(Color(0xFFD4AF37), 2.2f, Offset(w * 0.53f, 6f))
    drawCircle(Color(0xFFD4AF37), 2.2f, Offset(w * 0.60f, 6f))

    // Brushed metallic ESP-WROOM-32 RF shield
    drawRoundRect(Color(0xFFBDC3C7), Offset(w * 0.21f, 11f), Size(w * 0.58f, 52f), CornerRadius(2f))
    drawRoundRect(Color(0xFF7F8C8D), Offset(w * 0.21f, 11f), Size(w * 0.58f, 52f), CornerRadius(2f), style = Stroke(1.2f))
    // Espressif circular Wi-Fi logo inside shield
    drawCircle(Color(0xFF7F8C8D), 11f, Offset(w * 0.50f, 48f), style = Stroke(1.6f))
    drawArc(Color(0xFF7F8C8D), -120f, 120f, false, Offset(w * 0.50f - 7f, 41f), Size(14f, 14f), style = Stroke(1.4f))
    drawArc(Color(0xFF7F8C8D), -120f, 120f, false, Offset(w * 0.50f - 4f, 44f), Size(8f, 8f), style = Stroke(1.4f))

    // SMD pads & regulator/USB-UART chips (matching reference ESP32 screenshot!)
    for (c in 0..8) {
        drawRect(Color(0xFF455A64), Offset(w * 0.27f + c * 8f, 65f), Size(4f, 4f))
    }
    drawRect(Color(0xFF37474F), Offset(w * 0.23f, 70f), Size(14f, 18f))
    drawRect(Color(0xFF37474F), Offset(w * 0.63f, 70f), Size(14f, 18f))

    // AMS1117 regulator + SMD caps/resistors
    drawRect(Color(0xFF90A4AE), Offset(w * 0.44f, h * 0.44f), Size(16f, 20f))
    drawRect(Color(0xFF212121), Offset(w * 0.42f, h * 0.47f), Size(14f, 14f))
    for (i in 0..3) {
        drawRect(Color(0xFFD4AF37), Offset(w * 0.24f, h * (0.45f + i * 0.055f)), Size(10f, 5f))
        drawRect(Color(0xFF263238), Offset(w * 0.30f, h * (0.45f + i * 0.055f)), Size(6f, 5f))
    }
    // CP2102 QFN chip
    drawRect(Color(0xFF263238), Offset(w * 0.43f, h * 0.66f), Size(22f, 22f))
    // EN & Boot tactile switches
    drawRoundRect(Color(0xFF37474F), Offset(w * 0.23f, h - 34f), Size(14f, 14f), CornerRadius(2f))
    drawCircle(Color(0xFF111317), 3.8f, Offset(w * 0.23f + 7f, h - 34f + 7f))
    drawRoundRect(Color(0xFF37474F), Offset(w * 0.63f, h - 34f), Size(14f, 14f), CornerRadius(2f))
    drawCircle(Color(0xFF111317), 3.8f, Offset(w * 0.63f + 7f, h - 34f + 7f))

    // Detailed Micro-USB metallic connector
    drawRoundRect(Color(0xFFCFD8DC), Offset(w * 0.36f, h - 22f), Size(w * 0.28f, 24f), CornerRadius(2f))
    drawRect(Color(0xFF90A4AE), Offset(w * 0.36f, h - 22f), Size(w * 0.28f, 24f), style = Stroke(1f))
    drawRect(Color(0xFF455A64), Offset(w * 0.46f, h - 14f), Size(5f, 4f))
    drawRect(Color(0xFF455A64), Offset(w * 0.51f, h - 14f), Size(5f, 4f))

    // Red Power + Blue GPIO2 LEDs
    drawCircle(Color(0xFFE53935), 2.8f, Offset(w * 0.30f, h - 42f))
    drawCircle(if (builtinLed) Color(0xFF29B6F6) else Color(0xFF263238), 3.6f, Offset(w * 0.70f, h - 42f))
    if (builtinLed) drawCircle(Color(0xFF29B6F6).copy(alpha = 0.45f), 9f, Offset(w * 0.70f, h - 42f))

    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 11f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("ESP32", w * 0.50f, 30f, paint)
        paint.textSize = 5.6f; paint.isFakeBoldText = false
        drawText("EN", w * 0.28f, h - 38f, paint)
        drawText("Boot", w * 0.70f, h - 38f, paint)
    }
}

private fun DrawScope.drawEsp32Cam(w: Float, h: Float, flashOn: Boolean) {
    drawRoundRect(Color(0xFF1B1F24), Offset.Zero, Size(w, h), CornerRadius(7f))
    // Metal microSD card slot
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.22f, 8f), Size(w * 0.56f, 32f), CornerRadius(2f))
    drawRect(Color(0xFF78909C), Offset(w * 0.28f, 12f), Size(w * 0.44f, 18f))

    // OV2640 Camera module + ribbon flex
    drawRect(Color(0xFF8D6E63), Offset(w * 0.42f, 40f), Size(w * 0.16f, 16f))
    drawRoundRect(Color(0xFF263238), Offset(w * 0.24f, h * 0.30f), Size(w * 0.52f, h * 0.36f), CornerRadius(5f))
    drawCircle(Color(0xFF111317), w * 0.19f, Offset(w * 0.50f, h * 0.48f))
    drawCircle(Color(0xFF37474F), w * 0.14f, Offset(w * 0.50f, h * 0.48f), style = Stroke(2f))
    drawCircle(Color(0xFF1E88E5), w * 0.08f, Offset(w * 0.50f, h * 0.48f))
    drawCircle(Color.White.copy(alpha = 0.55f), w * 0.025f, Offset(w * 0.47f, h * 0.45f))

    // High-power Flash LED
    drawRect(Color(0xFFCFD8DC), Offset(w * 0.24f, h * 0.72f), Size(18f, 18f))
    drawCircle(if (flashOn) Color(0xFFFFF59D) else Color(0xFFFFB300), 6f, Offset(w * 0.24f + 9f, h * 0.72f + 9f))
    if (flashOn) drawCircle(Color(0xFFFFF59D).copy(alpha = 0.55f), 16f, Offset(w * 0.24f + 9f, h * 0.72f + 9f))

    // Pin header strips
    drawRect(Color(0xFF101215), Offset(4f, 34f), Size(11f, h - 46f))
    drawRect(Color(0xFF101215), Offset(w - 15f, 34f), Size(11f, h - 46f))

    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("ESP32-CAM", w * 0.56f, h * 0.86f, p)
        p.textSize = 5.5f; p.isFakeBoldText = false
        drawText("OV2640", w * 0.50f, h * 0.69f, p)
    }
}

private fun DrawScope.drawOv7670Camera(w: Float, h: Float) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 14f), CornerRadius(6f))
    drawMountingHole(11f, 11f, 2.5f)
    drawMountingHole(w - 11f, 11f, 2.5f)
    drawRoundRect(Color(0xFF1C2024), Offset(w * 0.22f, h * 0.12f), Size(w * 0.56f, h * 0.52f), CornerRadius(6f))
    drawCircle(Color(0xFF0F172A), w * 0.20f, Offset(w * 0.50f, h * 0.38f))
    drawCircle(Color(0xFF29B6F6), w * 0.09f, Offset(w * 0.50f, h * 0.38f))
    drawCircle(Color.White.copy(alpha = 0.55f), w * 0.03f, Offset(w * 0.46f, h * 0.34f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("OV7670 CAM", w * 0.50f, h * 0.74f, p)
    }
}

private fun DrawScope.drawLed(w: Float, h: Float, colorName: String, brightness: Float) {
    val baseColor = when (colorName.lowercase()) {
        "green" -> Color(0xFF2E7D32)
        "yellow" -> Color(0xFFFBC02D)
        "blue" -> Color(0xFF1976D2)
        "white" -> Color(0xFFECEFF1)
        else -> Color(0xFFD32F2F)
    }
    val glowColor = when (colorName.lowercase()) {
        "green" -> Color(0xFF69F0AE)
        "yellow" -> Color(0xFFFFEE58)
        "blue" -> Color(0xFF40C4FF)
        "white" -> Color.White
        else -> Color(0xFFFF5252)
    }
    // Realistic bent cathode/anode legs (Anode longer/kinked)
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.35f, h * 0.58f), Offset(w * 0.35f, h * 0.92f), 2.8f)
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.65f, h * 0.58f), Offset(w * 0.65f, h * 0.92f), 2.8f)
    if (brightness > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.75f * brightness), glowColor.copy(alpha = 0.90f * brightness), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.34f),
                radius = w * 1.15f
            ),
            radius = w * 1.15f,
            center = Offset(w * 0.5f, h * 0.34f)
        )
    }
    val domeColor = Color(
        red = baseColor.red + (glowColor.red - baseColor.red) * brightness,
        green = baseColor.green + (glowColor.green - baseColor.green) * brightness,
        blue = baseColor.blue + (glowColor.blue - baseColor.blue) * brightness
    )
    drawRoundRect(domeColor, Offset(w * 0.20f, h * 0.14f), Size(w * 0.60f, h * 0.44f), CornerRadius(w * 0.30f))
    // Specular highlight inside dome
    drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(w * 0.28f, h * 0.20f), Size(4f, 12f), CornerRadius(2f))
    drawRoundRect(baseColor.copy(alpha = 0.9f), Offset(w * 0.14f, h * 0.50f), Size(w * 0.72f, h * 0.10f), CornerRadius(3f))
}

private fun DrawScope.drawRgbLed(w: Float, h: Float, output: ComponentOutputState) {
    listOf(0.20f, 0.40f, 0.60f, 0.80f).forEach { rx ->
        drawLine(Color(0xFFB0BEC5), Offset(w * rx, h * 0.62f), Offset(w * rx, h * 0.92f), 2.4f)
    }
    val maxC = maxOf(output.rgbRed, output.rgbGreen, output.rgbBlue)
    val domeColor = if (maxC > 0.05f) Color(output.rgbRed, output.rgbGreen, output.rgbBlue) else Color(0xFFCFD8DC)
    if (maxC > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(domeColor.copy(alpha = 0.8f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.35f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.5f, h * 0.35f)
        )
    }
    drawRoundRect(domeColor, Offset(w * 0.20f, h * 0.14f), Size(w * 0.60f, h * 0.48f), CornerRadius(w * 0.30f))
    drawRoundRect(Color(0xFF90A4AE), Offset(w * 0.14f, h * 0.54f), Size(w * 0.72f, h * 0.08f), CornerRadius(3f))
}

private fun DrawScope.drawNeoPixelRing(w: Float, h: Float, output: ComponentOutputState) {
    val cx = w / 2f
    val cy = h * 0.46f
    drawCircle(Color(0xFF1C2024), radius = w * 0.42f, center = Offset(cx, cy), style = Stroke(width = 16f))
    val defaultColors = listOf(Color.Red, Color(0xFFFF9800), Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta)
    val hasCustom = output.neoPixelColors.any { it != 0 }
    for (i in 0 until 12) {
        val a = i * (2.0 * Math.PI / 12.0)
        val px = cx + cos(a).toFloat() * w * 0.32f
        val py = cy + sin(a).toFloat() * w * 0.32f
        val c = when {
            hasCustom && output.neoPixelColors[i] != 0 -> Color(output.neoPixelColors[i])
            !hasCustom && output.ledBrightness > 0.1f -> defaultColors[i % defaultColors.size]
            else -> Color(0xFFB0BEC5)
        }
        drawRect(Color.White, Offset(px - 5f, py - 5f), Size(10f, 10f))
        if (c != Color(0xFFB0BEC5)) {
            drawCircle(c.copy(alpha = 0.55f), 7f, Offset(px, py))
        }
        drawCircle(c, 3.2f, Offset(px, py))
    }
}

private fun DrawScope.drawResistor(w: Float, h: Float, valueStr: String) {
    drawLine(Color(0xFFB0BEC5), Offset(2f, h * 0.5f), Offset(w - 2f, h * 0.5f), 3f)
    // Peanut-shaped tan resistor body (matching Wokwi style)
    drawRoundRect(Color(0xFFD7B899), Offset(w * 0.19f, h * 0.14f), Size(w * 0.22f, h * 0.72f), CornerRadius(8f))
    drawRoundRect(Color(0xFFD7B899), Offset(w * 0.59f, h * 0.14f), Size(w * 0.22f, h * 0.72f), CornerRadius(8f))
    drawRect(Color(0xFFD7B899), Offset(w * 0.32f, h * 0.20f), Size(w * 0.36f, h * 0.60f))
    val bands = if (valueStr.contains("10k", true) || valueStr == "10000") {
        listOf(Color(0xFF6D4C41), Color(0xFF212121), Color(0xFFFF9800))
    } else {
        listOf(Color(0xFFFF9800), Color(0xFFFF9800), Color(0xFF6D4C41))
    }
    bands.forEachIndexed { idx, c ->
        drawRect(c, Offset(w * (0.28f + idx * 0.13f), h * 0.18f), Size(4.8f, h * 0.64f))
    }
    drawRect(Color(0xFFD4AF37), Offset(w * 0.69f, h * 0.16f), Size(4f, h * 0.68f))
}

private fun DrawScope.drawPushbutton(w: Float, h: Float, pressed: Boolean) {
    drawRoundRect(Color(0xFFCFD8DC), Offset(4f, 4f), Size(w - 8f, h - 8f), CornerRadius(5f))
    drawRoundRect(Color(0xFF263238), Offset(8f, 8f), Size(w - 16f, h - 16f), CornerRadius(3f))
    val capColor = if (pressed) Color(0xFF43A047) else Color(0xFF1E88E5)
    drawCircle(capColor, radius = w * 0.25f, center = Offset(w * 0.5f, h * 0.5f))
    if (pressed) drawCircle(Color.White.copy(alpha = 0.35f), radius = w * 0.18f, center = Offset(w * 0.5f, h * 0.5f))
}

private fun DrawScope.drawSlideSwitch(w: Float, h: Float, on: Boolean) {
    drawRoundRect(Color(0xFF455A64), Offset(4f, 4f), Size(w - 8f, h * 0.65f), CornerRadius(4f))
    val knobX = if (on) w * 0.56f else w * 0.16f
    drawRoundRect(Color(0xFF212121), Offset(knobX, 6f), Size(w * 0.28f, h * 0.54f), CornerRadius(3f))
}

private fun DrawScope.drawDipSwitch8(w: Float, h: Float, on: Boolean) {
    drawRoundRect(Color(0xFFD32F2F), Offset(4f, 6f), Size(w - 8f, h - 12f), CornerRadius(4f))
    for (i in 0 until 8) {
        val x = 11f + i * 12.2f
        drawRect(Color(0xFF8E0000), Offset(x, 12f), Size(7f, h - 24f))
        drawRect(Color.White, Offset(x, if (on) 12f else h - 22f), Size(7f, 10f))
    }
}

private fun DrawScope.drawPotentiometer(w: Float, h: Float, level: Float) {
    drawRoundRect(Color(0xFF0D73B8), Offset(4f, h * 0.08f), Size(w - 8f, h * 0.74f), CornerRadius(5f))
    // 4 corner holes like real potentiometer breakout
    drawCircle(Color.White, 3.2f, Offset(11f, h * 0.15f))
    drawCircle(Color.White, 3.2f, Offset(w - 11f, h * 0.15f))
    drawCircle(Color.White, 3.2f, Offset(11f, h * 0.74f))
    drawCircle(Color.White, 3.2f, Offset(w - 11f, h * 0.74f))
    // Metallic rotary dial
    drawCircle(Color(0xFFB0BEC5), radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.44f))
    drawCircle(Color(0xFFCFD8DC), radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.44f))
    drawCircle(Color(0xFF90A4AE), radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.44f), style = Stroke(1.4f))
    val angleRad = Math.toRadians((-225.0 + level * 270.0))
    val innerX = w * 0.5f + cos(angleRad).toFloat() * w * 0.14f
    val innerY = h * 0.44f + sin(angleRad).toFloat() * w * 0.14f
    val tipX = w * 0.5f + cos(angleRad).toFloat() * w * 0.27f
    val tipY = h * 0.44f + sin(angleRad).toFloat() * w * 0.27f
    drawLine(Color(0xFF1C2024), Offset(innerX, innerY), Offset(tipX, tipY), 2.8f, StrokeCap.Round)
    // White 3-pin header socket at bottom
    drawRect(Color(0xFFECEFF1), Offset(w * 0.16f, h * 0.84f), Size(w * 0.68f, h * 0.14f))
    drawRect(Color(0xFF37474F), Offset(w * 0.16f, h * 0.84f), Size(w * 0.68f, h * 0.14f), style = Stroke(1f))
}

private fun DrawScope.drawJoystick(w: Float, h: Float, xLvl: Float, yLvl: Float, pressed: Boolean) {
    drawRoundRect(Color(0xFF1C2024), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawMountingHole(11f, 11f, 2.2f)
    drawMountingHole(w - 11f, 11f, 2.2f)
    val kx = w * 0.5f + (xLvl - 0.5f) * 24f
    val ky = h * 0.42f + (yLvl - 0.5f) * 24f
    drawCircle(Color(0xFF455A64), radius = 22f, center = Offset(w * 0.5f, h * 0.42f))
    drawCircle(if (pressed) Color(0xFF43A047) else Color(0xFF111317), radius = 15f, center = Offset(kx, ky))
}

private fun DrawScope.drawRotaryEncoder(w: Float, h: Float, level: Float, pressed: Boolean) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawCircle(Color(0xFFB0BEC5), radius = 19f, center = Offset(w * 0.5f, h * 0.40f))
    val rad = Math.toRadians(level * 360.0)
    drawLine(
        if (pressed) Color.Green else Color(0xFF212121),
        Offset(w * 0.5f, h * 0.40f),
        Offset(w * 0.5f + cos(rad).toFloat() * 14f, h * 0.40f + sin(rad).toFloat() * 14f),
        3f, StrokeCap.Round
    )
}

private fun DrawScope.drawIrReceiver(w: Float, h: Float, active: Boolean) {
    drawRoundRect(Color(0xFF1C2024), Offset(8f, 8f), Size(w - 16f, h * 0.68f), CornerRadius(6f))
    drawCircle(if (active) Color(0xFFFF5252) else Color(0xFF37474F), 11f, Offset(w * 0.5f, h * 0.34f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.5f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("IR RX", w * 0.50f, h * 0.62f, p)
    }
}

private fun DrawScope.drawTouchPad(w: Float, h: Float, pressed: Boolean) {
    drawRoundRect(Color(0xFFD32F2F), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawCircle(if (pressed) Color(0xFFFFEB3B) else Color(0xFFECEFF1), 15f, Offset(w * 0.5f, h * 0.40f), style = Stroke(2.2f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("TOUCH", w * 0.50f, h * 0.44f, p)
    }
}

private fun DrawScope.drawSensorModule(
    w: Float,
    h: Float,
    pcbColor: Color,
    label: String,
    level: Float,
    isLdr: Boolean = false,
    isMic: Boolean = false,
    isFlame: Boolean = false
) {
    drawRoundRect(pcbColor, Offset(4f, 4f), Size(w - 14f, h - 8f), CornerRadius(5f))
    drawMountingHole(11f, 11f, 2f)
    // Sensor element on left
    if (isLdr) {
        drawCircle(Color(0xFFEFEBE9), h * 0.25f, Offset(w * 0.22f, h * 0.50f))
        drawLine(Color(0xFFD84315), Offset(w * 0.14f, h * 0.44f), Offset(w * 0.30f, h * 0.44f), 2f)
        drawLine(Color(0xFFD84315), Offset(w * 0.14f, h * 0.56f), Offset(w * 0.30f, h * 0.56f), 2f)
    } else if (isMic) {
        drawCircle(Color(0xFFB0BEC5), h * 0.27f, Offset(w * 0.22f, h * 0.50f))
        drawCircle(Color(0xFF212121), h * 0.18f, Offset(w * 0.22f, h * 0.50f))
    } else if (isFlame) {
        drawCircle(Color(0xFF111317), h * 0.24f, Offset(w * 0.22f, h * 0.50f))
    } else {
        drawCircle(Color(0xFFD7CCC8), h * 0.24f, Offset(w * 0.22f, h * 0.50f))
    }
    // LM393 comparator IC + Blue trim pot
    drawRect(Color(0xFF212121), Offset(w * 0.38f, h * 0.56f), Size(14f, 12f))
    drawRect(Color(0xFF29B6F6), Offset(w * 0.42f, h * 0.18f), Size(15f, 15f))
    drawCircle(Color(0xFFD4AF37), 4.5f, Offset(w * 0.42f + 7.5f, h * 0.18f + 7.5f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText(label, w * 0.38f, h * 0.88f, p)
        p.textSize = 6.5f; p.isFakeBoldText = false
        drawText("${(level * 100).roundToInt()}%", 8f, h * 0.88f, p)
    }
}

private fun DrawScope.drawForkSensor(w: Float, h: Float, pcbColor: Color, label: String, level: Float) {
    drawRoundRect(pcbColor, Offset(w * 0.44f, 4f), Size(w * 0.48f, h - 8f), CornerRadius(4f))
    drawRoundRect(Color(0xFFD4AF37), Offset(4f, 10f), Size(w * 0.42f, 12f), CornerRadius(4f))
    drawRoundRect(Color(0xFFD4AF37), Offset(4f, h - 22f), Size(w * 0.42f, 12f), CornerRadius(4f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText(label, w * 0.48f, h * 0.46f, p)
        drawText("${(level * 100).roundToInt()}%", w * 0.48f, h * 0.72f, p)
    }
}

private fun DrawScope.drawRainSensor(w: Float, h: Float, level: Float) {
    drawRoundRect(Color(0xFF1C2024), Offset(4f, 4f), Size(w * 0.82f, h - 8f), CornerRadius(5f))
    for (i in 0..6) {
        drawLine(Color(0xFFD4AF37), Offset(10f + i * 10.5f, 10f), Offset(10f + i * 10.5f, h - 10f), 2.5f)
    }
    if (level > 0.25f) {
        drawCircle(Color(0xFF29B6F6).copy(alpha = 0.65f), 8f * level, Offset(w * 0.35f, h * 0.5f))
    }
}

private fun DrawScope.drawIrObstacle(w: Float, h: Float, detected: Boolean) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 14f, h - 8f), CornerRadius(5f))
    drawCircle(Color(0xFFECEFF1), 6.5f, Offset(14f, h * 0.32f))
    drawCircle(Color(0xFF212121), 6.5f, Offset(14f, h * 0.68f))
    drawCircle(if (detected) Color(0xFF69F0AE) else Color(0xFF37474F), 4f, Offset(w * 0.48f, h * 0.28f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText("IR PROX", w * 0.32f, h * 0.72f, p)
    }
}

private fun DrawScope.drawMq2Gas(w: Float, h: Float, level: Float) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 14f, h - 8f), CornerRadius(5f))
    drawCircle(Color(0xFFB0BEC5), radius = h * 0.32f, center = Offset(w * 0.30f, h * 0.5f))
    drawCircle(Color(0xFF78909C), radius = h * 0.24f, center = Offset(w * 0.30f, h * 0.5f))
    drawCircle(Color(0xFF455A64), radius = h * 0.16f, center = Offset(w * 0.30f, h * 0.5f), style = Stroke(1.5f))
    if (level > 0.45f) {
        drawCircle(Color(0xFFFF5252).copy(alpha = 0.60f), radius = h * 0.36f, center = Offset(w * 0.30f, h * 0.5f), style = Stroke(3f))
    }
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8.5f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText("MQ2", w * 0.52f, h * 0.54f, p)
    }
}

private fun DrawScope.drawDht22(w: Float, h: Float, tempC: Float, humidity: Float) {
    drawRoundRect(Color(0xFFECEFF1), Offset(4f, 4f), Size(w - 8f, h * 0.76f), CornerRadius(5f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(4f, 4f), Size(w - 8f, h * 0.76f), CornerRadius(5f), style = Stroke(1.5f))
    for (r in 0..2) {
        for (c in 0..2) {
            drawRect(Color(0xFF90A4AE), Offset(12f + c * 15f, 12f + r * 11f), Size(9f, 6f))
        }
    }
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF37474F.toInt(); textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("DHT22", w * 0.50f, h * 0.66f, p)
    }
}

private fun DrawScope.drawDs18b20(w: Float, h: Float, tempC: Float) {
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.25f, h * 0.5f), Offset(w * 0.25f, h * 0.92f), 2.5f)
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.50f, h * 0.5f), Offset(w * 0.50f, h * 0.92f), 2.5f)
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.75f, h * 0.5f), Offset(w * 0.75f, h * 0.92f), 2.5f)
    drawRoundRect(Color(0xFF1C2024), Offset(w * 0.18f, 8f), Size(w * 0.64f, h * 0.45f), CornerRadius(6f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.5f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("DS18B20", w * 0.50f, h * 0.28f, p)
        drawText("${tempC.roundToInt()}°C", w * 0.50f, h * 0.44f, p)
    }
}

private fun DrawScope.drawUltrasonic(w: Float, h: Float, distCm: Float) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h * 0.76f), CornerRadius(6f))
    drawMountingHole(10f, 10f, 2f)
    drawMountingHole(w - 10f, 10f, 2f)
    drawCircle(Color(0xFFB0BEC5), radius = h * 0.27f, center = Offset(w * 0.26f, h * 0.42f))
    drawCircle(Color(0xFF37474F), radius = h * 0.18f, center = Offset(w * 0.26f, h * 0.42f))
    drawCircle(Color(0xFFB0BEC5), radius = h * 0.27f, center = Offset(w * 0.74f, h * 0.42f))
    drawCircle(Color(0xFF37474F), radius = h * 0.18f, center = Offset(w * 0.74f, h * 0.42f))
    drawRoundRect(Color(0xFFCFD8DC), Offset(w * 0.43f, 8f), Size(w * 0.14f, 10f), CornerRadius(4f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.2f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("HC-SR04", w * 0.50f, h * 0.68f, p)
    }
}

private fun DrawScope.drawPirSensor(w: Float, h: Float, motion: Boolean) {
    drawRoundRect(Color(0xFF2E7D32), Offset(4f, 4f), Size(w - 8f, h * 0.76f), CornerRadius(6f))
    drawCircle(if (motion) Color(0xFFFFF59D) else Color(0xFFECEFF1), radius = w * 0.31f, center = Offset(w * 0.5f, h * 0.40f))
    drawCircle(Color(0xFFB0BEC5), radius = w * 0.31f, center = Offset(w * 0.5f, h * 0.40f), style = Stroke(1.8f))
    drawCircle(Color(0xFFB0BEC5), radius = w * 0.18f, center = Offset(w * 0.5f, h * 0.40f), style = Stroke(1.0f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF37474F.toInt(); textSize = 7f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("PIR", w * 0.5f, h * 0.44f, p)
    }
}

private fun DrawScope.drawBreakoutChip(w: Float, h: Float, pcbColor: Color, title: String, sub: String) {
    drawRoundRect(pcbColor, Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawMountingHole(11f, 11f, 2f)
    drawMountingHole(w - 11f, 11f, 2f)
    drawRect(Color(0xFF1C2024), Offset(w * 0.36f, h * 0.18f), Size(20f, 20f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText(title, w * 0.50f, h * 0.62f, p)
        p.textSize = 7f; p.isFakeBoldText = false
        drawText(sub, w * 0.50f, h * 0.74f, p)
    }
}

private fun DrawScope.drawTcs3200(w: Float, h: Float) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawRect(Color(0xFF1C2024), Offset(w * 0.34f, h * 0.22f), Size(24f, 24f))
    listOf(Offset(14f, 14f), Offset(w - 14f, 14f), Offset(14f, h * 0.62f), Offset(w - 14f, h * 0.62f)).forEach {
        drawCircle(Color.White, 3.5f, it)
    }
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("TCS3200", w * 0.50f, h * 0.72f, p)
    }
}

private fun DrawScope.drawRfidMfrc522(w: Float, h: Float, cardNear: Boolean) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawRoundRect(Color(0xFFD4AF37), Offset(14f, 14f), Size(w - 28f, h * 0.50f), CornerRadius(4f), style = Stroke(2f))
    drawCircle(if (cardNear) Color(0xFF69F0AE) else Color(0xFFEF5350), 4f, Offset(w * 0.82f, 16f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 8.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("RC522 RFID", w * 0.50f, h * 0.75f, p)
    }
}

private fun DrawScope.drawRtcDs1307(w: Float, h: Float) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawCircle(Color(0xFFCFD8DC), 17f, Offset(w * 0.5f, h * 0.38f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF263238.toInt(); textSize = 7f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("CR2032", w * 0.50f, h * 0.41f, p)
        p.color = android.graphics.Color.WHITE; p.textSize = 7f
        drawText("DS1307", w * 0.50f, h * 0.72f, p)
    }
}

private fun DrawScope.drawBuzzer(w: Float, h: Float, active: Boolean, freqHz: Int) {
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.35f, h * 0.65f), Offset(w * 0.35f, h * 0.92f), 2.5f)
    drawLine(Color(0xFFB0BEC5), Offset(w * 0.65f, h * 0.65f), Offset(w * 0.65f, h * 0.92f), 2.5f)
    if (active) {
        drawCircle(Color(0xFF29B6F6).copy(alpha = 0.28f), radius = w * 0.52f, center = Offset(w * 0.5f, h * 0.44f))
        drawCircle(Color(0xFF1E88E5), radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.44f), style = Stroke(2.2f))
    }
    drawCircle(Color(0xFF1C2024), radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.44f))
    drawCircle(if (active) Color(0xFF29B6F6) else Color(0xFF455A64), radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.44f))
    if (active) {
        drawArc(Color(0xFF1E88E5), -140f, 100f, false, Offset(w * 0.12f, -4f), Size(w * 0.76f, h * 0.42f), style = Stroke(2.8f))
        drawArc(Color(0xFF42A5F5), -140f, 100f, false, Offset(w * 0.04f, -11f), Size(w * 0.92f, h * 0.50f), style = Stroke(2.2f))
        drawContext.canvas.nativeCanvas.apply {
            val p = android.graphics.Paint().apply {
                color = 0xFF0288D1.toInt(); textSize = 8f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
            }
            val label = if (freqHz > 0) "♪ ${freqHz}Hz" else "♪ ON"
            drawText(label, w * 0.50f, -12f, p)
        }
    }
}

private fun DrawScope.drawServo(w: Float, h: Float, angle: Float) {
    drawRoundRect(Color(0xFF1E88E5), Offset(w * 0.18f, h * 0.15f), Size(w * 0.72f, h * 0.70f), CornerRadius(6f))
    drawCircle(Color(0xFFECEFF1), radius = 16f, center = Offset(w * 0.65f, h * 0.50f))
    rotate(degrees = angle - 90f, pivot = Offset(w * 0.65f, h * 0.50f)) {
        drawRoundRect(Color.White, Offset(w * 0.65f - 6f, h * 0.50f - 28f), Size(12f, 34f), CornerRadius(6f))
        drawCircle(Color(0xFF37474F), 4f, Offset(w * 0.65f, h * 0.50f))
    }
}

private fun DrawScope.drawStepperAndDriver(w: Float, h: Float, angle: Float) {
    drawRoundRect(Color(0xFF2E7D32), Offset(4f, h * 0.16f), Size(w * 0.36f, h * 0.68f), CornerRadius(4f))
    // 4 driver phase LEDs on ULN2003
    for (i in 0..3) {
        drawCircle(Color(0xFFEF5350), 2.2f, Offset(w * 0.34f, h * (0.26f + i * 0.13f)))
    }
    drawRoundRect(Color(0xFF9E9E9E), Offset(w * 0.44f, h * 0.06f), Size(w * 0.54f, h * 0.88f), CornerRadius(8f))
    val cx = w * 0.71f
    val cy = h * 0.50f
    drawCircle(Color(0xFF616161), radius = h * 0.34f, center = Offset(cx, cy))
    rotate(degrees = angle, pivot = Offset(cx, cy)) {
        val p = Path().apply {
            moveTo(cx, cy - h * 0.28f); lineTo(cx + 8f, cy + 8f); lineTo(cx - 8f, cy + 8f); close()
        }
        drawPath(p, Color(0xFFFF9800))
    }
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 9.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("${((angle % 360f) * 10f).roundToInt() / 10f}°", cx, cy + 20f, p)
    }
}

private fun DrawScope.drawRelayModule(w: Float, h: Float, active: Boolean) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 8f), CornerRadius(6f))
    drawRoundRect(Color(0xFF0288D1), Offset(w * 0.28f, 10f), Size(w * 0.42f, h - 20f), CornerRadius(4f))
    drawRoundRect(Color(0xFF2E7D32), Offset(w * 0.74f, 10f), Size(16f, h - 20f), CornerRadius(3f))
    drawCircle(if (active) Color(0xFF69F0AE) else Color(0xFFB71C1C), 4.5f, Offset(w * 0.16f, 14f))
}

private fun DrawScope.drawLcd(w: Float, h: Float, output: ComponentOutputState, rows: Int, cols: Int) {
    drawRoundRect(Color(0xFF1B5E20), Offset(4f, 4f), Size(w - 8f, h - 8f), CornerRadius(6f))
    drawMountingHole(11f, 11f, 2.2f)
    drawMountingHole(w - 11f, 11f, 2.2f)
    val screenColor = if (output.lcdState.backlight) Color(0xFF7CB342) else Color(0xFF33691E)
    drawRoundRect(screenColor, Offset(28f, 14f), Size(w - 38f, h - 28f), CornerRadius(3f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF1B2609.toInt()
            textSize = if (rows == 4) 9.5f else 11f
            typeface = android.graphics.Typeface.MONOSPACE
            isFakeBoldText = true
            isAntiAlias = true
        }
        drawText(output.lcdState.line0.take(cols), 32f, 32f, p)
        drawText(output.lcdState.line1.take(cols), 32f, 47f, p)
        if (rows >= 4) {
            drawText(output.lcdState.line2.take(cols), 32f, 62f, p)
            drawText(output.lcdState.line3.take(cols), 32f, 77f, p)
        }
    }
}

private fun DrawScope.drawOledSsd1306(w: Float, h: Float, output: ComponentOutputState) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 8f, h - 8f), CornerRadius(6f))
    drawMountingHole(11f, 11f, 2.2f)
    drawMountingHole(w - 11f, 11f, 2.2f)
    drawRect(Color(0xFF0B0F14), Offset(10f, 22f), Size(w - 20f, h - 30f))
    renderOledCmds(10f, 22f, w - 20f, h - 30f, Color(0xFF80D8FF), output.oledState.commands)
}

private fun DrawScope.drawTftIli9341(w: Float, h: Float, output: ComponentOutputState) {
    drawRoundRect(Color(0xFFB71C1C), Offset(4f, 4f), Size(w - 8f, h - 14f), CornerRadius(6f))
    val oled = output.oledState
    val bg = if (oled.initialized) Color(oled.bgColorArgb) else Color(0xFF0A192F)
    drawRect(bg, Offset(12f, 14f), Size(w - 24f, h - 38f))
    renderOledCmds(
        ox = 12f,
        oy = 14f,
        sw = w - 24f,
        sh = h - 38f,
        fg = Color(0xFF64FFDA),
        commands = oled.commands,
        vw = oled.width.toFloat().coerceAtLeast(128f),
        vh = oled.height.toFloat().coerceAtLeast(64f)
    )
}

private fun DrawScope.drawNokia5110(w: Float, h: Float, output: ComponentOutputState) {
    drawRoundRect(Color(0xFFC62828), Offset(4f, 4f), Size(w - 8f, h - 14f), CornerRadius(6f))
    drawRect(Color(0xFF9CCC65), Offset(12f, 14f), Size(w - 24f, h - 38f))
    renderOledCmds(12f, 14f, w - 24f, h - 38f, Color(0xFF1B2609), output.oledState.commands)
}

private fun DrawScope.renderOledCmds(
    ox: Float,
    oy: Float,
    sw: Float,
    sh: Float,
    fg: Color,
    commands: List<OledDrawCmd>,
    vw: Float = 128f,
    vh: Float = 64f
) {
    val sx = sw / vw
    val sy = sh / vh
    val strokeW = (1.2f * minOf(sx, sy)).coerceIn(0.8f, 2.2f)
    for (cmd in commands) {
        when (cmd) {
            is OledDrawCmd.Rect -> {
                val c = cmd.colorArgb?.let(::Color) ?: fg
                drawRect(c, Offset(ox + cmd.x * sx, oy + cmd.y * sy), Size(cmd.w * sx, cmd.h * sy), style = if (cmd.filled) Fill else Stroke(strokeW))
            }
            is OledDrawCmd.Circle -> {
                val c = cmd.colorArgb?.let(::Color) ?: fg
                drawCircle(c, radius = cmd.r * minOf(sx, sy), center = Offset(ox + cmd.x * sx, oy + cmd.y * sy), style = if (cmd.filled) Fill else Stroke(strokeW))
            }
            is OledDrawCmd.Line -> {
                val c = cmd.colorArgb?.let(::Color) ?: fg
                drawLine(c, Offset(ox + cmd.x1 * sx, oy + cmd.y1 * sy), Offset(ox + cmd.x2 * sx, oy + cmd.y2 * sy), strokeW)
            }
            is OledDrawCmd.Pixel -> {
                val c = cmd.colorArgb?.let(::Color) ?: fg
                drawRect(c, Offset(ox + cmd.x * sx, oy + cmd.y * sy), Size(maxOf(1.5f, sx), maxOf(1.5f, sy)))
            }
            is OledDrawCmd.Text -> drawContext.canvas.nativeCanvas.apply {
                val c = cmd.colorArgb?.let(::Color) ?: fg
                val computedTextSize = if (vw >= 200f) {
                    (8.0f * sy * cmd.size).coerceAtLeast(3.5f)
                } else {
                    7.5f * cmd.size
                }
                val baselineOffset = if (vw >= 200f) {
                    7.0f * sy * cmd.size
                } else {
                    7f * cmd.size
                }
                val p = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(
                        (c.alpha * 255).toInt(),
                        (c.red * 255).toInt(),
                        (c.green * 255).toInt(),
                        (c.blue * 255).toInt()
                    )
                    textSize = computedTextSize
                    typeface = android.graphics.Typeface.MONOSPACE
                    isAntiAlias = true
                }
                drawText(cmd.text, ox + cmd.x * sx, oy + cmd.y * sy + baselineOffset, p)
            }
        }
    }
}

private fun DrawScope.drawDotMatrix(w: Float, h: Float, output: ComponentOutputState) {
    drawRoundRect(Color(0xFF1B1E23), Offset(4f, 4f), Size(w - 8f, h - 14f), CornerRadius(6f))
    val step = (w - 20f) / 8f
    for (r in 0 until 8) {
        val rowMask = output.dotMatrixRows.getOrElse(r) { 0 }
        for (c in 0 until 8) {
            val active = (rowMask and (1 shl c)) != 0
            drawCircle(if (active) Color(0xFFFF3D00) else Color(0xFF424242), 3.3f, Offset(14f + c * step, 12f + r * step))
        }
    }
}

private fun DrawScope.drawSevenSegment(w: Float, h: Float, mask: Int) {
    drawRoundRect(Color(0xFF263238), Offset(4f, 6f), Size(w - 8f, h - 12f), CornerRadius(5f))
    fun segColor(bit: Int): Color = if ((mask and (1 shl bit)) != 0) Color(0xFFFF3D00) else Color(0xFF37474F)
    drawRoundRect(segColor(0), Offset(w * 0.28f, h * 0.18f), Size(w * 0.44f, 6f), CornerRadius(3f))
    drawRoundRect(segColor(1), Offset(w * 0.72f, h * 0.24f), Size(6f, h * 0.22f), CornerRadius(3f))
    drawRoundRect(segColor(2), Offset(w * 0.72f, h * 0.52f), Size(6f, h * 0.22f), CornerRadius(3f))
    drawRoundRect(segColor(3), Offset(w * 0.28f, h * 0.74f), Size(w * 0.44f, 6f), CornerRadius(3f))
    drawRoundRect(segColor(4), Offset(w * 0.20f, h * 0.52f), Size(6f, h * 0.22f), CornerRadius(3f))
    drawRoundRect(segColor(5), Offset(w * 0.20f, h * 0.24f), Size(6f, h * 0.22f), CornerRadius(3f))
    drawRoundRect(segColor(6), Offset(w * 0.28f, h * 0.46f), Size(w * 0.44f, 6f), CornerRadius(3f))
}

private fun DrawScope.drawFourDigit7Seg(w: Float, h: Float, output: ComponentOutputState) {
    drawRoundRect(Color(0xFF212121), Offset(4f, 4f), Size(w - 8f, h - 12f), CornerRadius(6f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFFFF3D00.toInt()
            textSize = 22f
            typeface = android.graphics.Typeface.MONOSPACE
            isFakeBoldText = true
            isAntiAlias = true
        }
        val text = output.tm1637Text.take(4).ifEmpty { "0000" }
        drawText(text, 14f, h * 0.58f, p)
    }
}

private fun DrawScope.drawLedBarGraph(w: Float, h: Float, levels: List<Boolean>) {
    drawRoundRect(Color(0xFF263238), Offset(4f, 6f), Size(w - 8f, h - 12f), CornerRadius(4f))
    for (i in 0 until 10) {
        val active = levels.getOrNull(i) == true
        val c = when {
            !active -> Color(0xFF455A64)
            i < 5 -> Color(0xFF4CAF50)
            i < 8 -> Color(0xFFFFCA28)
            else -> Color(0xFFF44336)
        }
        drawRect(c, Offset(8f + i * 10.6f, 14f), Size(7f, h - 28f))
    }
}

private fun DrawScope.drawBreadboard(w: Float, h: Float) {
    drawRoundRect(Color(0xFFFAFAFA), Offset.Zero, Size(w, h), CornerRadius(6f))
    drawRoundRect(Color(0xFFB0BEC5), Offset.Zero, Size(w, h), CornerRadius(6f), style = Stroke(1.5f))
    drawLine(Color(0xFFE53935), Offset(10f, h * 0.08f), Offset(w - 10f, h * 0.08f), 2f)
    drawLine(Color(0xFF1E88E5), Offset(10f, h * 0.22f), Offset(w - 10f, h * 0.22f), 2f)
    drawLine(Color(0xFFE53935), Offset(10f, h * 0.78f), Offset(w - 10f, h * 0.78f), 2f)
    drawLine(Color(0xFF1E88E5), Offset(10f, h * 0.92f), Offset(w - 10f, h * 0.92f), 2f)
    drawRect(Color(0xFFCFD8DC), Offset(10f, h * 0.49f), Size(w - 20f, 6f))
    for (c in 0..9) {
        val hx = 18f + c * 22f
        for (r in 0..3) {
            drawRect(Color(0xFF546E7A), Offset(hx, h * 0.29f + r * 5.2f), Size(3.2f, 3.2f))
            drawRect(Color(0xFF546E7A), Offset(hx, h * 0.56f + r * 5.2f), Size(3.2f, 3.2f))
        }
    }
}

private fun DrawScope.drawAirPressureSensor(
    w: Float,
    h: Float,
    level: Float,
    airFlowActive: Boolean,
    airFlowLevel: Float
) {
    drawRoundRect(Color(0xFF0D47A1), Offset(4f, 4f), Size(w - 14f, h - 8f), CornerRadius(6f))
    // Brass pneumatic nozzle on left
    drawRoundRect(Color(0xFFD4AF37), Offset(-4f, h * 0.36f), Size(14f, h * 0.28f), CornerRadius(2f))
    // Pressure dial gauge
    val cx = w * 0.34f
    val cy = h * 0.46f
    drawCircle(Color(0xFFECEFF1), radius = 19f, center = Offset(cx, cy))
    drawCircle(Color(0xFF37474F), radius = 19f, center = Offset(cx, cy), style = Stroke(1.8f))
    val rad = Math.toRadians(-220.0 + level * 260.0)
    drawLine(
        Color(0xFFD32F2F),
        Offset(cx, cy),
        Offset(cx + cos(rad).toFloat() * 14f, cy + sin(rad).toFloat() * 14f),
        2.5f,
        StrokeCap.Round
    )
    // Animated air-jet streaks when air is escaping/flowing
    if (airFlowActive) {
        val len = 10f + airFlowLevel * 12f
        drawLine(Color(0xFF80D8FF), Offset(-6f, h * 0.40f), Offset(-6f - len, h * 0.32f), 2.2f, StrokeCap.Round)
        drawLine(Color(0xFF40C4FF), Offset(-6f, h * 0.50f), Offset(-8f - len, h * 0.50f), 2.5f, StrokeCap.Round)
        drawLine(Color(0xFF80D8FF), Offset(-6f, h * 0.60f), Offset(-6f - len, h * 0.68f), 2.2f, StrokeCap.Round)
    }
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("${(level * 400).roundToInt()}kPa", cx, h * 0.88f, p)
    }
}

private fun DrawScope.drawDcMotorL298N(w: Float, h: Float, rpm: Float) {
    // Red L298N H-bridge PCB + heatsink
    drawRoundRect(Color(0xFFC62828), Offset(4f, 6f), Size(w * 0.46f, h - 12f), CornerRadius(5f))
    drawRect(Color(0xFF263238), Offset(18f, 12f), Size(20f, 24f))
    // Yellow TT Gear Motor + Spinning Wheel
    drawRoundRect(Color(0xFFFBC02D), Offset(w * 0.52f, h * 0.28f), Size(w * 0.32f, h * 0.44f), CornerRadius(4f))
    val wx = w * 0.86f
    val wy = h * 0.50f
    drawCircle(Color(0xFF212121), 22f, Offset(wx, wy))
    drawCircle(
        if (rpm > 0.1f) Color(0xFF69F0AE) else if (rpm < -0.1f) Color(0xFFFFCA28) else Color(0xFFCFD8DC),
        14f,
        Offset(wx, wy)
    )
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF1C2024.toInt(); textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        val dirTxt = when {
            rpm > 0.1f -> "FWD"
            rpm < -0.1f -> "REV"
            else -> "STOP"
        }
        drawText(dirTxt, wx, wy + 3f, p)
    }
}

private fun DrawScope.drawDcTtMotor(w: Float, h: Float, rpm: Float) {
    // Yellow gearbox + DC motor + rubber tire wheel
    drawRoundRect(Color(0xFFFBC02D), Offset(10f, h * 0.24f), Size(w * 0.46f, h * 0.52f), CornerRadius(5f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.16f, h * 0.08f), Size(w * 0.24f, h * 0.20f), CornerRadius(4f))
    val wx = w * 0.76f
    val wy = h * 0.50f
    drawCircle(Color(0xFF1E2228), 24f, Offset(wx, wy))
    drawCircle(
        if (rpm > 0.05f) Color(0xFF69F0AE) else if (rpm < -0.05f) Color(0xFFFFCA28) else Color(0xFFCFD8DC),
        14f,
        Offset(wx, wy)
    )
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF111827.toInt(); textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText(if (rpm > 0.05f) "FWD" else if (rpm < -0.05f) "REV" else "M", wx, wy + 3f, p)
    }
}

private fun DrawScope.drawCarChassis4wd(w: Float, h: Float, rpm: Float, steerAngle: Float) {
    // 4 wheels
    val wheelColor = Color(0xFF1C2024)
    drawRoundRect(wheelColor, Offset(18f, 6f), Size(32f, 12f), CornerRadius(4f))
    drawRoundRect(wheelColor, Offset(w - 50f, 6f), Size(32f, 12f), CornerRadius(4f))
    drawRoundRect(wheelColor, Offset(18f, h - 28f), Size(32f, 12f), CornerRadius(4f))
    drawRoundRect(wheelColor, Offset(w - 50f, h - 28f), Size(32f, 12f), CornerRadius(4f))
    // Carbon acrylic chassis deck
    drawRoundRect(Color(0xFF1E293B), Offset(10f, 16f), Size(w - 20f, h - 42f), CornerRadius(10f))
    drawRoundRect(Color(0xFF38BDF8), Offset(10f, 16f), Size(w - 20f, h - 42f), CornerRadius(10f), style = Stroke(2f))
    val activeCol = when {
        rpm > 0.05f -> Color(0xFF4ADE80)
        rpm < -0.05f -> Color(0xFFFACC15)
        else -> Color(0xFF94A3B8)
    }
    drawRoundRect(activeCol.copy(alpha = 0.25f), Offset(28f, 26f), Size(w - 56f, h - 62f), CornerRadius(6f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFFFFFFFF.toInt(); textSize = 9f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("4WD CAR (${if (rpm > 0.05f) "GO" else if (rpm < -0.05f) "REV" else "IDLE"})", w / 2f, h * 0.44f, p)
        p.textSize = 7.5f; p.color = 0xFF80CBC4.toInt()
        drawText("STEER ${steerAngle.toInt()}°", w / 2f, h * 0.57f, p)
    }
}

private fun DrawScope.drawHeliBldcRotor(w: Float, h: Float, rpm: Float) {
    // ESC box + Rotor hub + spinning blades
    drawRoundRect(Color(0xFF1B5E20), Offset(14f, h * 0.58f), Size(w - 28f, h * 0.26f), CornerRadius(5f))
    val rx = w / 2f
    val ry = h * 0.34f
    val active = kotlin.math.abs(rpm) > 0.05f
    drawCircle(if (active) Color(0x3338BDF8) else Color(0x2264748B), 44f, Offset(rx, ry))
    drawLine(Color(0xFFE2E8F0), Offset(rx - 48f, ry), Offset(rx + 48f, ry), 4.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(rx, ry - 32f), Offset(rx, ry + 32f), 4.5f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFD32F2F), 9f, Offset(rx, ry))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFFFFFFFF.toInt(); textSize = 8f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("ROTOR ${(kotlin.math.abs(rpm) * 3600).toInt()} RPM", w / 2f, h * 0.74f, p)
    }
}

private fun DrawScope.drawQuadDroneFc(w: Float, h: Float, throttle: Float) {
    // X-frame arms
    val cx = w / 2f
    val cy = h * 0.46f
    drawLine(Color(0xFF334155), Offset(22f, 16f), Offset(w - 22f, h - 32f), 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFF334155), Offset(w - 22f, 16f), Offset(22f, h - 32f), 7f, cap = StrokeCap.Round)
    val spinning = kotlin.math.abs(throttle) > 0.05f
    val rotorCol = if (spinning) Color(0x5538BDF8) else Color(0x3364748B)
    listOf(Offset(22f, 16f), Offset(w - 22f, 16f), Offset(22f, h - 32f), Offset(w - 22f, h - 32f)).forEach { pt ->
        drawCircle(rotorCol, 19f, pt)
        drawCircle(Color(0xFF94A3B8), 19f, pt, style = Stroke(1.4f))
        drawLine(Color(0xFFE2E8F0), Offset(pt.x - 14f, pt.y), Offset(pt.x + 14f, pt.y), 2.5f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFEF4444), 4.5f, pt)
    }
    // Center flight controller PCB
    drawRoundRect(Color(0xFF0F172A), Offset(cx - 24f, cy - 16f), Size(48f, 32f), CornerRadius(6f))
    drawRoundRect(Color(0xFF38BDF8), Offset(cx - 24f, cy - 16f), Size(48f, 32f), CornerRadius(6f), style = Stroke(1.5f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFFFFFFFF.toInt(); textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("QUAD FC ${(kotlin.math.abs(throttle) * 100).toInt()}%", cx, cy + 3f, p)
    }
}

private fun DrawScope.drawKeypad4x4(w: Float, h: Float, lastKey: String) {
    drawRoundRect(Color(0xFF1C2024), Offset(4f, 4f), Size(w - 8f, h - 16f), CornerRadius(6f))
    val keys = listOf(
        listOf("1", "2", "3", "A"),
        listOf("4", "5", "6", "B"),
        listOf("7", "8", "9", "C"),
        listOf("*", "0", "#", "D")
    )
    val kw = (w - 28f) / 4f
    val kh = (h - 36f) / 4f
    val p = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE; textSize = 10f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
    }
    for (r in 0..3) {
        for (c in 0..3) {
            val k = keys[r][c]
            val bx = 11f + c * (kw + 2f)
            val by = 10f + r * (kh + 2f)
            val bg = when {
                k == lastKey -> Color(0xFF00897B)
                c == 3 || k == "*" || k == "#" -> Color(0xFFC62828)
                else -> Color(0xFF1565C0)
            }
            drawRoundRect(bg, Offset(bx, by), Size(kw, kh), CornerRadius(3f))
            drawContext.canvas.nativeCanvas.drawText(k, bx + kw / 2f, by + kh * 0.68f, p)
        }
    }
}

private fun DrawScope.drawLogicGate(w: Float, h: Float, label: String, outHigh: Boolean) {
    drawRoundRect(Color(0xFF263238), Offset(8f, 4f), Size(w - 16f, h - 8f), CornerRadius(8f))
    drawCircle(if (outHigh) Color(0xFF69F0AE) else Color(0xFF455A64), 4f, Offset(w * 0.72f, h * 0.24f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 11f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText(label, w * 0.50f, h * 0.58f, p)
    }
}

private fun DrawScope.drawRaspberryPiPico(w: Float, h: Float, builtinLed: Boolean) {
    drawRoundRect(Color(0xFF1B5E20), Offset.Zero, Size(w, h), CornerRadius(6f))
    drawRoundRect(Color(0xFF0D3B12), Offset.Zero, Size(w, h), CornerRadius(6f), style = Stroke(1.2f))
    // Mounting holes
    drawMountingHole(w * 0.25f, 10f, 2.5f)
    drawMountingHole(w * 0.75f, 10f, 2.5f)
    drawMountingHole(w * 0.25f, h - 10f, 2.5f)
    drawMountingHole(w * 0.75f, h - 10f, 2.5f)
    // Micro-USB at top
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.34f, -4f), Size(w * 0.32f, 22f), CornerRadius(2f))
    // White BOOTSEL button
    drawRoundRect(Color(0xFFCFD8DC), Offset(w * 0.32f, 34f), Size(18f, 14f), CornerRadius(2f))
    drawCircle(Color.White, 4.5f, Offset(w * 0.32f + 9f, 41f))
    // Onboard GP25 LED
    drawCircle(if (builtinLed) Color(0xFF69F0AE) else Color(0xFF2E7D32), 4f, Offset(w * 0.70f, 38f))
    if (builtinLed) drawCircle(Color(0xFF69F0AE).copy(alpha = 0.5f), 9f, Offset(w * 0.70f, 38f))
    // RP2040 QFN chip rotated 45 deg
    rotate(45f, pivot = Offset(w * 0.50f, h * 0.48f)) {
        drawRect(Color(0xFF1C2024), Offset(w * 0.50f - 16f, h * 0.48f - 16f), Size(32f, 32f))
    }
    // Flash chip & Crystal
    drawRect(Color(0xFF263238), Offset(w * 0.41f, h * 0.68f), Size(24f, 14f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.42f, h * 0.28f), Size(20f, 9f), CornerRadius(2f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 7.5f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("Pi Pico", w * 0.50f, h * 0.86f, p)
        p.textSize = 5.5f; p.isFakeBoldText = false
        drawText("RP2040", w * 0.50f, h * 0.49f, p)
    }
}

private fun DrawScope.drawRaspberryPi4(w: Float, h: Float, builtinLed: Boolean) {
    drawRoundRect(Color(0xFF1B5E20), Offset.Zero, Size(w, h), CornerRadius(8f))
    drawRoundRect(Color(0xFF0E3D13), Offset.Zero, Size(w, h), CornerRadius(8f), style = Stroke(1.5f))
    drawMountingHole(14f, 44f, 3.6f)
    drawMountingHole(14f, h - 14f, 3.6f)
    drawMountingHole(w * 0.64f, 44f, 3.6f)
    drawMountingHole(w * 0.64f, h - 14f, 3.6f)

    // 40-pin GPIO black shroud along top edge
    drawRect(Color(0xFF15181C), Offset(w * 0.10f, 6f), Size(w * 0.80f, 22f))

    // Broadcom BCM2711 Silver SoC + RAM + Wi-Fi metal shield
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.28f, h * 0.40f), Size(38f, 38f), CornerRadius(3f))
    drawRect(Color(0xFF1C2024), Offset(w * 0.46f, h * 0.45f), Size(24f, 30f))
    drawRoundRect(Color(0xFFCFD8DC), Offset(w * 0.08f, h * 0.34f), Size(32f, 24f), CornerRadius(2f))

    // CSI Camera & DSI Display ribbon connectors
    drawRect(Color(0xFFECEFF1), Offset(w * 0.48f, h * 0.78f), Size(32f, 9f))
    drawRect(Color(0xFF212121), Offset(w * 0.48f, h * 0.81f), Size(32f, 3f))
    drawRect(Color(0xFFECEFF1), Offset(w * 0.05f, h * 0.56f), Size(9f, 34f))

    // USB-C power + Dual Micro-HDMI along bottom edge
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.14f, h - 14f), Size(22f, 16f), CornerRadius(2f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.28f, h - 12f), Size(16f, 14f), CornerRadius(2f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(w * 0.38f, h - 12f), Size(16f, 14f), CornerRadius(2f))

    // Gigabit Ethernet + USB 3.0 (blue) + USB 2.0 (black) ports on right edge
    drawRoundRect(Color(0xFFB0BEC5), Offset(w - 38f, h * 0.22f), Size(42f, 38f), CornerRadius(2f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(w - 34f, h * 0.48f), Size(38f, 30f), CornerRadius(2f))
    drawRect(Color(0xFF1565C0), Offset(w - 10f, h * 0.52f), Size(12f, 22f))
    drawRoundRect(Color(0xFFB0BEC5), Offset(w - 34f, h * 0.70f), Size(38f, 30f), CornerRadius(2f))
    drawRect(Color(0xFF212121), Offset(w - 10f, h * 0.74f), Size(12f, 22f))

    // Power & Activity LEDs
    drawCircle(Color(0xFFE53935), 3.2f, Offset(10f, h - 30f))
    drawCircle(if (builtinLed) Color(0xFF69F0AE) else Color(0xFF2E7D32), 3.2f, Offset(18f, h - 30f))

    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 9.5f; isFakeBoldText = true; isAntiAlias = true
        }
        drawText("Raspberry Pi 4", w * 0.26f, h * 0.73f, p)
        p.textSize = 6f; p.isFakeBoldText = false
        drawText("40-PIN GPIO", w * 0.12f, 36f, p)
    }
}

private fun DrawScope.drawBattery3V(w: Float, h: Float) {
    // Black coin-cell holder + silver CR2032 3V lithium cell
    drawRoundRect(Color(0xFF1E2228), Offset(4f, 4f), Size(w - 8f, h - 10f), CornerRadius(8f))
    drawCircle(Color(0xFFB0BEC5), radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.42f))
    drawCircle(Color(0xFFCFD8DC), radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.42f))
    drawCircle(Color(0xFF90A4AE), radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.42f), style = Stroke(1.2f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = 0xFF263238.toInt(); textSize = 8f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("CR2032", w * 0.50f, h * 0.38f, p)
        drawText("3V +", w * 0.50f, h * 0.51f, p)
    }
}

private fun DrawScope.drawBattery5V(w: Float, h: Float) {
    // Sleek 5V DC power bank / Li-Po pack
    drawRoundRect(Color(0xFF1B263B), Offset(4f, 4f), Size(w - 8f, h - 10f), CornerRadius(7f))
    drawRoundRect(Color(0xFF00897B), Offset(10f, 10f), Size(w - 20f, 14f), CornerRadius(3f))
    // 4 green charge indicator LEDs
    for (i in 0..3) {
        drawCircle(Color(0xFF69F0AE), 2.3f, Offset(w * 0.62f + i * 7f, 17f))
    }
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 11f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("5V DC", w * 0.50f, h * 0.58f, p)
        p.textSize = 6.5f; p.isFakeBoldText = false
        drawText("POWER", 24f, 19f, p)
    }
}

private fun DrawScope.drawBattery9V(w: Float, h: Float) {
    // Classic 9V PP3 rectangular battery (gold top + black body + snap posts)
    drawRoundRect(Color(0xFF1C2024), Offset(6f, 12f), Size(w - 12f, h - 16f), CornerRadius(6f))
    drawRoundRect(Color(0xFFD97706), Offset(6f, 12f), Size(w - 12f, h * 0.28f), CornerRadius(6f))
    // Snap connectors at top
    drawCircle(Color(0xFFB0BEC5), 5f, Offset(w * 0.32f, 9f))
    drawCircle(Color(0xFFB0BEC5), 6.2f, Offset(w * 0.68f, 9f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 14f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("9V", w * 0.50f, h * 0.62f, p)
        p.textSize = 7f; p.isFakeBoldText = false
        drawText("BATTERY", w * 0.50f, h * 0.76f, p)
    }
}

private fun DrawScope.drawBattery12V(w: Float, h: Float) {
    // Heavy-duty 12V DC Battery pack with red (+) and black (-) terminal posts
    drawRoundRect(Color(0xFF212529), Offset(4f, 14f), Size(w - 8f, h - 18f), CornerRadius(6f))
    drawRoundRect(Color(0xFFD32F2F), Offset(4f, 14f), Size(w - 8f, 14f), CornerRadius(4f))
    // Positive red terminal post & Negative black terminal post at top
    drawRoundRect(Color(0xFFE53935), Offset(w * 0.18f, 5f), Size(14f, 12f), CornerRadius(2f))
    drawRoundRect(Color(0xFF37474F), Offset(w * 0.68f, 5f), Size(14f, 12f), CornerRadius(2f))
    drawContext.canvas.nativeCanvas.apply {
        val p = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE; textSize = 14f; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
        }
        drawText("12V", w * 0.50f, h * 0.60f, p)
        p.textSize = 7.2f; p.isFakeBoldText = false
        drawText("LI-ION PACK", w * 0.50f, h * 0.77f, p)
    }
}
