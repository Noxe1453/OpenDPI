#!/usr/bin/env python3
"""
OpenDPI Desktop v1.0.0 (Linux & Windows)
Full 1-to-1 desktop port of OpenDPI Android:
- Native C ByeDPI (ciadpi) DPI bypass engine with OPENDPI_DOH_PORT encrypted DNS hook
- Local RFC 8484 DoH Server (7 ms Istanbul Cloudflare, 110 ms Hedged Dual-Race, 4096 SWR cache)
- Zero-Latency Local DNS AdBlocker (<0.1 ms NXDOMAIN) + Live DNS Query Monitor
- Curated 5 DPI Profiles + Custom Flag Builder + Auto-Profile Benchmark + DNS Benchmark
- Live Access Test + Before/After Direct vs OpenDPI Comparison
- Cross-platform System Proxy (GNOME/KDE/WinINet), Boot Auto-Start, App Auto-Trigger,
  Trusted Wi-Fi Auto-Pause, Offline QR & Android-Compatible JSON Config Sync
"""

from __future__ import annotations

import atexit
import ctypes
import gc
import json
import os
import platform
import select
import shlex
import shutil
import signal
import socket
import struct
import subprocess
import sys
import tempfile
import threading
import time
from collections import deque
from concurrent.futures import ThreadPoolExecutor
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any, Optional

BASE_DIR = Path(getattr(sys, "_MEIPASS", Path(__file__).resolve().parent))
if str(BASE_DIR) not in sys.path:
    sys.path.insert(0, str(BASE_DIR))

from doh_server import (
    DEFAULT_AD_DOMAINS,
    DNS_PROVIDERS,
    DnsAdBlocker,
    LocalDohServer,
    benchmark_dns_providers,
    normalize_domain,
)
from os_integration import (
    IS_LINUX,
    IS_WINDOWS,
    SystemProxyManager,
    ensure_linux_desktop_entry,
    generate_qr_svg,
    get_current_wifi_ssid,
    get_local_lan_ip,
    get_running_processes_blob,
    set_os_autostart,
)

UI_DIR = BASE_DIR / "ui"
ASSETS_DIR = BASE_DIR / "assets"
BIN_DIR = BASE_DIR / "bin"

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
    "dohEnabled": True,
    "dnsProviderId": "cloudflare",
    "customDohUrl": "",
    "adBlockEnabled": False,
    "customBlockedDomains": [],
    "excludedDomains": list(DEFAULT_EXCLUDED_DOMAINS),
    "listenPort": 10808,
    "systemProxy": True,
    "lanShareEnabled": False,
    "autoAdaptNetwork": False,
    "autoStartOnBoot": False,
    "appTriggerEnabled": False,
    "appTriggerAutoStop": False,
    "appTriggerProcesses": ["discord", "vesktop", "roblox", "robloxplayerbeta", "sober"],
    "trustedWifiEnabled": False,
    "trustedWifiSsids": [],
    "themeMode": "DARK",
    "accentSkin": "EMERALD",
    "appLanguage": "TR",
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


def find_ciadpi_binary() -> Optional[Path]:
    exe_name = "ciadpi.exe" if IS_WINDOWS else "ciadpi"
    candidates = [
        BIN_DIR / exe_name,
        BASE_DIR / exe_name,
    ]
    which = shutil.which("ciadpi")
    if which:
        candidates.append(Path(which))
    for p in candidates:
        if p.is_file():
            return p
    return None


def find_free_port(preferred: int = 0) -> int:
    if preferred > 0:
        try:
            with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
                s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
                s.bind(("127.0.0.1", preferred))
                return s.getsockname()[1]
        except OSError:
            pass
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


class HttpToSocksBridge:
    """Ultra-lightweight local HTTP/HTTPS CONNECT proxy forwarding to ciadpi SOCKS5 (remote DoH + DPI)."""

    def __init__(self, socks_port: int) -> None:
        self.socks_port = socks_port
        self.bound_port: int = -1
        self._srv: Optional[socket.socket] = None
        self._running = False
        self._sem = threading.BoundedSemaphore(96)

    def start(self, preferred_port: int = 0, bind_host: str = "127.0.0.1") -> int:
        srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        try:
            srv.bind((bind_host, preferred_port))
        except OSError:
            srv.bind((bind_host, 0))
        srv.listen(128)
        srv.settimeout(0.15)
        self._srv = srv
        self.bound_port = srv.getsockname()[1]
        self._running = True
        self._accept_thread = threading.Thread(target=self._accept_loop, name="opendpi-http-bridge", daemon=True)
        self._accept_thread.start()
        return self.bound_port

    def stop(self) -> None:
        self._running = False
        if self._srv is not None:
            try:
                self._srv.shutdown(socket.SHUT_RDWR)
            except Exception:
                pass
            try:
                self._srv.close()
            except Exception:
                pass
            self._srv = None
        t = getattr(self, "_accept_thread", None)
        if t is not None and t.is_alive():
            t.join(timeout=0.35)
        self.bound_port = -1

    def _accept_loop(self) -> None:
        while self._running and self._srv is not None:
            try:
                conn, _ = self._srv.accept()
                if not self._sem.acquire(blocking=False):
                    conn.close()
                    continue
                threading.Thread(target=self._handle_client_guarded, args=(conn,), daemon=True).start()
            except socket.timeout:
                continue
            except OSError:
                break

    def _handle_client_guarded(self, conn: socket.socket) -> None:
        try:
            self._handle_client(conn)
        finally:
            self._sem.release()

    def _dial_socks5(self, host: str, port: int) -> socket.socket:
        u = socket.create_connection(("127.0.0.1", self.socks_port), timeout=10)
        try:
            u.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
        except OSError:
            pass
        u.sendall(b"\x05\x01\x00")
        if u.recv(2) != b"\x05\x00":
            u.close()
            raise OSError("SOCKS5 greeting failed")
        hb = host.encode("utf-8")
        u.sendall(b"\x05\x01\x00\x03" + bytes([len(hb)]) + hb + struct.pack("!H", port))
        hdr = b""
        while len(hdr) < 4:
            chunk = u.recv(4 - len(hdr))
            if not chunk:
                u.close()
                raise OSError("SOCKS5 reply EOF")
            hdr += chunk
        if hdr[1] != 0:
            u.close()
            raise OSError(f"SOCKS5 connect error {hdr[1]}")
        atyp = hdr[3]
        to_read = 6 if atyp == 1 else (18 if atyp == 4 else (u.recv(1)[0] + 2 if atyp == 3 else 0))
        while to_read > 0:
            chunk = u.recv(to_read)
            if not chunk:
                break
            to_read -= len(chunk)
        return u

    @staticmethod
    def _relay(a: socket.socket, b: socket.socket) -> None:
        """Full-duplex relay with clean TCP half-close so HTTP/1.1, HTTP/2 & WebSockets never truncate."""
        active = [a, b]
        try:
            while active:
                r, _, _ = select.select(active, [], [], 180)
                if not r:
                    break
                for s in r:
                    peer = b if s is a else a
                    try:
                        data = s.recv(65536)
                    except OSError:
                        data = b""
                    if not data:
                        active.remove(s)
                        try:
                            peer.shutdown(socket.SHUT_WR)
                        except OSError:
                            pass
                        continue
                    peer.sendall(data)
        except Exception:
            pass
        finally:
            for s in (a, b):
                try:
                    s.close()
                except Exception:
                    pass

    def _handle_client(self, c: socket.socket) -> None:
        try:
            try:
                c.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            except OSError:
                pass
            c.settimeout(15)
            req = b""
            while b"\r\n\r\n" not in req and len(req) < 16384:
                chunk = c.recv(4096)
                if not chunk:
                    c.close()
                    return
                req += chunk
            head_end = req.find(b"\r\n\r\n")
            if head_end < 0:
                c.close()
                return
            first_line = req[: req.find(b"\r\n")].decode("latin1")
            parts = first_line.split()
            if len(parts) < 3:
                c.close()
                return
            method, target, version = parts[0].upper(), parts[1], parts[2]
            c.settimeout(None)

            if method == "CONNECT":
                if ":" in target:
                    host, p_str = target.rsplit(":", 1)
                    port = int(p_str)
                else:
                    host, port = target, 443
                host = host.strip("[]")
                u = self._dial_socks5(host, port)
                c.sendall(b"HTTP/1.1 200 Connection Established\r\n\r\n")
                leftover = req[head_end + 4 :]
                if leftover:
                    u.sendall(leftover)
                self._relay(c, u)
            else:
                # Plain HTTP proxy request: GET http://host:port/path HTTP/1.1
                from urllib.parse import urlsplit

                parsed = urlsplit(target)
                host = parsed.hostname or ""
                port = parsed.port or 80
                if not host:
                    c.sendall(b"HTTP/1.1 400 Bad Request\r\n\r\n")
                    c.close()
                    return
                path = parsed.path or "/"
                if parsed.query:
                    path += "?" + parsed.query
                u = self._dial_socks5(host, port)
                rest = req[req.find(b"\r\n") + 2 :]
                u.sendall(f"{method} {path} {version}\r\n".encode("latin1") + rest)
                self._relay(c, u)
        except Exception:
            try:
                c.sendall(b"HTTP/1.1 502 Bad Gateway\r\n\r\n")
            except Exception:
                pass
            try:
                c.close()
            except Exception:
                pass


def resolve_effective_doh_url(provider_id: str, custom_url: str) -> str:
    for p in DNS_PROVIDERS:
        if p["id"] == provider_id:
            if p.get("isCustom") and custom_url.strip().lower().startswith("https://"):
                return custom_url.strip()
            return p["dohUrl"]
    return DNS_PROVIDERS[0]["dohUrl"]


class OpenDpiDesktopEngine:
    def __init__(self) -> None:
        self.lock = threading.RLock()
        self.settings = load_settings()
        self.proc: Optional[subprocess.Popen[str]] = None
        self.doh_server: Optional[LocalDohServer] = None
        self.http_bridge: Optional[HttpToSocksBridge] = None
        self.connected_since: Optional[float] = None
        self.active_socks_port: int = -1
        self.active_http_port: int = -1
        self.active_doh_port: int = -1
        self.blocked_ads_count: int = 0
        self.proxy_mgr = SystemProxyManager()
        self.logs: deque[dict[str, str]] = deque(maxlen=150)
        self.dns_queries: deque[dict[str, Any]] = deque(maxlen=80)
        self.ping_history: deque[int] = deque(maxlen=24)
        self.live_ping_ms: Optional[int] = None
        self.current_wifi_ssid: Optional[str] = None
        self._last_wifi_ssid: Optional[str] = None
        self._last_net_sig: tuple[str, str] = ("", "")
        self._started_by_trigger = False
        self._left_trigger_since: float = 0.0
        self._watchdog_restarts = 0
        self._stop_event = threading.Event()
        self._excluded_file = Path(tempfile.gettempdir()) / "opendpi_desktop_excluded.txt"
        self._on_state_change: Optional[Any] = None

        self.log("OpenDPI Desktop v1.0.0 hazır.")
        threading.Thread(target=self._background_monitor_loop, daemon=True).start()
        atexit.register(self.shutdown)

    def log(self, msg: str, level: str = "INFO") -> None:
        ts = time.strftime("%H:%M:%S")
        with self.lock:
            self.logs.append({"timestamp": ts, "level": level, "message": msg})

    def record_dns(self, domain: str, outcome: str, latency_ms: int) -> None:
        ts = time.strftime("%H:%M:%S")
        with self.lock:
            self.dns_queries.append(
                {"timestamp": ts, "domain": domain, "outcome": outcome, "latencyMs": latency_ms}
            )

    def is_running(self) -> bool:
        with self.lock:
            return self.proc is not None and self.proc.poll() is None

    def _get_profile(self, pid: str) -> dict[str, Any]:
        mapped = {
            "light_fast": "gaming_low_ping",
            "turk_telekom": "smart_auto",
            "vodafone": "smart_auto",
            "auto_only_blocked": "smart_auto",
        }.get(pid, pid)
        for p in PROFILES:
            if p["id"] == mapped:
                return p
        return PROFILES[0]

    def _build_ciadpi_cmd(
        self,
        binary: Path,
        port: int,
        raw_args: str,
        excluded_domains: list[str],
        bind_host: str = "127.0.0.1",
    ) -> list[str]:
        cmd = [str(binary), "-i", bind_host, "-p", str(port), "-c", "512", "-b", "16384", "-z", "1"]
        cleaned_ex = sorted({n for d in excluded_domains if (n := normalize_domain(d))})
        if cleaned_ex:
            self._excluded_file.write_text("\n".join(cleaned_ex), encoding="utf-8")
            cmd.extend(["-H", str(self._excluded_file), "-A", "n"])
        tokens = shlex.split(raw_args)
        i = 0
        while i < len(tokens):
            if tokens[i] in ("-i", "--ip", "-p", "--port"):
                i += 2
                continue
            cmd.append(tokens[i])
            i += 1
        return cmd

    def start(self, triggered_by: Optional[str] = None) -> dict[str, Any]:
        with self.lock:
            if self.is_running():
                return self.get_state()

            binary = find_ciadpi_binary()
            if not binary:
                self.log("ciadpi motoru bulunamadı (desktop/bin/ciadpi). build_ciadpi.sh ile derleyin.", "ERROR")
                return {"error": "ciadpi binary missing", **self.get_state()}

            profile = self._get_profile(self.settings["selectedProfileId"])
            raw_args = (
                self.settings.get("customProfileArgs", "-s 1+s -o 1")
                if profile.get("isCustom")
                else profile["args"]
            )
            socks_port = find_free_port(int(self.settings.get("listenPort", 10808)))
            self.blocked_ads_count = 0

            # 1. Start Local Encrypted DoH Server + Zero-Latency AdBlocker
            doh_port = 0
            if self.settings.get("dohEnabled", True):
                ad_blocker = None
                if self.settings.get("adBlockEnabled", False):
                    ad_blocker = DnsAdBlocker(
                        custom_blocked=set(self.settings.get("customBlockedDomains", [])),
                        custom_allowed=set(self.settings.get("excludedDomains", [])),
                    )
                    total_rules = len(DEFAULT_AD_DOMAINS) + len(self.settings.get("customBlockedDomains", []))
                    self.log(f"DNS Reklam & İzleyici Engelleyici aktif ({total_rules} kural).")

                doh_url = resolve_effective_doh_url(
                    self.settings.get("dnsProviderId", "cloudflare"),
                    self.settings.get("customDohUrl", ""),
                )
                self.doh_server = LocalDohServer(
                    doh_url=doh_url,
                    ad_blocker=ad_blocker,
                    on_ad_blocked=self._set_blocked_count,
                    on_dns_query=self.record_dns,
                    on_log=self.log,
                )
                doh_port = self.doh_server.start(preferred_port=0)

            # 2. Launch native ciadpi with OPENDPI_DOH_PORT hook
            bind_host = "0.0.0.0" if self.settings.get("lanShareEnabled", False) else "127.0.0.1"
            cmd = self._build_ciadpi_cmd(
                binary,
                socks_port,
                raw_args,
                self.settings.get("excludedDomains", []),
                bind_host=bind_host,
            )
            env = os.environ.copy()
            if doh_port > 0:
                env["OPENDPI_DOH_PORT"] = str(doh_port)
            else:
                env.pop("OPENDPI_DOH_PORT", None)

            try:
                creationflags = 0x08000000 if IS_WINDOWS else 0
                self.proc = subprocess.Popen(
                    cmd,
                    stdout=subprocess.PIPE,
                    stderr=subprocess.STDOUT,
                    text=True,
                    env=env,
                    creationflags=creationflags,
                )
                time.sleep(0.15)
                if self.proc.poll() is not None:
                    out = self.proc.stdout.read() if self.proc.stdout else ""
                    self.proc = None
                    if self.doh_server:
                        self.doh_server.stop()
                        self.doh_server = None
                    self.log(f"ciadpi başlatılamadı: {out.strip()}", "ERROR")
                    return {"error": out.strip() or "Failed to start ciadpi", **self.get_state()}

                self.http_bridge = HttpToSocksBridge(socks_port)
                http_port = self.http_bridge.start(preferred_port=socks_port + 1, bind_host=bind_host)

                self.active_socks_port = socks_port
                self.active_http_port = http_port
                self.active_doh_port = doh_port
                self.connected_since = time.time()
                self._watchdog_restarts = 0
                self._started_by_trigger = triggered_by is not None
                self._left_trigger_since = 0.0
                self.current_wifi_ssid = get_current_wifi_ssid()
                self._last_wifi_ssid = self.current_wifi_ssid
                self._last_net_sig = (self.current_wifi_ssid or "", get_local_lan_ip() or "")

                if triggered_by:
                    self.log(f"Akıllı Tetikleyici: '{triggered_by}' algılandı → OpenDPI başlatıldı.")
                lan_note = f" • LAN Açık ({get_local_lan_ip() or '0.0.0.0'})" if bind_host == "0.0.0.0" else ""
                self.log(f"OpenDPI aktif! Profil: {profile['name']} (SOCKS5 :{socks_port}, HTTP :{http_port}{lan_note})")

                if self.settings.get("systemProxy", True):
                    self.proxy_mgr.enable("127.0.0.1", socks_port, http_port, self.log)

                threading.Thread(target=self._probe_ping_once, daemon=True).start()
                self._notify_tray()
            except Exception as e:
                self.proc = None
                if self.doh_server:
                    self.doh_server.stop()
                    self.doh_server = None
                self.log(f"Başlatma hatası: {e}", "ERROR")
                return {"error": str(e), **self.get_state()}

            return self.get_state()

    def _set_blocked_count(self, count: int) -> None:
        self.blocked_ads_count = count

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
            if self.http_bridge is not None:
                self.http_bridge.stop()
                self.http_bridge = None
            if self.doh_server is not None:
                self.doh_server.stop()
                self.doh_server = None
            self.active_socks_port = -1
            self.active_http_port = -1
            self.active_doh_port = -1
            self.connected_since = None
            self.live_ping_ms = None
            self.ping_history.clear()
            self._started_by_trigger = False
            self._left_trigger_since = 0.0
            self.log("OpenDPI durduruldu.")
            self._notify_tray()
            trim_memory()
            return self.get_state()

    def refresh(self) -> dict[str, Any]:
        if not self.is_running():
            return self.get_state()
        if self.doh_server:
            self.doh_server.refresh_connections()
        ms = self._probe_ping_once()
        self.log(f"Manuel tazeleme tamamlandı ({f'{ms} ms' if ms else 'DNS tazelendi'}).")
        return self.get_state()

    def shutdown(self) -> None:
        self._stop_event.set()
        if self.is_running() or self.proxy_mgr.is_applied or self.doh_server is not None:
            self.stop()

    def apply_scenario(self, mode: str) -> dict[str, Any]:
        mode = mode.upper()
        if mode == "GAMING":
            patch = {
                "selectedProfileId": "gaming_low_ping",
                "dnsProviderId": "cloudflare",
                "dohEnabled": True,
                "adBlockEnabled": False,
            }
            self.log("Oyun Modu uygulandı (1.1.1.1 DoH • Ultra Düşük Ping).")
        elif mode == "PRIVACY":
            patch = {
                "selectedProfileId": "smart_auto",
                "dnsProviderId": "cloudflare",
                "dohEnabled": True,
                "adBlockEnabled": True,
            }
            self.log("Reklamsız Gizlilik modu uygulandı.")
        else:
            patch = {
                "selectedProfileId": "smart_auto",
                "dnsProviderId": "cloudflare",
                "dohEnabled": True,
                "adBlockEnabled": False,
            }
            self.log("Standart Özgür mod uygulandı.")
        return self.update_settings(patch)

    def update_settings(self, patch: dict[str, Any]) -> dict[str, Any]:
        restart_keys = {
            "selectedProfileId",
            "customProfileArgs",
            "dohEnabled",
            "dnsProviderId",
            "customDohUrl",
            "adBlockEnabled",
            "customBlockedDomains",
            "excludedDomains",
            "listenPort",
            "systemProxy",
            "lanShareEnabled",
        }
        restart_needed = False
        with self.lock:
            for k, v in patch.items():
                if k not in DEFAULT_SETTINGS:
                    continue
                if k in restart_keys and self.settings.get(k) != v:
                    restart_needed = True
                self.settings[k] = v
                if k == "autoStartOnBoot":
                    ok = set_os_autostart(bool(v), BASE_DIR)
                    if ok:
                        self.log(
                            "Sistem açılışında otomatik başlatma " + ("açıldı." if v else "kapatıldı.")
                        )
            save_settings(self.settings)

        if restart_needed and self.is_running():
            self.stop()
            self.start()
        return self.get_state()

    def mutate_domain_list(self, key: str, raw: str, add: bool) -> dict[str, Any]:
        norm = normalize_domain(raw)
        if not norm:
            return {"error": "Geçersiz alan adı biçimi.", **self.get_state()}
        with self.lock:
            cur = list(self.settings.get(key, []))
            if add:
                if norm not in cur:
                    cur.append(norm)
            else:
                cur = [d for d in cur if d != norm]
        patch: dict[str, Any] = {key: sorted(set(cur))}
        if key == "customBlockedDomains" and add and not self.settings.get("adBlockEnabled"):
            patch["adBlockEnabled"] = True
        return self.update_settings(patch)

    def mutate_trusted_wifi(self, ssid: str, add: bool) -> dict[str, Any]:
        cleaned = ssid.strip().strip('"').strip()
        if not cleaned:
            return {"error": "Geçerli bir Wi-Fi adı girin.", **self.get_state()}
        with self.lock:
            cur = list(self.settings.get("trustedWifiSsids", []))
            if add:
                if not any(x.lower() == cleaned.lower() for x in cur):
                    cur.append(cleaned)
            else:
                cur = [x for x in cur if x.lower() != cleaned.lower()]
        return self.update_settings({"trustedWifiSsids": sorted(cur)})

    def export_android_json(self, compact: bool = False) -> str:
        with self.lock:
            s = self.settings
            payload = {
                "format": "opendpi-config-v1",
                "selectedProfileId": s["selectedProfileId"],
                "separateMobileProfile": False,
                "mobileProfileId": s["selectedProfileId"],
                "customProfileArgs": s["customProfileArgs"],
                "dohEnabled": s["dohEnabled"],
                "hijackAllDns": True,
                "dnsProviderId": s["dnsProviderId"],
                "customDohUrl": s["customDohUrl"],
                "adBlockEnabled": s["adBlockEnabled"],
                "customBlockedDomains": s["customBlockedDomains"],
                "excludedDomains": s["excludedDomains"],
                "splitTunnelMode": "ALL_APPS",
                "selectedPackages": [],
                "ipv6Enabled": False,
                "lanShareEnabled": s.get("lanShareEnabled", False),
                "autoAdaptNetwork": s.get("autoAdaptNetwork", False),
                "autoStartOnBoot": s["autoStartOnBoot"],
                "themeMode": s["themeMode"],
                "accentSkin": {
                    "EMERALD": "EMERALD",
                    "ELECTRIC_BLUE": "COBALT",
                    "HYPER_VIOLET": "VIOLET",
                    "SOLAR_AMBER": "AMBER",
                    "CRIMSON_PULSE": "TITANIUM",
                }.get(s["accentSkin"], "EMERALD"),
                "appLanguage": s["appLanguage"],
            }
            if compact:
                compact_payload = {
                    "format": "opendpi-config-v1",
                    "selectedProfileId": s["selectedProfileId"],
                    "dnsProviderId": s["dnsProviderId"],
                    "dohEnabled": s["dohEnabled"],
                    "hijackAllDns": True,
                    "adBlockEnabled": s["adBlockEnabled"],
                    "customProfileArgs": s["customProfileArgs"],
                    "customDohUrl": s["customDohUrl"],
                    "excludedDomains": s["excludedDomains"],
                    "accentSkin": s["accentSkin"],
                }
                return json.dumps(compact_payload, separators=(",", ":"), ensure_ascii=False)
            return json.dumps(payload, indent=2, ensure_ascii=False)

    def import_android_json(self, raw: str) -> dict[str, Any]:
        parsed = json.loads(raw)
        if not isinstance(parsed, dict):
            raise ValueError("Geçersiz JSON biçimi.")
        fmt = parsed.get("format")
        if fmt and not str(fmt).startswith("opendpi-config"):
            raise ValueError(f"Desteklenmeyen biçim: {fmt}")
        patch: dict[str, Any] = {}
        if "selectedProfileId" in parsed:
            patch["selectedProfileId"] = self._get_profile(str(parsed["selectedProfileId"]))["id"]
        if "customProfileArgs" in parsed:
            patch["customProfileArgs"] = str(parsed["customProfileArgs"])
        if "dohEnabled" in parsed:
            patch["dohEnabled"] = bool(parsed["dohEnabled"])
        if "dnsProviderId" in parsed and any(d["id"] == parsed["dnsProviderId"] for d in DNS_PROVIDERS):
            patch["dnsProviderId"] = parsed["dnsProviderId"]
        if "customDohUrl" in parsed:
            patch["customDohUrl"] = str(parsed["customDohUrl"])
        if "adBlockEnabled" in parsed:
            patch["adBlockEnabled"] = bool(parsed["adBlockEnabled"])
        if isinstance(parsed.get("customBlockedDomains"), list):
            patch["customBlockedDomains"] = [
                n for x in parsed["customBlockedDomains"] if (n := normalize_domain(str(x)))
            ]
        if isinstance(parsed.get("excludedDomains"), list):
            patch["excludedDomains"] = [
                n for x in parsed["excludedDomains"] if (n := normalize_domain(str(x)))
            ]
        if "lanShareEnabled" in parsed:
            patch["lanShareEnabled"] = bool(parsed["lanShareEnabled"])
        if "autoAdaptNetwork" in parsed:
            patch["autoAdaptNetwork"] = bool(parsed["autoAdaptNetwork"])
        if "accentSkin" in parsed:
            skin_map = {
                "EMERALD": "EMERALD",
                "COBALT": "ELECTRIC_BLUE",
                "ELECTRIC_BLUE": "ELECTRIC_BLUE",
                "VIOLET": "HYPER_VIOLET",
                "HYPER_VIOLET": "HYPER_VIOLET",
                "AMBER": "SOLAR_AMBER",
                "SOLAR_AMBER": "SOLAR_AMBER",
                "TITANIUM": "EMERALD",
                "CRIMSON_PULSE": "CRIMSON_PULSE",
            }
            patch["accentSkin"] = skin_map.get(str(parsed["accentSkin"]).upper(), "EMERALD")
        if "themeMode" in parsed and parsed["themeMode"] in ("DARK", "LIGHT"):
            patch["themeMode"] = parsed["themeMode"]
        if "appLanguage" in parsed and parsed["appLanguage"] in ("TR", "EN"):
            patch["appLanguage"] = parsed["appLanguage"]
        self.log("Android/OpenDPI JSON yapılandırması içe aktarıldı.")
        return self.update_settings(patch)

    def _probe_ping_once(self) -> Optional[int]:
        for host in ("1.1.1.1", "8.8.8.8"):
            t0 = time.perf_counter()
            try:
                s = socket.create_connection((host, 443), timeout=1.5)
                ms = max(1, int((time.perf_counter() - t0) * 1000))
                s.close()
                with self.lock:
                    self.live_ping_ms = ms
                    self.ping_history.append(ms)
                self._notify_tray()
                return ms
            except Exception:
                continue
        return None

    def _background_monitor_loop(self) -> None:
        tick = 0
        while not self._stop_event.is_set():
            tick += 1
            try:
                # 1. Watchdog: auto-recover if ciadpi unexpectedly died
                with self.lock:
                    unexpected_exit = self.proc is not None and self.proc.poll() is not None
                if unexpected_exit:
                    if self._watchdog_restarts < 2:
                        self._watchdog_restarts += 1
                        self.log(f"Motor beklenmedik durdu, otomatik kurtarma ({self._watchdog_restarts}/2)...", "WARN")
                        self.stop()
                        self.start()
                    else:
                        self.log("Motor kurtarma limiti aşıldı.", "ERROR")
                        self.stop()

                # 2. Live ping every ~6 seconds when connected
                if self.is_running() and tick % 2 == 0:
                    self._probe_ping_once()

                # 3. Network change check: Trusted Wi-Fi Auto-Pause + Optional Smart Auto-Adapt (Wi-Fi / Hotspot / USB)
                if tick % 2 == 0:
                    ssid = get_current_wifi_ssid()
                    lan_ip = get_local_lan_ip()
                    self.current_wifi_ssid = ssid
                    net_sig = (ssid or "", lan_ip or "")
                    ssid_changed = bool(ssid and ssid.lower() != (self._last_wifi_ssid or "").lower())
                    net_changed = net_sig != self._last_net_sig and any(net_sig)
                    if ssid_changed:
                        self._last_wifi_ssid = ssid
                    if net_changed:
                        self._last_net_sig = net_sig
                        if (
                            ssid_changed
                            and self.is_running()
                            and self.settings.get("trustedWifiEnabled")
                            and self.settings.get("trustedWifiSsids")
                        ):
                            trusted = [x.lower() for x in self.settings.get("trustedWifiSsids", [])]
                            if ssid and ssid.lower() in trusted:
                                self.log(f"Güvenilir Wi-Fi algılandı ({ssid}) → OpenDPI otomatik duraklatılıyor.")
                                self.stop()
                                continue
                        if self.is_running() and self.settings.get("autoAdaptNetwork"):
                            label = ssid or lan_ip or "Yeni Ağ"
                            threading.Thread(target=self._auto_adapt_for_network, args=(label,), daemon=True).start()

                # 4. App-Triggered Auto-Start & 8s Auto-Stop
                if self.settings.get("appTriggerEnabled"):
                    targets = [t.strip().lower() for t in self.settings.get("appTriggerProcesses", []) if t.strip()]
                    if targets:
                        blob = get_running_processes_blob()
                        matched = next((t for t in targets if t in blob), None)
                        if matched:
                            self._left_trigger_since = 0.0
                            if not self.is_running():
                                self.start(triggered_by=matched)
                        elif (
                            self.is_running()
                            and self._started_by_trigger
                            and self.settings.get("appTriggerAutoStop")
                        ):
                            now = time.time()
                            if self._left_trigger_since == 0.0:
                                self._left_trigger_since = now
                            elif now - self._left_trigger_since >= 8.0:
                                self.log("Akıllı Tetikleyici: Seçili uygulamalar kapandı → OpenDPI durduruluyor.")
                                self.stop()
            except Exception:
                pass
            if tick % 20 == 0:
                trim_memory()
            self._stop_event.wait(3.0)

    def _notify_tray(self) -> None:
        cb = self._on_state_change
        if cb:
            try:
                cb()
            except Exception:
                pass

    def get_tray_summary(self) -> tuple[bool, Optional[int], str]:
        with self.lock:
            prof = self._get_profile(self.settings["selectedProfileId"])
            return (self.is_running(), self.live_ping_ms, prof["name"])

    def _probe_target(self, name: str, url: str, socks_port: Optional[int]) -> dict[str, Any]:
        """Measures true warm 1-RTT HTTP/2 latency via curl (2 sequential requests on 1 keep-alive connection)."""
        if shutil.which("curl"):
            cmd = [
                "curl",
                "-sS",
                "-I",
                "--max-time",
                "6",
                "-w",
                "OPENDPI_PROBE %{http_code} %{time_starttransfer}\n",
            ]
            if socks_port:
                # --socks5-hostname forces ciadpi to resolve via our local encrypted DoH!
                cmd.extend(["--socks5-hostname", f"127.0.0.1:{socks_port}"])
            # Each URL needs its own -o devnull in curl; 2nd request reuses keep-alive TCP+TLS -> true 1-RTT ping!
            cmd.extend(["-o", os.devnull, url, "-o", os.devnull, url])
            try:
                res = subprocess.run(cmd, text=True, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, timeout=10)
                valid = []
                for line in res.stdout.splitlines():
                    if not line.startswith("OPENDPI_PROBE "):
                        continue
                    parts = line.split()
                    if len(parts) == 3:
                        try:
                            code = int(parts[1])
                            ms = max(1, int(float(parts[2]) * 1000))
                            if 200 <= code < 500:
                                valid.append((code, ms))
                        except ValueError:
                            continue
                if valid:
                    best_code, _ = valid[-1]
                    min_ms = min(m for _, m in valid)
                    return {"name": name, "reachable": True, "latencyMs": min_ms, "httpCode": best_code}
            except Exception:
                pass
        return {"name": name, "reachable": False, "latencyMs": 0, "httpCode": 0}

    def run_diagnostics(self, custom_site: str = "") -> list[dict[str, Any]]:
        targets = [
            ("Discord", "https://discord.com/api/v10/gateway"),
            ("Roblox", "https://www.roblox.com/"),
            ("Instagram", "https://www.instagram.com/"),
            ("YouTube", "https://www.youtube.com/generate_204"),
            ("Cloudflare", "https://1.1.1.1/cdn-cgi/trace"),
        ]
        cs = custom_site.strip()
        if cs:
            url = cs if cs.startswith(("http://", "https://")) else f"https://{cs}/"
            label = cs.replace("https://", "").replace("http://", "").split("/")[0]
            targets.append((label, url))

        port = self.active_socks_port if self.is_running() else None
        with ThreadPoolExecutor(max_workers=len(targets)) as ex:
            return list(ex.map(lambda t: self._probe_target(t[0], t[1], port), targets))

    def run_before_after(self) -> list[dict[str, Any]]:
        targets = [
            ("Discord", "https://discord.com/api/v10/gateway"),
            ("Roblox", "https://www.roblox.com/"),
            ("YouTube", "https://www.youtube.com/generate_204"),
            ("Wikipedia", "https://en.wikipedia.org/"),
            ("Cloudflare", "https://1.1.1.1/cdn-cgi/trace"),
        ]
        # 1. Direct (no proxy)
        with ThreadPoolExecutor(max_workers=len(targets)) as ex:
            direct = list(ex.map(lambda t: self._probe_target(t[0], t[1], None), targets))

        # 2. Via OpenDPI (existing or temporary ciadpi + DoH)
        temp_proc = None
        temp_doh = None
        socks_port = self.active_socks_port if self.is_running() else None
        try:
            if not socks_port:
                binary = find_ciadpi_binary()
                if binary:
                    doh_url = resolve_effective_doh_url(
                        self.settings.get("dnsProviderId", "cloudflare"),
                        self.settings.get("customDohUrl", ""),
                    )
                    temp_doh = LocalDohServer(doh_url=doh_url)
                    dp = temp_doh.start(0)
                    sp = find_free_port(0)
                    profile = self._get_profile(self.settings["selectedProfileId"])
                    raw_args = self.settings["customProfileArgs"] if profile.get("isCustom") else profile["args"]
                    cmd = self._build_ciadpi_cmd(binary, sp, raw_args, self.settings.get("excludedDomains", []))
                    env = os.environ.copy()
                    env["OPENDPI_DOH_PORT"] = str(dp)
                    creationflags = 0x08000000 if IS_WINDOWS else 0
                    temp_proc = subprocess.Popen(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, env=env, creationflags=creationflags)
                    time.sleep(0.18)
                    if temp_proc.poll() is None:
                        socks_port = sp

            if socks_port:
                with ThreadPoolExecutor(max_workers=len(targets)) as ex:
                    bypass = list(ex.map(lambda t: self._probe_target(t[0], t[1], socks_port), targets))
            else:
                bypass = [{"reachable": False, "latencyMs": 0} for _ in targets]
        finally:
            if temp_proc:
                try:
                    temp_proc.terminate()
                    temp_proc.wait(timeout=2)
                except Exception:
                    pass
            if temp_doh:
                temp_doh.stop()

        rows = []
        for idx, (name, _) in enumerate(targets):
            rows.append(
                {
                    "name": name,
                    "directReachable": direct[idx]["reachable"],
                    "directLatencyMs": direct[idx]["latencyMs"],
                    "bypassReachable": bypass[idx]["reachable"],
                    "bypassLatencyMs": bypass[idx]["latencyMs"],
                }
            )
        return rows

    def benchmark_profiles(self) -> list[dict[str, Any]]:
        binary = find_ciadpi_binary()
        if not binary:
            return []
        targets = [
            ("Discord", "https://discord.com/api/v10/gateway"),
            ("Roblox", "https://www.roblox.com/"),
            ("Cloudflare", "https://1.1.1.1/cdn-cgi/trace"),
        ]
        doh_url = resolve_effective_doh_url(
            self.settings.get("dnsProviderId", "cloudflare"),
            self.settings.get("customDohUrl", ""),
        )
        temp_doh = LocalDohServer(doh_url=doh_url)
        dp = temp_doh.start(0)
        results = []
        try:
            for p in PROFILES:
                if p.get("isCustom"):
                    continue
                sp = find_free_port(0)
                cmd = self._build_ciadpi_cmd(binary, sp, p["args"], self.settings.get("excludedDomains", []))
                env = os.environ.copy()
                env["OPENDPI_DOH_PORT"] = str(dp)
                creationflags = 0x08000000 if IS_WINDOWS else 0
                proc = subprocess.Popen(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, env=env, creationflags=creationflags)
                time.sleep(0.15)
                try:
                    if proc.poll() is None:
                        with ThreadPoolExecutor(max_workers=len(targets)) as ex:
                            probes = list(ex.map(lambda t: self._probe_target(t[0], t[1], sp), targets))
                        passed = [x["latencyMs"] for x in probes if x["reachable"]]
                        avg = int(sum(passed) / len(passed)) if passed else 0
                        results.append(
                            {
                                "profileId": p["id"],
                                "profileName": p["name"],
                                "passedCount": len(passed),
                                "totalCount": len(targets),
                                "averageLatencyMs": avg,
                            }
                        )
                finally:
                    try:
                        proc.terminate()
                        proc.wait(timeout=2)
                    except Exception:
                        pass
        finally:
            temp_doh.stop()

        results.sort(key=lambda x: (-x["passedCount"], x["averageLatencyMs"] or 999999))
        return results

    def _auto_adapt_for_network(self, label: str) -> None:
        """Instantly refreshes DoH/sockets on Wi-Fi/Hotspot change and auto-switches profile if blocked."""
        try:
            if not self.is_running():
                return
            self.log(f"Ağ değişimi algılandı ({label}) → bağlantılar otomatik yenileniyor...")
            if self.doh_server:
                self.doh_server.refresh_connections()
            self._probe_ping_once()
            port = self.active_socks_port
            if port <= 0:
                return
            probe = self._probe_target("Discord", "https://discord.com/api/v10/gateway", port)
            if probe["reachable"]:
                self.log(f"Yeni ağ ({label}) hazır — mevcut profil doğrulandı ({probe['latencyMs']} ms).")
                return
            self.log(f"Yeni ağda ({label}) mevcut profil engellendi, en hızlı profil seçiliyor...", "WARN")
            ranked = self.benchmark_profiles()
            best = next((r for r in ranked if r["passedCount"] > 0), None)
            if best and best["profileId"] != self.settings.get("selectedProfileId"):
                self.log(
                    f"Akıllı Ağ Adaptasyonu: '{best['profileName']}' uygulandı ({best['passedCount']}/{best['totalCount']}, {best['averageLatencyMs']} ms)."
                )
                self.update_settings({"selectedProfileId": best["profileId"]})
        except Exception:
            pass

    def run_jitter_test(self, samples: int = 8) -> dict[str, Any]:
        """Measures Direct ISP vs OpenDPI latency, jitter (RFC 3550 mean |Δ|) & packet loss."""
        def measure_tcp(host: str, port: int, count: int) -> dict[str, Any]:
            rtts: list[int] = []
            lost = 0
            for _ in range(count):
                t0 = time.perf_counter()
                try:
                    s = socket.create_connection((host, port), timeout=1.5)
                    rtts.append(max(1, int((time.perf_counter() - t0) * 1000)))
                    s.close()
                except Exception:
                    lost += 1
                time.sleep(0.06)
            return self._summarize_rtts(rtts, lost, count)

        def measure_socks(url: str, socks_port: int, count: int) -> dict[str, Any]:
            rtts: list[int] = []
            lost = 0
            if shutil.which("curl"):
                cmd = [
                    "curl", "-sS", "-I", "--max-time", "4",
                    "--socks5-hostname", f"127.0.0.1:{socks_port}",
                    "-w", "OPENDPI_J %{http_code} %{time_starttransfer}\n",
                ]
                for _ in range(count):
                    cmd.extend(["-o", os.devnull, url])
                try:
                    res = subprocess.run(cmd, text=True, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, timeout=18)
                    for line in res.stdout.splitlines():
                        if not line.startswith("OPENDPI_J "):
                            continue
                        parts = line.split()
                        if len(parts) == 3 and 200 <= int(parts[1]) < 500:
                            rtts.append(max(1, int(float(parts[2]) * 1000)))
                        else:
                            lost += 1
                except Exception:
                    lost = count
            if len(rtts) + lost < count:
                lost = count - len(rtts)
            # Drop first cold TLS handshake if we have >=3 samples so jitter reflects true steady-state RTT
            steady = rtts[1:] if len(rtts) >= 3 else rtts
            return self._summarize_rtts(steady, lost, count)

        direct_isp = measure_tcp("1.1.1.1", 443, samples)
        opendpi_stats = (
            measure_socks("https://discord.com/api/v10/gateway", self.active_socks_port, samples)
            if self.is_running() and self.active_socks_port > 0
            else None
        )

        # Plain-Turkish root-cause verdict
        if direct_isp["lossPercent"] >= 20 or direct_isp["jitterMs"] >= 35:
            verdict = "İSS hattında dalgalanma / paket kaybı var (OpenDPI kaynaklı değil)."
            status = "WARN"
        elif opendpi_stats is None:
            verdict = f"Direkt İSS hattı stabil ({direct_isp['avgMs']} ms, ±{direct_isp['jitterMs']} ms jitter)."
            status = "OK"
        elif opendpi_stats["lossPercent"] >= 25:
            verdict = "OpenDPI bağlantısında kayıp var — Profil değiştirmeyi veya Tazele butonunu deneyin."
            status = "ERROR"
        elif opendpi_stats["jitterMs"] <= 20 and opendpi_stats["lossPercent"] == 0:
            verdict = f"Mükemmel (Oyun İçin İdeal) — Discord {opendpi_stats['avgMs']} ms, ±{opendpi_stats['jitterMs']} ms jitter, %0 kayıp."
            status = "OK"
        else:
            verdict = f"İyi — Discord {opendpi_stats['avgMs']} ms, ±{opendpi_stats['jitterMs']} ms jitter, %{opendpi_stats['lossPercent']} kayıp."
            status = "OK"

        return {
            "directIsp": direct_isp,
            "openDpiDiscord": opendpi_stats,
            "verdict": verdict,
            "status": status,
        }

    @staticmethod
    def _summarize_rtts(rtts: list[int], lost: int, total: int) -> dict[str, Any]:
        if not rtts:
            return {"minMs": 0, "avgMs": 0, "maxMs": 0, "jitterMs": 0, "lossPercent": 100}
        diffs = [abs(rtts[i] - rtts[i - 1]) for i in range(1, len(rtts))]
        jitter = int(round(sum(diffs) / len(diffs))) if diffs else 0
        loss_pct = int(round((lost / max(1, total)) * 100))
        return {
            "minMs": min(rtts),
            "avgMs": int(round(sum(rtts) / len(rtts))),
            "maxMs": max(rtts),
            "jitterMs": jitter,
            "lossPercent": min(100, max(0, loss_pct)),
        }

    def get_state(self) -> dict[str, Any]:
        with self.lock:
            running = self.is_running()
            uptime = int(time.time() - self.connected_since) if (running and self.connected_since) else 0
            return {
                "version": "1.0.0",
                "platform": platform.system(),
                "connected": running,
                "uptimeSec": uptime,
                "activeSocksPort": self.active_socks_port,
                "activeHttpPort": self.active_http_port,
                "activeDohPort": self.active_doh_port,
                "blockedAdsCount": self.blocked_ads_count,
                "livePingMs": self.live_ping_ms,
                "pingHistory": list(self.ping_history),
                "currentWifiSsid": self.current_wifi_ssid,
                "lanIp": get_local_lan_ip(),
                "systemProxyActive": self.proxy_mgr.is_applied,
                "settings": dict(self.settings),
                "profiles": PROFILES,
                "dnsProviders": DNS_PROVIDERS,
                "logs": list(self.logs),
                "dnsQueries": list(self.dns_queries),
            }


ENGINE = OpenDpiDesktopEngine()


class DesktopHandler(BaseHTTPRequestHandler):
    def log_message(self, fmt: str, *args: Any) -> None:
        return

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
        if self.path in ("/", "/index.html"):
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
        if self.path == "/manifest.json":
            self._send_json(
                {
                    "name": "OpenDPI",
                    "short_name": "OpenDPI",
                    "start_url": "/",
                    "display": "standalone",
                    "background_color": "#000000",
                    "theme_color": "#000000",
                    "icons": [
                        {"src": "/icon.png", "sizes": "192x192", "type": "image/png"},
                        {"src": "/icon.png", "sizes": "512x512", "type": "image/png"},
                    ],
                }
            )
            return
        if self.path == "/api/state":
            self._send_json(ENGINE.get_state())
            return
        if self.path == "/api/export":
            self._send_json({"json": ENGINE.export_android_json(compact=False)})
            return
        if self.path == "/api/qr":
            compact = ENGINE.export_android_json(compact=True)
            self._send_json({"json": compact, "svg": generate_qr_svg(compact)})
            return
        self.send_error(HTTPStatus.NOT_FOUND)

    def do_POST(self) -> None:
        try:
            if self.path == "/api/start":
                self._send_json(ENGINE.start())
            elif self.path == "/api/stop":
                self._send_json(ENGINE.stop())
            elif self.path == "/api/refresh":
                self._send_json(ENGINE.refresh())
            elif self.path == "/api/scenario":
                body = self._read_json()
                self._send_json(ENGINE.apply_scenario(str(body.get("mode", "STANDARD"))))
            elif self.path == "/api/settings":
                self._send_json(ENGINE.update_settings(self._read_json()))
            elif self.path == "/api/diagnostics":
                body = self._read_json()
                self._send_json({"results": ENGINE.run_diagnostics(str(body.get("customSite", "")))})
            elif self.path == "/api/compare":
                self._send_json({"results": ENGINE.run_before_after()})
            elif self.path == "/api/jitter":
                self._send_json(ENGINE.run_jitter_test())
            elif self.path == "/api/benchmark-profiles":
                self._send_json({"results": ENGINE.benchmark_profiles()})
            elif self.path == "/api/benchmark-dns":
                self._send_json({"results": benchmark_dns_providers(ENGINE.settings.get("customDohUrl", ""))})
            elif self.path == "/api/block-domain":
                self._send_json(ENGINE.mutate_domain_list("customBlockedDomains", str(self._read_json().get("domain", "")), True))
            elif self.path == "/api/unblock-domain":
                self._send_json(ENGINE.mutate_domain_list("customBlockedDomains", str(self._read_json().get("domain", "")), False))
            elif self.path == "/api/exclude-domain":
                self._send_json(ENGINE.mutate_domain_list("excludedDomains", str(self._read_json().get("domain", "")), True))
            elif self.path == "/api/unexclude-domain":
                self._send_json(ENGINE.mutate_domain_list("excludedDomains", str(self._read_json().get("domain", "")), False))
            elif self.path == "/api/trusted-wifi/add":
                self._send_json(ENGINE.mutate_trusted_wifi(str(self._read_json().get("ssid", "")), True))
            elif self.path == "/api/trusted-wifi/remove":
                self._send_json(ENGINE.mutate_trusted_wifi(str(self._read_json().get("ssid", "")), False))
            elif self.path == "/api/trusted-wifi/add-current":
                ssid = get_current_wifi_ssid()
                ENGINE.current_wifi_ssid = ssid
                if ssid:
                    self._send_json(ENGINE.mutate_trusted_wifi(ssid, True))
                else:
                    self._send_json({"error": "Bağlı Wi-Fi adı okunamadı.", **ENGINE.get_state()})
            elif self.path == "/api/import":
                self._send_json(ENGINE.import_android_json(str(self._read_json().get("json", ""))))
            elif self.path == "/api/clear-logs":
                ENGINE.logs.clear()
                self._send_json(ENGINE.get_state())
            elif self.path == "/api/clear-dns":
                ENGINE.dns_queries.clear()
                self._send_json(ENGINE.get_state())
            elif self.path == "/api/open-ui":
                self._send_json({"ok": True})
                threading.Thread(
                    target=lambda: open_app_window(f"http://127.0.0.1:{self.server.server_port}"),
                    daemon=True,
                ).start()
            elif self.path == "/api/quit":
                self._send_json({"ok": True})
                threading.Thread(target=_request_app_quit, daemon=True).start()
            else:
                self.send_error(HTTPStatus.NOT_FOUND)
        except Exception as e:
            self._send_json({"error": str(e)}, status=400)


def trim_memory() -> None:
    """Returns freed heap pages back to Linux/Windows OS to keep background RAM minimal."""
    try:
        gc.collect()
        if IS_LINUX:
            ctypes.CDLL("libc.so.6").malloc_trim(0)
        elif IS_WINDOWS:
            ctypes.windll.kernel32.SetProcessWorkingSetSize(-1, -1, -1)
    except Exception:
        pass


def _is_instance_running(port: int) -> bool:
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=0.35):
            return True
    except OSError:
        return False


_ACTIVE_SERVER: Optional[ThreadingHTTPServer] = None
_ACTIVE_TRAY: Any = None
_ACTIVE_UI_PROC: Optional[subprocess.Popen[Any]] = None


def _request_app_quit() -> None:
    global _ACTIVE_UI_PROC
    if _ACTIVE_UI_PROC is not None and _ACTIVE_UI_PROC.poll() is None:
        try:
            _ACTIVE_UI_PROC.terminate()
        except Exception:
            pass
    if _ACTIVE_TRAY is not None:
        try:
            _ACTIVE_TRAY.stop()
        except Exception:
            pass
    ENGINE.shutdown()
    if _ACTIVE_SERVER is not None:
        try:
            _ACTIVE_SERVER.shutdown()
        except Exception:
            pass


def open_app_window(url: str) -> None:
    global _ACTIVE_UI_PROC
    if IS_LINUX:
        ensure_linux_desktop_entry(BASE_DIR)

    # 1. Prefer native standalone window (GTK3 + WebKit2 on Linux, pywebview/WebView2 on Windows) — ZERO Chrome!
    ui_script = BASE_DIR / "ui_window.py"
    if ui_script.is_file():
        if _ACTIVE_UI_PROC is not None and _ACTIVE_UI_PROC.poll() is None:
            # Already open; restart cleanly to focus/bring to front
            try:
                _ACTIVE_UI_PROC.terminate()
                _ACTIVE_UI_PROC.wait(timeout=1.5)
            except Exception:
                pass
        can_native = False
        if IS_LINUX:
            try:
                import importlib.util

                can_native = importlib.util.find_spec("gi") is not None
            except Exception:
                can_native = False
        elif IS_WINDOWS:
            try:
                import importlib.util

                can_native = importlib.util.find_spec("webview") is not None
            except Exception:
                can_native = False

        if can_native:
            creationflags = 0x08000000 if IS_WINDOWS else 0
            p = subprocess.Popen(
                [sys.executable, "-O", str(ui_script), url],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                creationflags=creationflags,
            )
            time.sleep(0.25)
            if p.poll() is None:
                _ACTIVE_UI_PROC = p
                return

    # 2. Fallback (e.g. Windows without pywebview): dedicated Edge/Chrome standalone app window
    profile_dir = CONFIG_DIR / "ui-profile"
    profile_dir.mkdir(parents=True, exist_ok=True)
    common_flags = [
        f"--app={url}",
        f"--user-data-dir={profile_dir}",
        "--window-size=470,790",
        "--no-first-run",
        "--no-default-browser-check",
        "--disable-extensions",
        "--disable-sync",
        "--disable-background-networking",
    ]
    if IS_WINDOWS:
        win_paths = [
            Path(os.environ.get("PROGRAMFILES(X86)", "")) / "Microsoft/Edge/Application/msedge.exe",
            Path(os.environ.get("PROGRAMFILES", "")) / "Microsoft/Edge/Application/msedge.exe",
            Path(os.environ.get("PROGRAMFILES", "")) / "Google/Chrome/Application/chrome.exe",
            Path(os.environ.get("LOCALAPPDATA", "")) / "Google/Chrome/Application/chrome.exe",
            Path(os.environ.get("LOCALAPPDATA", "")) / "BraveSoftware/Brave-Browser/Application/brave.exe",
        ]
        for wp in win_paths:
            if wp.is_file():
                subprocess.Popen(
                    [str(wp), *common_flags],
                    stdout=subprocess.DEVNULL,
                    stderr=subprocess.DEVNULL,
                )
                return

    for b in ("chromium", "chromium-browser", "google-chrome", "brave-browser", "microsoft-edge"):
        exe = shutil.which(b)
        if exe:
            subprocess.Popen(
                [exe, *common_flags, "--class=OpenDPI", "--name=OpenDPI"],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
            )
            return
    import webbrowser

    webbrowser.open(url)


def main() -> None:
    global _ACTIVE_SERVER, _ACTIVE_TRAY
    headless = "--headless" in sys.argv
    start_in_tray = "--tray" in sys.argv
    no_tray = "--no-tray" in sys.argv or headless
    port = 18080
    for arg in sys.argv[1:]:
        if arg.startswith("--port="):
            port = int(arg.split("=", 1)[1])

    url = f"http://127.0.0.1:{port}"

    # Single-instance check: if already running in background tray, ask it to open/focus UI!
    if _is_instance_running(port):
        if not headless and not start_in_tray:
            try:
                import urllib.request

                req = urllib.request.Request(f"{url}/api/open-ui", data=b"{}", method="POST")
                urllib.request.urlopen(req, timeout=1.5).read()
            except Exception:
                open_app_window(url)
        return

    server = ThreadingHTTPServer(("127.0.0.1", port), DesktopHandler)
    _ACTIVE_SERVER = server
    print(f"OpenDPI Desktop v1.0.0 running at {url}")

    def handle_sig(_sig: int, _frame: Any) -> None:
        threading.Thread(target=_request_app_quit, daemon=True).start()

    signal.signal(signal.SIGINT, handle_sig)
    signal.signal(signal.SIGTERM, handle_sig)

    if not no_tray:
        try:
            from tray_icon import TrayCallbacks, create_system_tray

            def toggle_from_tray() -> None:
                if ENGINE.is_running():
                    ENGINE.stop()
                else:
                    ENGINE.start()

            tray = create_system_tray(
                ASSETS_DIR,
                TrayCallbacks(
                    on_open_ui=lambda: open_app_window(url),
                    on_toggle=toggle_from_tray,
                    on_scenario=lambda m: ENGINE.apply_scenario(m),
                    on_quit=_request_app_quit,
                    get_status=ENGINE.get_tray_summary,
                ),
            )
            if tray is not None:
                _ACTIVE_TRAY = tray
                ENGINE._on_state_change = tray.notify_update
                ENGINE.log("Sistem tepsisi (tray) aktif — pencereyi kapatsanız da arka planda çalışır.")
        except Exception:
            pass

    trim_memory()

    if start_in_tray:
        threading.Timer(0.3, ENGINE.start).start()
    elif not headless:
        threading.Timer(0.2, lambda: open_app_window(url)).start()

    try:
        server.serve_forever()
    finally:
        if _ACTIVE_TRAY is not None:
            try:
                _ACTIVE_TRAY.stop()
            except Exception:
                pass
        ENGINE.shutdown()


if __name__ == "__main__":
    main()
