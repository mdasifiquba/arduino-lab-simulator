#!/usr/bin/env python3
"""
Universal MCP (Model Context Protocol) server for the Arduino Lab Simulator Android app.
Supports both:
  1) stdio mode (default) — Claude Desktop, Cursor, Gemini CLI, Codex, VS Code, Antigravity
  2) Streamable HTTP JSON-RPC mode (--http --port 8765) — Remote / web / cross-device AI models

Talks to the app's loopback HTTP bridge on http://127.0.0.1:18432 (or ARDUINO_BRIDGE_URL / --bridge)
using only Python 3's standard library (zero pip dependencies).
"""

import argparse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import hmac
import json
import os
import sys
import urllib.error
import urllib.request

BRIDGE_URL = os.environ.get("ARDUINO_BRIDGE_URL", "http://127.0.0.1:18432").rstrip("/")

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


def process_jsonrpc(req: dict) -> dict | None:
    req_id = req.get("id")
    method = req.get("method", "")

    if method == "initialize":
        return {
            "jsonrpc": "2.0",
            "id": req_id,
            "result": {
                "protocolVersion": "2024-11-05",
                "capabilities": {"tools": {}},
                "serverInfo": {"name": "arduino-lab-simulator-mcp", "version": "1.1.0"},
            },
        }
    if method in ("notifications/initialized", "notifications/cancelled"):
        return None
    if method == "ping":
        return {"jsonrpc": "2.0", "id": req_id, "result": {}}
    if method == "tools/list":
        return {"jsonrpc": "2.0", "id": req_id, "result": {"tools": TOOLS}}
    if method == "tools/call":
        params = req.get("params", {})
        tool_name = params.get("name", "")
        tool_args = params.get("arguments") or {}
        res = handle_tool_call(tool_name, tool_args)
        return {
            "jsonrpc": "2.0",
            "id": req_id,
            "result": {
                "content": [{"type": "text", "text": json.dumps(res, indent=2)}],
                "isError": not res.get("ok", True),
            },
        }
    if req_id is None:
        return None
    return {
        "jsonrpc": "2.0",
        "id": req_id,
        "error": {"code": -32601, "message": f"Method not found: {method}"},
    }


def run_stdio() -> None:
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        try:
            req = json.loads(line)
        except json.JSONDecodeError:
            continue

        resp = process_jsonrpc(req)
        if resp is not None:
            sys.stdout.write(json.dumps(resp) + "\n")
            sys.stdout.flush()


def run_http(host: str, port: int, token: str | None) -> None:
    class McpHttpHandler(BaseHTTPRequestHandler):
        def log_message(self, format: str, *args) -> None:
            sys.stderr.write(f"[MCP HTTP] {format % args}\n")

        def _send_json(self, status: int, obj: dict | None) -> None:
            body = b"" if obj is None else json.dumps(obj).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Access-Control-Allow-Origin", "*")
            self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")
            self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            if body:
                self.wfile.write(body)

        def _authorized(self) -> bool:
            if not token:
                return True
            auth = self.headers.get("Authorization", "")
            expected = f"Bearer {token}"
            return hmac.compare_digest(auth, expected)

        def do_OPTIONS(self) -> None:
            self._send_json(204, None)

        def do_GET(self) -> None:
            if self.path == "/health":
                self._send_json(200, {"ok": True, "server": "arduino-lab-simulator-mcp", "bridge": BRIDGE_URL})
                return
            self._send_json(404, {"ok": False, "error": "POST JSON-RPC requests to /mcp"})

        def do_POST(self) -> None:
            if not self._authorized():
                self._send_json(401, {"ok": False, "error": "Unauthorized"})
                return
            if self.path not in ("/mcp", "/"):
                self._send_json(404, {"ok": False, "error": "Use /mcp"})
                return
            length = int(self.headers.get("Content-Length", "0") or 0)
            raw = self.rfile.read(length) if length > 0 else b"{}"
            try:
                req = json.loads(raw.decode("utf-8"))
            except json.JSONDecodeError:
                self._send_json(400, {"jsonrpc": "2.0", "id": None, "error": {"code": -32700, "message": "Parse error"}})
                return

            if isinstance(req, list):
                replies = [r for r in (process_jsonrpc(item) for item in req) if r is not None]
                self._send_json(200 if replies else 202, replies if replies else None)
                return

            resp = process_jsonrpc(req)
            if resp is None:
                self._send_json(202, None)
            else:
                self._send_json(200, resp)

    server = ThreadingHTTPServer((host, port), McpHttpHandler)
    sys.stderr.write(f"Arduino Lab Simulator MCP HTTP listening on http://{host}:{port}/mcp -> {BRIDGE_URL}\n")
    server.serve_forever()


def main() -> None:
    global BRIDGE_URL
    parser = argparse.ArgumentParser(description="Arduino Lab Simulator Universal MCP Server")
    parser.add_argument("--bridge", default=BRIDGE_URL, help="Simulator HTTP bridge URL (default: http://127.0.0.1:18432)")
    parser.add_argument("--http", action="store_true", help="Run Streamable HTTP JSON-RPC server on /mcp instead of stdio")
    parser.add_argument("--host", default="127.0.0.1", help="HTTP bind host (default: 127.0.0.1)")
    parser.add_argument("--port", type=int, default=8765, help="HTTP port (default: 8765)")
    parser.add_argument("--token", default=os.environ.get("MCP_AUTH_TOKEN"), help="Optional Bearer auth token for --http mode")
    args = parser.parse_args()

    BRIDGE_URL = args.bridge.rstrip("/")
    if args.http:
        run_http(args.host, args.port, args.token)
    else:
        run_stdio()


if __name__ == "__main__":
    main()
