# Arduino Lab Simulator MCP Server

This folder contains the local Model Context Protocol (MCP) server ([arduino_lab_mcp.py](file:///storage/emulated/0/AndroidIDEProjects/simulator/mcp-server/arduino_lab_mcp.py)) that lets an AI agent directly inspect and control the **Arduino Lab Simulator** Android app while it runs on your phone.

## How It Works
1. When the Android app launches, `SimulatorBridgeServer` starts a local loopback HTTP/JSON bridge on `http://127.0.0.1:18432`.
2. `arduino_lab_mcp.py` implements MCP JSON-RPC 2.0 over `stdio` (using only Python 3's standard library) and forwards tool calls to the running app.

## Antigravity MCP Configuration
Add this entry in **App Settings -> MCP -> Custom Servers** (or `mcp_config.json`):

```json
{
  "mcpServers": {
    "arduino-lab-simulator": {
      "command": "python3",
      "args": [
        "/storage/emulated/0/AndroidIDEProjects/simulator/mcp-server/arduino_lab_mcp.py"
      ]
    }
  }
}
```

## Available MCP Tools
- `sim_get_status` — Inspect current screen, running state, parts, wires, pin voltages, safety warnings, and Serial output.
- `sim_list_components` — List all boards, cameras, batteries, sensors, displays, and logic gates with pin IDs.
- `sim_list_curriculum` — List all built-in lessons and projects.
- `sim_open_project` — Open any lesson/project or fresh board (`ARDUINO_UNO`, `ESP32_DEVKIT`, `ESP32_CAM`, `RASPBERRY_PI_PICO`, `RASPBERRY_PI_4`, etc.).
- `sim_add_component` — Place a component on the live canvas.
- `sim_connect_wire` — Wire any two component pins together.
- `sim_set_sketch` — Write or update `sketch.ino` code.
- `sim_control` — `start`, `stop`, or `pause` the simulation.
- `sim_set_sensor_input` — Adjust live sensor sliders (e.g. Air Pressure, LDR, Gas, Distance, Temperature, Pushbutton, Air Leak).
- `sim_read_serial` — Read live Serial Monitor output.
