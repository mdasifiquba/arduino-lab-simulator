package com.example.mycompose.simulator.model

enum class ComponentCategory(val label: String) {
    BOARD("Boards (Arduino & ESP32)"),
    CAMERA("Camera Modules"),
    BASIC("Basic"),
    POWER("Power & Batteries"),
    DISPLAY("Display & LEDs"),
    INPUT("Input"),
    SENSOR("Sensors (All Arduino)"),
    OUTPUT("Output & Actuators"),
    LOGIC("Logic Gates"),
    BREADBOARD("Breadboard")
}

enum class ComponentType(
    val wokwiType: String,
    val displayName: String,
    val category: ComponentCategory,
    val defaultWidth: Float,
    val defaultHeight: Float,
    val description: String
) {
    // Boards
    ARDUINO_UNO(
        "wokwi-arduino-uno",
        "Arduino Uno",
        ComponentCategory.BOARD,
        240f,
        172f,
        "ATmega328P microcontroller board with 14 digital I/O pins and 6 analog inputs."
    ),
    ARDUINO_NANO(
        "wokwi-arduino-nano",
        "Arduino Nano",
        ComponentCategory.BOARD,
        170f,
        78f,
        "Compact ATmega328P breadboard-friendly Arduino with 14 digital and 8 analog pins (A0–A7)."
    ),
    ARDUINO_MEGA(
        "wokwi-arduino-mega",
        "Arduino Mega 2560",
        ComponentCategory.BOARD,
        290f,
        180f,
        "ATmega2560 board with 54 digital I/O pins, 16 analog inputs (A0–A15), and 4 UARTs."
    ),
    ESP32_DEVKIT(
        "wokwi-esp32-devkit-v1",
        "ESP32 DevKit V1",
        ComponentCategory.BOARD,
        165f,
        215f,
        "Dual-core 32-bit Wi-Fi & BLE microcontroller with 30 GPIO pins."
    ),
    RASPBERRY_PI_PICO(
        "wokwi-pi-pico",
        "Raspberry Pi Pico",
        ComponentCategory.BOARD,
        142f,
        232f,
        "RP2040 dual-core ARM Cortex-M0+ board with 26 GPIO pins, 3 ADCs, and onboard GP25 LED."
    ),
    RASPBERRY_PI_4(
        "wokwi-raspberry-pi-4",
        "Raspberry Pi 4 Model B",
        ComponentCategory.BOARD,
        280f,
        186f,
        "Single-board computer with 40-pin GPIO header, USB 3.0, Ethernet, HDMI, and CSI Camera port."
    ),
    ESP32_CAM(
        "wokwi-esp32-cam",
        "ESP32-CAM (OV2640)",
        ComponentCategory.CAMERA,
        140f,
        185f,
        "ESP32 camera board with OV2640 2MP lens, microSD slot, and onboard flash LED."
    ),
    CAMERA_OV7670(
        "wokwi-camera-ov7670",
        "OV7670 Camera Module",
        ComponentCategory.CAMERA,
        106f,
        96f,
        "CMOS VGA camera sensor module for Arduino & ESP32 image capture projects."
    ),

    // Basic
    LED(
        "wokwi-led",
        "LED",
        ComponentCategory.BASIC,
        42f,
        62f,
        "Light-emitting diode. Anode (A) connects to signal/resistor, Cathode (C) to GND."
    ),
    RESISTOR(
        "wokwi-resistor",
        "Resistor",
        ComponentCategory.BASIC,
        68f,
        26f,
        "Limits current flowing through LEDs and pull-up/pull-down circuits."
    ),
    PUSHBUTTON(
        "wokwi-pushbutton",
        "Pushbutton",
        ComponentCategory.BASIC,
        54f,
        54f,
        "Momentary tactile switch. Connects left and right terminals when pressed."
    ),

    // Displays
    RGB_LED(
        "wokwi-rgb-led",
        "RGB LED",
        ComponentCategory.DISPLAY,
        54f,
        68f,
        "Common-cathode Red/Green/Blue LED for full-color mixing via PWM."
    ),
    NEOPIXEL_RING(
        "wokwi-neopixel-ring",
        "NeoPixel Ring (12 LED)",
        ComponentCategory.DISPLAY,
        96f,
        96f,
        "Addressable WS2812 RGB LED ring controlled via single DIN data pin."
    ),
    LCD_16X2(
        "wokwi-lcd1602",
        "LCD 16x2 (I2C)",
        ComponentCategory.DISPLAY,
        174f,
        84f,
        "16-column by 2-row character LCD connected over I2C (SDA/SCL)."
    ),
    LCD_20X4(
        "wokwi-lcd2004",
        "LCD 20x4 (I2C)",
        ComponentCategory.DISPLAY,
        198f,
        106f,
        "Large 20-column by 4-row I2C character LCD for multi-line telemetry."
    ),
    OLED_SSD1306(
        "wokwi-ssd1306",
        "SSD1306 OLED 128x64",
        ComponentCategory.DISPLAY,
        124f,
        104f,
        "128x64 monochrome I2C OLED display for crisp text and graphics."
    ),
    TFT_ILI9341(
        "wokwi-ili9341",
        "ILI9341 2.8\" TFT LCD",
        ComponentCategory.DISPLAY,
        142f,
        176f,
        "Full-color SPI TFT-LCD graphical display with bright backlight."
    ),
    NOKIA_5110(
        "wokwi-nokia-5110",
        "Nokia 5110 LCD",
        ComponentCategory.DISPLAY,
        118f,
        104f,
        "84x48 monochrome graphic SPI LCD with classic blue backlight."
    ),
    LED_DOT_MATRIX(
        "wokwi-max7219-matrix",
        "8x8 LED Dot Matrix (MAX7219)",
        ComponentCategory.DISPLAY,
        92f,
        92f,
        "8x8 red LED matrix driven over SPI (DIN, CS, CLK)."
    ),
    SEVEN_SEGMENT(
        "wokwi-7segment",
        "Seven Segment Display",
        ComponentCategory.DISPLAY,
        68f,
        92f,
        "7-segment numeric LED display driven by pins A..G and COM."
    ),
    FOUR_DIGIT_7SEG(
        "wokwi-tm1637-7segment",
        "4-Digit 7-Segment (TM1637)",
        ComponentCategory.DISPLAY,
        128f,
        64f,
        "4-digit multiplexed 7-segment clock/counter module (CLK, DIO)."
    ),
    LED_BAR_GRAPH(
        "wokwi-led-bar-graph",
        "LED Bar Graph",
        ComponentCategory.DISPLAY,
        118f,
        46f,
        "10-segment LED array for meters, levels, and progress indicators."
    ),

    // Input
    SLIDE_SWITCH(
        "wokwi-slide-switch",
        "Slide Switch",
        ComponentCategory.INPUT,
        52f,
        36f,
        "Maintained SPDT switch connecting common pin (2) to pin 1 or pin 3."
    ),
    DIP_SWITCH_8(
        "wokwi-dip-switch-8",
        "DIP Switch (8-Channel)",
        ComponentCategory.INPUT,
        116f,
        50f,
        "8-channel toggle switch bank for binary address or mode configuration."
    ),
    POTENTIOMETER(
        "wokwi-potentiometer",
        "Potentiometer",
        ComponentCategory.INPUT,
        64f,
        70f,
        "Rotary variable resistor outputting 0V to 5V analog signal on SIG."
    ),
    ANALOG_JOYSTICK(
        "wokwi-analog-joystick",
        "Analog Joystick (2-Axis)",
        ComponentCategory.INPUT,
        92f,
        92f,
        "Dual-axis analog thumbstick with X/Y potentiometers and push-select button."
    ),
    ROTARY_ENCODER(
        "wokwi-ky-040",
        "Rotary Encoder (KY-040)",
        ComponentCategory.INPUT,
        78f,
        78f,
        "360° incremental quadrature encoder with push button (CLK, DT, SW)."
    ),
    IR_RECEIVER(
        "wokwi-ir-receiver",
        "IR Receiver (VS1838B)",
        ComponentCategory.INPUT,
        64f,
        64f,
        "38kHz infrared remote receiver module outputting decoded pulses on DAT."
    ),
    TOUCH_TTP223(
        "wokwi-ttp223",
        "Capacitive Touch Sensor (TTP223)",
        ComponentCategory.INPUT,
        72f,
        56f,
        "Touch-sensitive pad outputting HIGH on SIG when touched."
    ),
    KEYPAD_4X4(
        "wokwi-membrane-keypad",
        "4x4 Matrix Keypad",
        ComponentCategory.INPUT,
        118f,
        136f,
        "16-button numeric & command keypad (0-9, A-D, *, #) for PIN locks & menus."
    ),

    // Sensors (All Arduino Sensors)
    LDR_SENSOR(
        "wokwi-photoresistor-sensor",
        "Photoresistor (LDR) Sensor",
        ComponentCategory.SENSOR,
        96f,
        52f,
        "Light-dependent resistor module. AO outputs analog voltage based on lux."
    ),
    MQ2_GAS(
        "wokwi-gas-sensor",
        "MQ2 Gas & Smoke Sensor",
        ComponentCategory.SENSOR,
        96f,
        56f,
        "Detects smoke, LPG, methane, and combustible gas concentration via AOUT/DOUT."
    ),
    NTC_TEMP(
        "wokwi-ntc-temperature-sensor",
        "Analog Temperature Sensor (NTC)",
        ComponentCategory.SENSOR,
        88f,
        48f,
        "Thermistor module whose analog output varies with temperature."
    ),
    DHT22(
        "wokwi-dht22",
        "DHT22 Temp & Humidity",
        ComponentCategory.SENSOR,
        64f,
        82f,
        "Digital temperature (-40..80°C) and relative humidity (0..100%) sensor."
    ),
    DS18B20_TEMP(
        "wokwi-ds18b20",
        "DS18B20 Temperature Sensor",
        ComponentCategory.SENSOR,
        64f,
        68f,
        "1-Wire precision digital thermometer (-55°C to +125°C)."
    ),
    ULTRASONIC_HCSR04(
        "wokwi-hc-sr04",
        "HC-SR04 Ultrasonic Sensor",
        ComponentCategory.SENSOR,
        126f,
        64f,
        "Measures distance (2cm–400cm) using TRIG and ECHO sonar pulses."
    ),
    PIR_MOTION(
        "wokwi-pir-motion-sensor",
        "PIR Motion Sensor",
        ComponentCategory.SENSOR,
        76f,
        76f,
        "Passive infrared sensor outputting HIGH on OUT when motion is detected."
    ),
    SOIL_MOISTURE(
        "wokwi-soil-moisture",
        "Soil Moisture Sensor",
        ComponentCategory.SENSOR,
        104f,
        56f,
        "Measures soil water content via analog AOUT and threshold digital DOUT."
    ),
    RAIN_SENSOR(
        "wokwi-rain-sensor",
        "Rain / Water Level Sensor",
        ComponentCategory.SENSOR,
        106f,
        64f,
        "Detects raindrops or water depth on conductive traces (AO / DO)."
    ),
    SOUND_SENSOR(
        "wokwi-sound-sensor",
        "Microphone Sound Sensor",
        ComponentCategory.SENSOR,
        96f,
        54f,
        "KY-038 acoustic sensor detecting claps & ambient noise (AO / DO)."
    ),
    FLAME_SENSOR(
        "wokwi-flame-sensor",
        "IR Flame / Fire Sensor",
        ComponentCategory.SENSOR,
        96f,
        54f,
        "Detects infrared flame wavelengths (760–1100nm) via AO and DO."
    ),
    IR_OBSTACLE(
        "wokwi-ir-obstacle",
        "IR Obstacle Avoidance Sensor",
        ComponentCategory.SENSOR,
        96f,
        52f,
        "Active infrared proximity detector outputting LOW/HIGH when object is near."
    ),
    HALL_MAGNETIC(
        "wokwi-hall-sensor",
        "Hall Effect Magnetic Sensor",
        ComponentCategory.SENSOR,
        88f,
        48f,
        "Detects magnetic field presence near the sensor face (AO / DO)."
    ),
    VIBRATION_SW420(
        "wokwi-vibration-sensor",
        "SW-420 Vibration Sensor",
        ComponentCategory.SENSOR,
        92f,
        48f,
        "Outputs digital HIGH pulses when shock, tilt, or vibration occurs."
    ),
    MPU6050_IMU(
        "wokwi-mpu6050",
        "MPU6050 Accelerometer + Gyro",
        ComponentCategory.SENSOR,
        86f,
        66f,
        "6-axis I2C IMU measuring 3-axis acceleration and angular velocity."
    ),
    BMP180_PRESSURE(
        "wokwi-bmp180",
        "BMP180 Barometric Pressure",
        ComponentCategory.SENSOR,
        78f,
        62f,
        "I2C barometric pressure, altitude, and temperature sensor."
    ),
    AIR_PRESSURE_MPS20N(
        "wokwi-air-pressure-sensor",
        "Air Pressure & Flow Sensor",
        ComponentCategory.SENSOR,
        106f,
        72f,
        "Pneumatic air pressure transducer (0–400 kPa / PSI) with air-leak detection & sound."
    ),
    MFRC522_RFID(
        "wokwi-mfrc522",
        "MFRC522 RFID Reader",
        ComponentCategory.SENSOR,
        96f,
        118f,
        "13.56MHz SPI RFID tag & smartcard reader/writer."
    ),
    DS1307_RTC(
        "wokwi-ds1307",
        "DS1307 Real-Time Clock",
        ComponentCategory.SENSOR,
        78f,
        72f,
        "Battery-backed I2C Real-Time Clock keeping hours, minutes, seconds, date."
    ),
    HX711_LOAD_CELL(
        "wokwi-hx711",
        "HX711 Load Cell Weight Sensor",
        ComponentCategory.SENSOR,
        100f,
        66f,
        "24-bit ADC amplifier for strain gauge weight scales (DT, SCK)."
    ),
    COLOR_TCS3200(
        "wokwi-tcs3200",
        "TCS3200 RGB Color Sensor",
        ComponentCategory.SENSOR,
        86f,
        82f,
        "Programmable color light-to-frequency sensor detecting Red/Green/Blue."
    ),

    // Output
    BUZZER(
        "wokwi-buzzer",
        "Buzzer",
        ComponentCategory.OUTPUT,
        60f,
        60f,
        "Piezo speaker producing tones when driven by digital HIGH or tone()."
    ),
    SERVO(
        "wokwi-servo",
        "Servo Motor",
        ComponentCategory.OUTPUT,
        94f,
        68f,
        "SG90 micro servo rotating smoothly between 0° and 180° via PWM."
    ),
    STEPPER_28BYJ48(
        "wokwi-stepper-motor",
        "Stepper Motor + ULN2003",
        ComponentCategory.OUTPUT,
        136f,
        94f,
        "28BYJ-48 unipolar stepper motor with ULN2003 driver (2048 steps/rev)."
    ),
    RELAY_MODULE(
        "wokwi-relay-module",
        "5V Relay Module",
        ComponentCategory.OUTPUT,
        94f,
        66f,
        "Electromechanical switch controlled by Arduino IN pin for high-power loads."
    ),
    DC_MOTOR_L298N(
        "wokwi-dc-motor-l298n",
        "DC Motor + L298N Driver",
        ComponentCategory.OUTPUT,
        136f,
        88f,
        "Dual H-bridge DC gear motor driver with forward/reverse rotation (IN1, IN2, ENA, OUT1, OUT2)."
    ),
    DC_TT_MOTOR(
        "wokwi-tt-dc-motor",
        "TT Gear DC Motor + Wheel",
        ComponentCategory.OUTPUT,
        118f,
        74f,
        "Yellow TT gearbox DC motor with rubber tire wheel driven by L298N or PWM."
    ),
    CAR_CHASSIS_4WD(
        "wokwi-car-chassis-4wd",
        "4WD Smart Car Chassis",
        ComponentCategory.OUTPUT,
        156f,
        108f,
        "4-wheel robot car base with left/right motor inputs and steering control for 3D Test Arena."
    ),
    HELI_BLDC_ROTOR(
        "wokwi-heli-rotor-esc",
        "Helicopter Rotor + ESC",
        ComponentCategory.OUTPUT,
        138f,
        114f,
        "Brushless main rotor & ESC throttle controller for 3D Helicopter Test Arena."
    ),
    QUAD_DRONE_FC(
        "wokwi-quad-drone-fc",
        "Quadcopter Drone 4-ESC Frame",
        ComponentCategory.OUTPUT,
        146f,
        116f,
        "X-frame quadcopter flight controller with 4 brushless ESC motor channels (M1..M4)."
    ),

    // Logic Gates
    LOGIC_AND(
        "wokwi-gate-and-2",
        "AND Gate (2-Input)",
        ComponentCategory.LOGIC,
        78f,
        46f,
        "Outputs HIGH on Y only when both inputs A and B are HIGH."
    ),
    LOGIC_OR(
        "wokwi-gate-or-2",
        "OR Gate (2-Input)",
        ComponentCategory.LOGIC,
        78f,
        46f,
        "Outputs HIGH on Y when either input A or B is HIGH."
    ),
    LOGIC_NOT(
        "wokwi-gate-not",
        "NOT Gate (Inverter)",
        ComponentCategory.LOGIC,
        72f,
        42f,
        "Inverts digital input IN to opposite logic state on OUT."
    ),

    // Power & Batteries
    BATTERY_3V(
        "wokwi-battery-3v",
        "3V Coin Battery (CR2032)",
        ComponentCategory.POWER,
        74f,
        74f,
        "3V lithium coin cell battery holder with + and - terminals."
    ),
    BATTERY_5V(
        "wokwi-battery-5v",
        "5V Battery Pack",
        ComponentCategory.POWER,
        96f,
        68f,
        "5V regulated DC battery power pack for Arduino, sensors, and LEDs."
    ),
    BATTERY_9V(
        "wokwi-battery-9v",
        "9V Battery",
        ComponentCategory.POWER,
        72f,
        102f,
        "9V rectangular battery for Arduino VIN / barrel jack and DC circuits."
    ),
    BATTERY_12V(
        "wokwi-battery-12v",
        "12V Battery Pack",
        ComponentCategory.POWER,
        110f,
        84f,
        "12V high-capacity DC battery for motors, relays, LED strips, and VIN."
    ),

    // Breadboard
    BREADBOARD(
        "wokwi-breadboard-half",
        "Half Breadboard",
        ComponentCategory.BREADBOARD,
        240f,
        126f,
        "Solderless prototyping board with horizontal power rails and 5-hole terminal strips."
    );

    companion object {
        fun fromWokwiType(type: String): ComponentType? =
            entries.find { it.wokwiType.equals(type, ignoreCase = true) }
    }
}

data class PinSpec(
    val id: String,
    val label: String,
    val relX: Float, // 0f..1f within component width
    val relY: Float  // 0f..1f within component height
)

data class CircuitComponent(
    val id: String,
    val type: ComponentType,
    val x: Float,
    val y: Float,
    val rotation: Int = 0, // 0, 90, 180, 270
    val attrs: Map<String, String> = emptyMap()
) {
    fun getPins(): List<PinSpec> = ComponentPinCatalog.pinsFor(type)

    fun pinWorldPos(pinId: String): Pair<Float, Float> {
        val pin = getPins().find { it.id == pinId } ?: return Pair(x + type.defaultWidth / 2f, y + type.defaultHeight / 2f)
        val w = type.defaultWidth
        val h = type.defaultHeight
        val cx = w / 2f
        val cy = h / 2f
        val lx = pin.relX * w - cx
        val ly = pin.relY * h - cy
        val (rx, ry) = when (((rotation % 360) + 360) % 360) {
            90 -> Pair(-ly, lx)
            180 -> Pair(-lx, -ly)
            270 -> Pair(ly, -lx)
            else -> Pair(lx, ly)
        }
        return Pair(x + cx + rx, y + cy + ry)
    }
}

data class WireConnection(
    val id: String,
    val fromPartId: String,
    val fromPin: String,
    val toPartId: String,
    val toPin: String,
    val colorName: String = "green"
)

data class CircuitDiagram(
    val parts: List<CircuitComponent> = emptyList(),
    val wires: List<WireConnection> = emptyList()
)

object ComponentPinCatalog {
    private val unoPins: List<PinSpec> = buildList {
        val topPins = listOf(
            "GND.1" to 0.38f, "13" to 0.42f, "12" to 0.46f, "11" to 0.50f,
            "10" to 0.54f, "9" to 0.58f, "8" to 0.62f,
            "7" to 0.68f, "6" to 0.72f, "5" to 0.76f, "4" to 0.80f,
            "3" to 0.84f, "2" to 0.88f, "1" to 0.92f, "0" to 0.96f
        )
        topPins.forEach { (id, rx) ->
            val lbl = when (id) {
                "11", "10", "9", "6", "5", "3" -> "~$id"
                "1" -> "TX→1"
                "0" -> "RX←0"
                else -> id.substringBefore('.')
            }
            add(PinSpec(id, lbl, rx, 0.06f))
        }
        val botPower = listOf(
            "RESET" to 0.38f, "3.3V" to 0.43f, "5V" to 0.48f,
            "GND.2" to 0.53f, "GND.3" to 0.57f, "VIN" to 0.62f
        )
        botPower.forEach { (id, rx) -> add(PinSpec(id, id.substringBefore('.'), rx, 0.94f)) }
        val analog = listOf(
            "A0" to 0.71f, "A1" to 0.76f, "A2" to 0.81f,
            "A3" to 0.86f, "A4" to 0.91f, "A5" to 0.96f
        )
        analog.forEach { (id, rx) -> add(PinSpec(id, id, rx, 0.94f)) }
    }

    private val nanoPins: List<PinSpec> = buildList {
        val top = listOf("12", "11", "10", "9", "8", "7", "6", "5", "4", "3", "2", "GND.1", "RESET", "0", "1")
        top.forEachIndexed { idx, id ->
            add(PinSpec(id, id.substringBefore('.'), 0.14f + idx * 0.056f, 0.08f))
        }
        val bot = listOf("13", "3.3V", "REF", "A0", "A1", "A2", "A3", "A4", "A5", "A6", "A7", "5V", "RESET.2", "GND.2", "VIN")
        bot.forEachIndexed { idx, id ->
            add(PinSpec(id, id.substringBefore('.'), 0.14f + idx * 0.056f, 0.92f))
        }
    }

    private val megaPins: List<PinSpec> = buildList {
        val top = listOf(
            "GND.1" to 0.30f, "13" to 0.34f, "12" to 0.38f, "11" to 0.42f, "10" to 0.46f,
            "9" to 0.50f, "8" to 0.54f, "7" to 0.58f, "6" to 0.62f, "5" to 0.66f,
            "4" to 0.70f, "3" to 0.74f, "2" to 0.78f, "1" to 0.82f, "0" to 0.86f,
            "20" to 0.91f, "21" to 0.95f
        )
        top.forEach { (id, rx) -> add(PinSpec(id, id.substringBefore('.'), rx, 0.06f)) }
        val bot = listOf(
            "3.3V" to 0.30f, "5V" to 0.34f, "GND.2" to 0.38f, "GND.3" to 0.42f, "VIN" to 0.46f,
            "A0" to 0.52f, "A1" to 0.56f, "A2" to 0.60f, "A3" to 0.64f, "A4" to 0.68f,
            "A5" to 0.72f, "A6" to 0.76f, "A7" to 0.80f, "22" to 0.86f, "23" to 0.90f, "24" to 0.94f
        )
        bot.forEach { (id, rx) -> add(PinSpec(id, id.substringBefore('.'), rx, 0.94f)) }
    }

    private val esp32Pins: List<PinSpec> = buildList {
        val left = listOf(
            "3V3", "EN", "VP", "VN", "34", "35", "32", "33",
            "25", "26", "27", "14", "12", "GND.1", "13"
        )
        left.forEachIndexed { idx, id ->
            add(PinSpec(id, id.substringBefore('.'), 0.08f, 0.14f + idx * 0.056f))
        }
        val right = listOf(
            "VIN", "GND.2", "23", "22", "TX0", "RX0", "21", "19",
            "18", "5", "17", "16", "4", "2", "15"
        )
        right.forEachIndexed { idx, id ->
            add(PinSpec(id, id.substringBefore('.'), 0.92f, 0.14f + idx * 0.056f))
        }
    }

    private val esp32CamPins: List<PinSpec> = buildList {
        val left = listOf("5V", "GND.1", "12", "13", "15", "14", "2", "4")
        left.forEachIndexed { idx, id ->
            add(PinSpec(id, id.substringBefore('.'), 0.08f, 0.22f + idx * 0.09f))
        }
        val right = listOf("3V3", "16", "0", "GND.2", "U0R", "U0T", "VCC", "GND.3")
        right.forEachIndexed { idx, id ->
            add(PinSpec(id, id.substringBefore('.'), 0.92f, 0.22f + idx * 0.09f))
        }
    }

    private val picoPins: List<PinSpec> = buildList {
        val left = listOf(
            "0", "1", "GND.1", "2", "3", "4", "5", "GND.2", "6", "7",
            "8", "9", "GND.3", "10", "11", "12", "13", "GND.4", "14", "15"
        )
        left.forEachIndexed { idx, id ->
            val lbl = if (id.startsWith("GND")) "GND" else "GP$id"
            add(PinSpec(id, lbl, 0.08f, 0.14f + idx * 0.042f))
        }
        val right = listOf(
            "VBUS", "VSYS", "GND.5", "3V3_EN", "3V3", "ADC_VREF", "28", "GND.6", "27", "26",
            "RUN", "22", "GND.7", "21", "20", "19", "18", "GND.8", "17", "16"
        )
        right.forEachIndexed { idx, id ->
            val lbl = when {
                id.startsWith("GND") -> "GND"
                id.all { it.isDigit() } -> "GP$id"
                else -> id
            }
            add(PinSpec(id, lbl, 0.92f, 0.14f + idx * 0.042f))
        }
    }

    private val pi4Pins: List<PinSpec> = buildList {
        // 40-pin GPIO header along top edge (2 rows of 20)
        val topRow = listOf(
            "5V.1", "5V.2", "GND.1", "14", "15", "18", "GND.2", "23", "24", "GND.3",
            "25", "8", "7", "1", "GND.4", "12", "GND.5", "16", "20", "21"
        )
        val botRow = listOf(
            "3.3V.1", "2", "3", "4", "GND.6", "17", "27", "22", "3.3V.2", "10",
            "9", "11", "GND.7", "0", "5", "6", "13", "19", "26", "GND.8"
        )
        topRow.forEachIndexed { idx, id ->
            val lbl = when {
                id.startsWith("5V") -> "5V"
                id.startsWith("GND") -> "GND"
                else -> "GP$id"
            }
            add(PinSpec(id, lbl, 0.12f + idx * 0.039f, 0.06f))
        }
        botRow.forEachIndexed { idx, id ->
            val lbl = when {
                id.startsWith("3.3V") -> "3V3"
                id.startsWith("GND") -> "GND"
                else -> "GP$id"
            }
            add(PinSpec(id, lbl, 0.12f + idx * 0.039f, 0.14f))
        }
    }

    fun pinsFor(type: ComponentType): List<PinSpec> = when (type) {
        ComponentType.ARDUINO_UNO -> unoPins
        ComponentType.ARDUINO_NANO -> nanoPins
        ComponentType.ARDUINO_MEGA -> megaPins
        ComponentType.ESP32_DEVKIT -> esp32Pins
        ComponentType.RASPBERRY_PI_PICO -> picoPins
        ComponentType.RASPBERRY_PI_4 -> pi4Pins
        ComponentType.ESP32_CAM -> esp32CamPins
        ComponentType.CAMERA_OV7670 -> listOf(
            PinSpec("VCC", "3V3", 0.15f, 0.92f),
            PinSpec("GND", "GND", 0.30f, 0.92f),
            PinSpec("SIOC", "SCL", 0.45f, 0.92f),
            PinSpec("SIOD", "SDA", 0.60f, 0.92f),
            PinSpec("VSYNC", "VS", 0.75f, 0.92f),
            PinSpec("PCLK", "CLK", 0.90f, 0.92f)
        )
        ComponentType.LED -> listOf(
            PinSpec("C", "C (-)", 0.35f, 0.92f),
            PinSpec("A", "A (+)", 0.65f, 0.92f)
        )
        ComponentType.RGB_LED -> listOf(
            PinSpec("R", "R", 0.20f, 0.92f),
            PinSpec("COM", "GND", 0.40f, 0.92f),
            PinSpec("G", "G", 0.60f, 0.92f),
            PinSpec("B", "B", 0.80f, 0.92f)
        )
        ComponentType.NEOPIXEL_RING -> listOf(
            PinSpec("VCC", "5V", 0.25f, 0.94f),
            PinSpec("DIN", "DIN", 0.50f, 0.94f),
            PinSpec("GND", "GND", 0.75f, 0.94f)
        )
        ComponentType.RESISTOR -> listOf(
            PinSpec("1", "1", 0.05f, 0.50f),
            PinSpec("2", "2", 0.95f, 0.50f)
        )
        ComponentType.PUSHBUTTON -> listOf(
            PinSpec("1.l", "1", 0.12f, 0.15f),
            PinSpec("1.r", "1", 0.88f, 0.15f),
            PinSpec("2.l", "2", 0.12f, 0.85f),
            PinSpec("2.r", "2", 0.88f, 0.85f)
        )
        ComponentType.SLIDE_SWITCH -> listOf(
            PinSpec("1", "1", 0.20f, 0.88f),
            PinSpec("2", "COM", 0.50f, 0.88f),
            PinSpec("3", "3", 0.80f, 0.88f)
        )
        ComponentType.DIP_SWITCH_8 -> buildList {
            for (i in 1..8) {
                val rx = 0.10f + (i - 1) * 0.114f
                add(PinSpec("A$i", "$i", rx, 0.10f))
                add(PinSpec("B$i", "B$i", rx, 0.90f))
            }
        }
        ComponentType.POTENTIOMETER -> listOf(
            PinSpec("GND", "GND", 0.22f, 0.92f),
            PinSpec("SIG", "SIG", 0.50f, 0.92f),
            PinSpec("VCC", "VCC", 0.78f, 0.92f)
        )
        ComponentType.ANALOG_JOYSTICK -> listOf(
            PinSpec("VCC", "5V", 0.14f, 0.92f),
            PinSpec("GND", "GND", 0.32f, 0.92f),
            PinSpec("VERT", "VRy", 0.50f, 0.92f),
            PinSpec("HORZ", "VRx", 0.68f, 0.92f),
            PinSpec("SEL", "SW", 0.86f, 0.92f)
        )
        ComponentType.ROTARY_ENCODER -> listOf(
            PinSpec("CLK", "CLK", 0.16f, 0.92f),
            PinSpec("DT", "DT", 0.33f, 0.92f),
            PinSpec("SW", "SW", 0.50f, 0.92f),
            PinSpec("VCC", "+", 0.67f, 0.92f),
            PinSpec("GND", "GND", 0.84f, 0.92f)
        )
        ComponentType.IR_RECEIVER -> listOf(
            PinSpec("DAT", "OUT", 0.25f, 0.92f),
            PinSpec("GND", "GND", 0.50f, 0.92f),
            PinSpec("VCC", "VCC", 0.75f, 0.92f)
        )
        ComponentType.TOUCH_TTP223 -> listOf(
            PinSpec("VCC", "VCC", 0.25f, 0.92f),
            PinSpec("SIG", "IO", 0.50f, 0.92f),
            PinSpec("GND", "GND", 0.75f, 0.92f)
        )
        ComponentType.KEYPAD_4X4 -> listOf(
            PinSpec("R1", "R1", 0.14f, 0.94f),
            PinSpec("R2", "R2", 0.25f, 0.94f),
            PinSpec("R3", "R3", 0.36f, 0.94f),
            PinSpec("R4", "R4", 0.47f, 0.94f),
            PinSpec("C1", "C1", 0.58f, 0.94f),
            PinSpec("C2", "C2", 0.69f, 0.94f),
            PinSpec("C3", "C3", 0.80f, 0.94f),
            PinSpec("C4", "C4", 0.90f, 0.94f)
        )
        ComponentType.LDR_SENSOR, ComponentType.SOIL_MOISTURE, ComponentType.RAIN_SENSOR,
        ComponentType.SOUND_SENSOR, ComponentType.FLAME_SENSOR -> listOf(
            PinSpec("VCC", "VCC", 0.92f, 0.20f),
            PinSpec("GND", "GND", 0.92f, 0.42f),
            PinSpec("DO", "DO", 0.92f, 0.64f),
            PinSpec("AO", "AO", 0.92f, 0.86f)
        )
        ComponentType.MQ2_GAS -> listOf(
            PinSpec("VCC", "VCC", 0.92f, 0.20f),
            PinSpec("GND", "GND", 0.92f, 0.42f),
            PinSpec("DOUT", "DO", 0.92f, 0.64f),
            PinSpec("AOUT", "AO", 0.92f, 0.86f)
        )
        ComponentType.NTC_TEMP -> listOf(
            PinSpec("VCC", "VCC", 0.92f, 0.25f),
            PinSpec("GND", "GND", 0.92f, 0.52f),
            PinSpec("OUT", "OUT", 0.92f, 0.80f)
        )
        ComponentType.IR_OBSTACLE, ComponentType.HALL_MAGNETIC, ComponentType.VIBRATION_SW420 -> listOf(
            PinSpec("VCC", "VCC", 0.92f, 0.25f),
            PinSpec("GND", "GND", 0.92f, 0.52f),
            PinSpec("OUT", "OUT", 0.92f, 0.80f)
        )
        ComponentType.DHT22 -> listOf(
            PinSpec("VCC", "VCC", 0.20f, 0.92f),
            PinSpec("SDA", "DATA", 0.45f, 0.92f),
            PinSpec("NC", "NC", 0.65f, 0.92f),
            PinSpec("GND", "GND", 0.85f, 0.92f)
        )
        ComponentType.DS18B20_TEMP -> listOf(
            PinSpec("GND", "GND", 0.25f, 0.92f),
            PinSpec("DQ", "DQ", 0.50f, 0.92f),
            PinSpec("VCC", "VCC", 0.75f, 0.92f)
        )
        ComponentType.ULTRASONIC_HCSR04 -> listOf(
            PinSpec("VCC", "VCC", 0.26f, 0.92f),
            PinSpec("TRIG", "TRIG", 0.42f, 0.92f),
            PinSpec("ECHO", "ECHO", 0.58f, 0.92f),
            PinSpec("GND", "GND", 0.74f, 0.92f)
        )
        ComponentType.PIR_MOTION -> listOf(
            PinSpec("VCC", "VCC", 0.25f, 0.92f),
            PinSpec("OUT", "OUT", 0.50f, 0.92f),
            PinSpec("GND", "GND", 0.75f, 0.92f)
        )
        ComponentType.MPU6050_IMU, ComponentType.BMP180_PRESSURE, ComponentType.DS1307_RTC -> listOf(
            PinSpec("VCC", "VCC", 0.20f, 0.92f),
            PinSpec("GND", "GND", 0.40f, 0.92f),
            PinSpec("SCL", "SCL", 0.60f, 0.92f),
            PinSpec("SDA", "SDA", 0.80f, 0.92f)
        )
        ComponentType.AIR_PRESSURE_MPS20N -> listOf(
            PinSpec("VCC", "VCC", 0.92f, 0.20f),
            PinSpec("GND", "GND", 0.92f, 0.42f),
            PinSpec("DO", "DO", 0.92f, 0.64f),
            PinSpec("OUT", "OUT", 0.92f, 0.86f)
        )
        ComponentType.MFRC522_RFID -> listOf(
            PinSpec("SDA", "SDA", 0.14f, 0.92f),
            PinSpec("SCK", "SCK", 0.30f, 0.92f),
            PinSpec("MOSI", "MOSI", 0.46f, 0.92f),
            PinSpec("MISO", "MISO", 0.62f, 0.92f),
            PinSpec("GND", "GND", 0.78f, 0.92f),
            PinSpec("VCC", "3.3V", 0.92f, 0.92f)
        )
        ComponentType.HX711_LOAD_CELL -> listOf(
            PinSpec("VCC", "VCC", 0.20f, 0.92f),
            PinSpec("SCK", "SCK", 0.40f, 0.92f),
            PinSpec("DT", "DT", 0.60f, 0.92f),
            PinSpec("GND", "GND", 0.80f, 0.92f)
        )
        ComponentType.COLOR_TCS3200 -> listOf(
            PinSpec("VCC", "VCC", 0.18f, 0.92f),
            PinSpec("GND", "GND", 0.38f, 0.92f),
            PinSpec("OUT", "OUT", 0.58f, 0.92f),
            PinSpec("S2", "S2", 0.74f, 0.92f),
            PinSpec("S3", "S3", 0.88f, 0.92f)
        )
        ComponentType.BUZZER -> listOf(
            PinSpec("1", "-", 0.35f, 0.92f),
            PinSpec("2", "+", 0.65f, 0.92f)
        )
        ComponentType.SERVO -> listOf(
            PinSpec("GND", "GND", 0.10f, 0.82f),
            PinSpec("V+", "V+", 0.10f, 0.55f),
            PinSpec("PWM", "PWM", 0.10f, 0.28f)
        )
        ComponentType.STEPPER_28BYJ48 -> listOf(
            PinSpec("IN1", "IN1", 0.06f, 0.25f),
            PinSpec("IN2", "IN2", 0.06f, 0.42f),
            PinSpec("IN3", "IN3", 0.06f, 0.59f),
            PinSpec("IN4", "IN4", 0.06f, 0.76f),
            PinSpec("VCC", "5V", 0.25f, 0.92f),
            PinSpec("GND", "GND", 0.40f, 0.92f)
        )
        ComponentType.RELAY_MODULE -> listOf(
            PinSpec("VCC", "VCC", 0.08f, 0.28f),
            PinSpec("GND", "GND", 0.08f, 0.52f),
            PinSpec("IN", "IN", 0.08f, 0.76f)
        )
        ComponentType.DC_MOTOR_L298N -> listOf(
            PinSpec("IN1", "IN1", 0.06f, 0.20f),
            PinSpec("IN2", "IN2", 0.06f, 0.42f),
            PinSpec("ENA", "ENA", 0.06f, 0.64f),
            PinSpec("VCC", "12V", 0.18f, 0.92f),
            PinSpec("GND", "GND", 0.34f, 0.92f),
            PinSpec("OUT1", "OUT1", 0.48f, 0.24f),
            PinSpec("OUT2", "OUT2", 0.48f, 0.72f)
        )
        ComponentType.DC_TT_MOTOR -> listOf(
            PinSpec("M+", "M+", 0.08f, 0.35f),
            PinSpec("M-", "M-", 0.08f, 0.68f)
        )
        ComponentType.CAR_CHASSIS_4WD -> listOf(
            PinSpec("VCC", "VCC", 0.12f, 0.92f),
            PinSpec("GND", "GND", 0.30f, 0.92f),
            PinSpec("LEFT", "L_M", 0.50f, 0.92f),
            PinSpec("RIGHT", "R_M", 0.70f, 0.92f),
            PinSpec("STEER", "STR", 0.88f, 0.92f)
        )
        ComponentType.HELI_BLDC_ROTOR -> listOf(
            PinSpec("VCC", "VCC", 0.16f, 0.92f),
            PinSpec("GND", "GND", 0.38f, 0.92f),
            PinSpec("PWM", "PWM", 0.62f, 0.92f),
            PinSpec("DIR", "DIR", 0.84f, 0.92f)
        )
        ComponentType.QUAD_DRONE_FC -> listOf(
            PinSpec("VCC", "VCC", 0.12f, 0.92f),
            PinSpec("GND", "GND", 0.28f, 0.92f),
            PinSpec("M1", "M1", 0.44f, 0.92f),
            PinSpec("M2", "M2", 0.60f, 0.92f),
            PinSpec("M3", "M3", 0.76f, 0.92f),
            PinSpec("M4", "M4", 0.90f, 0.92f)
        )
        ComponentType.LOGIC_AND, ComponentType.LOGIC_OR -> listOf(
            PinSpec("A", "A", 0.08f, 0.30f),
            PinSpec("B", "B", 0.08f, 0.70f),
            PinSpec("Y", "Y", 0.92f, 0.50f)
        )
        ComponentType.LOGIC_NOT -> listOf(
            PinSpec("IN", "IN", 0.08f, 0.50f),
            PinSpec("OUT", "OUT", 0.92f, 0.50f)
        )
        ComponentType.LCD_16X2, ComponentType.LCD_20X4 -> listOf(
            PinSpec("GND", "GND", 0.06f, 0.25f),
            PinSpec("VCC", "VCC", 0.06f, 0.44f),
            PinSpec("SDA", "SDA", 0.06f, 0.63f),
            PinSpec("SCL", "SCL", 0.06f, 0.82f)
        )
        ComponentType.OLED_SSD1306 -> listOf(
            PinSpec("GND", "GND", 0.26f, 0.08f),
            PinSpec("VCC", "VCC", 0.42f, 0.08f),
            PinSpec("SCL", "SCL", 0.58f, 0.08f),
            PinSpec("SDA", "SDA", 0.74f, 0.08f)
        )
        ComponentType.TFT_ILI9341 -> listOf(
            PinSpec("VCC", "VCC", 0.14f, 0.94f),
            PinSpec("GND", "GND", 0.28f, 0.94f),
            PinSpec("CS", "CS", 0.42f, 0.94f),
            PinSpec("DC", "DC", 0.56f, 0.94f),
            PinSpec("MOSI", "MOSI", 0.72f, 0.94f),
            PinSpec("SCK", "SCK", 0.86f, 0.94f)
        )
        ComponentType.NOKIA_5110 -> listOf(
            PinSpec("RST", "RST", 0.14f, 0.94f),
            PinSpec("CE", "CE", 0.28f, 0.94f),
            PinSpec("DC", "DC", 0.42f, 0.94f),
            PinSpec("DIN", "DIN", 0.56f, 0.94f),
            PinSpec("CLK", "CLK", 0.70f, 0.94f),
            PinSpec("VCC", "VCC", 0.84f, 0.94f)
        )
        ComponentType.LED_DOT_MATRIX -> listOf(
            PinSpec("VCC", "VCC", 0.20f, 0.94f),
            PinSpec("GND", "GND", 0.36f, 0.94f),
            PinSpec("DIN", "DIN", 0.52f, 0.94f),
            PinSpec("CS", "CS", 0.68f, 0.94f),
            PinSpec("CLK", "CLK", 0.84f, 0.94f)
        )
        ComponentType.SEVEN_SEGMENT -> listOf(
            PinSpec("A", "A", 0.20f, 0.06f),
            PinSpec("B", "B", 0.40f, 0.06f),
            PinSpec("F", "F", 0.60f, 0.06f),
            PinSpec("G", "G", 0.80f, 0.06f),
            PinSpec("E", "E", 0.20f, 0.94f),
            PinSpec("D", "D", 0.40f, 0.94f),
            PinSpec("C", "C", 0.60f, 0.94f),
            PinSpec("COM", "COM", 0.80f, 0.94f)
        )
        ComponentType.FOUR_DIGIT_7SEG -> listOf(
            PinSpec("CLK", "CLK", 0.22f, 0.92f),
            PinSpec("DIO", "DIO", 0.42f, 0.92f),
            PinSpec("VCC", "VCC", 0.62f, 0.92f),
            PinSpec("GND", "GND", 0.82f, 0.92f)
        )
        ComponentType.LED_BAR_GRAPH -> buildList {
            for (i in 1..10) {
                val rx = 0.08f + (i - 1) * 0.093f
                add(PinSpec("A$i", "A$i", rx, 0.10f))
                add(PinSpec("C$i", "C$i", rx, 0.90f))
            }
        }
        ComponentType.BATTERY_3V -> listOf(
            PinSpec("VCC", "+3V", 0.30f, 0.92f),
            PinSpec("GND", "-", 0.70f, 0.92f)
        )
        ComponentType.BATTERY_5V -> listOf(
            PinSpec("VCC", "+5V", 0.30f, 0.92f),
            PinSpec("GND", "-", 0.70f, 0.92f)
        )
        ComponentType.BATTERY_9V -> listOf(
            PinSpec("VCC", "+9V", 0.32f, 0.08f),
            PinSpec("GND", "-", 0.68f, 0.08f)
        )
        ComponentType.BATTERY_12V -> listOf(
            PinSpec("VCC", "+12V", 0.25f, 0.12f),
            PinSpec("GND", "-", 0.75f, 0.12f)
        )
        ComponentType.BREADBOARD -> buildList {
            for (c in 1..10) {
                val rx = 0.08f + (c - 1) * 0.092f
                add(PinSpec("tp.$c", "+", rx, 0.11f))
                add(PinSpec("tn.$c", "-", rx, 0.19f))
                add(PinSpec("b.$c", "B$c", rx, 0.36f))
                add(PinSpec("e.$c", "E$c", rx, 0.44f))
                add(PinSpec("f.$c", "F$c", rx, 0.58f))
                add(PinSpec("j.$c", "J$c", rx, 0.66f))
                add(PinSpec("bp.$c", "+", rx, 0.81f))
                add(PinSpec("bn.$c", "-", rx, 0.89f))
            }
        }
    }
}

/**
 * Lightweight pure-Kotlin JSON codec for Wokwi-compatible diagram.json.
 */
object DiagramJsonCodec {
    fun encode(diagram: CircuitDiagram): String {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"version\": 1,")
        sb.appendLine("  \"author\": \"Arduino Lab Offline\",")
        sb.appendLine("  \"parts\": [")
        diagram.parts.forEachIndexed { idx, part ->
            val attrsJson = if (part.attrs.isEmpty()) "{}" else {
                part.attrs.entries.joinToString(", ", "{ ", " }") { (k, v) ->
                    "\"${escape(k)}\": \"${escape(v)}\""
                }
            }
            val comma = if (idx < diagram.parts.lastIndex) "," else ""
            sb.appendLine(
                "    { \"type\": \"${part.type.wokwiType}\", \"id\": \"${escape(part.id)}\", " +
                    "\"top\": ${part.y.toInt()}, \"left\": ${part.x.toInt()}, " +
                    "\"rotate\": ${part.rotation}, \"attrs\": $attrsJson }$comma"
            )
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"connections\": [")
        diagram.wires.forEachIndexed { idx, w ->
            val comma = if (idx < diagram.wires.lastIndex) "," else ""
            sb.appendLine(
                "    [ \"${escape(w.fromPartId)}:${escape(w.fromPin)}\", " +
                    "\"${escape(w.toPartId)}:${escape(w.toPin)}\", \"${escape(w.colorName)}\", [] ]$comma"
            )
        }
        sb.appendLine("  ]")
        sb.append("}")
        return sb.toString()
    }

    fun decode(json: String): CircuitDiagram {
        val parts = mutableListOf<CircuitComponent>()
        val wires = mutableListOf<WireConnection>()

        val partsBody = extractBracketBlock(json, "\"parts\"")
        if (partsBody != null) {
            for (obj in splitTopLevelObjects(partsBody)) {
                val typeStr = extractStringField(obj, "type") ?: continue
                val type = ComponentType.fromWokwiType(typeStr) ?: continue
                val id = extractStringField(obj, "id") ?: "${type.name.lowercase()}_${parts.size + 1}"
                val top = extractNumberField(obj, "top") ?: 100f
                val left = extractNumberField(obj, "left") ?: 100f
                val rotate = extractNumberField(obj, "rotate")?.toInt() ?: 0
                val attrs = extractAttrsMap(obj)
                parts.add(CircuitComponent(id = id, type = type, x = left, y = top, rotation = rotate, attrs = attrs))
            }
        }

        val connBody = extractBracketBlock(json, "\"connections\"")
        if (connBody != null) {
            for ((idx, arr) in splitTopLevelArrays(connBody).withIndex()) {
                val strings = extractQuotedStrings(arr)
                if (strings.size >= 2) {
                    val p1 = strings[0].split(":", limit = 2)
                    val p2 = strings[1].split(":", limit = 2)
                    if (p1.size == 2 && p2.size == 2) {
                        val color = strings.getOrNull(2)?.ifBlank { "green" } ?: "green"
                        wires.add(
                            WireConnection(
                                id = "w_${idx + 1}",
                                fromPartId = p1[0],
                                fromPin = p1[1],
                                toPartId = p2[0],
                                toPin = p2[1],
                                colorName = color
                            )
                        )
                    }
                }
            }
        }
        return CircuitDiagram(parts = parts, wires = wires)
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"")

    private fun extractBracketBlock(src: String, key: String): String? {
        val kIdx = src.indexOf(key)
        if (kIdx < 0) return null
        val start = src.indexOf('[', kIdx)
        if (start < 0) return null
        var depth = 0
        var inStr = false
        for (i in start until src.length) {
            val c = src[i]
            if (c == '"' && (i == 0 || src[i - 1] != '\\')) inStr = !inStr
            if (!inStr) {
                if (c == '[') depth++
                else if (c == ']') {
                    depth--
                    if (depth == 0) return src.substring(start + 1, i)
                }
            }
        }
        return null
    }

    private fun splitTopLevelObjects(src: String): List<String> = splitDelimited(src, '{', '}')
    private fun splitTopLevelArrays(src: String): List<String> = splitDelimited(src, '[', ']')

    private fun splitDelimited(src: String, open: Char, close: Char): List<String> {
        val out = mutableListOf<String>()
        var depth = 0
        var start = -1
        var inStr = false
        for (i in src.indices) {
            val c = src[i]
            if (c == '"' && (i == 0 || src[i - 1] != '\\')) inStr = !inStr
            if (!inStr) {
                if (c == open) {
                    if (depth == 0) start = i
                    depth++
                } else if (c == close) {
                    depth--
                    if (depth == 0 && start >= 0) {
                        out.add(src.substring(start, i + 1))
                        start = -1
                    }
                }
            }
        }
        return out
    }

    private fun extractStringField(obj: String, field: String): String? {
        val regex = Regex("\"$field\"\\s*:\\s*\"([^\"]*)\"")
        return regex.find(obj)?.groupValues?.getOrNull(1)
    }

    private fun extractNumberField(obj: String, field: String): Float? {
        val regex = Regex("\"$field\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        return regex.find(obj)?.groupValues?.getOrNull(1)?.toFloatOrNull()
    }

    private fun extractAttrsMap(obj: String): Map<String, String> {
        val idx = obj.indexOf("\"attrs\"")
        if (idx < 0) return emptyMap()
        val braceStart = obj.indexOf('{', idx)
        if (braceStart < 0) return emptyMap()
        val braceEnd = obj.indexOf('}', braceStart)
        if (braceEnd < 0) return emptyMap()
        val inner = obj.substring(braceStart + 1, braceEnd)
        val map = mutableMapOf<String, String>()
        val pairRegex = Regex("\"([^\"]+)\"\\s*:\\s*\"([^\"]*)\"")
        pairRegex.findAll(inner).forEach { m ->
            map[m.groupValues[1]] = m.groupValues[2]
        }
        return map
    }

    private fun extractQuotedStrings(src: String): List<String> {
        val list = mutableListOf<String>()
        val regex = Regex("\"([^\"]*)\"")
        regex.findAll(src).forEach { list.add(it.groupValues[1]) }
        return list
    }
}
