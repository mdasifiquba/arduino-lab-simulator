package com.example.mycompose.simulator.data

import com.example.mycompose.simulator.model.BuildStep
import com.example.mycompose.simulator.model.CircuitComponent
import com.example.mycompose.simulator.model.CircuitDiagram
import com.example.mycompose.simulator.model.ComponentType
import com.example.mycompose.simulator.model.ContentCategory
import com.example.mycompose.simulator.model.ContentItem
import com.example.mycompose.simulator.model.KnowledgeTopic
import com.example.mycompose.simulator.model.WireConnection

object CurriculumRepository {

    val allItems: List<ContentItem> by lazy {
        lessons + projects + esp32Projects
    }

    val lessons: List<ContentItem> by lazy {
        listOf(
            ContentItem(
                id = "lesson_1",
                numberLabel = "Lesson 1",
                title = "What is Arduino and how to set it up",
                subtitle = "Introduction to Arduino Uno & built-in Pin 13 LED",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "USB Type-B Cable"),
                overview = "Arduino is an open-source electronics platform based on easy-to-use hardware and software. Every Arduino sketch has two core functions: setup() runs once at power-on, and loop() runs continuously.",
                wiringNotes = "No external components are required! The Arduino Uno has an onboard LED labeled 'L' internally wired to Digital Pin 13.",
                workingPrinciple = "Setting pinMode(LED_BUILTIN, OUTPUT) configures Pin 13 as an output driver. Calling digitalWrite(LED_BUILTIN, HIGH) sends 5V to light the onboard LED, and LOW turns it off.",
                buildSteps = listOf(
                    BuildStep(1, "Inspect the Arduino Uno", "Locate the USB port, power pins (5V/GND), analog pins (A0-A5), and digital pins (0-13)."),
                    BuildStep(2, "Locate the onboard LED", "Find the small LED marked 'L' near Pin 13 on the board."),
                    BuildStep(3, "Run the Simulation", "Tap Run Simulation and watch the onboard LED blink every second while Serial Monitor logs its state.")
                ),
                sketchCode = """
                    void setup() {
                      pinMode(LED_BUILTIN, OUTPUT);
                      Serial.begin(9600);
                      Serial.println("Arduino Uno Ready!");
                    }

                    void loop() {
                      digitalWrite(LED_BUILTIN, HIGH);
                      Serial.println("Built-in LED: ON");
                      delay(1000);
                      digitalWrite(LED_BUILTIN, LOW);
                      Serial.println("Built-in LED: OFF");
                      delay(1000);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 120f)
                    ),
                    wires = emptyList()
                ),
                previewComponent = ComponentType.ARDUINO_UNO
            ),
            ContentItem(
                id = "lesson_2",
                numberLabel = "Lesson 2",
                title = "Blink LED with Arduino",
                subtitle = "Digital output on Pin 8 with 330Ω current-limiting resistor",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "Breadboard", "Red LED", "330Ω Resistor", "Jumper cables"),
                overview = "Learn how to control an external LED connected to digital pin 8 using a protective 330Ω resistor and timed delays.",
                wiringNotes = "Connect Digital Pin 8 to one leg of the 330Ω resistor, the other resistor leg to the LED Anode (+), and the LED Cathode (-) to GND.",
                workingPrinciple = "In setup(), pinMode(8, OUTPUT) prepares pin 8. In loop(), digitalWrite(8, HIGH) supplies 5V for 500ms, then digitalWrite(8, LOW) cuts power for 500ms, repeating endlessly.",
                buildSteps = listOf(
                    BuildStep(1, "Connect Pin 8 to Resistor", "Run a wire from Arduino Pin 8 to terminal 2 of the 330Ω resistor.", listOf("w1")),
                    BuildStep(2, "Connect Resistor to LED (+)", "Connect terminal 1 of the resistor to the Anode (A) leg of the LED.", listOf("w2")),
                    BuildStep(3, "Connect LED (-) to Ground", "Wire the Cathode (C) leg of the LED back to Arduino GND.", listOf("w3"))
                ),
                sketchCode = """
                    void setup() {
                      pinMode(8, OUTPUT);
                    }

                    void loop() {
                      digitalWrite(8, HIGH);
                      delay(500);
                      digitalWrite(8, LOW);
                      delay(500);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 70f, 180f),
                        CircuitComponent("r1", ComponentType.RESISTOR, 185f, 92f, attrs = mapOf("value" to "330")),
                        CircuitComponent("led1", ComponentType.LED, 115f, 52f, attrs = mapOf("color" to "red"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "8", "r1", "2", "green"),
                        WireConnection("w2", "r1", "1", "led1", "A", "orange"),
                        WireConnection("w3", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.LED
            ),
            ContentItem(
                id = "lesson_3",
                numberLabel = "Lesson 3",
                title = "LED On and Off With Button",
                subtitle = "Digital input with INPUT_PULLUP and tactile pushbutton",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "Pushbutton", "LED", "330Ω Resistor", "Jumper cables"),
                overview = "Read user input from a tactile pushbutton and turn an LED on when the button is pressed.",
                wiringNotes = "Connect the pushbutton between Pin 2 and GND. Connect Pin 8 through a 330Ω resistor to the LED anode, and LED cathode to GND.",
                workingPrinciple = "Using INPUT_PULLUP enables an internal pull-up resistor on Pin 2 so it reads HIGH normally and LOW when pressed.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Pushbutton Input", "Connect Pin 2 to pushbutton terminal 1 and GND to terminal 2.", listOf("w1", "w2")),
                    BuildStep(2, "Wire LED Output", "Connect Pin 8 through the 330Ω resistor to LED Anode, and Cathode to GND.", listOf("w3", "w4", "w5"))
                ),
                sketchCode = """
                    const int buttonPin = 2;
                    const int ledPin = 8;

                    void setup() {
                      pinMode(buttonPin, INPUT_PULLUP);
                      pinMode(ledPin, OUTPUT);
                    }

                    void loop() {
                      int state = digitalRead(buttonPin);
                      if (state == LOW) {
                        digitalWrite(ledPin, HIGH);
                      } else {
                        digitalWrite(ledPin, LOW);
                      }
                      delay(20);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 70f, 185f),
                        CircuitComponent("btn1", ComponentType.PUSHBUTTON, 260f, 65f),
                        CircuitComponent("r1", ComponentType.RESISTOR, 175f, 95f, attrs = mapOf("value" to "330")),
                        CircuitComponent("led1", ComponentType.LED, 105f, 52f, attrs = mapOf("color" to "green"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "2", "btn1", "1.l", "blue"),
                        WireConnection("w2", "btn1", "2.r", "uno", "GND.1", "black"),
                        WireConnection("w3", "uno", "8", "r1", "2", "green"),
                        WireConnection("w4", "r1", "1", "led1", "A", "orange"),
                        WireConnection("w5", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.PUSHBUTTON
            ),
            ContentItem(
                id = "lesson_4",
                numberLabel = "Lesson 4",
                title = "Analogue Value Reading and Serial Communication",
                subtitle = "Read 0–1023 values from A0 and stream to Serial Monitor",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "Potentiometer", "Jumper cables"),
                overview = "Use Arduino's 10-bit Analog-to-Digital Converter (ADC) to read continuous voltages between 0V and 5V and print them to the Serial Monitor.",
                wiringNotes = "Connect Potentiometer VCC to 5V, GND to GND, and SIG (wiper) to Analog Pin A0.",
                workingPrinciple = "analogRead(A0) returns an integer from 0 (0V) to 1023 (5V). Serial.println() transmits that value to the console.",
                buildSteps = listOf(
                    BuildStep(1, "Power Potentiometer", "Connect VCC to 5V and GND to GND on the Uno.", listOf("w1", "w2")),
                    BuildStep(2, "Connect Analog Signal", "Wire Potentiometer SIG pin to Arduino Analog pin A0.", listOf("w3"))
                ),
                sketchCode = """
                    int potPin = A0;

                    void setup() {
                      Serial.begin(9600);
                    }

                    void loop() {
                      int raw = analogRead(potPin);
                      float volts = raw * (5.0 / 1023.0);
                      Serial.print("ADC: ");
                      Serial.print(raw);
                      Serial.print(" | Voltage: ");
                      Serial.println(volts);
                      delay(250);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 80f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 200f, 290f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "pot1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "pot1", "SIG", "uno", "A0", "purple")
                    )
                ),
                previewComponent = ComponentType.POTENTIOMETER
            ),
            ContentItem(
                id = "lesson_5",
                numberLabel = "Lesson 5",
                title = "LED control with potentiometer",
                subtitle = "Smooth PWM brightness dimming using analogWrite()",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "Potentiometer", "LED", "330Ω Resistor", "Jumper cables"),
                overview = "Combine analog input with Pulse Width Modulation (PWM) to smoothly dim an LED from 0% to 100% brightness.",
                wiringNotes = "Wire the potentiometer SIG to A0 and an LED with 330Ω resistor to PWM Pin 9 (~).",
                workingPrinciple = "map(val, 0, 1023, 0, 255) scales the 10-bit ADC value into an 8-bit PWM duty cycle for analogWrite(9, brightness).",
                buildSteps = listOf(
                    BuildStep(1, "Connect Potentiometer", "Wire VCC to 5V, GND to GND, and SIG to A0.", listOf("w1", "w2", "w3")),
                    BuildStep(2, "Connect PWM LED", "Wire Pin 9 -> 330Ω resistor -> LED Anode, and Cathode -> GND.", listOf("w4", "w5", "w6"))
                ),
                sketchCode = """
                    int potPin = A0;
                    int ledPin = 9;

                    void setup() {
                      pinMode(ledPin, OUTPUT);
                    }

                    void loop() {
                      int val = analogRead(potPin);
                      int brightness = map(val, 0, 1023, 0, 255);
                      analogWrite(ledPin, brightness);
                      delay(30);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("r1", ComponentType.RESISTOR, 185f, 80f, attrs = mapOf("value" to "330")),
                        CircuitComponent("led1", ComponentType.LED, 115f, 42f, attrs = mapOf("color" to "yellow")),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 210f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "pot1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "pot1", "SIG", "uno", "A0", "purple"),
                        WireConnection("w4", "uno", "9", "r1", "2", "green"),
                        WireConnection("w5", "r1", "1", "led1", "A", "orange"),
                        WireConnection("w6", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.POTENTIOMETER
            ),
            ContentItem(
                id = "lesson_6",
                numberLabel = "Lesson 6",
                title = "Knight Rider with LEDs",
                subtitle = "Sequential 5-LED scanner effect using arrays and for loops",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "5x Red LEDs", "5x 330Ω Resistors", "Jumper cables"),
                overview = "Create the classic back-and-forth Knight Rider light scanner using an array of digital pins and for loops.",
                wiringNotes = "Connect 5 LEDs to digital pins 4, 5, 6, 7, and 8 with their cathodes tied to GND.",
                workingPrinciple = "Iterating forward and backward through an array of pins turns each LED on briefly before moving to the next.",
                buildSteps = listOf(
                    BuildStep(1, "Place 5 LEDs", "Arrange LEDs from left to right above the Uno."),
                    BuildStep(2, "Wire Signals & Ground", "Connect LED anodes to Pins 8, 7, 6, 5, 4 and cathodes to GND.")
                ),
                sketchCode = """
                    int leds[] = {4, 5, 6, 7, 8};

                    void setup() {
                      for (int i = 0; i < 5; i++) {
                        pinMode(leds[i], OUTPUT);
                      }
                    }

                    void loop() {
                      for (int i = 0; i < 5; i++) {
                        digitalWrite(leds[i], HIGH);
                        delay(100);
                        digitalWrite(leds[i], LOW);
                      }
                      for (int i = 3; i >= 1; i--) {
                        digitalWrite(leds[i], HIGH);
                        delay(100);
                        digitalWrite(leds[i], LOW);
                      }
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 160f),
                        CircuitComponent("led1", ComponentType.LED, 110f, 52f, attrs = mapOf("color" to "red")),
                        CircuitComponent("led2", ComponentType.LED, 160f, 52f, attrs = mapOf("color" to "red")),
                        CircuitComponent("led3", ComponentType.LED, 210f, 52f, attrs = mapOf("color" to "red")),
                        CircuitComponent("led4", ComponentType.LED, 260f, 52f, attrs = mapOf("color" to "red")),
                        CircuitComponent("led5", ComponentType.LED, 310f, 52f, attrs = mapOf("color" to "red")),
                        CircuitComponent("r1", ComponentType.RESISTOR, 110f, 110f, attrs = mapOf("value" to "220")),
                        CircuitComponent("r2", ComponentType.RESISTOR, 160f, 110f, attrs = mapOf("value" to "220")),
                        CircuitComponent("r3", ComponentType.RESISTOR, 210f, 110f, attrs = mapOf("value" to "220")),
                        CircuitComponent("r4", ComponentType.RESISTOR, 260f, 110f, attrs = mapOf("value" to "220")),
                        CircuitComponent("r5", ComponentType.RESISTOR, 310f, 110f, attrs = mapOf("value" to "220"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "8", "r1", "1", "red"),
                        WireConnection("w1b", "r1", "2", "led1", "A", "red"),
                        WireConnection("w2", "uno", "7", "r2", "1", "red"),
                        WireConnection("w2b", "r2", "2", "led2", "A", "red"),
                        WireConnection("w3", "uno", "6", "r3", "1", "red"),
                        WireConnection("w3b", "r3", "2", "led3", "A", "red"),
                        WireConnection("w4", "uno", "5", "r4", "1", "red"),
                        WireConnection("w4b", "r4", "2", "led4", "A", "red"),
                        WireConnection("w5", "uno", "4", "r5", "1", "red"),
                        WireConnection("w5b", "r5", "2", "led5", "A", "red"),
                        WireConnection("w6", "led1", "C", "uno", "GND.1", "black"),
                        WireConnection("w7", "led2", "C", "uno", "GND.1", "black"),
                        WireConnection("w8", "led3", "C", "uno", "GND.1", "black"),
                        WireConnection("w9", "led4", "C", "uno", "GND.1", "black"),
                        WireConnection("w10", "led5", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.LED_BAR_GRAPH
            ),
            ContentItem(
                id = "lesson_7",
                numberLabel = "Lesson 7",
                title = "LED Control with LDR",
                subtitle = "Automatic night-light using a photoresistor sensor",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "Breadboard", "330Ω Resistor", "10kΩ Resistor", "LED", "LDR Sensor", "Jumper cables"),
                overview = "In this application, we will turn our LED on and off according to the analog data coming from the LDR. We want the LED to turn on in the dark and turn off in a bright environment.",
                wiringNotes = "Connect LDR VCC to 5V, GND to GND, and AO to Analog Pin A0. Connect the LED + 330Ω resistor to Pin 3 and GND.",
                workingPrinciple = "analogRead(A0) reads ambient brightness (0–1023). When ldrData > 900 (bright light), the LED turns OFF; otherwise in darkness it turns ON.",
                buildSteps = listOf(
                    BuildStep(1, "Power the LDR Module", "Connect LDR VCC to Uno 5V and GND to Uno GND.", listOf("w1", "w2")),
                    BuildStep(2, "Read LDR Signal", "Connect LDR AO pin to Analog pin A0.", listOf("w3")),
                    BuildStep(3, "Wire the LED", "Connect Pin 3 through a 330Ω resistor to the LED anode, and cathode to GND.", listOf("w4", "w5", "w6"))
                ),
                sketchCode = """
                    #define led 3
                    #define ldr A0

                    int ldrData;

                    void setup() {
                      pinMode(led, OUTPUT);
                      Serial.begin(9600);
                    }

                    void loop() {
                      ldrData = analogRead(ldr);
                      Serial.println(ldrData);
                      delay(50);
                      if (ldrData > 900) {
                        digitalWrite(led, LOW);
                      } else {
                        digitalWrite(led, HIGH);
                      }
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("r1", ComponentType.RESISTOR, 240f, 75f, attrs = mapOf("value" to "330")),
                        CircuitComponent("led1", ComponentType.LED, 175f, 40f, attrs = mapOf("color" to "yellow")),
                        CircuitComponent("ldr1", ComponentType.LDR_SENSOR, 65f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "ldr1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "ldr1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "ldr1", "AO", "uno", "A0", "green"),
                        WireConnection("w4", "uno", "3", "r1", "2", "orange"),
                        WireConnection("w5", "r1", "1", "led1", "A", "orange"),
                        WireConnection("w6", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.LDR_SENSOR
            ),
            ContentItem(
                id = "lesson_8",
                numberLabel = "Lesson 8",
                title = "Potentiometer and RGB",
                subtitle = "Mix Red, Green, and Blue channels with a potentiometer",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "RGB LED", "Potentiometer", "3x 330Ω Resistors", "Jumper cables"),
                overview = "Control a common-cathode RGB LED using three PWM pins (9, 10, 11) and sweep across colors using a potentiometer.",
                wiringNotes = "Connect R -> Pin 11, G -> Pin 10, B -> Pin 9, COM -> GND, and Potentiometer SIG -> A0.",
                workingPrinciple = "The analog reading from A0 splits into red, green, and blue intensity bands to produce smooth color transitions.",
                buildSteps = listOf(
                    BuildStep(1, "Wire RGB LED", "Connect R, G, B pins to PWM pins 11, 10, 9 and COM to GND."),
                    BuildStep(2, "Wire Potentiometer", "Connect VCC to 5V, GND to GND, and SIG to A0.")
                ),
                sketchCode = """
                    int potPin = A0;
                    int rPin = 11, gPin = 10, bPin = 9;

                    void setup() {
                      pinMode(rPin, OUTPUT);
                      pinMode(gPin, OUTPUT);
                      pinMode(bPin, OUTPUT);
                    }

                    void loop() {
                      int val = analogRead(potPin);
                      if (val < 341) {
                        analogWrite(rPin, 255);
                        analogWrite(gPin, map(val, 0, 340, 0, 255));
                        analogWrite(bPin, 0);
                      } else if (val < 682) {
                        analogWrite(rPin, map(val, 341, 681, 255, 0));
                        analogWrite(gPin, 255);
                        analogWrite(bPin, map(val, 341, 681, 0, 255));
                      } else {
                        analogWrite(rPin, 0);
                        analogWrite(gPin, map(val, 682, 1023, 255, 0));
                        analogWrite(bPin, 255);
                      }
                      delay(30);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("rgb1", ComponentType.RGB_LED, 145f, 45f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 210f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "rgb1", "R", "uno", "11", "red"),
                        WireConnection("w2", "rgb1", "G", "uno", "10", "green"),
                        WireConnection("w3", "rgb1", "B", "uno", "9", "blue"),
                        WireConnection("w4", "rgb1", "COM", "uno", "GND.1", "black"),
                        WireConnection("w5", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w6", "pot1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w7", "pot1", "SIG", "uno", "A0", "purple")
                    )
                ),
                previewComponent = ComponentType.RGB_LED
            ),
            ContentItem(
                id = "lesson_9",
                numberLabel = "Lesson 9",
                title = "LED Control with NTC",
                subtitle = "Over-temperature alert using an NTC thermistor",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "NTC Temperature Sensor", "Red LED", "330Ω Resistor"),
                overview = "Monitor ambient temperature with an NTC thermistor module and trigger a warning LED when temperature crosses a threshold.",
                wiringNotes = "Connect NTC OUT to A0, VCC to 5V, GND to GND, and LED to Pin 7.",
                workingPrinciple = "The analog reading is mapped to degrees Celsius and logged to Serial Monitor. Above 35°C, the alert LED lights up.",
                buildSteps = listOf(
                    BuildStep(1, "Wire NTC Sensor", "Connect VCC to 5V, GND to GND, and OUT to A0."),
                    BuildStep(2, "Wire Alert LED", "Connect Pin 7 to LED Anode and Cathode to GND.")
                ),
                sketchCode = """
                    int ntcPin = A0;
                    int alertLed = 7;

                    void setup() {
                      pinMode(alertLed, OUTPUT);
                      Serial.begin(9600);
                    }

                    void loop() {
                      int raw = analogRead(ntcPin);
                      float tempC = map(raw, 0, 1023, -20, 80);
                      Serial.print("Temp: ");
                      Serial.print(tempC);
                      Serial.println(" C");
                      if (tempC >= 35.0) {
                        digitalWrite(alertLed, HIGH);
                      } else {
                        digitalWrite(alertLed, LOW);
                      }
                      delay(250);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 145f, 82f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 210f, 50f, attrs = mapOf("color" to "red")),
                        CircuitComponent("ntc1", ComponentType.NTC_TEMP, 70f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "ntc1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "ntc1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "ntc1", "OUT", "uno", "A0", "orange"),
                        WireConnection("w4", "uno", "7", "res1", "1", "red"),
                        WireConnection("w4b", "res1", "2", "led1", "A", "red"),
                        WireConnection("w5", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.NTC_TEMP
            ),
            ContentItem(
                id = "lesson_10",
                numberLabel = "Lesson 10",
                title = "Parking sensor",
                subtitle = "Ultrasonic distance alert with HC-SR04 and buzzer",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "HC-SR04 Ultrasonic Sensor", "Buzzer", "Red LED"),
                overview = "Build a reversing parking sensor that measures distance using ultrasonic pulses and sounds an alarm when an object gets closer than 40 cm.",
                wiringNotes = "HC-SR04 TRIG -> Pin 9, ECHO -> Pin 10, VCC -> 5V, GND -> GND. Buzzer -> Pin 6, LED -> Pin 5.",
                workingPrinciple = "pulseIn(echoPin, HIGH) measures echo round-trip microseconds; distance = duration * 0.034 / 2.",
                buildSteps = listOf(
                    BuildStep(1, "Connect HC-SR04", "Wire VCC to 5V, GND to GND, TRIG to Pin 9, and ECHO to Pin 10."),
                    BuildStep(2, "Connect Alarm", "Wire Buzzer (+) to Pin 6, LED (+) to Pin 5, and both (-) to GND.")
                ),
                sketchCode = """
                    const int trigPin = 9;
                    const int echoPin = 10;
                    const int buzzerPin = 6;
                    const int ledPin = 5;

                    void setup() {
                      pinMode(trigPin, OUTPUT);
                      pinMode(echoPin, INPUT);
                      pinMode(buzzerPin, OUTPUT);
                      pinMode(ledPin, OUTPUT);
                      Serial.begin(9600);
                    }

                    void loop() {
                      digitalWrite(trigPin, LOW);
                      delayMicroseconds(2);
                      digitalWrite(trigPin, HIGH);
                      delayMicroseconds(10);
                      digitalWrite(trigPin, LOW);

                      long duration = pulseIn(echoPin, HIGH);
                      int distance = duration * 0.034 / 2;
                      Serial.print("Distance: ");
                      Serial.print(distance);
                      Serial.println(" cm");

                      if (distance < 40) {
                        digitalWrite(ledPin, HIGH);
                        tone(buzzerPin, 1200, 120);
                        delay(150);
                      } else {
                        digitalWrite(ledPin, LOW);
                        noTone(buzzerPin);
                        delay(200);
                      }
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("us1", ComponentType.ULTRASONIC_HCSR04, 150f, 355f),
                        CircuitComponent("buz1", ComponentType.BUZZER, 260f, 50f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 125f, 82f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 190f, 50f, attrs = mapOf("color" to "red"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "us1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "us1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "us1", "TRIG", "uno", "9", "blue"),
                        WireConnection("w4", "us1", "ECHO", "uno", "10", "green"),
                        WireConnection("w5", "uno", "6", "buz1", "2", "orange"),
                        WireConnection("w6", "buz1", "1", "uno", "GND.1", "black"),
                        WireConnection("w7", "uno", "5", "res1", "1", "red"),
                        WireConnection("w7b", "res1", "2", "led1", "A", "red"),
                        WireConnection("w8", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.ULTRASONIC_HCSR04
            ),
            ContentItem(
                id = "lesson_15",
                numberLabel = "Lesson 15",
                title = "Servo Motor Control with PIR Sensor",
                subtitle = "Motion-activated automatic door with SG90 Servo",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "PIR Motion Sensor", "Servo Motor", "Jumper cables"),
                overview = "Detect human motion using a Passive Infrared (PIR) sensor and rotate a servo motor to 90° automatically.",
                wiringNotes = "PIR OUT -> Pin 2, Servo PWM -> Pin 9, plus 5V and GND connections.",
                workingPrinciple = "When digitalRead(2) returns HIGH, Servo.write(90) opens the gate; otherwise it returns to 0°.",
                buildSteps = listOf(
                    BuildStep(1, "Wire PIR Sensor", "Connect VCC to 5V, GND to GND, and OUT to Pin 2."),
                    BuildStep(2, "Wire Servo Motor", "Connect V+ to 5V, GND to GND, and PWM to Pin 9.")
                ),
                sketchCode = """
                    #include <Servo.h>

                    Servo doorServo;
                    int pirPin = 2;

                    void setup() {
                      pinMode(pirPin, INPUT);
                      doorServo.attach(9);
                      doorServo.write(0);
                      Serial.begin(9600);
                    }

                    void loop() {
                      if (digitalRead(pirPin) == HIGH) {
                        Serial.println("Motion detected -> Opening!");
                        doorServo.write(90);
                      } else {
                        doorServo.write(0);
                      }
                      delay(150);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("servo1", ComponentType.SERVO, 230f, 48f),
                        CircuitComponent("pir1", ComponentType.PIR_MOTION, 95f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "pir1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "pir1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "pir1", "OUT", "uno", "2", "green"),
                        WireConnection("w4", "servo1", "V+", "uno", "5V", "red"),
                        WireConnection("w5", "servo1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w6", "servo1", "PWM", "uno", "9", "orange")
                    )
                ),
                previewComponent = ComponentType.PIR_MOTION
            ),
            ContentItem(
                id = "lesson_19",
                numberLabel = "Lesson 19",
                title = "Gas Alarm",
                subtitle = "MQ2 Gas Sensor with active buzzer alarm",
                category = ContentCategory.LESSON,
                materials = listOf("Arduino Uno", "Breadboard", "MQ2 Gas Sensor", "Buzzer", "330Ω Resistor", "Jumper cables"),
                overview = "The gas sensor measures combustible gas concentration and sends an analog signal. In this application, the buzzer sounds when gas is detected above the safety threshold.",
                wiringNotes = "Connect MQ2 AOUT to A0, VCC to 5V, GND to GND. Connect the Buzzer (+) to Pin 2 and (-) to GND.",
                workingPrinciple = "analogRead(sensorPin) samples gas concentration. If sensorStatus > 450, digitalWrite(buzzerPin, HIGH) triggers the alarm; otherwise it stays silent.",
                buildSteps = listOf(
                    BuildStep(1, "Wire MQ2 Gas Sensor", "Connect VCC to 5V, GND to GND, and AOUT to A0.", listOf("w1", "w2", "w3")),
                    BuildStep(2, "Wire Buzzer", "Connect Buzzer (+) to Pin 2 and Buzzer (-) to GND.", listOf("w4", "w5"))
                ),
                sketchCode = """
                    int sensorPin = A0;
                    int buzzerPin = 2;
                    int sensorStatus;

                    void setup() {
                      pinMode(buzzerPin, OUTPUT);
                      Serial.begin(9600);
                    }

                    void loop() {
                      sensorStatus = analogRead(sensorPin);
                      Serial.print("Gas level: ");
                      Serial.println(sensorStatus);
                      if (sensorStatus > 450) {
                        tone(buzzerPin, 1400);
                      } else {
                        noTone(buzzerPin);
                      }
                      delay(150);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("buz1", ComponentType.BUZZER, 210f, 45f),
                        CircuitComponent("gas1", ComponentType.MQ2_GAS, 70f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "gas1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "gas1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "gas1", "AOUT", "uno", "A0", "blue"),
                        WireConnection("w4", "uno", "2", "buz1", "2", "green"),
                        WireConnection("w5", "buz1", "1", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.MQ2_GAS
            )
        )
    }

    val projects: List<ContentItem> by lazy {
        listOf(
            ContentItem(
                id = "proj_traffic",
                numberLabel = "Project 1",
                title = "Smart Traffic Light Controller",
                subtitle = "3-LED intersection sequence with pedestrian request button",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "Red LED", "Yellow LED", "Green LED", "Pushbutton", "3x 330Ω Resistors"),
                overview = "Simulate a real traffic intersection with timed Green, Yellow, and Red phases plus an instant pedestrian crossing button.",
                wiringNotes = "Red LED -> Pin 10, Yellow LED -> Pin 9, Green LED -> Pin 8, Pushbutton -> Pin 2.",
                workingPrinciple = "The loop cycles Green -> Yellow -> Red. Pressing the button triggers a pedestrian walk message on Serial.",
                buildSteps = listOf(
                    BuildStep(1, "Place 3 Traffic LEDs", "Connect Red (10), Yellow (9), and Green (8) LEDs with common GND."),
                    BuildStep(2, "Add Pedestrian Button", "Wire Pushbutton between Pin 2 and GND.")
                ),
                sketchCode = """
                    int red = 10, yellow = 9, green = 8, btn = 2;

                    void setup() {
                      pinMode(red, OUTPUT);
                      pinMode(yellow, OUTPUT);
                      pinMode(green, OUTPUT);
                      pinMode(btn, INPUT_PULLUP);
                      Serial.begin(9600);
                    }

                    void loop() {
                      digitalWrite(green, HIGH);
                      digitalWrite(yellow, LOW);
                      digitalWrite(red, LOW);
                      Serial.println("GO - Green");
                      delay(1500);

                      digitalWrite(green, LOW);
                      digitalWrite(yellow, HIGH);
                      Serial.println("CAUTION - Yellow");
                      delay(700);

                      digitalWrite(yellow, LOW);
                      digitalWrite(red, HIGH);
                      Serial.println("STOP - Red");
                      delay(1500);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 160f),
                        CircuitComponent("ledR", ComponentType.LED, 140f, 52f, attrs = mapOf("color" to "red")),
                        CircuitComponent("ledY", ComponentType.LED, 195f, 52f, attrs = mapOf("color" to "yellow")),
                        CircuitComponent("ledG", ComponentType.LED, 250f, 52f, attrs = mapOf("color" to "green")),
                        CircuitComponent("rR", ComponentType.RESISTOR, 140f, 112f, attrs = mapOf("value" to "220")),
                        CircuitComponent("rY", ComponentType.RESISTOR, 195f, 112f, attrs = mapOf("value" to "220")),
                        CircuitComponent("rG", ComponentType.RESISTOR, 250f, 112f, attrs = mapOf("value" to "220")),
                        CircuitComponent("btn1", ComponentType.PUSHBUTTON, 315f, 58f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "10", "rR", "1", "red"),
                        WireConnection("w1b", "rR", "2", "ledR", "A", "red"),
                        WireConnection("w2", "uno", "9", "rY", "1", "yellow"),
                        WireConnection("w2b", "rY", "2", "ledY", "A", "yellow"),
                        WireConnection("w3", "uno", "8", "rG", "1", "green"),
                        WireConnection("w3b", "rG", "2", "ledG", "A", "green"),
                        WireConnection("w4", "ledR", "C", "uno", "GND.1", "black"),
                        WireConnection("w5", "ledY", "C", "uno", "GND.1", "black"),
                        WireConnection("w6", "ledG", "C", "uno", "GND.1", "black"),
                        WireConnection("w7", "uno", "2", "btn1", "1.l", "blue"),
                        WireConnection("w8", "btn1", "2.r", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.LED
            ),
            ContentItem(
                id = "proj_dht_lcd",
                numberLabel = "Project 2",
                title = "Thermometer & Hygrometer LCD",
                subtitle = "Live DHT22 climate readout on 16x2 I2C LCD",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "DHT22 Sensor", "LCD 16x2 (I2C)", "Jumper cables"),
                overview = "Measure temperature and relative humidity with a DHT22 sensor and display formatted live readings on a 16x2 LCD.",
                wiringNotes = "DHT22 DATA -> Pin 4. LCD SDA -> A4, SCL -> A5, VCC -> 5V, GND -> GND.",
                workingPrinciple = "dht.readTemperature() and dht.readHumidity() fetch sensor readings, which are drawn onto rows 0 and 1 of the LCD.",
                buildSteps = listOf(
                    BuildStep(1, "Connect LCD I2C", "Wire LCD VCC to 5V, GND to GND, SDA to A4, SCL to A5."),
                    BuildStep(2, "Connect DHT22", "Wire DHT22 VCC to 5V, GND to GND, and DATA to Pin 4.")
                ),
                sketchCode = """
                    #include <LiquidCrystal_I2C.h>
                    #include <DHT.h>

                    LiquidCrystal_I2C lcd(0x27, 16, 2);
                    DHT dht(4, DHT22);

                    void setup() {
                      lcd.init();
                      lcd.backlight();
                      dht.begin();
                    }

                    void loop() {
                      float t = dht.readTemperature();
                      float h = dht.readHumidity();
                      lcd.setCursor(0, 0);
                      lcd.print("Temp: ");
                      lcd.print(t);
                      lcd.print(" C   ");
                      lcd.setCursor(0, 1);
                      lcd.print("Hum:  ");
                      lcd.print(h);
                      lcd.print(" %   ");
                      delay(500);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 60f, 175f),
                        CircuitComponent("lcd1", ComponentType.LCD_16X2, 175f, 40f),
                        CircuitComponent("dht1", ComponentType.DHT22, 60f, 52f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "lcd1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "lcd1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w3", "lcd1", "SDA", "uno", "A4", "blue"),
                        WireConnection("w4", "lcd1", "SCL", "uno", "A5", "purple"),
                        WireConnection("w5", "dht1", "VCC", "uno", "5V", "red"),
                        WireConnection("w6", "dht1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w7", "dht1", "SDA", "uno", "4", "green")
                    )
                ),
                previewComponent = ComponentType.LCD_16X2
            ),
            ContentItem(
                id = "proj_smart_bin",
                numberLabel = "Project 3",
                title = "Smart Trash Bin",
                subtitle = "Touchless lid controlled by HC-SR04 & Servo",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "HC-SR04 Ultrasonic Sensor", "Servo Motor", "Jumper cables"),
                overview = "Automatically opens the bin lid to 120° when your hand approaches within 30 cm, and closes smoothly afterwards.",
                wiringNotes = "HC-SR04 TRIG -> Pin 6, ECHO -> Pin 7. Servo PWM -> Pin 9.",
                workingPrinciple = "Distance is calculated from the ultrasonic echo duration. When distance < 30 cm, Servo moves to 120°.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Ultrasonic Sensor", "Connect TRIG to Pin 6, ECHO to Pin 7, VCC to 5V, GND to GND."),
                    BuildStep(2, "Wire Lid Servo", "Connect Servo PWM to Pin 9, V+ to 5V, GND to GND.")
                ),
                sketchCode = """
                    #include <Servo.h>

                    Servo lidServo;
                    int trigPin = 6, echoPin = 7;

                    void setup() {
                      pinMode(trigPin, OUTPUT);
                      pinMode(echoPin, INPUT);
                      lidServo.attach(9);
                      lidServo.write(0);
                      Serial.begin(9600);
                    }

                    void loop() {
                      digitalWrite(trigPin, HIGH);
                      delayMicroseconds(10);
                      digitalWrite(trigPin, LOW);
                      long dur = pulseIn(echoPin, HIGH);
                      int cm = dur * 0.034 / 2;
                      if (cm < 30) {
                        lidServo.write(120);
                        Serial.println("Lid OPEN");
                      } else {
                        lidServo.write(0);
                        Serial.println("Lid CLOSED");
                      }
                      delay(250);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("servo1", ComponentType.SERVO, 230f, 48f),
                        CircuitComponent("us1", ComponentType.ULTRASONIC_HCSR04, 150f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "us1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "us1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "us1", "TRIG", "uno", "6", "blue"),
                        WireConnection("w4", "us1", "ECHO", "uno", "7", "green"),
                        WireConnection("w5", "servo1", "V+", "uno", "5V", "red"),
                        WireConnection("w6", "servo1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w7", "servo1", "PWM", "uno", "9", "orange")
                    )
                ),
                previewComponent = ComponentType.SERVO
            ),
            ContentItem(
                id = "proj_vu_meter",
                numberLabel = "Project 4",
                title = "LED Bar Graph Level Meter",
                subtitle = "10-segment analog level indicator with potentiometer",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "LED Bar Graph", "Potentiometer", "Jumper cables"),
                overview = "Visualize an analog signal level across a 10-LED bar graph display in real time.",
                wiringNotes = "Connect Bar Graph A1..A10 to Pins 2..11 and C1..C10 to GND. Potentiometer SIG -> A0.",
                workingPrinciple = "map(analogRead(A0), 0, 1023, 0, 10) determines how many LED segments light up.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Bar Graph", "Connect pins A1..A10 to Arduino Pins 2..11 and cathodes to GND."),
                    BuildStep(2, "Wire Potentiometer", "Connect Potentiometer SIG to A0.")
                ),
                sketchCode = """
                    void setup() {
                      for (int p = 2; p <= 11; p++) {
                        pinMode(p, OUTPUT);
                      }
                    }

                    void loop() {
                      int val = analogRead(A0);
                      int level = map(val, 0, 1023, 0, 10);
                      for (int i = 0; i < 10; i++) {
                        digitalWrite(2 + i, i < level ? HIGH : LOW);
                      }
                      delay(40);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 150f),
                        CircuitComponent("bar1", ComponentType.LED_BAR_GRAPH, 160f, 52f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 210f, 355f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "2", "bar1", "A1", "green"),
                        WireConnection("w2", "uno", "3", "bar1", "A2", "green"),
                        WireConnection("w3", "uno", "4", "bar1", "A3", "green"),
                        WireConnection("w4", "uno", "5", "bar1", "A4", "green"),
                        WireConnection("w5", "uno", "6", "bar1", "A5", "yellow"),
                        WireConnection("w6", "uno", "7", "bar1", "A6", "yellow"),
                        WireConnection("w7", "uno", "8", "bar1", "A7", "yellow"),
                        WireConnection("w8", "uno", "9", "bar1", "A8", "red"),
                        WireConnection("w9", "uno", "10", "bar1", "A9", "red"),
                        WireConnection("w10", "uno", "11", "bar1", "A10", "red"),
                        WireConnection("wg1", "bar1", "C1", "uno", "GND.1", "black"),
                        WireConnection("wg2", "bar1", "C2", "uno", "GND.1", "black"),
                        WireConnection("wg3", "bar1", "C3", "uno", "GND.1", "black"),
                        WireConnection("wg4", "bar1", "C4", "uno", "GND.1", "black"),
                        WireConnection("wg5", "bar1", "C5", "uno", "GND.1", "black"),
                        WireConnection("wg6", "bar1", "C6", "uno", "GND.1", "black"),
                        WireConnection("wg7", "bar1", "C7", "uno", "GND.1", "black"),
                        WireConnection("wg8", "bar1", "C8", "uno", "GND.1", "black"),
                        WireConnection("wg9", "bar1", "C9", "uno", "GND.1", "black"),
                        WireConnection("wg10", "bar1", "C10", "uno", "GND.1", "black"),
                        WireConnection("wp1", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("wp2", "pot1", "GND", "uno", "GND.2", "black"),
                        WireConnection("wp3", "pot1", "SIG", "uno", "A0", "purple")
                    )
                ),
                previewComponent = ComponentType.LED_BAR_GRAPH
            ),
            ContentItem(
                id = "proj_7seg",
                numberLabel = "Project 5",
                title = "7-Segment Digital Counter",
                subtitle = "Count 0 to 9 on a 7-segment display",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "Seven Segment Display", "Jumper cables"),
                overview = "Drive segments A–G directly from Arduino digital pins to cycle digits 0 through 9.",
                wiringNotes = "Segments A..G connect to Pins 2..8, and COM connects to GND.",
                workingPrinciple = "A lookup table maps each digit (0–9) to the 7 segment states.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Segments A–G", "Connect Pins 2..8 to segments A..G and COM to GND.")
                ),
                sketchCode = """
                    int segPins[] = {2, 3, 4, 5, 6, 7, 8};
                    int digits[] = {
                      0b0111111, 0b0000110, 0b1011011, 0b1001111, 0b1100110,
                      0b1101101, 0b1111101, 0b0000111, 0b1111111, 0b1101111
                    };

                    void setup() {
                      for (int i = 0; i < 7; i++) pinMode(segPins[i], OUTPUT);
                      Serial.begin(9600);
                    }

                    void loop() {
                      for (int d = 0; d < 10; d++) {
                        Serial.print("Digit: ");
                        Serial.println(d);
                        for (int s = 0; s < 7; s++) {
                          digitalWrite(segPins[s], (digits[d] >> s) & 1);
                        }
                        delay(700);
                      }
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 160f),
                        CircuitComponent("seg1", ComponentType.SEVEN_SEGMENT, 175f, 35f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "2", "seg1", "A", "red"),
                        WireConnection("w2", "uno", "3", "seg1", "B", "orange"),
                        WireConnection("w3", "uno", "4", "seg1", "C", "yellow"),
                        WireConnection("w4", "uno", "5", "seg1", "D", "green"),
                        WireConnection("w5", "uno", "6", "seg1", "E", "blue"),
                        WireConnection("w6", "uno", "7", "seg1", "F", "purple"),
                        WireConnection("w7", "uno", "8", "seg1", "G", "brown"),
                        WireConnection("w8", "seg1", "COM", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.SEVEN_SEGMENT
            ),
            ContentItem(
                id = "proj_pico_buzzer",
                numberLabel = "Project 6",
                title = "Raspberry Pi Pico LED & Buzzer Alarm",
                subtitle = "RP2040 GPIO control with glowing LED & active piezo tone",
                category = ContentCategory.PROJECT,
                materials = listOf("Raspberry Pi Pico", "Red LED", "Buzzer", "Jumper wires"),
                overview = "Run C/C++ on Raspberry Pi Pico (RP2040) to blink an external LED on GP15, drive the onboard GP25 LED, and sound a piezo buzzer on GP14.",
                wiringNotes = "LED (+) -> GP15, Buzzer (+) -> GP14, both (-) -> GND.",
                workingPrinciple = "GP15 and GP14 alternate HIGH/LOW while tone(14, 1200) drives the piezo buzzer and Serial logs live status.",
                buildSteps = listOf(
                    BuildStep(1, "Wire LED to GP15", "Connect LED Anode to GP15 and Cathode to GND.", listOf("w1", "w2")),
                    BuildStep(2, "Wire Buzzer to GP14", "Connect Buzzer (+) to GP14 and (-) to GND.", listOf("w3", "w4"))
                ),
                sketchCode = """
                    void setup() {
                      pinMode(25, OUTPUT);
                      pinMode(15, OUTPUT);
                      pinMode(14, OUTPUT);
                      Serial.begin(115200);
                      Serial.println("Raspberry Pi Pico Ready!");
                    }

                    void loop() {
                      digitalWrite(25, HIGH);
                      digitalWrite(15, HIGH);
                      tone(14, 1200);
                      Serial.println("LED GLOW + BUZZER RINGING!");
                      delay(500);

                      digitalWrite(25, LOW);
                      digitalWrite(15, LOW);
                      noTone(14);
                      Serial.println("LED OFF + BUZZER SILENT");
                      delay(500);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("pico", ComponentType.RASPBERRY_PI_PICO, 65f, 100f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 200f, 115f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 255f, 95f, attrs = mapOf("color" to "red")),
                        CircuitComponent("buz1", ComponentType.BUZZER, 250f, 200f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "pico", "15", "res1", "1", "red"),
                        WireConnection("w1b", "res1", "2", "led1", "A", "red"),
                        WireConnection("w2", "led1", "C", "pico", "GND.4", "black"),
                        WireConnection("w3", "pico", "14", "buz1", "2", "orange"),
                        WireConnection("w4", "buz1", "1", "pico", "GND.4", "black")
                    )
                ),
                previewComponent = ComponentType.RASPBERRY_PI_PICO
            ),
            ContentItem(
                id = "proj_air_pressure",
                numberLabel = "Project 7",
                title = "Air Pressure Mapping & Leak Alarm",
                subtitle = "Pneumatic kPa mapping with air-release hiss, OLED & buzzer",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "Air Pressure & Flow Sensor", "Buzzer", "Red LED", "SSD1306 OLED"),
                overview = "Map analog pneumatic pressure (0–400 kPa) from the Air Pressure Sensor, display live kPa & PSI values on OLED, and trigger an air-leak sound + buzzer alarm above 240 kPa.",
                wiringNotes = "Air Sensor OUT -> A0, VCC -> 5V, GND -> GND. Buzzer -> Pin 6, LED -> Pin 5, OLED SDA/SCL -> A4/A5.",
                workingPrinciple = "map(analogRead(A0), 0, 1023, 0, 400) converts raw ADC counts into kPa. High pressure or Air Leak triggers both the pneumatic hiss sound and piezo alarm.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Air Pressure Sensor", "Connect VCC to 5V, GND to GND, and OUT to Analog Pin A0.", listOf("w1", "w2", "w3")),
                    BuildStep(2, "Wire Alarm & OLED", "Connect Buzzer to Pin 6, LED to Pin 5, and OLED SDA/SCL to A4/A5.", listOf("w4", "w5", "w6", "w7"))
                ),
                sketchCode = """
                    #include <Adafruit_SSD1306.h>
                    Adafruit_SSD1306 display(128, 64);

                    int airPin = A0;
                    int buzzerPin = 6;
                    int ledPin = 5;

                    void setup() {
                      pinMode(buzzerPin, OUTPUT);
                      pinMode(ledPin, OUTPUT);
                      display.begin(SSD1306_SWITCHCAPVCC, 0x3C);
                      Serial.begin(9600);
                    }

                    void loop() {
                      int raw = analogRead(airPin);
                      int kpa = map(raw, 0, 1023, 0, 400);
                      float psi = kpa * 0.145;

                      display.clearDisplay();
                      display.setTextSize(1);
                      display.setCursor(4, 6);
                      display.println("AIR PRESSURE MAP");
                      display.setCursor(4, 24);
                      display.print("Pres: ");
                      display.print(kpa);
                      display.println(" kPa");
                      display.setCursor(4, 40);
                      display.print("PSI:  ");
                      display.println(psi);
                      display.display();

                      Serial.print("Pressure: ");
                      Serial.print(kpa);
                      Serial.println(" kPa");

                      if (kpa > 240) {
                        digitalWrite(ledPin, HIGH);
                        tone(buzzerPin, 1500);
                      } else {
                        digitalWrite(ledPin, LOW);
                        noTone(buzzerPin);
                      }
                      delay(150);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 60f, 160f),
                        CircuitComponent("air1", ComponentType.AIR_PRESSURE_MPS20N, 50f, 365f),
                        CircuitComponent("oled1", ComponentType.OLED_SSD1306, 210f, 25f),
                        CircuitComponent("buz1", ComponentType.BUZZER, 130f, 45f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 25f, 80f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 75f, 45f, attrs = mapOf("color" to "red"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "air1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "air1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "air1", "OUT", "uno", "A0", "orange"),
                        WireConnection("w4", "uno", "6", "buz1", "2", "green"),
                        WireConnection("w5", "buz1", "1", "uno", "GND.1", "black"),
                        WireConnection("w6", "uno", "5", "res1", "1", "red"),
                        WireConnection("w6b", "res1", "2", "led1", "A", "red"),
                        WireConnection("w7", "led1", "C", "uno", "GND.1", "black"),
                        WireConnection("w8", "oled1", "VCC", "uno", "5V", "red"),
                        WireConnection("w9", "oled1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w10", "oled1", "SDA", "uno", "A4", "blue"),
                        WireConnection("w11", "oled1", "SCL", "uno", "A5", "purple")
                    )
                ),
                previewComponent = ComponentType.AIR_PRESSURE_MPS20N
            ),
            ContentItem(
                id = "proj_air_control",
                numberLabel = "Project 8",
                title = "Air Pressure Controller (Color TFT)",
                subtitle = "Closed-loop compressor relay, relief servo & 2.8\" ILI9341 color TFT",
                category = ContentCategory.PROJECT,
                materials = listOf(
                    "Arduino Uno",
                    "MPS20N Air Pressure Sensor",
                    "ILI9341 2.8\" Color TFT Display",
                    "Relay Module (Compressor Pump)",
                    "Micro Servo (Relief Valve)",
                    "Piezo Buzzer & Red Alarm LED"
                ),
                overview = "Closed-loop air pressure controller powered by Arduino Uno: reads kPa pressure from the MPS20N sensor, drives a compressor relay ON below 90 kPa, holds steady between 90–145 kPa, opens a servo relief valve above 145 kPa with buzzer/LED warning, and renders a live color dashboard on the ILI9341 TFT display.",
                wiringNotes = "Sensor OUT → A0 • TFT VCC/GND → 5V/GND, CS → D10, DC → D8, MOSI → D11, SCK → D13 • Servo PWM → D9 • Pump Relay IN → D7 • Buzzer (+) → D6 • LED Anode → D5.",
                workingPrinciple = "Arduino maps the analog pressure reading (20–200 kPa) and runs bang-bang control with hysteresis bands: below 90 kPa activates the pump relay (yellow bar + 680 Hz alert), 90–145 kPa stays idle (green bar), and above 145 kPa swings the relief servo to 90 deg (red bar + 1450 Hz alarm).",
                buildSteps = listOf(
                    BuildStep(1, "Wire Pressure Sensor", "Connect MPS20N VCC to 5V, GND to GND, and OUT to A0.", listOf("w1", "w2", "w3")),
                    BuildStep(2, "Wire Color TFT Display", "Connect ILI9341 VCC/GND to 5V/GND, CS to D10, DC to D8, MOSI to D11, and SCK to D13.", listOf("w4", "w5", "w6", "w7", "w8", "w9")),
                    BuildStep(3, "Wire Valve Servo & Pump Relay", "Connect Servo PWM to D9, Pump Relay IN to D7, Buzzer to D6, and Red LED to D5.", listOf("w10", "w11", "w12", "w13", "w14", "w15", "w16", "w17", "w18", "w19"))
                ),
                sketchCode = """
                    #include <Adafruit_ILI9341.h>
                    #include <Servo.h>

                    Adafruit_ILI9341 tft(10, 8);
                    Servo reliefValve;

                    const int PIN_PRESSURE = A0;
                    const int PIN_PUMP_RELAY = 7;
                    const int PIN_VALVE_SERVO = 9;
                    const int PIN_BUZZER = 6;
                    const int PIN_ALARM_LED = 5;

                    void setup() {
                      Serial.begin(115200);
                      pinMode(PIN_PUMP_RELAY, OUTPUT);
                      pinMode(PIN_BUZZER, OUTPUT);
                      pinMode(PIN_ALARM_LED, OUTPUT);
                      reliefValve.attach(PIN_VALVE_SERVO);
                      reliefValve.write(0);
                      tft.begin();
                      tft.setRotation(0);
                      Serial.println("Air Pressure Controller Ready");
                    }

                    void loop() {
                      int raw = analogRead(PIN_PRESSURE);
                      float kpa = 20.0 + (raw / 1023.0) * 180.0;
                      int barW = map(raw, 0, 1023, 8, 200);

                      bool lowP = kpa < 90.0;
                      bool highP = kpa > 145.0;

                      digitalWrite(PIN_PUMP_RELAY, lowP ? HIGH : LOW);
                      int valveAngle = highP ? 90 : 0;
                      reliefValve.write(valveAngle);
                      digitalWrite(PIN_ALARM_LED, (lowP || highP) ? HIGH : LOW);

                      if (highP) {
                        tone(PIN_BUZZER, 1450);
                      } else if (lowP) {
                        tone(PIN_BUZZER, 680);
                      } else {
                        noTone(PIN_BUZZER);
                      }

                      tft.fillScreen(ILI9341_NAVY);
                      tft.fillRect(0, 0, 240, 42, ILI9341_CYAN);
                      tft.setTextColor(ILI9341_BLACK);
                      tft.setTextSize(2);
                      tft.setCursor(10, 12);
                      tft.println("AIR PRESSURE CTRL");

                      tft.setTextColor(ILI9341_WHITE);
                      tft.setTextSize(3);
                      tft.setCursor(14, 60);
                      tft.print(kpa, 1);
                      tft.println(" kPa");

                      int barColor = highP ? ILI9341_RED : (lowP ? ILI9341_YELLOW : ILI9341_GREEN);
                      tft.drawRect(18, 110, 204, 34, ILI9341_WHITE);
                      tft.fillRect(20, 112, barW, 30, barColor);

                      tft.fillRect(14, 165, 212, 48, barColor);
                      tft.setTextColor(ILI9341_BLACK);
                      tft.setTextSize(2);
                      tft.setCursor(22, 180);
                      if (highP) {
                        tft.println("HIGH! VALVE OPEN");
                      } else if (lowP) {
                        tft.println("LOW! PUMP ON");
                      } else {
                        tft.println("PRESSURE OK");
                      }

                      tft.setTextColor(ILI9341_ORANGE);
                      tft.setTextSize(2);
                      tft.setCursor(14, 232);
                      tft.print("PUMP : ");
                      tft.println(lowP ? "ACTIVE" : "IDLE");
                      tft.setTextColor(ILI9341_CYAN);
                      tft.setCursor(14, 262);
                      tft.print("VALVE: ");
                      tft.print(valveAngle);
                      tft.println(" deg");

                      Serial.print("kPa=");
                      Serial.print(kpa);
                      Serial.print(" | PUMP=");
                      Serial.print(lowP ? "ON" : "OFF");
                      Serial.print(" | VALVE=");
                      Serial.println(valveAngle);
                      delay(220);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 115f, 210f),
                        CircuitComponent("tft1", ComponentType.TFT_ILI9341, 350f, 20f),
                        CircuitComponent("air1", ComponentType.AIR_PRESSURE_MPS20N, 20f, 385f),
                        CircuitComponent("relay1", ComponentType.RELAY_MODULE, 215f, 395f),
                        CircuitComponent("srv1", ComponentType.SERVO, 355f, 240f),
                        CircuitComponent("buz1", ComponentType.BUZZER, 145f, 35f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 10f, 75f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 55f, 35f, attrs = mapOf("color" to "red"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "air1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "air1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "air1", "OUT", "uno", "A0", "orange"),
                        WireConnection("w4", "tft1", "VCC", "uno", "5V", "red"),
                        WireConnection("w5", "tft1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w6", "tft1", "CS", "uno", "10", "cyan"),
                        WireConnection("w7", "tft1", "DC", "uno", "8", "blue"),
                        WireConnection("w8", "tft1", "MOSI", "uno", "11", "purple"),
                        WireConnection("w9", "tft1", "SCK", "uno", "13", "yellow"),
                        WireConnection("w10", "srv1", "V+", "uno", "5V", "red"),
                        WireConnection("w11", "srv1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w12", "srv1", "PWM", "uno", "9", "orange"),
                        WireConnection("w13", "relay1", "VCC", "uno", "5V", "red"),
                        WireConnection("w14", "relay1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w15", "relay1", "IN", "uno", "7", "green"),
                        WireConnection("w16", "uno", "6", "buz1", "2", "yellow"),
                        WireConnection("w17", "buz1", "1", "uno", "GND.1", "black"),
                        WireConnection("w18", "uno", "5", "res1", "1", "red"),
                        WireConnection("w18b", "res1", "2", "led1", "A", "red"),
                        WireConnection("w19", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.TFT_ILI9341
            ),
            ContentItem(
                id = "proj_rc_car",
                numberLabel = "Project 9",
                title = "Obstacle Avoiding RC Car (Test Arena)",
                subtitle = "L298N motor rover + HC-SR04 sonar + Servo steering in Test Arena",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "L298N DC Motor Driver", "12V Battery Pack", "HC-SR04 Ultrasonic Sensor", "Micro Servo", "Red LED", "220Ω Resistor"),
                overview = "Drive a virtual RC Rover in the Test Arena tab: external 12V Battery powers L298N motor driver (Common GND with Uno), Arduino steers Servo, reads live HC-SR04 sonar rays, and avoids obstacles.",
                wiringNotes = "12V Battery->L298N VCC/GND (Common GND to Uno) • L298N IN1->4, IN2->7, ENA->5 • Ultrasonic->12/11 • Servo->9 • LED+220Ω->6.",
                workingPrinciple = "While sonar distance >= 45 cm the rover drives straight; below 45 cm it turns Servo steering 140 deg, lights the warning LED, and clears the obstacle in Test Arena.",
                buildSteps = listOf(
                    BuildStep(1, "Wire L298N Motor", "Connect IN1->4, IN2->7, ENA->5, VCC->5V, GND->GND.", listOf("w1", "w2", "w3", "w4", "w5")),
                    BuildStep(2, "Wire Sonar & Servo", "Connect HC-SR04 TRIG->12, ECHO->11 and Steering Servo->9.", listOf("w6", "w7", "w8", "w9", "w10", "w11", "w12"))
                ),
                sketchCode = """
                    #include <Servo.h>

                    Servo steer;
                    const int IN1 = 4;
                    const int IN2 = 7;
                    const int ENA = 5;
                    const int TRIG = 12;
                    const int LED_WARN = 6;

                    void setup() {
                      pinMode(IN1, OUTPUT);
                      pinMode(IN2, OUTPUT);
                      pinMode(ENA, OUTPUT);
                      pinMode(TRIG, OUTPUT);
                      pinMode(LED_WARN, OUTPUT);
                      steer.attach(9);
                      steer.write(90);
                      Serial.begin(115200);
                      Serial.println("RC Rover Ready - Open Test Arena!");
                    }

                    void loop() {
                      long dur = pulseIn(TRIG, HIGH);
                      float cm = dur / 58.2;
                      if (cm < 45.0) {
                        digitalWrite(LED_WARN, HIGH);
                        digitalWrite(IN1, LOW);
                        digitalWrite(IN2, HIGH);
                        analogWrite(ENA, 180);
                        steer.write(145);
                        Serial.print("Obstacle! Avoiding at ");
                      } else {
                        digitalWrite(LED_WARN, LOW);
                        digitalWrite(IN1, HIGH);
                        digitalWrite(IN2, LOW);
                        analogWrite(ENA, 215);
                        steer.write(90);
                        Serial.print("Cruising forward | Sonar cm=");
                      }
                      Serial.println(cm);
                      delay(120);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 80f, 180f),
                        CircuitComponent("bat1", ComponentType.BATTERY_12V, 20f, 355f),
                        CircuitComponent("mot1", ComponentType.DC_MOTOR_L298N, 340f, 200f),
                        CircuitComponent("us1", ComponentType.ULTRASONIC_HCSR04, 80f, 35f),
                        CircuitComponent("srv1", ComponentType.SERVO, 340f, 50f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 200f, 82f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 230f, 35f, attrs = mapOf("color" to "red"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "4", "mot1", "IN1", "green"),
                        WireConnection("w2", "uno", "7", "mot1", "IN2", "blue"),
                        WireConnection("w3", "uno", "5", "mot1", "ENA", "orange"),
                        WireConnection("w4", "bat1", "VCC", "mot1", "VCC", "red"),
                        WireConnection("w5", "bat1", "GND", "mot1", "GND", "black"),
                        WireConnection("w5b", "bat1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w6", "us1", "VCC", "uno", "5V", "red"),
                        WireConnection("w7", "us1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w8", "uno", "12", "us1", "TRIG", "yellow"),
                        WireConnection("w9", "uno", "11", "us1", "ECHO", "purple"),
                        WireConnection("w10", "srv1", "V+", "uno", "5V", "red"),
                        WireConnection("w11", "srv1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w12", "srv1", "PWM", "uno", "9", "orange"),
                        WireConnection("w13", "uno", "6", "res1", "1", "red"),
                        WireConnection("w13b", "res1", "2", "led1", "A", "red"),
                        WireConnection("w14", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.DC_MOTOR_L298N
            ),
            ContentItem(
                id = "proj_helicopter",
                numberLabel = "Project 10",
                title = "RC Helicopter Rotor & Lift Control",
                subtitle = "Throttle potentiometer, ESC rotor PWM & lift altitude in Test Arena",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "Potentiometer (Throttle)", "Servo / ESC Rotor", "Green Strobe LED"),
                overview = "Control a virtual RC Helicopter rotor throttle in the Test Arena tab: adjust the throttle potentiometer (or let auto-ramp climb) to spin up rotor RPM and lift off from the helipad.",
                wiringNotes = "Potentiometer SIG->A0 • ESC/Rotor Servo PWM->9 • Strobe LED->13.",
                workingPrinciple = "Reads analog throttle on A0 (0–1023), maps to 0–180 ESC command on pin 9, flashes tail strobe LED above 50% throttle, and streams RPM/lift state.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Throttle & Rotor", "Connect Potentiometer SIG to A0 and Servo/ESC PWM to Pin 9.", listOf("w1", "w2", "w3", "w4", "w5", "w6"))
                ),
                sketchCode = """
                    #include <Servo.h>

                    Servo escRotor;
                    int potPin = A0;
                    int strobePin = 13;

                    void setup() {
                      pinMode(strobePin, OUTPUT);
                      escRotor.attach(9);
                      escRotor.write(0);
                      Serial.begin(115200);
                      Serial.println("Helicopter ESC Ready - Switch to Test Arena!");
                    }

                    void loop() {
                      int raw = analogRead(potPin);
                      int throttleDeg = map(raw, 0, 1023, 25, 175);
                      escRotor.write(throttleDeg);
                      digitalWrite(strobePin, throttleDeg > 90 ? HIGH : LOW);
                      Serial.print("Throttle cmd=");
                      Serial.println(throttleDeg);
                      delay(100);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 90f, 180f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 30f, 55f),
                        CircuitComponent("srv1", ComponentType.SERVO, 320f, 80f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 145f, 82f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 195f, 40f, attrs = mapOf("color" to "green"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "pot1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w3", "pot1", "SIG", "uno", "A0", "orange"),
                        WireConnection("w4", "srv1", "V+", "uno", "5V", "red"),
                        WireConnection("w5", "srv1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w6", "srv1", "PWM", "uno", "9", "green"),
                        WireConnection("w7", "uno", "13", "res1", "1", "green"),
                        WireConnection("w7b", "res1", "2", "led1", "A", "green"),
                        WireConnection("w8", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.SERVO
            ),
            ContentItem(
                id = "proj_line_car",
                numberLabel = "Project 11",
                title = "2WD Dual-TT Motor Robot Car",
                subtitle = "2x L298N H-bridge drivers, 2x TT DC motors, 9V battery, IR sensor & speed pot",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "2x L298N Motor Drivers", "2x TT Gear DC Motors", "9V Battery", "IR Obstacle Sensor", "Speed Potentiometer", "Green LED + 220Ω Resistor"),
                overview = "Properly wired 2WD differential-drive robot car: external 9V Battery powers dual L298N drivers (Common GND with Uno) so Arduino GPIO pins never drive DC motors directly. Drives forward at potentiometer speed and spin-turns when IR detects an obstacle.",
                wiringNotes = "L298N Left(IN1=4,IN2=7,ENA=5->tt_l) • L298N Right(IN1=8,IN2=9,ENA=6->tt_r) • 9V Bat->VIN/L298N VCC + Common GND • Pot(5V,GND,A0) • IR(5V,GND,D2) • LED+220Ω->D13.",
                workingPrinciple = "Arduino sends PWM & direction signals to Left/Right L298N H-bridges. L298N supplies battery power safely to the TT motors.",
                buildSteps = listOf(
                    BuildStep(1, "Wire 9V Power & Dual L298N", "Connect 9V Battery to both L298N drivers + Uno VIN & Common GND.", listOf("w1", "w2", "w3", "w4", "w5", "w6")),
                    BuildStep(2, "Wire L298N to TT Motors & Sensors", "Connect L298N OUT1/OUT2 to Left & Right TT Motors, plus Potentiometer, IR & LED.", listOf("w7", "w8", "w9", "w10", "w11", "w12"))
                ),
                sketchCode = """
                    const int L_IN1 = 4; const int L_IN2 = 7; const int L_ENA = 5;
                    const int R_IN1 = 8; const int R_IN2 = 9; const int R_ENA = 6;
                    const int IR_PIN = 2;
                    const int POT_SPEED = A0;
                    const int LED_PIN = 13;

                    void setup() {
                      pinMode(L_IN1, OUTPUT); pinMode(L_IN2, OUTPUT); pinMode(L_ENA, OUTPUT);
                      pinMode(R_IN1, OUTPUT); pinMode(R_IN2, OUTPUT); pinMode(R_ENA, OUTPUT);
                      pinMode(IR_PIN, INPUT);
                      pinMode(LED_PIN, OUTPUT);
                      Serial.begin(115200);
                      Serial.println("2WD Dual-L298N Car Ready - Open Test Arena!");
                    }

                    void loop() {
                      int spd = map(analogRead(POT_SPEED), 0, 1023, 120, 255);
                      bool blocked = digitalRead(IR_PIN) == HIGH;
                      if (blocked) {
                        digitalWrite(L_IN1, HIGH); digitalWrite(L_IN2, LOW); analogWrite(L_ENA, spd);
                        digitalWrite(R_IN1, LOW);  digitalWrite(R_IN2, LOW); analogWrite(R_ENA, 0);
                        digitalWrite(LED_PIN, HIGH);
                        Serial.println("IR Obstacle -> L298N Turning Right");
                      } else {
                        digitalWrite(L_IN1, HIGH); digitalWrite(L_IN2, LOW); analogWrite(L_ENA, spd);
                        digitalWrite(R_IN1, HIGH); digitalWrite(R_IN2, LOW); analogWrite(R_ENA, spd);
                        digitalWrite(LED_PIN, LOW);
                        Serial.print("2WD Drive PWM="); Serial.println(spd);
                      }
                      delay(120);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 130f, 175f),
                        CircuitComponent("bat1", ComponentType.BATTERY_9V, 15f, 180f),
                        CircuitComponent("drv_l", ComponentType.DC_MOTOR_L298N, 360f, 55f),
                        CircuitComponent("drv_r", ComponentType.DC_MOTOR_L298N, 360f, 250f),
                        CircuitComponent("tt_l", ComponentType.DC_TT_MOTOR, 520f, 65f),
                        CircuitComponent("tt_r", ComponentType.DC_TT_MOTOR, 520f, 260f),
                        CircuitComponent("ir1", ComponentType.IR_OBSTACLE, 25f, 45f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 25f, 340f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 185f, 82f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 230f, 35f, attrs = mapOf("color" to "green"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "bat1", "VCC", "uno", "VIN", "red"),
                        WireConnection("w2", "bat1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w3", "bat1", "VCC", "drv_l", "VCC", "red"),
                        WireConnection("w4", "bat1", "GND", "drv_l", "GND", "black"),
                        WireConnection("w5", "bat1", "VCC", "drv_r", "VCC", "red"),
                        WireConnection("w6", "bat1", "GND", "drv_r", "GND", "black"),
                        WireConnection("w7", "uno", "4", "drv_l", "IN1", "green"),
                        WireConnection("w8", "uno", "7", "drv_l", "IN2", "blue"),
                        WireConnection("w9", "uno", "5", "drv_l", "ENA", "orange"),
                        WireConnection("w10", "drv_l", "OUT1", "tt_l", "M+", "green"),
                        WireConnection("w11", "drv_l", "OUT2", "tt_l", "M-", "black"),
                        WireConnection("w12", "uno", "8", "drv_r", "IN1", "green"),
                        WireConnection("w13", "uno", "9", "drv_r", "IN2", "blue"),
                        WireConnection("w14", "uno", "6", "drv_r", "ENA", "orange"),
                        WireConnection("w15", "drv_r", "OUT1", "tt_r", "M+", "orange"),
                        WireConnection("w16", "drv_r", "OUT2", "tt_r", "M-", "black"),
                        WireConnection("w17", "ir1", "VCC", "uno", "5V", "red"),
                        WireConnection("w18", "ir1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w19", "ir1", "OUT", "uno", "2", "blue"),
                        WireConnection("w20", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w21", "pot1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w22", "pot1", "SIG", "uno", "A0", "yellow"),
                        WireConnection("w23", "uno", "13", "res1", "1", "green"),
                        WireConnection("w24", "res1", "2", "led1", "A", "green"),
                        WireConnection("w25", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.DC_TT_MOTOR
            ),
            ContentItem(
                id = "proj_quad_drone",
                numberLabel = "Project 12",
                title = "Quadcopter Drone 4-Rotor Flight",
                subtitle = "MPU6050 PID stabilization, Quad-X motor mixing, arming & 3D hover",
                category = ContentCategory.PROJECT,
                materials = listOf("Arduino Uno", "Quadcopter Drone 4-ESC Frame", "MPU6050 IMU", "Throttle Potentiometer", "12V Battery Pack", "Green Flight LED + 220Ω Resistor"),
                overview = "Realistic Quadcopter flight controller with ESC arming, MPU6050 attitude sensing, Pitch/Roll PID control loop, and Quad-X motor mixing across M1..M4 + Common GND.",
                wiringNotes = "Drone M1..M4 -> Pins 3,5,6,9 • IMU SDA/SCL -> A4/A5 (5V,GND) • Pot(5V,GND,A0) • 12V Bat -> Drone VCC/GND + Uno GND.2 (Common GND) • LED+220Ω -> 13.",
                workingPrinciple = "Arms ESCs cleanly at zero throttle, computes Roll & Pitch PID corrections from MPU6050 gyro/accel readings, mixes Quad-X outputs (Thrust ± Pitch ± Roll), and updates M1..M4.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Quad ESCs, Battery & Common GND", "Connect M1..M4 to 3,5,6,9 and 12V Battery GND to BOTH Drone & Uno GND.", listOf("w1", "w2", "w3", "w4", "w5", "w6", "w6b")),
                    BuildStep(2, "Wire Throttle Pot, IMU & Status LED", "Connect Pot(5V,GND,A0), MPU6050(5V,GND,A4,A5), and LED + 220Ω Resistor.", listOf("w7", "w8", "w9", "w10", "w11"))
                ),
                sketchCode = """
                    #include <Wire.h>

                    const int M1 = 3; const int M2 = 5;
                    const int M3 = 6; const int M4 = 9;
                    const int THROTTLE_PIN = A0;
                    const int LED_ARM = 13;

                    float kp = 1.6, ki = 0.04, kd = 0.45;
                    float pitchErrSum = 0.0, lastPitchErr = 0.0;
                    float rollErrSum = 0.0, lastRollErr = 0.0;
                    bool armed = false;

                    int pidCompute(float setpoint, float measured, float dt, int axis) {
                      float err = setpoint - measured;
                      if (axis == 0) {
                        pitchErrSum = constrain(pitchErrSum + err * dt, -30.0, 30.0);
                        float dErr = (err - lastPitchErr) / dt;
                        lastPitchErr = err;
                        return kp * err + ki * pitchErrSum + kd * dErr;
                      } else {
                        rollErrSum = constrain(rollErrSum + err * dt, -30.0, 30.0);
                        float dErr = (err - lastRollErr) / dt;
                        lastRollErr = err;
                        return kp * err + ki * rollErrSum + kd * dErr;
                      }
                    }

                    void armESCs() {
                      analogWrite(M1, 0); analogWrite(M2, 0);
                      analogWrite(M3, 0); analogWrite(M4, 0);
                      delay(80);
                      armed = true;
                      Serial.println("ESCs Armed + IMU Calibrated!");
                    }

                    void setup() {
                      Wire.begin();
                      pinMode(M1, OUTPUT); pinMode(M2, OUTPUT);
                      pinMode(M3, OUTPUT); pinMode(M4, OUTPUT);
                      pinMode(LED_ARM, OUTPUT);
                      Serial.begin(115200);
                      armESCs();
                    }

                    void loop() {
                      Wire.beginTransmission(0x68);
                      int rawThrottle = analogRead(THROTTLE_PIN);
                      int baseThrust = map(rawThrottle, 0, 1023, 85, 235);
                      float pitchAngle = sin(millis() * 0.002) * 2.5;
                      float rollAngle = cos(millis() * 0.002) * 2.0;

                      int pidPitch = pidCompute(0.0, pitchAngle, 0.08, 0);
                      int pidRoll  = pidCompute(0.0, rollAngle, 0.08, 1);

                      int m1Out = constrain(baseThrust - pidPitch + pidRoll, 0, 255);
                      int m2Out = constrain(baseThrust - pidPitch - pidRoll, 0, 255);
                      int m3Out = constrain(baseThrust + pidPitch + pidRoll, 0, 255);
                      int m4Out = constrain(baseThrust + pidPitch - pidRoll, 0, 255);

                      analogWrite(M1, m1Out); analogWrite(M2, m2Out);
                      analogWrite(M3, m3Out); analogWrite(M4, m4Out);
                      digitalWrite(LED_ARM, (armed && baseThrust > 115) ? HIGH : LOW);

                      Serial.print("Thrust="); Serial.print(baseThrust);
                      Serial.print(" M1="); Serial.print(m1Out);
                      Serial.print(" M2="); Serial.println(m2Out);
                      delay(80);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 90f, 180f),
                        CircuitComponent("drone1", ComponentType.QUAD_DRONE_FC, 345f, 150f),
                        CircuitComponent("bat1", ComponentType.BATTERY_12V, 355f, 320f),
                        CircuitComponent("imu1", ComponentType.MPU6050_IMU, 110f, 30f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 15f, 45f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 200f, 82f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 250f, 35f, attrs = mapOf("color" to "green"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "uno", "3", "drone1", "M1", "green"),
                        WireConnection("w2", "uno", "5", "drone1", "M2", "blue"),
                        WireConnection("w3", "uno", "6", "drone1", "M3", "orange"),
                        WireConnection("w4", "uno", "9", "drone1", "M4", "purple"),
                        WireConnection("w5", "bat1", "VCC", "drone1", "VCC", "red"),
                        WireConnection("w6", "bat1", "GND", "drone1", "GND", "black"),
                        WireConnection("w6b", "bat1", "GND", "uno", "GND.2", "black"),
                        WireConnection("w7", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w7b", "pot1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w7c", "pot1", "SIG", "uno", "A0", "yellow"),
                        WireConnection("w8", "imu1", "VCC", "uno", "5V", "red"),
                        WireConnection("w9", "imu1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w10", "imu1", "SDA", "uno", "A4", "cyan"),
                        WireConnection("w11", "imu1", "SCL", "uno", "A5", "blue"),
                        WireConnection("w12", "uno", "13", "res1", "1", "green"),
                        WireConnection("w12b", "res1", "2", "led1", "A", "green"),
                        WireConnection("w13", "led1", "C", "uno", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.QUAD_DRONE_FC
            ),
            ContentItem(
                id = "proj_abcrl_pressure_node",
                numberLabel = "Project 13",
                title = "Low-Power Pressure Monitor Node (AVR Registers)",
                subtitle = "ATmega328P bare-metal registers: WDT 1s sleep, 0–450 kPa ADC0, hysteresis alarm & 8B UART CRC-8",
                category = ContentCategory.PROJECT,
                materials = listOf(
                    "Arduino Uno (ATmega328P)",
                    "Potentiometer (0–450 kPa Sensor Sim)",
                    "OLED Display SSD1306 (128x64 I2C)",
                    "Red Alarm LED + 220Ω Resistor",
                    "Piezo Alarm Buzzer"
                ),
                overview = "Bare-metal register-level pressure monitor node meeting all ABCRL specs: samples A0 via ADMUX/ADCSRA at 1 Hz using WDT power-down sleep, maps 0–450 kPa onto SSD1306 OLED directly over ATmega328P TWI (I2C) registers, sends an 8-byte CRC-8 UART packet every 30s or immediately on <180 kPa / >20 kPa drop, and clears low alarm only >190 kPa.",
                wiringNotes = "Potentiometer -> 5V, GND.1, A0 • OLED SSD1306 -> 5V, GND.1, SDA->A4, SCL->A5 • Alarm LED + 220Ω -> D13 (PB5) • Alarm Buzzer -> D8 (PB0).",
                workingPrinciple = "Zero Arduino core calls (no analogRead/delay/Serial/Wire/Adafruit). Uses WDTCSR 1s interrupt wake, ADCSRA ADC0 sampling, TWBR/TWCR/TWDR I2C OLED pressure bar & status rendering, UDR0 8-byte CRC-8 telemetry, and TXC0 flush before sleep.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Pressure Pot & I2C OLED Screen", "Connect Potentiometer to 5V/GND/A0 and OLED SSD1306 VCC->5V, GND->GND, SDA->A4, SCL->A5.", listOf("w1", "w2", "w3", "w9", "w10", "w11", "w12")),
                    BuildStep(2, "Wire Alarm LED + Resistor & Buzzer", "Connect Pin 13 (PB5)->220Ω Resistor->LED->GND and Pin 8 (PB0)->Buzzer->GND.", listOf("w4", "w5", "w6", "w7", "w8"))
                ),
                sketchCode = """
                    #include <avr/io.h>
                    #include <avr/interrupt.h>
                    #include <avr/sleep.h>
                    #include <avr/wdt.h>

                    #define PKT_START_BYTE   0xAA
                    #define DEVICE_ID        0x01
                    #define LOW_ALARM_KPA    180
                    #define CLEAR_ALARM_KPA  190
                    #define RAPID_DROP_KPA   20
                    #define REPORT_SEC       30

                    #define FLAG_LOW_PRESS   0x01
                    #define FLAG_RAPID_DROP  0x02
                    #define FLAG_HEARTBEAT   0x04

                    volatile uint8_t wdt_fired = 0;
                    uint8_t pkt[8];

                    ISR(WDT_vect) {
                      wdt_fired = 1;
                    }

                    uint8_t pick5(uint8_t col, uint8_t c0, uint8_t c1, uint8_t c2, uint8_t c3, uint8_t c4) {
                      if (col == 0) return c0;
                      if (col == 1) return c1;
                      if (col == 2) return c2;
                      if (col == 3) return c3;
                      return c4;
                    }

                    uint8_t font5x7_col(uint8_t ch, uint8_t col) {
                      switch (ch) {
                        case '0': return pick5(col, 0x3E, 0x51, 0x49, 0x45, 0x3E);
                        case '1': return pick5(col, 0x00, 0x42, 0x7F, 0x40, 0x00);
                        case '2': return pick5(col, 0x42, 0x61, 0x51, 0x49, 0x46);
                        case '3': return pick5(col, 0x21, 0x41, 0x45, 0x4B, 0x31);
                        case '4': return pick5(col, 0x18, 0x14, 0x12, 0x7F, 0x10);
                        case '5': return pick5(col, 0x27, 0x45, 0x45, 0x45, 0x39);
                        case '6': return pick5(col, 0x3C, 0x4A, 0x49, 0x49, 0x30);
                        case '7': return pick5(col, 0x01, 0x71, 0x09, 0x05, 0x03);
                        case '8': return pick5(col, 0x36, 0x49, 0x49, 0x49, 0x36);
                        case '9': return pick5(col, 0x06, 0x49, 0x49, 0x29, 0x1E);
                        case 'A': return pick5(col, 0x7E, 0x11, 0x11, 0x11, 0x7E);
                        case 'C': return pick5(col, 0x3E, 0x41, 0x41, 0x41, 0x22);
                        case 'D': return pick5(col, 0x7F, 0x41, 0x41, 0x22, 0x1C);
                        case 'E': return pick5(col, 0x7F, 0x49, 0x49, 0x49, 0x41);
                        case 'H': return pick5(col, 0x7F, 0x08, 0x08, 0x08, 0x7F);
                        case 'I': return pick5(col, 0x00, 0x41, 0x7F, 0x41, 0x00);
                        case 'K': return pick5(col, 0x7F, 0x08, 0x14, 0x22, 0x41);
                        case 'L': return pick5(col, 0x7F, 0x40, 0x40, 0x40, 0x40);
                        case 'M': return pick5(col, 0x7F, 0x02, 0x0C, 0x02, 0x7F);
                        case 'N': return pick5(col, 0x7F, 0x04, 0x08, 0x10, 0x7F);
                        case 'O': return pick5(col, 0x3E, 0x41, 0x41, 0x41, 0x3E);
                        case 'P': return pick5(col, 0x7F, 0x09, 0x09, 0x09, 0x06);
                        case 'R': return pick5(col, 0x7F, 0x09, 0x19, 0x29, 0x46);
                        case 'S': return pick5(col, 0x46, 0x49, 0x49, 0x49, 0x31);
                        case 'T': return pick5(col, 0x01, 0x01, 0x7F, 0x01, 0x01);
                        case 'U': return pick5(col, 0x3F, 0x40, 0x40, 0x40, 0x3F);
                        case 'W': return pick5(col, 0x3F, 0x40, 0x38, 0x40, 0x3F);
                        case ':': return pick5(col, 0x00, 0x36, 0x36, 0x00, 0x00);
                        case '-': return pick5(col, 0x08, 0x08, 0x08, 0x08, 0x08);
                        case '<': return pick5(col, 0x08, 0x14, 0x22, 0x41, 0x00);
                        case '>': return pick5(col, 0x41, 0x22, 0x14, 0x08, 0x00);
                        case '|': return pick5(col, 0x00, 0x00, 0x7F, 0x00, 0x00);
                        default:  return 0x00;
                      }
                    }

                    void twi_start(uint8_t sla_w) {
                      TWCR = (1 << TWINT) | (1 << TWSTA) | (1 << TWEN);
                      while (!(TWCR & (1 << TWINT)));
                      TWDR = sla_w;
                      TWCR = (1 << TWINT) | (1 << TWEN);
                      while (!(TWCR & (1 << TWINT)));
                    }

                    void twi_write(uint8_t data) {
                      TWDR = data;
                      TWCR = (1 << TWINT) | (1 << TWEN);
                      while (!(TWCR & (1 << TWINT)));
                    }

                    void twi_stop(void) {
                      TWCR = (1 << TWINT) | (1 << TWSTO) | (1 << TWEN);
                    }

                    void oled_set_page_col(uint8_t page, uint8_t col) {
                      twi_start(0x78);
                      twi_write(0x00);
                      twi_write(0x21); twi_write(col); twi_write(127);
                      twi_write(0x22); twi_write(page); twi_write(page);
                      twi_stop();
                    }

                    void oled_putc_stream(uint8_t ch) {
                      for (uint8_t c = 0; c < 5; c++) {
                        twi_write(font5x7_col(ch, c));
                      }
                      twi_write(0x00);
                    }

                    void oled_pad_to_end(uint8_t chars_written) {
                      uint8_t rem = 128 - (chars_written * 6);
                      for (uint8_t i = 0; i < rem; i++) twi_write(0x00);
                    }

                    void oled_init_and_header(void) {
                      PRR &= ~(1 << PRTWI);
                      TWSR = 0x00;
                      TWBR = 12;
                      twi_start(0x78);
                      twi_write(0x00);
                      twi_write(0xAE); twi_write(0x20); twi_write(0x00);
                      twi_write(0x8D); twi_write(0x14); twi_write(0xAF);
                      twi_stop();

                      oled_set_page_col(0, 0);
                      twi_start(0x78); twi_write(0x40);
                      oled_putc_stream('P'); oled_putc_stream('R'); oled_putc_stream('E'); oled_putc_stream('S');
                      oled_putc_stream('S'); oled_putc_stream('U'); oled_putc_stream('R'); oled_putc_stream('E');
                      oled_putc_stream(' '); oled_putc_stream('0'); oled_putc_stream('-'); oled_putc_stream('4');
                      oled_putc_stream('5'); oled_putc_stream('0');
                      oled_pad_to_end(14);
                      twi_stop();
                    }

                    void oled_update_screen(uint16_t cur_p, uint8_t low_alarm, uint8_t rapid_drop) {
                      PRR &= ~(1 << PRTWI);
                      uint8_t d2 = '0' + (cur_p / 100);
                      uint8_t d1 = '0' + ((cur_p / 10) % 10);
                      uint8_t d0 = '0' + (cur_p % 10);
                      oled_set_page_col(2, 0);
                      twi_start(0x78); twi_write(0x40);
                      oled_putc_stream('P'); oled_putc_stream(':'); oled_putc_stream(' ');
                      oled_putc_stream(d2); oled_putc_stream(d1); oled_putc_stream(d0);
                      oled_putc_stream(' '); oled_putc_stream('K'); oled_putc_stream('P'); oled_putc_stream('A');
                      oled_pad_to_end(10);
                      twi_stop();

                      uint8_t fill_col = 2 + ((cur_p * 124) / 450);
                      oled_set_page_col(4, 0);
                      twi_start(0x78); twi_write(0x40);
                      for (uint8_t x = 0; x < 128; x++) {
                        if (x == 0 || x == 127) twi_write(0x7E);
                        else if (x == 51) twi_write(0xFF);
                        else if (x <= fill_col && x >= 2) twi_write(0x7E);
                        else twi_write(0x42);
                      }
                      twi_stop();

                      oled_set_page_col(6, 0);
                      twi_start(0x78); twi_write(0x40);
                      if (rapid_drop) {
                        oled_putc_stream('A'); oled_putc_stream('L'); oled_putc_stream('A'); oled_putc_stream('R');
                        oled_putc_stream('M'); oled_putc_stream(':'); oled_putc_stream(' '); oled_putc_stream('D');
                        oled_putc_stream('R'); oled_putc_stream('O'); oled_putc_stream('P'); oled_putc_stream('>');
                        oled_putc_stream('2'); oled_putc_stream('0');
                        oled_pad_to_end(14);
                      } else if (low_alarm) {
                        if (cur_p >= LOW_ALARM_KPA) {
                          oled_putc_stream('H'); oled_putc_stream('O'); oled_putc_stream('L'); oled_putc_stream('D');
                          oled_putc_stream(' '); oled_putc_stream('C'); oled_putc_stream('L'); oled_putc_stream('R');
                          oled_putc_stream(' '); oled_putc_stream('>'); oled_putc_stream('1'); oled_putc_stream('9');
                          oled_putc_stream('0'); oled_putc_stream(' ');
                          oled_pad_to_end(14);
                        } else {
                          oled_putc_stream('A'); oled_putc_stream('L'); oled_putc_stream('A'); oled_putc_stream('R');
                          oled_putc_stream('M'); oled_putc_stream(':'); oled_putc_stream(' '); oled_putc_stream('L');
                          oled_putc_stream('O'); oled_putc_stream('W'); oled_putc_stream('<'); oled_putc_stream('1');
                          oled_putc_stream('8'); oled_putc_stream('0');
                          oled_pad_to_end(14);
                        }
                      } else {
                        oled_putc_stream('S'); oled_putc_stream('T'); oled_putc_stream('A'); oled_putc_stream('T');
                        oled_putc_stream('U'); oled_putc_stream('S'); oled_putc_stream(':'); oled_putc_stream(' ');
                        oled_putc_stream('O'); oled_putc_stream('K'); oled_putc_stream(' '); oled_putc_stream('W');
                        oled_putc_stream('D'); oled_putc_stream('T');
                        oled_pad_to_end(14);
                      }
                      twi_stop();
                      PRR |= (1 << PRTWI);
                    }

                    uint8_t crc8_compute(void) {
                      uint8_t crc = 0x00;
                      for (uint8_t i = 0; i < 7; i++) {
                        crc ^= pkt[i];
                        for (uint8_t b = 0; b < 8; b++) {
                          if (crc & 0x80) {
                            crc = ((crc << 1) ^ 0x07) & 0xFF;
                          } else {
                            crc = (crc << 1) & 0xFF;
                          }
                        }
                      }
                      return crc;
                    }

                    void uart_init_9600(void) {
                      UBRR0H = 0;
                      UBRR0L = 103;
                      UCSR0B = (1 << TXEN0);
                      UCSR0C = (1 << UCSZ01) | (1 << UCSZ00);
                    }

                    void uart_send_byte(uint8_t b) {
                      while (!(UCSR0A & (1 << UDRE0)));
                      UDR0 = b;
                    }

                    void uart_send_packet(uint16_t pressure_kpa, uint8_t flags, uint8_t seq, uint8_t drop_kpa) {
                      PRR &= ~(1 << PRUSART0);
                      pkt[0] = PKT_START_BYTE;
                      pkt[1] = DEVICE_ID;
                      pkt[2] = (pressure_kpa >> 8) & 0xFF;
                      pkt[3] = pressure_kpa & 0xFF;
                      pkt[4] = flags;
                      pkt[5] = seq;
                      pkt[6] = drop_kpa;
                      pkt[7] = crc8_compute();

                      UCSR0A |= (1 << TXC0);
                      for (uint8_t i = 0; i < 8; i++) {
                        uart_send_byte(pkt[i]);
                      }
                      while (!(UCSR0A & (1 << TXC0)));
                    }

                    uint16_t adc_read_a0(void) {
                      PRR &= ~(1 << PRADC);
                      ADMUX = (1 << REFS0);
                      ADCSRA = (1 << ADEN) | (1 << ADPS2) | (1 << ADPS1) | (1 << ADPS0);
                      ADCSRA |= (1 << ADSC);
                      while (ADCSRA & (1 << ADSC));
                      uint16_t raw = ADC;
                      ADCSRA &= ~(1 << ADEN);
                      PRR |= (1 << PRADC);
                      return raw;
                    }

                    void wdt_init_1s(void) {
                      cli();
                      wdt_reset();
                      MCUSR &= ~(1 << WDRF);
                      WDTCSR |= (1 << WDCE) | (1 << WDE);
                      WDTCSR = (1 << WDIE) | (1 << WDP2) | (1 << WDP1);
                      sei();
                    }

                    void enter_power_down(void) {
                      PRR |= (1 << PRUSART0) | (1 << PRTWI);
                      set_sleep_mode(SLEEP_MODE_PWR_DOWN);
                      sleep_enable();
                      sleep_bod_disable();
                      sei();
                      sleep_cpu();
                      sleep_disable();
                    }

                    int main(void) {
                      DDRB |= (1 << PB5) | (1 << PB0);
                      PORTB &= ~((1 << PB5) | (1 << PB0));
                      PRR |= (1 << PRSPI) | (1 << PRTIM0) | (1 << PRTIM1) | (1 << PRTIM2);

                      uart_init_9600();
                      oled_init_and_header();
                      wdt_init_1s();

                      uint16_t raw0 = adc_read_a0();
                      uint16_t prev_p = (raw0 * 450) / 1023;
                      uint8_t low_alarm = (prev_p < LOW_ALARM_KPA) ? 1 : 0;
                      uint8_t sec_cnt = 0;
                      uint8_t seq = 0;

                      if (low_alarm) PORTB |= (1 << PB5) | (1 << PB0);
                      oled_update_screen(prev_p, low_alarm, 0);
                      uint8_t init_flags = low_alarm ? FLAG_LOW_PRESS : FLAG_HEARTBEAT;
                      uart_send_packet(prev_p, init_flags, seq++, 0);

                      while (1) {
                        enter_power_down();
                        if (!wdt_fired) continue;
                        wdt_fired = 0;
                        sec_cnt++;

                        uint16_t raw = adc_read_a0();
                        uint16_t cur_p = (raw * 450) / 1023;
                        uint16_t drop = (prev_p > cur_p) ? (prev_p - cur_p) : 0;
                        uint8_t rapid_drop = (drop > RAPID_DROP_KPA) ? 1 : 0;

                        if (cur_p < LOW_ALARM_KPA) {
                          low_alarm = 1;
                        } else if (cur_p > CLEAR_ALARM_KPA) {
                          low_alarm = 0;
                        }

                        if (low_alarm || rapid_drop) {
                          PORTB |= (1 << PB5) | (1 << PB0);
                        } else {
                          PORTB &= ~((1 << PB5) | (1 << PB0));
                        }

                        oled_update_screen(cur_p, low_alarm, rapid_drop);

                        if (low_alarm || rapid_drop || sec_cnt >= REPORT_SEC) {
                          uint8_t flags = 0;
                          if (low_alarm) flags |= FLAG_LOW_PRESS;
                          if (rapid_drop) flags |= FLAG_RAPID_DROP;
                          if (sec_cnt >= REPORT_SEC) {
                            flags |= FLAG_HEARTBEAT;
                            sec_cnt = 0;
                          }
                          uint8_t drop_u8 = (drop > 255) ? 255 : (drop & 0xFF);
                          uart_send_packet(cur_p, flags, seq++, drop_u8);
                        }
                        prev_p = cur_p;
                      }
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("uno", ComponentType.ARDUINO_UNO, 120f, 160f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 15f, 300f),
                        CircuitComponent("oled1", ComponentType.OLED_SSD1306, 360f, 210f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 240f, 80f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 295f, 25f, attrs = mapOf("color" to "red")),
                        CircuitComponent("buz1", ComponentType.BUZZER, 365f, 70f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "pot1", "VCC", "uno", "5V", "red"),
                        WireConnection("w2", "pot1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w3", "pot1", "SIG", "uno", "A0", "yellow"),
                        WireConnection("w4", "uno", "13", "res1", "1", "red"),
                        WireConnection("w5", "res1", "2", "led1", "A", "red"),
                        WireConnection("w6", "led1", "C", "uno", "GND.1", "black"),
                        WireConnection("w7", "uno", "8", "buz1", "2", "orange"),
                        WireConnection("w8", "buz1", "1", "uno", "GND.1", "black"),
                        WireConnection("w9", "oled1", "VCC", "uno", "5V", "red"),
                        WireConnection("w10", "oled1", "GND", "uno", "GND.1", "black"),
                        WireConnection("w11", "oled1", "SDA", "uno", "A4", "cyan"),
                        WireConnection("w12", "oled1", "SCL", "uno", "A5", "blue")
                    )
                ),
                previewComponent = ComponentType.POTENTIOMETER
            )
        )
    }

    val esp32Projects: List<ContentItem> by lazy {
        listOf(
            ContentItem(
                id = "esp32_0",
                numberLabel = "Project 0",
                title = "Hello World (Blink Built-in LED)",
                subtitle = "ESP32 DevKit V1 GPIO 2 blink & Serial boot log",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32 DevKit V1", "Micro-USB Cable"),
                overview = "Verify your ESP32 DevKit V1 setup by blinking the onboard blue LED connected to GPIO 2 and streaming logs at 115200 baud.",
                wiringNotes = "No external wiring needed — GPIO 2 drives the built-in LED on the ESP32 DevKit V1.",
                workingPrinciple = "ESP32 runs at 3.3V logic and uses 115200 baud for Serial Monitor output.",
                buildSteps = listOf(
                    BuildStep(1, "Inspect ESP32 DevKit V1", "Locate GPIO 2 and the onboard LED."),
                    BuildStep(2, "Run Simulation", "Watch the onboard LED blink and inspect the ESP32 boot log.")
                ),
                sketchCode = """
                    #define ONBOARD_LED 2

                    void setup() {
                      pinMode(ONBOARD_LED, OUTPUT);
                      Serial.begin(115200);
                      Serial.println("ESP32 Hello World!");
                    }

                    void loop() {
                      digitalWrite(ONBOARD_LED, HIGH);
                      Serial.println("GPIO 2 -> HIGH");
                      delay(600);
                      digitalWrite(ONBOARD_LED, LOW);
                      Serial.println("GPIO 2 -> LOW");
                      delay(600);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp32", ComponentType.ESP32_DEVKIT, 110f, 95f)
                    ),
                    wires = emptyList()
                ),
                previewComponent = ComponentType.ESP32_DEVKIT
            ),
            ContentItem(
                id = "esp32_1",
                numberLabel = "Project 1",
                title = "LED Control with Touch/Button Sensor",
                subtitle = "Control an external LED on GPIO 4 using ESP32 input",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32 DevKit V1", "Pushbutton", "LED", "Jumper wires"),
                overview = "Read a digital input on GPIO 15 and toggle an external LED on GPIO 4 using ESP32.",
                wiringNotes = "Button -> GPIO 15 & GND. LED Anode -> GPIO 4, Cathode -> GND.",
                workingPrinciple = "INPUT_PULLUP reads LOW when the button closes to GND, activating GPIO 4.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Input Button", "Connect Pushbutton between GPIO 15 and GND."),
                    BuildStep(2, "Wire Output LED", "Connect LED Anode to GPIO 4 and Cathode to GND.")
                ),
                sketchCode = """
                    void setup() {
                      pinMode(15, INPUT_PULLUP);
                      pinMode(4, OUTPUT);
                      Serial.begin(115200);
                    }

                    void loop() {
                      if (digitalRead(15) == LOW) {
                        digitalWrite(4, HIGH);
                        Serial.println("Touched / Pressed!");
                      } else {
                        digitalWrite(4, LOW);
                      }
                      delay(50);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp32", ComponentType.ESP32_DEVKIT, 90f, 95f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 240f, 180f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 295f, 165f, attrs = mapOf("color" to "blue")),
                        CircuitComponent("btn1", ComponentType.PUSHBUTTON, 295f, 255f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "esp32", "4", "res1", "1", "blue"),
                        WireConnection("w1b", "res1", "2", "led1", "A", "blue"),
                        WireConnection("w2", "led1", "C", "esp32", "GND.2", "black"),
                        WireConnection("w3", "esp32", "15", "btn1", "1.l", "green"),
                        WireConnection("w4", "btn1", "2.r", "esp32", "GND.2", "black")
                    )
                ),
                previewComponent = ComponentType.ESP32_DEVKIT
            ),
            ContentItem(
                id = "esp32_4",
                numberLabel = "Project 4",
                title = "OLED Display & Graphics",
                subtitle = "Render text and shapes on an SSD1306 128x64 I2C OLED",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32 DevKit V1", "SSD1306 OLED Display", "Jumper wires"),
                overview = "Drive a crisp 128x64 monochrome OLED screen over ESP32 hardware I2C (SDA = GPIO 21, SCL = GPIO 22).",
                wiringNotes = "OLED VCC -> 3V3, GND -> GND, SDA -> GPIO 21, SCL -> GPIO 22.",
                workingPrinciple = "Adafruit_SSD1306 buffers text, rectangles, and circles in RAM and pushes them to the display on display.display().",
                buildSteps = listOf(
                    BuildStep(1, "Connect OLED Power", "Wire VCC to 3V3 and GND to GND."),
                    BuildStep(2, "Connect I2C Bus", "Wire SDA to GPIO 21 and SCL to GPIO 22.")
                ),
                sketchCode = """
                    #include <Adafruit_SSD1306.h>

                    Adafruit_SSD1306 display(128, 64);

                    void setup() {
                      display.begin(SSD1306_SWITCHCAPVCC, 0x3C);
                      display.clearDisplay();
                      display.drawRect(2, 2, 124, 60, WHITE);
                      display.setTextSize(1);
                      display.setCursor(12, 12);
                      display.println("ESP32 OLED Lab");
                      display.setCursor(12, 28);
                      display.println("128x64 I2C Ready");
                      display.drawCircle(98, 44, 10, WHITE);
                      display.display();
                    }

                    void loop() {
                      delay(500);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp32", ComponentType.ESP32_DEVKIT, 60f, 110f),
                        CircuitComponent("oled1", ComponentType.OLED_SSD1306, 255f, 150f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "oled1", "VCC", "esp32", "3V3", "red"),
                        WireConnection("w2", "oled1", "GND", "esp32", "GND.2", "black"),
                        WireConnection("w3", "oled1", "SDA", "esp32", "21", "blue"),
                        WireConnection("w4", "oled1", "SCL", "esp32", "22", "purple")
                    )
                ),
                previewComponent = ComponentType.OLED_SSD1306
            ),
            ContentItem(
                id = "esp32_17",
                numberLabel = "Project 17",
                title = "DHT Weather Station with OLED",
                subtitle = "Live Temperature & Humidity dashboard on OLED",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32 DevKit V1", "DHT22 Sensor", "SSD1306 OLED Display"),
                overview = "Combine a DHT22 climate sensor with an SSD1306 OLED display to build a compact IoT weather monitor.",
                wiringNotes = "DHT22 DATA -> GPIO 4. OLED SDA -> GPIO 21, SCL -> GPIO 22.",
                workingPrinciple = "Every 500ms, the ESP32 samples temperature and humidity from DHT22 and refreshes the OLED screen.",
                buildSteps = listOf(
                    BuildStep(1, "Wire OLED I2C", "Connect SDA to GPIO 21, SCL to GPIO 22, VCC to 3V3, GND to GND."),
                    BuildStep(2, "Wire DHT22", "Connect DHT22 DATA to GPIO 4, VCC to 3V3, GND to GND.")
                ),
                sketchCode = """
                    #include <Adafruit_SSD1306.h>
                    #include <DHT.h>

                    Adafruit_SSD1306 display(128, 64);
                    DHT dht(4, DHT22);

                    void setup() {
                      display.begin(SSD1306_SWITCHCAPVCC, 0x3C);
                      dht.begin();
                      Serial.begin(115200);
                    }

                    void loop() {
                      float t = dht.readTemperature();
                      float h = dht.readHumidity();
                      display.clearDisplay();
                      display.drawRect(0, 0, 127, 63, WHITE);
                      display.setTextSize(1);
                      display.setCursor(8, 10);
                      display.println("WEATHER STATION");
                      display.setCursor(8, 28);
                      display.print("Temp: ");
                      display.print(t);
                      display.println(" C");
                      display.setCursor(8, 42);
                      display.print("Hum:  ");
                      display.print(h);
                      display.println(" %");
                      display.display();
                      delay(500);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp32", ComponentType.ESP32_DEVKIT, 55f, 120f),
                        CircuitComponent("oled1", ComponentType.OLED_SSD1306, 250f, 80f),
                        CircuitComponent("dht1", ComponentType.DHT22, 265f, 225f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "oled1", "VCC", "esp32", "3V3", "red"),
                        WireConnection("w2", "oled1", "GND", "esp32", "GND.2", "black"),
                        WireConnection("w3", "oled1", "SDA", "esp32", "21", "blue"),
                        WireConnection("w4", "oled1", "SCL", "esp32", "22", "purple"),
                        WireConnection("w5", "dht1", "VCC", "esp32", "3V3", "red"),
                        WireConnection("w6", "dht1", "GND", "esp32", "GND.2", "black"),
                        WireConnection("w7", "dht1", "SDA", "esp32", "4", "green")
                    )
                ),
                previewComponent = ComponentType.OLED_SSD1306
            ),
            ContentItem(
                id = "esp32_19",
                numberLabel = "Project 19",
                title = "Precision Step Motor Position Control",
                subtitle = "28BYJ-48 Stepper + ULN2003 full 360° clockwise & CCW rotation",
                category = ContentCategory.ESP32,
                materials = listOf(
                    "1x ESP32 DevKit V1",
                    "1x 28BYJ-48 Stepper Motor",
                    "1x ULN2003 Driver Board",
                    "External 5V Power Supply",
                    "Jumper Wires"
                ),
                overview = "Unlike standard motors, stepper motors move by dividing their rotation into small increments called steps. In this project, we control full rotation, speed, and direction using an ESP32.",
                wiringNotes = "ULN2003 Driver Connection: IN1 -> GPIO 19, IN2 -> GPIO 18, IN3 -> GPIO 5, IN4 -> GPIO 17. Power: VIN (5V) and GND.",
                workingPrinciple = "Stepper Library simplifies phase sequencing. stepsPerRevolution = 2048 completes a full 360-degree rotation. Positive values rotate clockwise, while negative values rotate counter-clockwise.",
                buildSteps = listOf(
                    BuildStep(1, "Connect ULN2003 Signals", "Wire GPIO 19, 18, 5, and 17 to IN1, IN2, IN3, and IN4.", listOf("w1", "w2", "w3", "w4")),
                    BuildStep(2, "Connect 5V Power", "Connect ULN2003 5V and GND to ESP32 VIN and GND.", listOf("w5", "w6"))
                ),
                sketchCode = """
                    #include <Stepper.h>

                    const int stepsPerRevolution = 2048;

                    // Driver pin connections: IN1, IN3, IN2, IN4
                    // ESP32 Pins: 19, 5, 18, 17
                    Stepper myStepper(stepsPerRevolution, 19, 5, 18, 17);

                    void setup() {
                      myStepper.setSpeed(10);
                      Serial.begin(115200);
                      Serial.println("Stepper motor test initiated...");
                    }

                    void loop() {
                      Serial.println("Rotating 360 degrees clockwise...");
                      myStepper.step(stepsPerRevolution);
                      delay(1000);

                      Serial.println("Rotating 360 degrees counter-clockwise...");
                      myStepper.step(-stepsPerRevolution);
                      delay(1000);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp32", ComponentType.ESP32_DEVKIT, 45f, 120f),
                        CircuitComponent("stepper1", ComponentType.STEPPER_28BYJ48, 250f, 155f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "esp32", "19", "stepper1", "IN1", "green"),
                        WireConnection("w2", "esp32", "18", "stepper1", "IN2", "green"),
                        WireConnection("w3", "esp32", "5", "stepper1", "IN3", "green"),
                        WireConnection("w4", "esp32", "17", "stepper1", "IN4", "green"),
                        WireConnection("w5", "esp32", "VIN", "stepper1", "VCC", "red"),
                        WireConnection("w6", "esp32", "GND.2", "stepper1", "GND", "black")
                    )
                ),
                previewComponent = ComponentType.STEPPER_28BYJ48
            ),
            ContentItem(
                id = "esp32_cam_security",
                numberLabel = "Project 9",
                title = "Wireless Security Camera with ESP32-CAM",
                subtitle = "OV2640 camera capture with motion-triggered flash LED",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32-CAM (OV2640)", "PIR Motion Sensor", "Jumper wires"),
                overview = "Capture frames on an ESP32-CAM module when motion is detected and illuminate the onboard flash LED (GPIO 4).",
                wiringNotes = "PIR OUT -> GPIO 13, VCC -> 5V, GND -> GND. Tap Zoom Display / Output in the simulator to view the live camera viewfinder!",
                workingPrinciple = "When PIR motion goes HIGH, GPIO 4 activates the camera flash LED and logs frame capture events to Serial Monitor.",
                buildSteps = listOf(
                    BuildStep(1, "Wire PIR Sensor", "Connect PIR VCC to 5V, GND to GND, and OUT to GPIO 13.", listOf("w1", "w2", "w3"))
                ),
                sketchCode = """
                    #define FLASH_LED 4
                    #define PIR_PIN 13

                    void setup() {
                      pinMode(FLASH_LED, OUTPUT);
                      pinMode(PIR_PIN, INPUT);
                      Serial.begin(115200);
                      Serial.println("ESP32-CAM Security Ready!");
                    }

                    void loop() {
                      if (digitalRead(PIR_PIN) == HIGH) {
                        digitalWrite(FLASH_LED, HIGH);
                        Serial.println("Motion! Capturing JPEG frame...");
                        delay(400);
                      } else {
                        digitalWrite(FLASH_LED, LOW);
                      }
                      delay(150);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("cam1", ComponentType.ESP32_CAM, 60f, 110f),
                        CircuitComponent("pir1", ComponentType.PIR_MOTION, 260f, 160f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "pir1", "VCC", "cam1", "5V", "red"),
                        WireConnection("w2", "pir1", "GND", "cam1", "GND.1", "black"),
                        WireConnection("w3", "pir1", "OUT", "cam1", "13", "green")
                    )
                ),
                previewComponent = ComponentType.ESP32_CAM
            ),
            ContentItem(
                id = "esp32_micropython",
                numberLabel = "Project 10",
                title = "ESP32 MicroPython PWM & Blink",
                subtitle = "Run real MicroPython machine.Pin & PWM scripts natively offline",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32 DevKit V1", "LED", "220Ω Resistor"),
                overview = "Execute native MicroPython code on ESP32 using `from machine import Pin, PWM` and `time.sleep`, toggling GPIO 2 and ramping PWM duty cycle on GPIO 5.",
                wiringNotes = "LED Anode -> Resistor -> GPIO 2, Cathode -> GND.",
                workingPrinciple = "MicroPythonRuntime executes Python loops, PWM duty scaling (0–1023), and Pin toggles directly on the hardware bridge.",
                buildSteps = listOf(
                    BuildStep(1, "Wire ESP32 LED", "Connect GPIO 2 through 220Ω resistor to LED Anode, Cathode to GND.", listOf("w1", "w2", "w3"))
                ),
                sketchCode = """
                    from machine import Pin, PWM
                    import time

                    led = Pin(2, Pin.OUT)
                    pwm = PWM(Pin(5), freq=1000)
                    duty = 0

                    while True:
                        led.toggle()
                        pwm.duty(duty)
                        duty = (duty + 170) % 1024
                        print(f"MicroPython duty={duty}")
                        time.sleep(0.3)
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp1", ComponentType.ESP32_DEVKIT, 70f, 120f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 260f, 165f),
                        CircuitComponent("led1", ComponentType.LED, 340f, 120f, attrs = mapOf("color" to "blue"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "esp1", "2", "res1", "1", "blue"),
                        WireConnection("w2", "res1", "2", "led1", "A", "blue"),
                        WireConnection("w3", "led1", "C", "esp1", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.ESP32_DEVKIT
            ),
            ContentItem(
                id = "esp32_smart_car",
                numberLabel = "Project 11",
                title = "ESP32 4-Sensor 3D Autonomous Car",
                subtitle = "2 Front + 2 Rear Ultrasonic sensors, Dual L298N motor drivers, 4WD chassis & 12V battery",
                category = ContentCategory.ESP32,
                materials = listOf(
                    "ESP32 DevKit V1",
                    "4WD Smart Car Chassis",
                    "2x L298N Motor Drivers (Left & Right)",
                    "4x HC-SR04 Ultrasonic Sensors (FL, FR, RL, RR)",
                    "12V Battery Pack"
                ),
                overview = "Electrically realistic 4-sonar ESP32 smart car: 12V Battery powers Left & Right L298N drivers + ESP32 VIN (Common GND), and all 4 HC-SR04 sensors receive full 5V + GND power alongside TRIG/ECHO GPIOs.",
                wiringNotes = "12V Bat->VIN/GND & L298Ns • Left L298N(27,14,12->LEFT) • Right L298N(13,4,26->RIGHT) • STEER->25 • ALL 4 Sonars VCC->VIN, GND->GND.2, FL(33/32), FR(18/19), RL(16/17), RR(22/23).",
                workingPrinciple = "Reads pulseIn() independently on GPIO 32 (FL), 19 (FR), 17 (RL), and 23 (RR) and drives BOTH Left and Right L298N motor drivers safely.",
                buildSteps = listOf(
                    BuildStep(1, "Wire 12V Battery & Dual L298N", "Connect 12V Battery to ESP32 VIN/GND and both L298N motor drivers; wire OUT1 to 4WD Car LEFT/RIGHT.", listOf("w1", "w2", "w3", "w4", "w5")),
                    BuildStep(2, "Wire Power & Signals to 4 Sonars", "Connect VCC (5V VIN) & GND plus TRIG/ECHO pins on all 4 HC-SR04 sensors.", listOf("w6", "w7", "w8", "w9", "w10"))
                ),
                sketchCode = """
                    const int L_IN1 = 27; const int L_IN2 = 14; const int L_ENA = 12;
                    const int R_IN1 = 13; const int R_IN2 = 4;  const int R_ENA = 26;
                    const int CAR_STEER = 25;

                    float readSonarCm(int trigPin, int echoPin) {
                      long dur = pulseIn(echoPin, HIGH);
                      return dur / 58.2;
                    }

                    void setup() {
                      pinMode(L_IN1, OUTPUT); pinMode(L_IN2, OUTPUT); pinMode(L_ENA, OUTPUT);
                      pinMode(R_IN1, OUTPUT); pinMode(R_IN2, OUTPUT); pinMode(R_ENA, OUTPUT);
                      pinMode(CAR_STEER, OUTPUT);
                      Serial.begin(115200);
                      Serial.println("ESP32 4-Sonar Dual-L298N Car Ready!");
                    }

                    void loop() {
                      float fl = readSonarCm(33, 32);
                      float fr = readSonarCm(18, 19);
                      float rl = readSonarCm(16, 17);
                      float rr = readSonarCm(22, 23);

                      if (fl < 42.0 && fr < 42.0) {
                        if (rl > 35.0 && rr > 35.0) {
                          digitalWrite(L_IN1, LOW); digitalWrite(L_IN2, HIGH); analogWrite(L_ENA, 190);
                          digitalWrite(R_IN1, LOW); digitalWrite(R_IN2, HIGH); analogWrite(R_ENA, 190);
                          analogWrite(CAR_STEER, 210);
                          Serial.println("Both front blocked -> REVERSE & TURN");
                        } else {
                          analogWrite(L_ENA, 0); analogWrite(R_ENA, 0);
                          Serial.println("Trapped front+rear -> BRAKE");
                        }
                      } else if (fl < 48.0 || fr < 48.0) {
                        digitalWrite(L_IN1, HIGH); digitalWrite(L_IN2, LOW); analogWrite(L_ENA, 200);
                        digitalWrite(R_IN1, HIGH); digitalWrite(R_IN2, LOW); analogWrite(R_ENA, 200);
                        if (fl < fr) {
                          analogWrite(CAR_STEER, 230);
                          Serial.println("Left obstacle -> STEER RIGHT");
                        } else {
                          analogWrite(CAR_STEER, 25);
                          Serial.println("Right obstacle -> STEER LEFT");
                        }
                      } else {
                        digitalWrite(L_IN1, HIGH); digitalWrite(L_IN2, LOW); analogWrite(L_ENA, 230);
                        digitalWrite(R_IN1, HIGH); digitalWrite(R_IN2, LOW); analogWrite(R_ENA, 230);
                        analogWrite(CAR_STEER, 128);
                        Serial.print("Clear FL="); Serial.print(fl);
                        Serial.print(" FR="); Serial.println(fr);
                      }
                      delay(110);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp1", ComponentType.ESP32_DEVKIT, 185f, 150f),
                        CircuitComponent("bat1", ComponentType.BATTERY_12V, 15f, 185f),
                        CircuitComponent("mot_l", ComponentType.DC_MOTOR_L298N, 15f, 315f),
                        CircuitComponent("mot_r", ComponentType.DC_MOTOR_L298N, 365f, 320f),
                        CircuitComponent("car1", ComponentType.CAR_CHASSIS_4WD, 365f, 165f),
                        CircuitComponent("us1", ComponentType.ULTRASONIC_HCSR04, 80f, 20f),
                        CircuitComponent("us2", ComponentType.ULTRASONIC_HCSR04, 215f, 20f),
                        CircuitComponent("us3", ComponentType.ULTRASONIC_HCSR04, 175f, 415f),
                        CircuitComponent("us4", ComponentType.ULTRASONIC_HCSR04, 305f, 415f)
                    ),
                    wires = listOf(
                        WireConnection("w1", "bat1", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w2", "bat1", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w3", "bat1", "VCC", "mot_l", "VCC", "red"),
                        WireConnection("w4", "bat1", "GND", "mot_l", "GND", "black"),
                        WireConnection("w3r", "bat1", "VCC", "mot_r", "VCC", "red"),
                        WireConnection("w4r", "bat1", "GND", "mot_r", "GND", "black"),
                        WireConnection("w5", "esp1", "27", "mot_l", "IN1", "green"),
                        WireConnection("w6", "esp1", "14", "mot_l", "IN2", "blue"),
                        WireConnection("w7", "esp1", "12", "mot_l", "ENA", "orange"),
                        WireConnection("w8", "mot_l", "OUT1", "car1", "LEFT", "yellow"),
                        WireConnection("w9", "esp1", "13", "mot_r", "IN1", "green"),
                        WireConnection("w9b", "esp1", "4", "mot_r", "IN2", "blue"),
                        WireConnection("w9c", "esp1", "26", "mot_r", "ENA", "orange"),
                        WireConnection("w9d", "mot_r", "OUT1", "car1", "RIGHT", "green"),
                        WireConnection("w10", "esp1", "25", "car1", "STEER", "purple"),
                        WireConnection("w11", "bat1", "VCC", "car1", "VCC", "red"),
                        WireConnection("w12", "bat1", "GND", "car1", "GND", "black"),
                        WireConnection("w13p", "us1", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w13g", "us1", "GND", "esp1", "GND.1", "black"),
                        WireConnection("w13", "us1", "TRIG", "esp1", "33", "blue"),
                        WireConnection("w14", "us1", "ECHO", "esp1", "32", "cyan"),
                        WireConnection("w15p", "us2", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w15g", "us2", "GND", "esp1", "GND.1", "black"),
                        WireConnection("w15", "us2", "TRIG", "esp1", "18", "yellow"),
                        WireConnection("w16", "us2", "ECHO", "esp1", "19", "orange"),
                        WireConnection("w17p", "us3", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w17g", "us3", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w17", "us3", "TRIG", "esp1", "16", "green"),
                        WireConnection("w18", "us3", "ECHO", "esp1", "17", "purple"),
                        WireConnection("w19p", "us4", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w19g", "us4", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w19", "us4", "TRIG", "esp1", "22", "blue"),
                        WireConnection("w20", "us4", "ECHO", "esp1", "23", "orange")
                    )
                ),
                previewComponent = ComponentType.CAR_CHASSIS_4WD
            ),
            ContentItem(
                id = "esp32_helicopter",
                numberLabel = "Project 12",
                title = "ESP32 3D Helicopter Altitude Control",
                subtitle = "BLDC ESC Rotor, altitude ultrasonic sonar, throttle pot & strobe in 3D Arena",
                category = ContentCategory.ESP32,
                materials = listOf(
                    "ESP32 DevKit V1",
                    "Helicopter Rotor + ESC",
                    "HC-SR04 Altitude Sonar",
                    "Throttle Potentiometer",
                    "12V Battery Pack"
                ),
                overview = "Fly and test an ESP32 brushless helicopter in the 3D Test Arena: reads throttle knob and ultrasonic ground altitude, drives ESC rotor PWM smoothly, and lights strobe LED during flight.",
                wiringNotes = "Rotor PWM->25, DIR->26 • Throttle Pot->32 • Altitude Sonar ECHO->19, TRIG->18 • Strobe LED->2.",
                workingPrinciple = "Maps potentiometer throttle (GPIO 32) to ESC PWM duty on GPIO 25, lifting the 3D helicopter off the helipad while streaming altitude from HC-SR04.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Battery & Rotor ESC", "Connect 12V battery to HELI_BLDC_ROTOR VCC/GND and PWM to ESP32 GPIO 25.", listOf("w1", "w2", "w3", "w4", "w5")),
                    BuildStep(2, "Wire Throttle & Altitude Sonar", "Connect Potentiometer SIG to GPIO 32 and Sonar ECHO/TRIG to GPIO 19/18.", listOf("w6", "w7", "w8"))
                ),
                sketchCode = """
                    const int PIN_ROTOR_PWM = 25;
                    const int PIN_THROTTLE = 32;
                    const int PIN_ALT_ECHO = 19;
                    const int PIN_STROBE = 2;

                    void setup() {
                      pinMode(PIN_ROTOR_PWM, OUTPUT);
                      pinMode(PIN_STROBE, OUTPUT);
                      Serial.begin(115200);
                      Serial.println("ESP32 3D Helicopter Ready - Open Test Arena!");
                    }

                    void loop() {
                      int raw = analogRead(PIN_THROTTLE);
                      int pwm = map(raw, 0, 1023, 80, 255);
                      float altCm = pulseIn(PIN_ALT_ECHO, HIGH) / 58.2;
                      analogWrite(PIN_ROTOR_PWM, pwm);
                      digitalWrite(PIN_STROBE, pwm > 125 ? HIGH : LOW);
                      Serial.print("Rotor PWM="); Serial.print(pwm);
                      Serial.print(" | Alt cm="); Serial.println(altCm);
                      delay(100);
                    }
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp1", ComponentType.ESP32_DEVKIT, 150f, 140f),
                        CircuitComponent("bat1", ComponentType.BATTERY_12V, 20f, 200f),
                        CircuitComponent("heli1", ComponentType.HELI_BLDC_ROTOR, 340f, 150f),
                        CircuitComponent("pot1", ComponentType.POTENTIOMETER, 25f, 45f),
                        CircuitComponent("us1", ComponentType.ULTRASONIC_HCSR04, 340f, 340f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 140f, 65f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 195f, 25f, attrs = mapOf("color" to "green"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "bat1", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w2", "bat1", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w3", "bat1", "VCC", "heli1", "VCC", "red"),
                        WireConnection("w4", "bat1", "GND", "heli1", "GND", "black"),
                        WireConnection("w5", "esp1", "25", "heli1", "PWM", "orange"),
                        WireConnection("w6p", "pot1", "VCC", "esp1", "3V3", "red"),
                        WireConnection("w6g", "pot1", "GND", "esp1", "GND.1", "black"),
                        WireConnection("w6", "pot1", "SIG", "esp1", "32", "yellow"),
                        WireConnection("w7p", "us1", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w7g", "us1", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w7", "us1", "TRIG", "esp1", "18", "blue"),
                        WireConnection("w8", "us1", "ECHO", "esp1", "19", "cyan"),
                        WireConnection("w9", "esp1", "2", "res1", "1", "green"),
                        WireConnection("w9b", "res1", "2", "led1", "A", "green"),
                        WireConnection("w10", "led1", "C", "esp1", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.HELI_BLDC_ROTOR
            ),
            ContentItem(
                id = "esp32_drone_micropython",
                numberLabel = "Project 13",
                title = "ESP32 MicroPython Autonomous Drone",
                subtitle = "Python Altitude + Roll/Pitch PID, MPU6050 IMU, Quad-X mixing & ESC arming",
                category = ContentCategory.ESP32,
                materials = listOf("ESP32 DevKit V1", "Quadcopter Drone 4-ESC Frame", "MPU6050 IMU", "HC-SR04 Altitude Sonar", "12V Battery Pack", "Green Flight LED + 220Ω Resistor"),
                overview = "Realistic MicroPython flight controller on ESP32: performs ESC arming, reads MPU6050 I2C IMU + HC-SR04 ground altitude, runs Altitude + Pitch/Roll PID controllers, mixes Quad-X outputs (M1..M4), and drives 3D Arena hover.",
                wiringNotes = "Drone M1..M4 -> 25,26,27,14 • MPU6050 SDA/SCL -> 21/22 (3V3,GND) • Sonar VCC/GND -> VIN/GND.2, ECHO/TRIG -> 19/18 • 12V Bat -> VIN & Drone VCC + Common GND • LED+220Ω -> 2.",
                workingPrinciple = "Executes a structured MicroPython flight loop: ESC arming at zero duty, PID error accumulation for altitude and attitude, and Quad-X motor mixing clamped safely to ESC range.",
                buildSteps = listOf(
                    BuildStep(1, "Wire Drone ESCs, Battery & Common GND", "Connect M1..M4 to GPIO 25,26,27,14 and 12V Battery to ESP32 VIN/GND + Drone VCC/GND.", listOf("w1", "w2", "w3", "w4", "w5", "w6")),
                    BuildStep(2, "Wire MPU6050 IMU, Sonar & LED", "Connect MPU6050(3V3,GND,21,22), HC-SR04(VIN,GND,18,19), and LED + 220Ω resistor.", listOf("w7", "w8", "w9", "w10", "w11"))
                ),
                sketchCode = """
                    from machine import Pin, PWM
                    import time

                    m1 = PWM(Pin(25), freq=400)
                    m2 = PWM(Pin(26), freq=400)
                    m3 = PWM(Pin(27), freq=400)
                    m4 = PWM(Pin(14), freq=400)
                    led = Pin(2, Pin.OUT)
                    echo = Pin(19, Pin.IN)

                    # ESC Arming at zero thrust
                    m1.duty(0)
                    m2.duty(0)
                    m3.duty(0)
                    m4.duty(0)
                    time.sleep(0.05)
                    print("ESP32 Quad ESCs Armed + MPU6050 IMU Ready")

                    target_alt = 160.0
                    alt_int = 0.0
                    alt_prev = 0.0
                    pitch_prev = 0.0
                    roll_prev = 0.0

                    def clamp_duty(val):
                        return max(420, min(980, int(val)))

                    while True:
                        alt_cm = time_pulse_us(echo, 1) / 58.2
                        err = target_alt - alt_cm
                        alt_int = max(-80.0, min(80.0, alt_int + err * 0.1))
                        d_alt = (err - alt_prev) / 0.1
                        alt_prev = err
                        base_thrust = 620.0 + err * 2.4 + alt_int * 0.15 + d_alt * 0.5

                        # Simulated IMU attitude trim + PID
                        pitch_err = 0.0 - 1.5
                        roll_err = 0.0 + 1.2
                        p_corr = pitch_err * 3.5 + (pitch_err - pitch_prev) * 1.2
                        r_corr = roll_err * 3.5 + (roll_err - roll_prev) * 1.2
                        pitch_prev = pitch_err
                        roll_prev = roll_err

                        # Quad-X Mixer
                        d1 = clamp_duty(base_thrust - p_corr + r_corr)
                        d2 = clamp_duty(base_thrust - p_corr - r_corr)
                        d3 = clamp_duty(base_thrust + p_corr + r_corr)
                        d4 = clamp_duty(base_thrust + p_corr - r_corr)

                        m1.duty(d1)
                        m2.duty(d2)
                        m3.duty(d3)
                        m4.duty(d4)
                        led.on() if base_thrust > 500 else led.off()
                        print(f"Python PID Drone alt={alt_cm}cm M1={d1} M2={d2}")
                        time.sleep(0.1)
                """.trimIndent(),
                diagram = CircuitDiagram(
                    parts = listOf(
                        CircuitComponent("esp1", ComponentType.ESP32_DEVKIT, 155f, 140f),
                        CircuitComponent("bat1", ComponentType.BATTERY_12V, 15f, 200f),
                        CircuitComponent("drone1", ComponentType.QUAD_DRONE_FC, 355f, 145f),
                        CircuitComponent("imu1", ComponentType.MPU6050_IMU, 40f, 35f),
                        CircuitComponent("us1", ComponentType.ULTRASONIC_HCSR04, 345f, 340f),
                        CircuitComponent("res1", ComponentType.RESISTOR, 145f, 70f, attrs = mapOf("value" to "220")),
                        CircuitComponent("led1", ComponentType.LED, 210f, 30f, attrs = mapOf("color" to "green"))
                    ),
                    wires = listOf(
                        WireConnection("w1", "bat1", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w2", "bat1", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w3", "bat1", "VCC", "drone1", "VCC", "red"),
                        WireConnection("w4", "bat1", "GND", "drone1", "GND", "black"),
                        WireConnection("w5", "esp1", "25", "drone1", "M1", "green"),
                        WireConnection("w6", "esp1", "26", "drone1", "M2", "blue"),
                        WireConnection("w7", "esp1", "27", "drone1", "M3", "orange"),
                        WireConnection("w8", "esp1", "14", "drone1", "M4", "purple"),
                        WireConnection("w8a", "imu1", "VCC", "esp1", "3V3", "red"),
                        WireConnection("w8b", "imu1", "GND", "esp1", "GND.1", "black"),
                        WireConnection("w8c", "imu1", "SDA", "esp1", "21", "cyan"),
                        WireConnection("w8d", "imu1", "SCL", "esp1", "22", "blue"),
                        WireConnection("w9p", "us1", "VCC", "esp1", "VIN", "red"),
                        WireConnection("w9g", "us1", "GND", "esp1", "GND.2", "black"),
                        WireConnection("w9", "us1", "TRIG", "esp1", "18", "yellow"),
                        WireConnection("w10", "us1", "ECHO", "esp1", "19", "cyan"),
                        WireConnection("w11", "esp1", "2", "res1", "1", "green"),
                        WireConnection("w11b", "res1", "2", "led1", "A", "green"),
                        WireConnection("w12", "led1", "C", "esp1", "GND.1", "black")
                    )
                ),
                previewComponent = ComponentType.QUAD_DRONE_FC
            )
        )
    }

    val knowledgeTopics: List<KnowledgeTopic> = listOf(
        KnowledgeTopic(
            id = "k_structure",
            title = "Sketch Structure: setup() & loop()",
            summary = "The two mandatory functions in every Arduino & ESP32 program.",
            syntaxExample = """
                void setup() {
                  // Runs once at startup
                }
                void loop() {
                  // Repeats forever
                }
            """.trimIndent(),
            explanation = "Use setup() to configure pin modes and initialize Serial or sensors. Use loop() for your continuous control logic."
        ),
        KnowledgeTopic(
            id = "k_digital",
            title = "Digital I/O: pinMode, digitalWrite, digitalRead",
            summary = "Control HIGH (5V/3.3V) and LOW (0V) signals on GPIO pins.",
            syntaxExample = """
                pinMode(8, OUTPUT);
                pinMode(2, INPUT_PULLUP);
                digitalWrite(8, !digitalRead(2));
            """.trimIndent(),
            explanation = "INPUT_PULLUP enables the internal resistor so an unpressed button connected to GND reads HIGH, and a pressed button reads LOW."
        ),
        KnowledgeTopic(
            id = "k_analog",
            title = "Analog & PWM: analogRead & analogWrite",
            summary = "Read sensors (0–1023 on Uno, 0–4095 on ESP32) and dim LEDs (0–255).",
            syntaxExample = """
                int val = analogRead(A0);
                int pwm = map(val, 0, 1023, 0, 255);
                analogWrite(9, pwm);
            """.trimIndent(),
            explanation = "Arduino Uno analog pins A0–A5 have 10-bit resolution. PWM pins (~) simulate intermediate voltages via rapid switching."
        ),
        KnowledgeTopic(
            id = "k_serial",
            title = "Serial Communication",
            summary = "Print debug data and read user commands via the Serial Monitor.",
            syntaxExample = """
                Serial.begin(9600);
                Serial.print("Sensor: ");
                Serial.println(analogRead(A0));
            """.trimIndent(),
            explanation = "Serial.println() appends a newline after printing values, making it easy to inspect sensor thresholds in real time."
        ),
        KnowledgeTopic(
            id = "k_control",
            title = "Conditionals & Loops (if, for, while)",
            summary = "Make decisions from sensor thresholds and iterate over pin arrays.",
            syntaxExample = """
                if (sensorVal > 500) {
                  digitalWrite(led, HIGH);
                } else {
                  digitalWrite(led, LOW);
                }
            """.trimIndent(),
            explanation = "Combine comparison operators (>, <, ==, !=) with logical operators (&&, ||, !) to build responsive automation."
        ),
        KnowledgeTopic(
            id = "k_libraries",
            title = "Built-in Offline Libraries",
            summary = "Servo.h, Stepper.h, LiquidCrystal_I2C.h, Adafruit_SSD1306.h, DHT.h",
            syntaxExample = """
                #include <Servo.h>
                Servo s;
                s.attach(9);
                s.write(90);
            """.trimIndent(),
            explanation = "This offline simulator natively executes Servo, Stepper, I2C LCD, SSD1306 OLED, and DHT22 calls without needing internet access."
        )
    )

    fun findById(id: String): ContentItem? = allItems.find { it.id == id }
}
