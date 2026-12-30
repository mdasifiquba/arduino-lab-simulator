#!/usr/bin/env python3
"""
MCP (Model Context Protocol) stdio server for the Arduino Lab Simulator Android app.
Talks to the app's built-in local bridge on http://127.0.0.1:18432 (zero third-party dependencies).
"""

import json
import sys
import urllib.error
import urllib.request

BRIDGE_URL = "http://127.0.0.1:18432"

TOOLS = [
    {
        "name": "sim_get_status",
        "description": "Get live status of the Arduino Lab Simulator app: current screen, running state, parts, wires, pin voltages, safety warnings, and recent Serial output.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "sim_list_components",
        "description": "List all available boards, cameras, batteries, sensors, displays, and logic gates with their exact pin IDs.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "sim_list_curriculum",
        "description": "List all built-in Arduino, ESP32, and Raspberry Pi lessons and projects.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "sim_open_project",
        "description": "Open a built-in lesson/project by itemId (e.g. 'lesson_2', 'proj_air_pressure', 'esp32_19', 'proj_pico_buzzer') OR open a fresh board ('ARDUINO_UNO', 'ARDUINO_NANO', 'ARDUINO_MEGA', 'ESP32_DEVKIT', 'ESP32_CAM', 'RASPBERRY_PI_PICO', 'RASPBERRY_PI_4').",
        "inputSchema": {
            "type": "object",
            "properties": {
                "itemId": {"type": "string", "description": "Built-in lesson or project ID"},
                "board": {"type": "string", "description": "Board enum name to open a fresh workspace"},
            },
        },
    },
    {
        "name": "sim_add_component",
        "description": "Add a component (LED, BUZZER, AIR_PRESSURE_MPS20N, BATTERY_12V, OLED_SSD1306, etc.) to the active simulator canvas.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "type": {"type": "string", "description": "ComponentType enum name, e.g. LED, BUZZER, AIR_PRESSURE_MPS20N"},
                "id": {"type": "string", "description": "Optional custom part ID, e.g. led1"},
                "x": {"type": "number", "description": "Canvas X coordinate"},
                "y": {"type": "number", "description": "Canvas Y coordinate"},
            },
            "required": ["type"],
        },
    },
    {
        "name": "sim_connect_wire",
        "description": "Connect a colored wire between two component pins in the active simulator.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "fromPart": {"type": "string"},
                "fromPin": {"type": "string"},
                "toPart": {"type": "string"},
                "toPin": {"type": "string"},
                "color": {"type": "string", "default": "green"},
            },
            "required": ["fromPart", "fromPin", "toPart", "toPin"],
        },
    },
    {
        "name": "sim_set_sketch",
        "description": "Replace the Arduino/ESP32/Pico sketch.ino C++ code in the active simulator.",
        "inputSchema": {
            "type": "object",
            "properties": {"code": {"type": "string"}},
            "required": ["code"],
        },
    },
    {
        "name": "sim_control",
        "description": "Control the live simulation execution: 'start', 'stop', or 'pause'.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "action": {"type": "string", "enum": ["start", "stop", "pause"]},
            },
            "required": ["action"],
        },
    },
    {
        "name": "sim_set_sensor_input",
        "description": "Adjust live interactive component inputs while simulation is running (air pressure kPa/analogLevel, airLeak hiss, pushbutton pressed, switchOn, distanceCm, tempC, motionDetected).",
        "inputSchema": {
            "type": "object",
            "properties": {
                "partId": {"type": "string"},
                "analogLevel": {"type": "number", "description": "0.0 to 1.0"},
                "airLeak": {"type": "boolean"},
                "pressed": {"type": "boolean"},
                "switchOn": {"type": "boolean"},
                "distanceCm": {"type": "number"},
                "tempC": {"type": "number"},
                "motionDetected": {"type": "boolean"},
            },
            "required": ["partId"],
        },
    },
    {
        "name": "sim_read_serial",
        "description": "Read the live Serial Monitor output from the running simulation.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "sim_remove_component",
        "description": "Remove a component (and its connected wires) by partId from the active simulator canvas.",
        "inputSchema": {
            "type": "object",
            "properties": {"partId": {"type": "string"}},
            "required": ["partId"],
        },
    },
    {
        "name": "sim_remove_wire",
        "description": "Remove a wire connecting two component pins in the active simulator.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "fromPart": {"type": "string"},
                "fromPin": {"type": "string"},
                "toPart": {"type": "string"},
                "toPin": {"type": "string"},
            },
            "required": ["fromPart", "fromPin", "toPart", "toPin"],
        },
    },
    {
        "name": "sim_move_component",
        "description": "Move an existing component to new (x, y) coordinates on the canvas.",
        "inputSchema": {
            "type": "object",
            "properties": {
                "partId": {"type": "string"},
                "x": {"type": "number"},
                "y": {"type": "number"},
            },
            "required": ["partId", "x", "y"],
        },
    },
    {
        "name": "sim_auto_fix",
        "description": "Automatically fix short-circuits and add missing 220-ohm series resistors on LEDs.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "sim_save_project",
        "description": "Save the active circuit and sketch into the app's Saved bottom tab under a custom name.",
        "inputSchema": {
            "type": "object",
            "properties": {"name": {"type": "string"}},
            "required": ["name"],
        },
    },
    {
        "name": "sim_read_display",
        "description": "Read live LCD text, OLED/TFT screen lines, 7-segment display, servo/relay state, total current (mA), and I2C/SPI protocol trace.",
        "inputSchema": {"type": "object", "properties": {}},
    },
]


def call_bridge(method: str, path: str, payload: dict | None = None) -> dict:
    url = f"{BRIDGE_URL}{path}"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(
        url,
        data=data,
        method=method,
        headers={"Content-Type": "application/json"} if data else {},
    )
    try:
        with urllib.request.urlopen(req, timeout=4.0) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.URLError as e:
        return {
            "ok": False,
            "error": (
                f"Cannot reach Arduino Lab Simulator app on {BRIDGE_URL} ({e.reason}). "
                "Please open the Arduino Lab Simulator app on your Android device first."
            ),
        }
    except Exception as e:
        return {"ok": False, "error": str(e)}


def handle_tool_call(name: str, args: dict) -> dict:
    if name == "sim_get_status":
        return call_bridge("GET", "/status")
    if name == "sim_list_components":
        return call_bridge("GET", "/parts")
    if name == "sim_list_curriculum":
        return call_bridge("GET", "/curriculum")
    if name == "sim_open_project":
        return call_bridge("POST", "/open", args)
    if name == "sim_add_component":
        return call_bridge("POST", "/circuit/add", args)
    if name == "sim_connect_wire":
        return call_bridge("POST", "/circuit/wire", args)
    if name == "sim_set_sketch":
        return call_bridge("POST", "/sketch", args)
    if name == "sim_control":
        return call_bridge("POST", "/sim/control", args)
    if name == "sim_set_sensor_input":
        return call_bridge("POST", "/sim/input", args)
    if name == "sim_read_serial":
        return call_bridge("GET", "/serial")
    if name == "sim_remove_component":
        return call_bridge("POST", "/circuit/remove", args)
    if name == "sim_remove_wire":
        return call_bridge("POST", "/circuit/unwire", args)
    if name == "sim_move_component":
        return call_bridge("POST", "/circuit/move", args)
    if name == "sim_auto_fix":
        return call_bridge("POST", "/circuit/autofix", {})
    if name == "sim_save_project":
        return call_bridge("POST", "/project/save", args)
    if name == "sim_read_display":
        return call_bridge("GET", "/display")
    return {"ok": False, "error": f"Unknown tool: {name}"}


def main() -> None:
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        try:
            req = json.loads(line)
        except json.JSONDecodeError:
            continue

        req_id = req.get("id")
        method = req.get("method", "")

        if method == "initialize":
            resp = {
                "jsonrpc": "2.0",
                "id": req_id,
                "result": {
                    "protocolVersion": "2024-11-05",
                    "capabilities": {"tools": {}},
                    "serverInfo": {"name": "arduino-lab-simulator-mcp", "version": "1.0.0"},
                },
            }
        elif method == "notifications/initialized":
            continue
        elif method == "tools/list":
            resp = {"jsonrpc": "2.0", "id": req_id, "result": {"tools": TOOLS}}
        elif method == "tools/call":
            params = req.get("params", {})
            tool_name = params.get("name", "")
            tool_args = params.get("arguments") or {}
            res = handle_tool_call(tool_name, tool_args)
            resp = {
                "jsonrpc": "2.0",
                "id": req_id,
                "result": {
                    "content": [{"type": "text", "text": json.dumps(res, indent=2)}],
                    "isError": not res.get("ok", True),
                },
            }
        elif req_id is None:
            continue
        else:
            resp = {
                "jsonrpc": "2.0",
                "id": req_id,
                "error": {"code": -32601, "message": f"Method not found: {method}"},
            }

        sys.stdout.write(json.dumps(resp) + "\n")
        sys.stdout.flush()


if __name__ == "__main__":
    main()
