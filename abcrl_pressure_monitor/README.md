# ABCRL Pressure Monitor Node (ATmega328P)

Bare-metal register-level pressure monitor built for the ATmega328P (Arduino Uno / Nano & Arduino Lab Simulator).

## 1. How to Run
1. **In Arduino Lab Simulator:** Open **Project 13 (`proj_abcrl_pressure_node`)** or load via MCP (`arduino-lab-simulator`), then tap **Run** and vary the A0 potentiometer (`0–450 kPa`) while watching the **128x64 I2C OLED screen** (`PRESSURE 0-450`, live mapped `kPa`, `0–450` bar with `180 kPa` threshold marker, and alarm status), Serial Monitor (`[UART 8B]`), and D13 Alarm LED / D8 Buzzer.
2. **On Real Hardware / avr-gcc:** Flash `firmware.c` onto an ATmega328P (`16 MHz` / `3.3 V 8 MHz` with `UBRR0L = 51` at `8 MHz`), connect a potentiometer across `VCC–GND` with wiper to `A0`, SSD1306 OLED (`0x3C`) on `A4/A5` (`SDA/SCL`), LED+220Ω on `D13 (PB5)`, buzzer on `D8 (PB0)`, and run:
   ```bash
   python3 receiver.py --port /dev/ttyUSB0 --baud 9600
   # Or run offline verification:
   python3 receiver.py --selftest
   ```

## 2. 8-Byte Packet Layout
| Byte | Field | Type | Description |
|---|---|---|---|
| `0` | Start Byte | `uint8_t` | Fixed frame delimiter `0xAA` |
| `1` | Device ID | `uint8_t` | Node identifier (`0x01`) |
| `2` | Pressure MSB | `uint8_t` | `(pressure_kpa >> 8) & 0xFF` |
| `3` | Pressure LSB | `uint8_t` | `pressure_kpa & 0xFF` (`0..450 kPa`) |
| `4` | Status Flags | `uint8_t` | `bit0`: Low-pressure (`<180 kPa`, clears `>190 kPa`), `bit1`: Rapid drop (`>20 kPa/s`), `bit2`: 30s heartbeat |
| `5` | Sequence | `uint8_t` | Wrapping packet sequence `0..255` |
| `6` | Drop Δ | `uint8_t` | Drop vs previous 1s sample (`kPa`, clamped `0..255`) |
| `7` | CRC-8 | `uint8_t` | CRC-8/SMBus (`poly 0x07`, `init 0x00`) over bytes `0..6` |

## 3. Power Budget & 3 V Coin-Cell Reduction (Extension)
Per ATmega328P Datasheet (Sections 10, 28, 31):
- **Baseline Uno board problem:** Uno's USB-UART bridge (`ATmega16U2`), 5V LDO quiescent current (~5 mA), and power LED draw ~15–35 mA continuously regardless of MCU sleep!
- **Bare ATmega328P on 3 V CR2032 Coin Cell (Internal 8 MHz RC):**
  1. Remove LDO, USB bridge, and power LED -> saves **~15 mA**.
  2. Use `SLEEP_MODE_PWR_DOWN` + `sleep_bod_disable()` -> sleep current drops from ~15 mA (active) or ~20 µA (BOD on) to **~4.2 µA** (WDT on @ 3 V, ATmega328P Table 31-10) — saves **~16 µA** from disabling BOD.
  3. Disable ADC (`ADCSRA &= ~(1<<ADEN)` + `PRR |= (1<<PRADC)`) before sleep -> saves **~230 µA**.
  4. Gate unused peripherals via `PRR` (`PRTWI`, `PRSPI`, `PRTIM0..2`, `PRUSART0`) -> saves **~150–400 µA** when awake.
  5. Switch sensor divider with a MOSFET/GPIO pin only during the ~1 ms ADC sample -> eliminates constant divider current.
- **Estimated 3 V Coin-Cell Average Current:**
  - Sample wake (~1.5 ms @ ~3.5 mA @ 8 MHz, 3 V every 1s) = `5.25 µA` avg
  - UART 8B TX (~8.3 ms @ ~4 mA every 30s) = `1.11 µA` avg
  - Power-down sleep with WDT (`4.2 µA`) = `4.19 µA` avg
  - **Total average ≈ 10.6 µA** -> `220 mAh / 0.0106 mA ≈ 20,750 h (~2.3 years ideal, ~1.5+ years with CR2032 derating)`.
- **3 V Coin-Cell Schematic (Main Parts):**
  - `CR2032 (3 V)` + **Bulk Decoupling `47 µF` low-ESR + `100 nF` ceramic** (buffers pulsed TX/sampling spikes so CR2032 internal resistance `~15 Ω` doesn't sag voltage).
  - **Reverse-polarity Schottky diode** (e.g. `BAT54` or P-MOSFET) + `10 kΩ` pull-up on `RESET` + `100 nF` AREF bypass cap.
  - **Low-side/High-side GPIO-switched potentiometer/sensor bridge** driven from a GPIO pin + `100 nF` filter cap on `ADC0` to keep sleep draw near zero.
- **Simulator Caveat & Hardware Verification:** The simulator models pin logic, ADC conversion, WDT 1s wakeup, UART packets, and component load currents, but does not physically model Brown-Out Detector current spikes, ADC input impedance charging time, or CR2032 internal resistance voltage sag. On hardware, verify sleep current with a µCurrent / Keysight DMM in series across `VCC` and capture `TXD` + wake pulse duration on a logic analyzer/oscilloscope.

---

## 4. Written Questions & Answers

1. **8 mA for 5 ms once a second, 5 µA otherwise on a 220 mAh cell:**
   - Average current: `I_avg = (8 mA × 5 ms + 0.005 mA × 995 ms) / 1000 ms = 0.040 + 0.004975 = 0.044975 mA (≈ 45 µA)`.
   - Ideal battery life: `220 mAh / 0.044975 mA ≈ 4,891.6 hours ≈ 203.8 days (~6.7 months)`.

2. **Interrupt writes a 16-bit value that `main()` reads on an 8-bit MCU:**
   - **Problem (Torn Read / Atomicity):** An 8-bit AVR takes two instructions (`LDS` low byte, `LDS` high byte) to load a 16-bit `volatile` variable. If the ISR triggers between those two reads and modifies the 16-bit value (e.g. `0x00FF -> 0x0100`), `main()` can read a corrupted torn value (`0x0000` or `0x01FF`).
   - **Fix:** Declare the shared variable `volatile` and read/copy it inside a critical section (`ATOMIC_BLOCK(ATOMIC_RESTORESTATE)` or `uint8_t sreg = SREG; cli(); copy = val; SREG = sreg;`).

3. **Permanent 10 kΩ + 10 kΩ divider across a 3.7 V battery:**
   - **Problem:** Total resistance `20 kΩ` continuously drains `3.7 V / 20 kΩ = 185 µA` (`~162 mAh` wasted per month, ~37× higher than a 5 µA sleep budget!), draining the battery even when the MCU sleeps.
   - **Fix:** Either switch the bottom leg through an N-MOSFET / open-drain GPIO only during ADC sampling (0 µA leak when off), or use `1 MΩ + 1 MΩ` (`1.85 µA`) buffered by a `100 nF` capacitor at the ADC node to satisfy AVR's `<10 kΩ` source impedance requirement during the sample-and-hold window.

4. **Why I2C needs pull-up resistors & effect of too large / too small values:**
   - **Why:** I2C (`SDA`/`SCL`) uses **open-drain / open-collector** drivers—devices can only pull lines LOW (`0 V`), never drive them HIGH; pull-up resistors return lines to `VCC`.
   - **Too large:** Slow RC rise time (`tr ≈ 0.8473 · Rp · Cb`) rounds edges, violating I2C timing (`tr ≤ 1000 ns` standard / `300 ns` fast mode) and causing missed clocks/NACKs.
   - **Too small:** Excessive sink current (`I = VCC / Rp`) exceeds the `3 mA` I2C VOL spec, preventing devices from pulling `SDA`/`SCL` cleanly below `VIL`/`VOL(max)` and wasting power.

5. **Time to send 8 bytes at 9600 baud, 8N1 & why it matters before sleep:**
   - **Time:** 8N1 = `1 start + 8 data + 1 stop = 10 bits/byte`. Total = `8 × 10 = 80 bits`. At `9600 bps`, `80 / 9600 = 8.333 ms`.
   - **Why it matters before sleep:** `UDRE0` only means the TX buffer is empty—the last byte is still shifting out of the hardware UART shift register (`~1.04 ms/byte`, `~2 ms` left for the final bytes). Entering `PWR_DOWN` kills the UART peripheral clock immediately and corrupts/truncates the end of the packet! Always poll `TXC0` (`while (!(UCSR0A & (1 << TXC0)));`) before calling `sleep_cpu()`.

## 5. AI Usage Disclosure
- Antigravity AI was used to scaffold the bare-metal register initialization, implement ATmega328P register/ISR emulation in the companion simulator, and run automated CRC-8 and hysteresis verification tests.
