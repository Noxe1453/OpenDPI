"""
Cross-platform Linux & Windows OS Integration for OpenDPI Desktop:
- System Proxy (GNOME gsettings, KDE kwriteconfig5/6, Windows WinINet Registry + live refresh)
- Wi-Fi SSID detection (Linux nmcli/iwgetid, Windows netsh wlan) for Trusted Wi-Fi Auto-Pause
- OS Boot Auto-Start (Linux XDG autostart .desktop, Windows HKCU Run registry)
- Running process detection (Linux ps, Windows tasklist) for App-Triggered Auto-Start
- Offline QR Code SVG renderer (Android <-> PC config sync)
"""

from __future__ import annotations

import os
import platform
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Callable, Optional

IS_WINDOWS = platform.system() == "Windows"
IS_LINUX = platform.system() == "Linux"


class SystemProxyManager:
    """Safely applies & restores OS proxy settings on Linux (GNOME/KDE) and Windows (WinINet)."""

    def __init__(self) -> None:
        self._applied = False
        self._prev_gnome_mode: Optional[str] = None
        self._prev_kde_type: Optional[str] = None
        self._prev_win_enable: Optional[int] = None
        self._prev_win_server: Optional[str] = None

    @property
    def is_applied(self) -> bool:
        return self._applied

    def enable(self, host: str, socks_port: int, http_port: int, log_fn: Callable[[str, str], None]) -> None:
        if self._applied:
            return
        if IS_LINUX:
            applied_any = False
            if shutil.which("gsettings"):
                try:
                    cur = subprocess.check_output(
                        ["gsettings", "get", "org.gnome.system.proxy", "mode"],
                        text=True,
                        stderr=subprocess.DEVNULL,
                    ).strip().strip("'")
                    self._prev_gnome_mode = cur
                    cmds = [
                        ["gsettings", "set", "org.gnome.system.proxy", "use-same-proxy", "false"],
                        ["gsettings", "set", "org.gnome.system.proxy.socks", "host", host],
                        ["gsettings", "set", "org.gnome.system.proxy.socks", "port", str(socks_port)],
                        ["gsettings", "set", "org.gnome.system.proxy.http", "enabled", "true"],
                        ["gsettings", "set", "org.gnome.system.proxy.http", "host", host],
                        ["gsettings", "set", "org.gnome.system.proxy.http", "port", str(http_port)],
                        ["gsettings", "set", "org.gnome.system.proxy.https", "host", host],
                        ["gsettings", "set", "org.gnome.system.proxy.https", "port", str(http_port)],
                        ["gsettings", "set", "org.gnome.system.proxy", "ignore-hosts", "['localhost', '127.0.0.0/8', '::1']"],
                        ["gsettings", "set", "org.gnome.system.proxy", "mode", "manual"],
                    ]
                    for c in cmds:
                        subprocess.run(c, check=False, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
                    applied_any = True
                except Exception as e:
                    log_fn(f"GNOME proxy ayarlanamadı: {e}", "WARN")

            kwrite = shutil.which("kwriteconfig6") or shutil.which("kwriteconfig5")
            kread = shutil.which("kreadconfig6") or shutil.which("kreadconfig5")
            if kwrite and kread:
                try:
                    self._prev_kde_type = subprocess.check_output(
                        [kread, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ProxyType"],
                        text=True,
                        stderr=subprocess.DEVNULL,
                    ).strip() or "0"
                    subprocess.run([kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ProxyType", "1"], check=False)
                    subprocess.run([kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "socksProxy", f"socks://{host} {socks_port}"], check=False)
                    subprocess.run([kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "httpProxy", f"http://{host} {http_port}"], check=False)
                    subprocess.run([kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "httpsProxy", f"http://{host} {http_port}"], check=False)
                    applied_any = True
                except Exception:
                    pass

            if applied_any:
                self._applied = True
                log_fn(f"Linux Sistem Proxy aktif edildi (HTTP :{http_port}, SOCKS5 :{socks_port})", "INFO")
        elif IS_WINDOWS:
            try:
                import ctypes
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
                winreg.SetValueEx(
                    key,
                    "ProxyServer",
                    0,
                    winreg.REG_SZ,
                    f"http={host}:{http_port};https={host}:{http_port};socks={host}:{socks_port}",
                )
                winreg.SetValueEx(key, "ProxyOverride", 0, winreg.REG_SZ, "localhost;127.*;<local>")
                winreg.CloseKey(key)

                # Notify WinINet so Chrome/Edge/Discord/Roblox apply proxy immediately
                internet_set_option = ctypes.windll.wininet.InternetSetOptionW
                internet_set_option(0, 39, 0, 0)  # INTERNET_OPTION_SETTINGS_CHANGED
                internet_set_option(0, 37, 0, 0)  # INTERNET_OPTION_REFRESH

                self._applied = True
                log_fn(f"Windows Sistem Proxy aktif edildi (HTTP :{http_port}, SOCKS5 :{socks_port})", "INFO")
            except Exception as e:
                log_fn(f"Windows proxy ayarlanamadı: {e}", "WARN")

    def disable(self, log_fn: Optional[Callable[[str, str], None]] = None) -> None:
        if not self._applied:
            return
        self._applied = False
        if IS_LINUX:
            if shutil.which("gsettings"):
                mode = self._prev_gnome_mode or "none"
                subprocess.run(
                    ["gsettings", "set", "org.gnome.system.proxy", "mode", mode],
                    check=False,
                    stdout=subprocess.DEVNULL,
                    stderr=subprocess.DEVNULL,
                )
                if mode == "none":
                    subprocess.run(
                        ["gsettings", "set", "org.gnome.system.proxy.http", "enabled", "false"],
                        check=False,
                        stdout=subprocess.DEVNULL,
                        stderr=subprocess.DEVNULL,
                    )
            kwrite = shutil.which("kwriteconfig6") or shutil.which("kwriteconfig5")
            if kwrite and self._prev_kde_type is not None:
                subprocess.run(
                    [kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ProxyType", self._prev_kde_type],
                    check=False,
                )
            if log_fn:
                log_fn("Linux Sistem Proxy geri yüklendi.", "INFO")
        elif IS_WINDOWS:
            try:
                import ctypes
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
                internet_set_option = ctypes.windll.wininet.InternetSetOptionW
                internet_set_option(0, 39, 0, 0)
                internet_set_option(0, 37, 0, 0)
                if log_fn:
                    log_fn("Windows Sistem Proxy geri yüklendi.", "INFO")
            except Exception:
                pass


def get_local_lan_ip() -> Optional[str]:
    """Detects local LAN IPv4 address (zero network packets sent) for optional LAN Proxy Sharing."""
    import socket

    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("1.1.1.1", 80))
            ip = s.getsockname()[0]
            if ip and not ip.startswith("127."):
                return ip
    except Exception:
        pass
    return None


def get_current_wifi_ssid() -> Optional[str]:
    """Detects active Wi-Fi SSID on Linux (nmcli/iwgetid) and Windows (netsh)."""
    try:
        if IS_LINUX:
            if shutil.which("nmcli"):
                out = subprocess.check_output(
                    ["nmcli", "-t", "-f", "ACTIVE,SSID", "dev", "wifi"],
                    text=True,
                    stderr=subprocess.DEVNULL,
                    timeout=2,
                )
                for line in out.splitlines():
                    if line.startswith("yes:") or line.startswith("evet:"):
                        ssid = line.split(":", 1)[1].strip()
                        if ssid:
                            return ssid
            if shutil.which("iwgetid"):
                ssid = subprocess.check_output(
                    ["iwgetid", "-r"], text=True, stderr=subprocess.DEVNULL, timeout=2
                ).strip()
                if ssid:
                    return ssid
        elif IS_WINDOWS:
            out = subprocess.check_output(
                ["netsh", "wlan", "show", "interfaces"],
                text=True,
                stderr=subprocess.DEVNULL,
                timeout=2,
                creationflags=0x08000000,
            )
            for line in out.splitlines():
                if "SSID" in line and "BSSID" not in line and ":" in line:
                    ssid = line.split(":", 1)[1].strip()
                    if ssid:
                        return ssid
    except Exception:
        pass
    return None


def get_running_processes_blob() -> str:
    try:
        if IS_WINDOWS:
            return subprocess.check_output(
                ["tasklist", "/FO", "CSV", "/NH"],
                text=True,
                stderr=subprocess.DEVNULL,
                timeout=2,
                creationflags=0x08000000,
            ).lower()
        return subprocess.check_output(
            ["ps", "-eo", "comm="], text=True, stderr=subprocess.DEVNULL, timeout=2
        ).lower()
    except Exception:
        return ""


def ensure_linux_desktop_entry(base_dir: Path) -> None:
    """Ensures ~/.local/share/applications/opendpi-desktop.desktop and XDG hicolor icon exist."""
    if not IS_LINUX:
        return
    try:
        icon_src = base_dir / "assets" / "opendpi_icon.png"
        if icon_src.is_file():
            for size in ("48x48", "192x192"):
                dst = Path.home() / ".local" / "share" / "icons" / "hicolor" / size / "apps" / "opendpi.png"
                if not dst.exists():
                    dst.parent.mkdir(parents=True, exist_ok=True)
                    shutil.copy2(icon_src, dst)

        apps_dir = Path.home() / ".local" / "share" / "applications"
        apps_dir.mkdir(parents=True, exist_ok=True)
        entry = apps_dir / "opendpi-desktop.desktop"
        content = (
            "[Desktop Entry]\n"
            "Type=Application\n"
            "Name=OpenDPI\n"
            "GenericName=DPI Bypass\n"
            "Comment=AMOLED Local DPI Bypass (Zero Speed Loss)\n"
            f"Exec={base_dir / 'run.sh'}\n"
            f"Icon={icon_src}\n"
            "Terminal=false\n"
            "Categories=Network;Utility;\n"
            "StartupNotify=true\n"
            "StartupWMClass=OpenDPI\n"
        )
        if not entry.exists() or entry.read_text(encoding="utf-8", errors="ignore") != content:
            entry.write_text(content, encoding="utf-8")
            entry.chmod(0o755)
    except Exception:
        pass


def set_os_autostart(enabled: bool, base_dir: Path) -> bool:
    """Enables or disables OpenDPI Desktop auto-start on login (Linux XDG / Windows Registry)."""
    try:
        if IS_LINUX:
            autostart_dir = Path.home() / ".config" / "autostart"
            entry = autostart_dir / "opendpi-desktop.desktop"
            if enabled:
                autostart_dir.mkdir(parents=True, exist_ok=True)
                entry.write_text(
                    "[Desktop Entry]\n"
                    "Type=Application\n"
                    "Name=OpenDPI Desktop\n"
                    f"Exec={base_dir / 'run.sh'} --tray\n"
                    f"Icon={base_dir / 'assets' / 'opendpi_icon.png'}\n"
                    "Terminal=false\n"
                    "X-GNOME-Autostart-enabled=true\n",
                    encoding="utf-8",
                )
            elif entry.exists():
                entry.unlink()
            return True
        elif IS_WINDOWS:
            import winreg  # type: ignore

            key = winreg.OpenKey(
                winreg.HKEY_CURRENT_USER,
                r"Software\Microsoft\Windows\CurrentVersion\Run",
                0,
                winreg.KEY_WRITE,
            )
            if enabled:
                if getattr(sys, "frozen", False):
                    cmd = f'"{sys.executable}" --tray'
                else:
                    pyw = shutil.which("pythonw") or sys.executable
                    cmd = f'"{pyw}" -O "{base_dir / "opendpi_desktop.py"}" --tray'
                winreg.SetValueEx(key, "OpenDPI", 0, winreg.REG_SZ, cmd)
            else:
                try:
                    winreg.DeleteValue(key, "OpenDPI")
                except FileNotFoundError:
                    pass
            winreg.CloseKey(key)
            return True
    except Exception:
        return False
    return False


def generate_qr_svg(payload: str) -> Optional[str]:
    """Generates a crisp inline SVG QR code for Android <-> PC config sharing."""
    try:
        import qrcode  # type: ignore

        qr = qrcode.QRCode(
            version=None,
            error_correction=qrcode.constants.ERROR_CORRECT_L,
            box_size=1,
            border=2,
        )
        qr.add_data(payload)
        qr.make(fit=True)
        matrix = qr.get_matrix()
        n = len(matrix)
        cmds = []
        for y, row in enumerate(matrix):
            for x, cell in enumerate(row):
                if cell:
                    cmds.append(f"M{x} {y}h1v1h-1z")
        return (
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {n} {n}" '
            f'shape-rendering="crispEdges" style="width:210px;height:210px;display:block;background:#fff;border-radius:12px;">'
            f'<rect width="{n}" height="{n}" fill="#fff"/>'
            f'<path fill="#000" d="{"".join(cmds)}"/>'
            "</svg>"
        )
    except Exception:
        return None
