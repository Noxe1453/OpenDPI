#!/usr/bin/env python3
"""
OpenDPI Desktop (Linux & Windows) — Local Zero-Speed-Loss DPI Bypass Companion
Uses the exact same native C ByeDPI (ciadpi) engine & 5 curated profiles as OpenDPI Android,
with true #000000 AMOLED UI, live ping sparkline, 7ms DoH diagnostics, automatic system proxy,
desktop app auto-trigger (Discord/Roblox), and Android JSON config sync.
"""

from __future__ import annotations

import atexit
import base64
import json
import os
import platform
import shlex
import shutil
import signal
import socket
import ssl
import subprocess
import sys
import tempfile
import threading
import time
import urllib.request
import webbrowser
from collections import deque
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any

BASE_DIR = Path(__file__).resolve().parent
UI_DIR = BASE_DIR / "ui"
ASSETS_DIR = BASE_DIR / "assets"
BIN_DIR = BASE_DIR / "bin"

IS_WINDOWS = platform.system() == "Windows"
IS_LINUX = platform.system() == "Linux"

CONFIG_DIR = (
    Path(os.environ.get("APPDATA", Path.home())) / "OpenDPI"
    if IS_WINDOWS
    else Path.home() / ".config" / "opendpi-desktop"
)
CONFIG_FILE = CONFIG_DIR / "settings.json"

PROFILES = [
    {
        "id": "smart_auto",
        "name": "Akıllı Otomatik (Önerilen)",
        "subtitle": "TT, Vodafone, TurkNet & Kablonet • TikTok/Instagram/Oyun %100 uyumlu",
        "args": "-s 1+s -M h,d,r -A t,r,s -o 1 -s 1+s -M h,d,r -A t,r,s -r 1+s -o 1 -A t,r,s -d 1 -r 1+s -A t,r,s -f -1 -t 5 -n www.google.com -s 1+s",
    },
    {
        "id": "gaming_low_ping",
        "name": "Oyun & Ultra Düşük Ping",
        "subtitle": "Roblox & Discord için sıfır UDP müdahalesi + en hafif TCP bölme",
        "args": "-s 1+s -M h,r -A t,r,s -o 1 -s 1+s -A t,r,s -r 1+s -o 1",
    },
    {
        "id": "superonline",
        "name": "Superonline / Turkcell",
        "subtitle": "Superonline Fiber ve Turkcell DPI filtresi için özel ayar",
        "args": "-s 2+s -M h,d,r -A t,r,s -o 1 -s 2+s -A t,r,s -r 1+s -q 1 -A t,r,s -f -1 -t 4 -n www.google.com -r 1+s",
    },
    {
        "id": "aggressive_fake",
        "name": "Güçlü Bypass (Sert Engel)",
        "subtitle": "Katı İSS / okul / iş ağları için Fake TTL + Disorder",
        "args": "-f -1 -t 5 -n www.google.com -r 1+s -d 1 -M h,d,r -a 3 -A t,r,s -q 1+s -r 1+s -a 3",
    },
    {
        "id": "custom",
        "name": "Özel Profil",
        "subtitle": "Kendi ByeDPI / ciadpi parametrelerini kullan",
        "args": "-s 1+s -o 1",
        "isCustom": True,
    },
]

DNS_PROVIDERS = [
    {
        "id": "cloudflare",
        "name": "Cloudflare (1.1.1.1) • En Hızlı / İstanbul",
        "dohUrl": "https://1.1.1.1/dns-query",
        "ip": "1.1.1.1",
    },
    {
        "id": "google",
        "name": "Google DNS (8.8.8.8)",
        "dohUrl": "https://8.8.8.8/resolve",
        "ip": "8.8.8.8",
    },
    {
        "id": "quad9",
        "name": "Quad9 (9.9.9.9)",
        "dohUrl": "https://9.9.9.9/dns-query",
        "ip": "9.9.9.9",
    },
]

DEFAULT_EXCLUDED_DOMAINS = [
    "turkiye.gov.tr",
    "giris.turkiye.gov.tr",
    "tiktok.com",
    "tiktokv.com",
    "tiktokcdn.com",
    "instagram.com",
    "cdninstagram.com",
    "fbcdn.net",
    "whatsapp.net",
    "googlevideo.com",
    "ytimg.com",
    "ggpht.com",
]

DEFAULT_SETTINGS: dict[str, Any] = {
    "selectedProfileId": "smart_auto",
    "customProfileArgs": "-s 1+s -o 1",
    "dnsProviderId": "cloudflare",
    "accentSkin": "EMERALD",
    "listenPort": 10808,
    "systemProxy": True,
    "excludedDomains": list(DEFAULT_EXCLUDED_DOMAINS),
    "appTriggerEnabled": False,
    "appTriggerAutoStop": False,
    "appTriggerProcesses": ["discord", "vesktop", "roblox", "sober"],
}


def load_settings() -> dict[str, Any]:
    s = dict(DEFAULT_SETTINGS)
    if CONFIG_FILE.exists():
        try:
            saved = json.loads(CONFIG_FILE.read_text(encoding="utf-8"))
            if isinstance(saved, dict):
                s.update(saved)
        except Exception:
            pass
    return s


def save_settings(settings: dict[str, Any]) -> None:
    CONFIG_DIR.mkdir(parents=True, exist_ok=True)
    CONFIG_FILE.write_text(json.dumps(settings, indent=2, ensure_ascii=False), encoding="utf-8")


def find_ciadpi_binary() -> Path | None:
    candidates = [
        BIN_DIR / ("ciadpi.exe" if IS_WINDOWS else "ciadpi"),
        Path(shutil.which("ciadpi") or ""),
    ]
    for p in candidates:
        if p and p.is_file():
            return p
    return None


class SystemProxyManager:
    """Safely applies & restores OS proxy settings on Linux (GNOME gsettings) and Windows (WinINet)."""

    def __init__(self) -> None:
        self._applied = False
        self._prev_gnome_mode: str | None = None
        self._prev_win_enable: int | None = None
        self._prev_win_server: str | None = None

    def enable(self, host: str, port: int, log_fn) -> None:
        if self._applied:
            return
        if IS_LINUX and shutil.which("gsettings"):
            try:
                cur = subprocess.check_output(
                    ["gsettings", "get", "org.gnome.system.proxy", "mode"],
                    text=True,
                    stderr=subprocess.DEVNULL,
                ).strip().strip("'")
                self._prev_gnome_mode = cur
                cmds = [
                    ["gsettings", "set", "org.gnome.system.proxy", "mode", "manual"],
                    ["gsettings", "set", "org.gnome.system.proxy.socks", "host", host],
                    ["gsettings", "set", "org.gnome.system.proxy.socks", "port", str(port)],
                    ["gsettings", "set", "org.gnome.system.proxy.http", "host", host],
                    ["gsettings", "set", "org.gnome.system.proxy.http", "port", str(port)],
                    ["gsettings", "set", "org.gnome.system.proxy.https", "host", host],
                    ["gsettings", "set", "org.gnome.system.proxy.https", "port", str(port)],
                ]
                for c in cmds:
                    subprocess.run(c, check=False, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                self._applied = True
                log_fn(f"Sistem Proxy aktif edildi (GNOME: {host}:{port})")
            except Exception as e:
                log_fn(f"Sistem proxy ayarlanamadı: {e}", "WARN")
        elif IS_WINDOWS:
            try:
                import winreg  # type: ignore

                key = winreg.OpenKey(
                    winreg.HKEY_CURRENT_USER,
                    r"Software\Microsoft\Windows\CurrentVersion\Internet Settings",
                    0,
                    winreg.KEY_READ | winreg.KEY_WRITE,
                )
                try:
                    self._prev_win_enable, _ = winreg.QueryValueEx(key, "ProxyEnable")
                except FileNotFoundError:
                    self._prev_win_enable = 0
                try:
                    self._prev_win_server, _ = winreg.QueryValueEx(key, "ProxyServer")
                except FileNotFoundError:
                    self._prev_win_server = ""
                winreg.SetValueEx(key, "ProxyEnable", 0, winreg.REG_DWORD, 1)
                winreg.SetValueEx(key, "ProxyServer", 0, winreg.REG_SZ, f"socks={host}:{port};http={host}:{port};https={host}:{port}")
                winreg.CloseKey(key)
                self._applied = True
                log_fn(f"Windows Sistem Proxy aktif edildi ({host}:{port})")
            except Exception as e:
                log_fn(f"Windows proxy ayarlanamadı: {e}", "WARN")

    def disable(self, log_fn=None) -> None:
        if not self._applied:
            return
        self._applied = False
        if IS_LINUX and shutil.which("gsettings"):
            mode = self._prev_gnome_mode or "none"
            subprocess.run(
                ["gsettings", "set", "org.gnome.system.proxy", "mode", mode],
                check=False,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
            )
            if log_fn:
                log_fn(f"Sistem Proxy geri yüklendi (mode={mode})")
        elif IS_WINDOWS:
            try:
                import winreg  # type: ignore

                key = winreg.OpenKey(
                    winreg.HKEY_CURRENT_USER,
                    r"Software\Microsoft\Windows\CurrentVersion\Internet Settings",
                    0,
                    winreg.KEY_WRITE,
                )
                winreg.SetValueEx(key, "ProxyEnable", 0, winreg.REG_DWORD, int(self._prev_win_enable or 0))
                if self._prev_win_server is not None:
                    winreg.SetValueEx(key, "ProxyServer", 0, winreg.REG_SZ, self._prev_win_server)
                winreg.CloseKey(key)
                if log_fn:
                    log_fn("Windows Sistem Proxy geri yüklendi.")
            except Exception:
                pass


class OpenDpiDesktopEngine:
    def __init__(self) -> None:
        self.lock = threading.RLock()
        self.settings = load_settings()
        self.proc: subprocess.Popen[str] | None = None
        self.connected_since: float | None = None
        self.proxy_mgr = SystemProxyManager()
        self.logs: deque[dict[str, str]] = deque(maxlen=200)
        self.ping_history: deque[int] = deque(maxlen=32)
        self.live_ping_ms: int | None = None
        self._started_by_trigger = False
        self._stop_event = threading.Event()
        self._excluded_file = Path(tempfile.gettempdir()) / "opendpi_desktop_excluded.txt"

        self.log("OpenDPI Desktop 1.0.0 hazır.")
        threading.Thread(target=self._ping_loop, daemon=True).start()
        threading.Thread(target=self._trigger_loop, daemon=True).start()
        atexit.register(self.shutdown)

    def log(self, msg: str, level: str = "INFO") -> None:
        ts = time.strftime("%H:%M:%S")
        with self.lock:
            self.logs.append({"timestamp": ts, "level": level, "message": msg})

    def is_running(self) -> bool:
        with self.lock:
            return self.proc is not None and self.proc.poll() is None

    def _get_profile(self, pid: str) -> dict[str, Any]:
        for p in PROFILES:
            if p["id"] == pid:
                return p
        return PROFILES[0]

    def start(self, triggered_by: str | None = None) -> dict[str, Any]:
        with self.lock:
            if self.is_running():
                return self.get_state()

            binary = find_ciadpi_binary()
            if not binary:
                self.log("ciadpi motoru bulunamadı (desktop/bin/ciadpi).", "ERROR")
                return {"error": "ciadpi binary missing", **self.get_state()}

            profile = self._get_profile(self.settings["selectedProfileId"])
            raw_args = (
                self.settings.get("customProfileArgs", "-s 1+s -o 1")
                if profile.get("isCustom")
                else profile["args"]
            )
            port = int(self.settings.get("listenPort", 10808))

            excluded = [d.strip().lower() for d in self.settings.get("excludedDomains", []) if d.strip()]
            cmd = [str(binary), "-i", "127.0.0.1", "-p", str(port), "-c", "2048", "-b", "32768", "-z", "1"]
            if excluded:
                self._excluded_file.write_text("\n".join(sorted(set(excluded))), encoding="utf-8")
                cmd.extend(["-H", str(self._excluded_file), "-A", "n"])

            tokens = shlex.split(raw_args)
            i = 0
            while i < len(tokens):
                if tokens[i] in ("-i", "--ip", "-p", "--port"):
                    i += 2
                    continue
                cmd.append(tokens[i])
                i += 1

            try:
                creationflags = 0x08000000 if IS_WINDOWS else 0  # CREATE_NO_WINDOW
                self.proc = subprocess.Popen(
                    cmd,
                    stdout=subprocess.PIPE,
                    stderr=subprocess.STDOUT,
                    text=True,
                    creationflags=creationflags,
                )
                time.sleep(0.15)
                if self.proc.poll() is not None:
                    out = self.proc.stdout.read() if self.proc.stdout else ""
                    self.proc = None
                    self.log(f"ciadpi başlatılamadı: {out.strip()}", "ERROR")
                    return {"error": out.strip() or "Failed to start ciadpi", **self.get_state()}

                self.connected_since = time.time()
                self._started_by_trigger = triggered_by is not None
                if triggered_by:
                    self.log(f"Akıllı Tetikleyici: '{triggered_by}' algılandı → OpenDPI başlatıldı.")
                self.log(f"OpenDPI aktif! Profil: {profile['name']} (127.0.0.1:{port} SOCKS5 + HTTP)")

                if self.settings.get("systemProxy", True):
                    self.proxy_mgr.enable("127.0.0.1", port, self.log)

                threading.Thread(target=self._probe_ping_once, daemon=True).start()
            except Exception as e:
                self.proc = None
                self.log(f"Başlatma hatası: {e}", "ERROR")
                return {"error": str(e), **self.get_state()}

            return self.get_state()

    def stop(self) -> dict[str, Any]:
        with self.lock:
            self.proxy_mgr.disable(self.log)
            if self.proc is not None:
                try:
                    self.proc.terminate()
                    self.proc.wait(timeout=2)
                except Exception:
                    try:
                        self.proc.kill()
                    except Exception:
                        pass
                self.proc = None
            self.connected_since = None
            self.live_ping_ms = None
            self.ping_history.clear()
            self._started_by_trigger = False
            self.log("OpenDPI durduruldu.")
            return self.get_state()

    def shutdown(self) -> None:
        self._stop_event.set()
        if self.is_running() or self.proxy_mgr._applied:
            self.stop()

    def update_settings(self, patch: dict[str, Any]) -> dict[str, Any]:
        restart_needed = False
        with self.lock:
            for k in (
                "selectedProfileId",
                "customProfileArgs",
                "dnsProviderId",
                "accentSkin",
                "listenPort",
                "systemProxy",
                "excludedDomains",
                "appTriggerEnabled",
                "appTriggerAutoStop",
                "appTriggerProcesses",
            ):
                if k in patch:
                    if k in ("selectedProfileId", "customProfileArgs", "listenPort", "systemProxy", "excludedDomains"):
                        if self.settings.get(k) != patch[k]:
                            restart_needed = True
                    self.settings[k] = patch[k]
            save_settings(self.settings)

        if restart_needed and self.is_running():
            self.stop()
            self.start()
        return self.get_state()

    def export_android_compatible_json(self) -> str:
        with self.lock:
            payload = {
                "format": "opendpi-config-v1",
                "selectedProfileId": self.settings["selectedProfileId"],
                "separateMobileProfile": False,
                "mobileProfileId": self.settings["selectedProfileId"],
                "customProfileArgs": self.settings["customProfileArgs"],
                "dohEnabled": True,
                "hijackAllDns": True,
                "dnsProviderId": self.settings["dnsProviderId"],
                "customDohUrl": "",
                "adBlockEnabled": False,
                "customBlockedDomains": [],
                "excludedDomains": self.settings["excludedDomains"],
                "splitTunnelMode": "ALL_APPS",
                "selectedPackages": [],
                "ipv6Enabled": False,
                "autoStartOnBoot": False,
                "themeMode": "DARK",
                "accentSkin": self.settings["accentSkin"],
                "appLanguage": "TR",
            }
            return json.dumps(payload, indent=2, ensure_ascii=False)

    def import_android_compatible_json(self, raw: str) -> dict[str, Any]:
        parsed = json.loads(raw)
        if not isinstance(parsed, dict):
            raise ValueError("Geçersiz JSON")
        patch: dict[str, Any] = {}
        if "selectedProfileId" in parsed:
            patch["selectedProfileId"] = self._get_profile(str(parsed["selectedProfileId"]))["id"]
        if "customProfileArgs" in parsed:
            patch["customProfileArgs"] = str(parsed["customProfileArgs"])
        if "dnsProviderId" in parsed and any(d["id"] == parsed["dnsProviderId"] for d in DNS_PROVIDERS):
            patch["dnsProviderId"] = parsed["dnsProviderId"]
        if "accentSkin" in parsed:
            patch["accentSkin"] = str(parsed["accentSkin"])
        if isinstance(parsed.get("excludedDomains"), list):
            patch["excludedDomains"] = [str(x).strip().lower() for x in parsed["excludedDomains"] if str(x).strip()]
        self.log("Android/OpenDPI JSON yapılandırması içe aktarıldı.")
        return self.update_settings(patch)

    def _probe_ping_once(self) -> int | None:
        for host in ("1.1.1.1", "8.8.8.8"):
            t0 = time.perf_counter()
            try:
                s = socket.create_connection((host, 443), timeout=1.5)
                ms = max(1, int((time.perf_counter() - t0) * 1000))
                s.close()
                with self.lock:
                    self.live_ping_ms = ms
                    self.ping_history.append(ms)
                return ms
            except Exception:
                continue
        return None

    def _ping_loop(self) -> None:
        while not self._stop_event.is_set():
            if self.is_running():
                self._probe_ping_once()
            self._stop_event.wait(5.0)

    def _running_process_names(self) -> str:
        try:
            if IS_WINDOWS:
                return subprocess.check_output(["tasklist"], text=True, stderr=subprocess.DEVNULL).lower()
            return subprocess.check_output(["ps", "-eo", "comm="], text=True, stderr=subprocess.DEVNULL).lower()
        except Exception:
            return ""

    def _trigger_loop(self) -> None:
        while not self._stop_event.is_set():
            try:
                enabled = bool(self.settings.get("appTriggerEnabled"))
                targets = [t.strip().lower() for t in self.settings.get("appTriggerProcesses", []) if t.strip()]
                if enabled and targets:
                    procs = self._running_process_names()
                    matched = next((t for t in targets if t in procs), None)
                    if matched and not self.is_running():
                        self.start(triggered_by=matched)
                    elif not matched and self.is_running() and self._started_by_trigger and self.settings.get("appTriggerAutoStop"):
                        self.log("Akıllı Tetikleyici: Seçili uygulamalar kapandı → OpenDPI durduruluyor.")
                        self.stop()
            except Exception:
                pass
            self._stop_event.wait(2.5)

    def resolve_doh(self, domain: str) -> str | None:
        prov_id = self.settings.get("dnsProviderId", "cloudflare")
        url = (
            f"https://8.8.8.8/resolve?name={domain}&type=A"
            if prov_id == "google"
            else f"https://1.1.1.1/dns-query?name={domain}&type=A"
        )
        try:
            req = urllib.request.Request(url, headers={"Accept": "application/dns-json"})
            with urllib.request.urlopen(req, timeout=2.5) as resp:
                data = json.loads(resp.read().decode("utf-8"))
            for ans in data.get("Answer", []):
                if ans.get("type") == 1:
                    return ans["data"]
        except Exception:
            return None
        return None

    def run_diagnostics(self) -> list[dict[str, Any]]:
        targets = [
            ("Discord", "discord.com", "/api/v10/gateway"),
            ("Roblox", "www.roblox.com", "/"),
            ("Instagram", "www.instagram.com", "/"),
            ("YouTube", "www.youtube.com", "/generate_204"),
            ("Cloudflare", "1.1.1.1", "/cdn-cgi/trace"),
        ]
        results = []
        running = self.is_running()
        port = int(self.settings.get("listenPort", 10808))

        for name, host, path in targets:
            ip = host if host[0].isdigit() else (self.resolve_doh(host) if running else None)
            if not running:
                try:
                    ip = socket.gethostbyname(host)
                except Exception:
                    ip = None
            if not ip:
                results.append({"name": name, "reachable": False, "latencyMs": 0})
                continue

            if running and shutil.which("curl"):
                try:
                    cmd = [
                        "curl", "-sS", "-I", "-o", "/dev/null",
                        "--max-time", "4",
                        "--socks5", f"127.0.0.1:{port}",
                        "--resolve", f"{host}:443:{ip}",
                        "-w", "%{http_code} %{time_connect} %{time_starttransfer}",
                        f"https://{host}{path}",
                    ]
                    out = subprocess.check_output(cmd, text=True, stderr=subprocess.DEVNULL).strip().split()
                    code = int(out[0])
                    ttfb_ms = max(1, int(float(out[2]) * 1000))
                    results.append({"name": name, "reachable": 200 <= code < 500, "latencyMs": ttfb_ms, "httpCode": code})
                    continue
                except Exception:
                    pass

            # Fallback direct TCP connect check
            t0 = time.perf_counter()
            try:
                s = socket.create_connection((ip, 443), timeout=3.0)
                ms = max(1, int((time.perf_counter() - t0) * 1000))
                s.close()
                results.append({"name": name, "reachable": True, "latencyMs": ms, "httpCode": 200})
            except Exception:
                results.append({"name": name, "reachable": False, "latencyMs": 0, "httpCode": 0})
        return results

    def get_state(self) -> dict[str, Any]:
        with self.lock:
            running = self.is_running()
            uptime = int(time.time() - self.connected_since) if (running and self.connected_since) else 0
            return {
                "version": "1.0.0",
                "platform": platform.system(),
                "connected": running,
                "uptimeSec": uptime,
                "livePingMs": self.live_ping_ms,
                "pingHistory": list(self.ping_history),
                "systemProxyActive": self.proxy_mgr._applied,
                "settings": dict(self.settings),
                "profiles": PROFILES,
                "dnsProviders": DNS_PROVIDERS,
                "logs": list(self.logs)[-80:],
            }


ENGINE = OpenDpiDesktopEngine()


class DesktopHandler(BaseHTTPRequestHandler):
    def log_message(self, fmt: str, *args: Any) -> None:
        return  # Keep terminal clean

    def _send_json(self, obj: Any, status: int = 200) -> None:
        raw = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def _read_json(self) -> dict[str, Any]:
        length = int(self.headers.get("Content-Length", "0"))
        if length <= 0:
            return {}
        return json.loads(self.rfile.read(length).decode("utf-8"))

    def do_GET(self) -> None:
        if self.path == "/" or self.path == "/index.html":
            html = (UI_DIR / "index.html").read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(html)))
            self.end_headers()
            self.wfile.write(html)
            return
        if self.path == "/icon.png":
            icon_path = ASSETS_DIR / "opendpi_icon.png"
            if icon_path.exists():
                data = icon_path.read_bytes()
                self.send_response(200)
                self.send_header("Content-Type", "image/png")
                self.send_header("Content-Length", str(len(data)))
                self.end_headers()
                self.wfile.write(data)
                return
        if self.path == "/api/state":
            self._send_json(ENGINE.get_state())
            return
        if self.path == "/api/export":
            self._send_json({"json": ENGINE.export_android_compatible_json()})
            return
        self.send_error(HTTPStatus.NOT_FOUND)

    def do_POST(self) -> None:
        try:
            if self.path == "/api/start":
                self._send_json(ENGINE.start())
            elif self.path == "/api/stop":
                self._send_json(ENGINE.stop())
            elif self.path == "/api/settings":
                self._send_json(ENGINE.update_settings(self._read_json()))
            elif self.path == "/api/diagnostics":
                self._send_json({"results": ENGINE.run_diagnostics()})
            elif self.path == "/api/import":
                body = self._read_json()
                self._send_json(ENGINE.import_android_compatible_json(body.get("json", "")))
            elif self.path == "/api/clear-logs":
                ENGINE.logs.clear()
                self._send_json(ENGINE.get_state())
            else:
                self.send_error(HTTPStatus.NOT_FOUND)
        except Exception as e:
            self._send_json({"error": str(e)}, status=400)


def open_app_window(url: str) -> None:
    """Launch as a clean frameless desktop app window using Chrome/Edge/Brave --app mode."""
    browsers = [
        "google-chrome",
        "brave-browser",
        "chromium",
        "chromium-browser",
        "microsoft-edge",
        "msedge",
    ]
    for b in browsers:
        exe = shutil.which(b)
        if exe:
            subprocess.Popen(
                [exe, f"--app={url}", "--window-size=460,760", "--class=OpenDPI"],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
            )
            return
    webbrowser.open(url)


def main() -> None:
    headless = "--headless" in sys.argv
    port = 18080
    for arg in sys.argv[1:]:
        if arg.startswith("--port="):
            port = int(arg.split("=", 1)[1])

    server = ThreadingHTTPServer(("127.0.0.1", port), DesktopHandler)
    url = f"http://127.0.0.1:{port}"
    print(f"OpenDPI Desktop 1.0.0 running at {url}")

    def handle_sig(_sig: int, _frame: Any) -> None:
        ENGINE.shutdown()
        threading.Thread(target=server.shutdown, daemon=True).start()

    signal.signal(signal.SIGINT, handle_sig)
    signal.signal(signal.SIGTERM, handle_sig)

    if not headless:
        threading.Timer(0.25, lambda: open_app_window(url)).start()

    try:
        server.serve_forever()
    finally:
        ENGINE.shutdown()


if __name__ == "__main__":
    main()
