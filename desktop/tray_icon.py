"""
Ultra-low-RAM Cross-Platform System Tray for OpenDPI Desktop (Linux & Windows).
- Linux: Pure Gio GDBus StatusNotifierItem (org.kde.StatusNotifierItem + com.canonical.dbusmenu)
         -> ZERO GTK / Cairo / Pango loaded! Saves ~21 MB RAM and works on Cinnamon, KDE,
            GNOME (AppIndicator), XFCE, Waybar/Hyprland (both X11 & Wayland).
- Windows: Pure ctypes Win32 Shell_NotifyIconW + native popup menu (0 pip packages, < 1 MB RAM).
"""

from __future__ import annotations

import os
import platform
import threading
from pathlib import Path
from typing import Callable, Optional

IS_WINDOWS = platform.system() == "Windows"
IS_LINUX = platform.system() == "Linux"

# ─────────────────────────────────────────────────────────────────────────────
# D-Bus Introspection XML for Linux StatusNotifierItem + Canonical DBusMenu
# ─────────────────────────────────────────────────────────────────────────────

_SNI_XML = """
<node>
  <interface name="org.kde.StatusNotifierItem">
    <property name="Category" type="s" access="read"/>
    <property name="Id" type="s" access="read"/>
    <property name="Title" type="s" access="read"/>
    <property name="Status" type="s" access="read"/>
    <property name="WindowId" type="i" access="read"/>
    <property name="IconName" type="s" access="read"/>
    <property name="IconThemePath" type="s" access="read"/>
    <property name="IconPixmap" type="a(iiay)" access="read"/>
    <property name="OverlayIconName" type="s" access="read"/>
    <property name="AttentionIconName" type="s" access="read"/>
    <property name="ItemIsMenu" type="b" access="read"/>
    <property name="Menu" type="o" access="read"/>
    <property name="ToolTip" type="(sa(iiay)ss)" access="read"/>
    <method name="Activate">
      <arg name="x" type="i" direction="in"/>
      <arg name="y" type="i" direction="in"/>
    </method>
    <method name="SecondaryActivate">
      <arg name="x" type="i" direction="in"/>
      <arg name="y" type="i" direction="in"/>
    </method>
    <method name="ContextMenu">
      <arg name="x" type="i" direction="in"/>
      <arg name="y" type="i" direction="in"/>
    </method>
    <method name="Scroll">
      <arg name="delta" type="i" direction="in"/>
      <arg name="orientation" type="s" direction="in"/>
    </method>
    <signal name="NewTitle"/>
    <signal name="NewIcon"/>
    <signal name="NewStatus"><arg type="s"/></signal>
    <signal name="NewToolTip"/>
  </interface>
</node>
"""

_MENU_XML = """
<node>
  <interface name="com.canonical.dbusmenu">
    <property name="Version" type="u" access="read"/>
    <property name="TextDirection" type="s" access="read"/>
    <property name="Status" type="s" access="read"/>
    <property name="IconThemePath" type="as" access="read"/>
    <method name="GetLayout">
      <arg name="parentId" type="i" direction="in"/>
      <arg name="recursionDepth" type="i" direction="in"/>
      <arg name="propertyNames" type="as" direction="in"/>
      <arg name="revision" type="u" direction="out"/>
      <arg name="layout" type="(ia{sv}av)" direction="out"/>
    </method>
    <method name="GetGroupProperties">
      <arg name="ids" type="ai" direction="in"/>
      <arg name="propertyNames" type="as" direction="in"/>
      <arg name="properties" type="a(ia{sv})" direction="out"/>
    </method>
    <method name="GetProperty">
      <arg name="id" type="i" direction="in"/>
      <arg name="name" type="s" direction="in"/>
      <arg name="value" type="v" direction="out"/>
    </method>
    <method name="Event">
      <arg name="id" type="i" direction="in"/>
      <arg name="eventId" type="s" direction="in"/>
      <arg name="data" type="v" direction="in"/>
      <arg name="timestamp" type="u" direction="in"/>
    </method>
    <method name="EventGroup">
      <arg name="events" type="a(isvu)" direction="in"/>
      <arg name="idErrors" type="ai" direction="out"/>
    </method>
    <method name="AboutToShow">
      <arg name="id" type="i" direction="in"/>
      <arg name="needUpdate" type="b" direction="out"/>
    </method>
    <signal name="LayoutUpdated">
      <arg name="revision" type="u"/>
      <arg name="parent" type="i"/>
    </signal>
  </interface>
</node>
"""


class TrayCallbacks:
    def __init__(
        self,
        on_open_ui: Callable[[], None],
        on_toggle: Callable[[], None],
        on_scenario: Callable[[str], None],
        on_quit: Callable[[], None],
        get_status: Callable[[], tuple[bool, Optional[int], str]],
    ) -> None:
        self.on_open_ui = on_open_ui
        self.on_toggle = on_toggle
        self.on_scenario = on_scenario
        self.on_quit = on_quit
        self.get_status = get_status


# ─────────────────────────────────────────────────────────────────────────────
# Linux: Zero-GTK Gio GDBus StatusNotifierItem Tray
# ─────────────────────────────────────────────────────────────────────────────


class LinuxSniTray:
    def __init__(self, assets_dir: Path, cb: TrayCallbacks) -> None:
        self.assets_dir = assets_dir
        self.cb = cb
        self._loop = None
        self._bus = None
        self._revision = 1
        self._started = False
        self._thread: Optional[threading.Thread] = None
        self._icon_pixmap: list[tuple[int, int, bytes]] = self._build_icon_pixmap()

    def _build_icon_pixmap(self) -> list[tuple[int, int, bytes]]:
        """Reads pre-baked 4 KB 32x32 ARGB32 pixmap with ZERO Pillow/GTK RAM overhead."""
        raw_path = self.assets_dir / "opendpi_tray_32.argb"
        if raw_path.is_file():
            data = raw_path.read_bytes()
            if len(data) == 32 * 32 * 4:
                return [(32, 32, data)]
        return []

    def start(self) -> bool:
        try:
            from gi.repository import Gio, GLib  # type: ignore
        except Exception:
            return False

        self._GLib = GLib
        self._Gio = Gio
        ready = threading.Event()
        ok_holder = [False]

        def runner() -> None:
            try:
                bus = Gio.bus_get_sync(Gio.BusType.SESSION, None)
                self._bus = bus
                self._loop = GLib.MainLoop()

                sni_info = Gio.DBusNodeInfo.new_for_xml(_SNI_XML)
                menu_info = Gio.DBusNodeInfo.new_for_xml(_MENU_XML)

                bus.register_object(
                    "/StatusNotifierItem",
                    sni_info.interfaces[0],
                    self._on_sni_call,
                    self._on_sni_get_prop,
                    None,
                )
                bus.register_object(
                    "/MenuBar",
                    menu_info.interfaces[0],
                    self._on_menu_call,
                    self._on_menu_get_prop,
                    None,
                )

                bus_name = f"org.kde.StatusNotifierItem-{os.getpid()}-1"
                Gio.bus_own_name_on_connection(
                    bus,
                    bus_name,
                    Gio.BusNameOwnerFlags.NONE,
                    None,
                    None,
                )

                # Register with KDE/GNOME/XFCE watcher AND Cinnamon XApp watcher
                registered = False
                for dest in ("org.kde.StatusNotifierWatcher", "org.x.StatusNotifierWatcher"):
                    try:
                        bus.call_sync(
                            dest,
                            "/StatusNotifierWatcher",
                            dest,
                            "RegisterStatusNotifierItem",
                            GLib.Variant("(s)", (bus_name,)),
                            None,
                            Gio.DBusCallFlags.NONE,
                            1500,
                            None,
                        )
                        registered = True
                    except Exception:
                        pass

                ok_holder[0] = registered
                self._started = registered
                ready.set()
                if registered:
                    self._loop.run()
            except Exception:
                ready.set()

        self._thread = threading.Thread(target=runner, name="opendpi-linux-tray", daemon=True)
        self._thread.start()
        ready.wait(timeout=2.5)
        return ok_holder[0]

    def notify_update(self) -> None:
        if not self._started or not self._bus or not self._loop:
            return
        GLib = self._GLib

        def _emit() -> bool:
            try:
                self._revision += 1
                self._bus.emit_signal(
                    None,
                    "/MenuBar",
                    "com.canonical.dbusmenu",
                    "LayoutUpdated",
                    GLib.Variant("(ui)", (self._revision, 0)),
                )
                self._bus.emit_signal(
                    None,
                    "/StatusNotifierItem",
                    "org.kde.StatusNotifierItem",
                    "NewToolTip",
                    None,
                )
            except Exception:
                pass
            return False

        GLib.idle_add(_emit)

    def stop(self) -> None:
        if self._loop:
            try:
                self._GLib.idle_add(self._loop.quit)
            except Exception:
                pass

    def _tooltip_strings(self) -> tuple[str, str]:
        connected, ping_ms, profile_name = self.cb.get_status()
        if connected:
            ping_part = f" • {ping_ms} ms" if ping_ms else ""
            return ("OpenDPI — AKTİF", f"{profile_name}{ping_part}")
        return ("OpenDPI — KAPALI", "Tıklayarak açın veya sağ tık menüsünden başlatın")

    def _on_sni_get_prop(self, _conn, _sender, _path, _iface, prop_name):
        GLib = self._GLib
        if prop_name == "Category":
            return GLib.Variant("s", "ApplicationStatus")
        if prop_name == "Id":
            return GLib.Variant("s", "opendpi-desktop")
        if prop_name == "Title":
            return GLib.Variant("s", "OpenDPI Desktop")
        if prop_name == "Status":
            return GLib.Variant("s", "Active")
        if prop_name == "WindowId":
            return GLib.Variant("i", 0)
        if prop_name == "IconName":
            # Empty IconName forces Cinnamon/KDE/GNOME SNI panels to render our crisp IconPixmap
            # directly instead of falling back to a missing-icon warning triangle!
            return GLib.Variant("s", "" if self._icon_pixmap else "opendpi")
        if prop_name == "IconThemePath":
            return GLib.Variant("s", "" if self._icon_pixmap else str(self.assets_dir))
        if prop_name == "IconPixmap":
            return GLib.Variant("a(iiay)", self._icon_pixmap)
        if prop_name in ("OverlayIconName", "AttentionIconName"):
            return GLib.Variant("s", "")
        if prop_name == "ItemIsMenu":
            return GLib.Variant("b", False)
        if prop_name == "Menu":
            return GLib.Variant("o", "/MenuBar")
        if prop_name == "ToolTip":
            title, body = self._tooltip_strings()
            return GLib.Variant("(sa(iiay)ss)", ("", self._icon_pixmap, title, body))
        return None

    def _on_sni_call(self, _conn, _sender, _path, _iface, method, _params, invocation):
        if method == "Activate":
            threading.Thread(target=self.cb.on_open_ui, daemon=True).start()
        elif method == "SecondaryActivate":
            threading.Thread(target=self.cb.on_toggle, daemon=True).start()
        invocation.return_value(None)

    def _menu_items(self) -> list[tuple[int, dict[str, object]]]:
        connected, ping_ms, profile_name = self.cb.get_status()
        status_label = (
            f"● AKTİF{f' ({ping_ms} ms)' if ping_ms else ''} — {profile_name}"
            if connected
            else "○ Koruma Kapalı"
        )
        return [
            (1, {"label": status_label, "enabled": False}),
            (2, {"type": "separator"}),
            (3, {"label": "OpenDPI Arayüzünü Aç", "enabled": True}),
            (4, {"label": "Durdur" if connected else "Başlat", "enabled": True}),
            (5, {"type": "separator"}),
            (6, {"label": "Mod: Standart Özgür", "enabled": True}),
            (7, {"label": "Mod: Oyun (Düşük Ping)", "enabled": True}),
            (8, {"label": "Mod: Reklamsız Gizlilik", "enabled": True}),
            (9, {"type": "separator"}),
            (10, {"label": "OpenDPI'dan Çık", "enabled": True}),
        ]

    def _pack_props(self, props: dict[str, object]):
        GLib = self._GLib
        out = {}
        for k, v in props.items():
            if isinstance(v, bool):
                out[k] = GLib.Variant("b", v)
            elif isinstance(v, str):
                out[k] = GLib.Variant("s", v)
        return out

    def _on_menu_get_prop(self, _conn, _sender, _path, _iface, prop_name):
        GLib = self._GLib
        if prop_name == "Version":
            return GLib.Variant("u", 3)
        if prop_name == "TextDirection":
            return GLib.Variant("s", "ltr")
        if prop_name == "Status":
            return GLib.Variant("s", "normal")
        if prop_name == "IconThemePath":
            return GLib.Variant("as", [str(self.assets_dir)])
        return None

    def _on_menu_call(self, _conn, _sender, _path, _iface, method, params, invocation):
        GLib = self._GLib
        if method == "GetLayout":
            parent_id = params.unpack()[0]
            if parent_id == 0:
                children = [
                    GLib.Variant("(ia{sv}av)", (item_id, self._pack_props(props), []))
                    for item_id, props in self._menu_items()
                ]
                root = (0, {"children-display": GLib.Variant("s", "submenu")}, children)
            else:
                root = (parent_id, {}, [])
            invocation.return_value(GLib.Variant("(u(ia{sv}av))", (self._revision, root)))
        elif method == "GetGroupProperties":
            req_ids = set(params.unpack()[0])
            items = []
            for item_id, props in self._menu_items():
                if not req_ids or item_id in req_ids:
                    items.append((item_id, self._pack_props(props)))
            invocation.return_value(GLib.Variant("(a(ia{sv}))", (items,)))
        elif method == "GetProperty":
            item_id, prop_name = params.unpack()
            val = GLib.Variant("s", "")
            for iid, props in self._menu_items():
                if iid == item_id and prop_name in props:
                    v = props[prop_name]
                    val = GLib.Variant("b", v) if isinstance(v, bool) else GLib.Variant("s", str(v))
                    break
            invocation.return_value(GLib.Variant("(v)", (val,)))
        elif method == "AboutToShow":
            invocation.return_value(GLib.Variant("(b)", (True,)))
        elif method == "Event":
            item_id, event_id, _data, _ts = params.unpack()
            if event_id == "clicked":
                self._dispatch_menu(item_id)
            invocation.return_value(None)
        elif method == "EventGroup":
            for item_id, event_id, _data, _ts in params.unpack()[0]:
                if event_id == "clicked":
                    self._dispatch_menu(item_id)
            invocation.return_value(GLib.Variant("(ai)", ([],)))
        else:
            invocation.return_value(None)

    def _dispatch_menu(self, item_id: int) -> None:
        if item_id == 3:
            threading.Thread(target=self.cb.on_open_ui, daemon=True).start()
        elif item_id == 4:
            threading.Thread(target=self.cb.on_toggle, daemon=True).start()
        elif item_id == 6:
            threading.Thread(target=lambda: self.cb.on_scenario("STANDARD"), daemon=True).start()
        elif item_id == 7:
            threading.Thread(target=lambda: self.cb.on_scenario("GAMING"), daemon=True).start()
        elif item_id == 8:
            threading.Thread(target=lambda: self.cb.on_scenario("PRIVACY"), daemon=True).start()
        elif item_id == 10:
            threading.Thread(target=self.cb.on_quit, daemon=True).start()


# ─────────────────────────────────────────────────────────────────────────────
# Windows: Pure ctypes Win32 Shell_NotifyIconW Tray (Zero Dependencies, <1 MB)
# ─────────────────────────────────────────────────────────────────────────────


class WindowsNativeTray:
    def __init__(self, assets_dir: Path, cb: TrayCallbacks) -> None:
        self.assets_dir = assets_dir
        self.cb = cb
        self._hwnd = 0
        self._thread: Optional[threading.Thread] = None

    def start(self) -> bool:
        if not IS_WINDOWS:
            return False
        ready = threading.Event()
        ok = [False]
        self._thread = threading.Thread(target=self._run_loop, args=(ready, ok), name="opendpi-win-tray", daemon=True)
        self._thread.start()
        ready.wait(timeout=2.5)
        return ok[0]

    def notify_update(self) -> None:
        if not self._hwnd:
            return
        try:
            import ctypes

            WM_APP_REFRESH = 0x8000 + 2
            ctypes.windll.user32.PostMessageW(self._hwnd, WM_APP_REFRESH, 0, 0)
        except Exception:
            pass

    def stop(self) -> None:
        if not self._hwnd:
            return
        try:
            import ctypes

            WM_CLOSE = 0x0010
            ctypes.windll.user32.PostMessageW(self._hwnd, WM_CLOSE, 0, 0)
        except Exception:
            pass

    def _run_loop(self, ready: threading.Event, ok_holder: list[bool]) -> None:
        import ctypes
        from ctypes import wintypes

        user32 = ctypes.windll.user32
        shell32 = ctypes.windll.shell32
        kernel32 = ctypes.windll.kernel32
        LRESULT = ctypes.c_ssize_t

        # Explicit 64-bit safe Win32 signatures (prevents 32-bit handle truncation on Windows x64)
        user32.DefWindowProcW.argtypes = [wintypes.HWND, wintypes.UINT, wintypes.WPARAM, wintypes.LPARAM]
        user32.DefWindowProcW.restype = LRESULT
        user32.PostMessageW.argtypes = [wintypes.HWND, wintypes.UINT, wintypes.WPARAM, wintypes.LPARAM]
        user32.PostMessageW.restype = wintypes.BOOL
        user32.LoadImageW.argtypes = [wintypes.HINSTANCE, wintypes.LPCWSTR, wintypes.UINT, ctypes.c_int, ctypes.c_int, wintypes.UINT]
        user32.LoadImageW.restype = wintypes.HANDLE
        user32.LoadIconW.argtypes = [wintypes.HINSTANCE, ctypes.c_void_p]
        user32.LoadIconW.restype = wintypes.HICON
        user32.CreatePopupMenu.argtypes = []
        user32.CreatePopupMenu.restype = wintypes.HMENU
        user32.AppendMenuW.argtypes = [wintypes.HMENU, wintypes.UINT, ctypes.c_size_t, wintypes.LPCWSTR]
        user32.AppendMenuW.restype = wintypes.BOOL
        user32.TrackPopupMenu.argtypes = [wintypes.HMENU, wintypes.UINT, ctypes.c_int, ctypes.c_int, ctypes.c_int, wintypes.HWND, ctypes.c_void_p]
        user32.TrackPopupMenu.restype = wintypes.BOOL
        user32.DestroyMenu.argtypes = [wintypes.HMENU]
        user32.DestroyMenu.restype = wintypes.BOOL
        user32.SetForegroundWindow.argtypes = [wintypes.HWND]
        user32.SetForegroundWindow.restype = wintypes.BOOL
        user32.DestroyWindow.argtypes = [wintypes.HWND]
        user32.DestroyWindow.restype = wintypes.BOOL
        user32.CreateWindowExW.argtypes = [
            wintypes.DWORD, wintypes.LPCWSTR, wintypes.LPCWSTR, wintypes.DWORD,
            ctypes.c_int, ctypes.c_int, ctypes.c_int, ctypes.c_int,
            wintypes.HWND, wintypes.HMENU, wintypes.HINSTANCE, ctypes.c_void_p,
        ]
        user32.CreateWindowExW.restype = wintypes.HWND
        kernel32.GetModuleHandleW.argtypes = [wintypes.LPCWSTR]
        kernel32.GetModuleHandleW.restype = wintypes.HINSTANCE
        shell32.Shell_NotifyIconW.argtypes = [wintypes.DWORD, ctypes.c_void_p]
        shell32.Shell_NotifyIconW.restype = wintypes.BOOL

        WM_DESTROY = 0x0002
        WM_CLOSE = 0x0010
        WM_COMMAND = 0x0111
        WM_LBUTTONDBLCLK = 0x0203
        WM_RBUTTONUP = 0x0205
        WM_LBUTTONUP = 0x0202
        WM_TRAY = 0x8000 + 1
        WM_APP_REFRESH = 0x8000 + 2

        NIM_ADD = 0x00000000
        NIM_MODIFY = 0x00000001
        NIM_DELETE = 0x00000002
        NIF_MESSAGE = 0x00000001
        NIF_ICON = 0x00000002
        NIF_TIP = 0x00000004
        IMAGE_ICON = 1
        LR_LOADFROMFILE = 0x00000010
        LR_DEFAULTSIZE = 0x00000040
        MF_STRING = 0x00000000
        MF_SEPARATOR = 0x00000800
        MF_GRAYED = 0x00000001
        TPM_RIGHTBUTTON = 0x0002

        ID_OPEN = 1001
        ID_TOGGLE = 1002
        ID_MOD_STD = 1003
        ID_MOD_GAME = 1004
        ID_MOD_PRIV = 1005
        ID_QUIT = 1006

        WNDPROC = ctypes.WINFUNCTYPE(LRESULT, wintypes.HWND, wintypes.UINT, wintypes.WPARAM, wintypes.LPARAM)

        class WNDCLASSW(ctypes.Structure):
            _fields_ = [
                ("style", wintypes.UINT),
                ("lpfnWndProc", WNDPROC),
                ("cbClsExtra", ctypes.c_int),
                ("cbWndExtra", ctypes.c_int),
                ("hInstance", wintypes.HINSTANCE),
                ("hIcon", wintypes.HICON),
                ("hCursor", wintypes.HICON),
                ("hbrBackground", wintypes.HBRUSH),
                ("lpszMenuName", wintypes.LPCWSTR),
                ("lpszClassName", wintypes.LPCWSTR),
            ]

        class NOTIFYICONDATAW(ctypes.Structure):
            _fields_ = [
                ("cbSize", wintypes.DWORD),
                ("hWnd", wintypes.HWND),
                ("uID", wintypes.UINT),
                ("uFlags", wintypes.UINT),
                ("uCallbackMessage", wintypes.UINT),
                ("hIcon", wintypes.HICON),
                ("szTip", wintypes.WCHAR * 128),
            ]

        def load_icon() -> int:
            ico = self.assets_dir / "opendpi_icon.ico"
            if ico.is_file():
                h = user32.LoadImageW(0, str(ico), IMAGE_ICON, 0, 0, LR_LOADFROMFILE | LR_DEFAULTSIZE)
                if h:
                    return h
            return user32.LoadIconW(0, 32512)  # IDI_APPLICATION fallback

        def make_nid(hwnd: int, hicon: int) -> NOTIFYICONDATAW:
            connected, ping_ms, profile_name = self.cb.get_status()
            tip = (
                f"OpenDPI AKTİF{f' ({ping_ms} ms)' if ping_ms else ''} • {profile_name}"
                if connected
                else "OpenDPI Desktop — KAPALI"
            )[:127]
            nid = NOTIFYICONDATAW()
            nid.cbSize = ctypes.sizeof(NOTIFYICONDATAW)
            nid.hWnd = hwnd
            nid.uID = 1
            nid.uFlags = NIF_MESSAGE | NIF_ICON | NIF_TIP
            nid.uCallbackMessage = WM_TRAY
            nid.hIcon = hicon
            nid.szTip = tip
            return nid

        hicon = load_icon()

        def show_menu(hwnd: int) -> None:
            connected, ping_ms, profile_name = self.cb.get_status()
            hmenu = user32.CreatePopupMenu()
            status_txt = (
                f"● AKTİF{f' ({ping_ms} ms)' if ping_ms else ''} — {profile_name}"
                if connected
                else "○ Koruma Kapalı"
            )
            user32.AppendMenuW(hmenu, MF_STRING | MF_GRAYED, 0, status_txt)
            user32.AppendMenuW(hmenu, MF_SEPARATOR, 0, None)
            user32.AppendMenuW(hmenu, MF_STRING, ID_OPEN, "OpenDPI Arayüzünü Aç")
            user32.AppendMenuW(hmenu, MF_STRING, ID_TOGGLE, "Durdur" if connected else "Başlat")
            user32.AppendMenuW(hmenu, MF_SEPARATOR, 0, None)
            user32.AppendMenuW(hmenu, MF_STRING, ID_MOD_STD, "Mod: Standart Özgür")
            user32.AppendMenuW(hmenu, MF_STRING, ID_MOD_GAME, "Mod: Oyun (Düşük Ping)")
            user32.AppendMenuW(hmenu, MF_STRING, ID_MOD_PRIV, "Mod: Reklamsız Gizlilik")
            user32.AppendMenuW(hmenu, MF_SEPARATOR, 0, None)
            user32.AppendMenuW(hmenu, MF_STRING, ID_QUIT, "OpenDPI'dan Çık")

            pt = wintypes.POINT()
            user32.GetCursorPos(ctypes.byref(pt))
            user32.SetForegroundWindow(hwnd)
            user32.TrackPopupMenu(hmenu, TPM_RIGHTBUTTON, pt.x, pt.y, 0, hwnd, None)
            user32.DestroyMenu(hmenu)

        def wnd_proc(hwnd, msg, wparam, lparam):
            if msg == WM_TRAY:
                if lparam in (WM_LBUTTONDBLCLK, WM_LBUTTONUP):
                    threading.Thread(target=self.cb.on_open_ui, daemon=True).start()
                elif lparam == WM_RBUTTONUP:
                    show_menu(hwnd)
                return 0
            if msg == WM_APP_REFRESH:
                nid = make_nid(hwnd, hicon)
                shell32.Shell_NotifyIconW(NIM_MODIFY, ctypes.byref(nid))
                return 0
            if msg == WM_COMMAND:
                cmd = wparam & 0xFFFF
                if cmd == ID_OPEN:
                    threading.Thread(target=self.cb.on_open_ui, daemon=True).start()
                elif cmd == ID_TOGGLE:
                    threading.Thread(target=self.cb.on_toggle, daemon=True).start()
                elif cmd == ID_MOD_STD:
                    threading.Thread(target=lambda: self.cb.on_scenario("STANDARD"), daemon=True).start()
                elif cmd == ID_MOD_GAME:
                    threading.Thread(target=lambda: self.cb.on_scenario("GAMING"), daemon=True).start()
                elif cmd == ID_MOD_PRIV:
                    threading.Thread(target=lambda: self.cb.on_scenario("PRIVACY"), daemon=True).start()
                elif cmd == ID_QUIT:
                    threading.Thread(target=self.cb.on_quit, daemon=True).start()
                return 0
            if msg == WM_CLOSE:
                user32.DestroyWindow(hwnd)
                return 0
            if msg == WM_DESTROY:
                nid = make_nid(hwnd, hicon)
                shell32.Shell_NotifyIconW(NIM_DELETE, ctypes.byref(nid))
                user32.PostQuitMessage(0)
                return 0
            return user32.DefWindowProcW(hwnd, msg, wparam, lparam)

        try:
            hinst = kernel32.GetModuleHandleW(None)
            cls_name = "OpenDPITrayWindow"
            proc_ref = WNDPROC(wnd_proc)
            wc = WNDCLASSW()
            wc.lpfnWndProc = proc_ref
            wc.hInstance = hinst
            wc.lpszClassName = cls_name
            user32.RegisterClassW(ctypes.byref(wc))

            hwnd = user32.CreateWindowExW(0, cls_name, "OpenDPI", 0, 0, 0, 0, 0, 0, 0, hinst, None)
            self._hwnd = hwnd
            nid = make_nid(hwnd, hicon)
            shell32.Shell_NotifyIconW(NIM_ADD, ctypes.byref(nid))
            ok_holder[0] = True
            ready.set()

            msg = wintypes.MSG()
            while user32.GetMessageW(ctypes.byref(msg), 0, 0, 0) > 0:
                user32.TranslateMessage(ctypes.byref(msg))
                user32.DispatchMessageW(ctypes.byref(msg))
        except Exception:
            ready.set()


def create_system_tray(assets_dir: Path, cb: TrayCallbacks):
    if IS_WINDOWS:
        tray = WindowsNativeTray(assets_dir, cb)
        return tray if tray.start() else None
    if IS_LINUX:
        tray = LinuxSniTray(assets_dir, cb)
        return tray if tray.start() else None
    return None
