# Arduino Lab Simulator — Universal MCP Server

Zero-dependency Python 3 Model Context Protocol ([arduino_lab_mcp.py](./arduino_lab_mcp.py)) server so **any AI model or IDE** (Antigravity, Claude Desktop, Cursor, Gemini CLI, Codex, VS Code, or Remote HTTP clients) can design, wire, code, simulate, and debug circuits inside the **Arduino Lab Simulator** Android app.

## Quick Setup From GitHub

```bash
git clone https://github.com/mdasifiquba/arduino-lab-simulator.git
cd arduino-lab-simulator/mcp-server
```

Or download just the single MCP server script anywhere (requires only Python 3):
```bash
curl -O https://raw.githubusercontent.com/mdasifiquba/arduino-lab-simulator/main/mcp-server/arduino_lab_mcp.py
```

---

## Option A: Use With Any AI Model on Your Phone / Laptop (`stdio`)

Add this server block to **Claude Desktop**, **Cursor**, **Antigravity**, **Gemini CLI**, **Codex**, or **VS Code MCP**:

```json
{
  "mcpServers": {
    "arduino-lab-simulator": {
      "command": "python3",
      "args": ["/path/to/arduino_lab_mcp.py"]
    }
  }
}
```

### Controlling Your Android Phone From a Laptop/PC (USB or Wireless ADB)
The Android app keeps its local bridge bound strictly to `127.0.0.1:18432` for device safety. To let any AI model on your PC/Mac control the phone app:
```bash
adb forward tcp:18432 tcp:18432
```
Then run any desktop AI client with the `stdio` config above — it will talk directly to your phone's running **Arduino Lab Simulator** app.

---

## Option B: Remote / Web AI Models (`--http` Mode)

Start the built-in Streamable HTTP JSON-RPC MCP server on `/mcp` (with optional Bearer token protection):

```bash
python3 arduino_lab_mcp.py --http --host 127.0.0.1 --port 8765 --token YOUR_SECRET_TOKEN
```

- Health check: `GET http://127.0.0.1:8765/health`
- MCP endpoint: `POST http://127.0.0.1:8765/mcp` (header `Authorization: Bearer YOUR_SECRET_TOKEN`)
- To expose securely to cloud/remote AI clients from anywhere, tunnel `http://127.0.0.1:8765` over **Cloudflare Tunnel**, **Tailscale**, or **SSH port forwarding** (keep `--token` enabled when exposing outside localhost).

---

## All 16 Available MCP Tools
- `sim_get_status` — Inspect screen, running state, parts, wires, pin voltages, safety warnings & Serial tail
- `sim_list_components` — List all 68 components with pin IDs
- `sim_list_curriculum` — List all 35 Arduino, ESP32 & Raspberry Pi lessons/projects
- `sim_open_project` — Open any built-in lesson/project or fresh board (`ARDUINO_UNO`, `ESP32_DEVKIT`, `RASPBERRY_PI_PICO`, etc.)
- `sim_add_component` — Place any component on the canvas
- `sim_connect_wire` — Wire any two component pins
- `sim_remove_component` / `sim_remove_wire` / `sim_move_component` — Edit or clean up canvas components & wires
- `sim_auto_fix` — Fix short-circuits and add missing 220Ω LED series resistors automatically
- `sim_set_sketch` — Upload Arduino C++ / bare-metal AVR register C / MicroPython code
- `sim_control` — `start`, `stop`, or `pause` live simulation
- `sim_set_sensor_input` — Adjust live potentiometers, distance sonar, air pressure, temperature, switches & buttons
- `sim_read_serial` — Read UART / Serial Monitor output
- `sim_read_display` — Read live LCD/OLED/TFT state, 7-segment, total current (mA) & I2C/SPI trace
- `sim_save_project` — Save current design under a custom name into the app's **Saved** tab
