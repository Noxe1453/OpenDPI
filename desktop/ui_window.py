#!/usr/bin/env python3
"""
Standalone Native Desktop Window for OpenDPI (Zero Chrome on Linux!).
Runs as an ephemeral child process so closing the window frees 100% of GUI/WebKit RAM
while the lightweight OpenDPI engine + system tray keep running in the background.
"""

from __future__ import annotations

import os
import signal
import sys
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
ASSETS_DIR = BASE_DIR / "assets"


def run_linux_webkit(url: str) -> bool:
    try:
        import gi  # type: ignore

        gi.require_version("Gtk", "3.0")
        try:
            gi.require_version("WebKit2", "4.1")
        except ValueError:
            gi.require_version("WebKit2", "4.0")

        from gi.repository import Gdk, GLib, Gtk, WebKit2  # type: ignore
    except Exception:
        return False

    GLib.set_prgname("OpenDPI")
    GLib.set_application_name("OpenDPI")

    win = Gtk.Window(title="OpenDPI")
    win.set_wmclass("OpenDPI", "OpenDPI")
    win.set_default_size(468, 790)
    win.set_size_request(390, 560)
    win.set_position(Gtk.WindowPosition.CENTER)

    icon_path = ASSETS_DIR / "opendpi_icon.png"
    if icon_path.is_file():
        try:
            Gtk.Window.set_default_icon_from_file(str(icon_path))
            win.set_icon_from_file(str(icon_path))
        except Exception:
            pass

    # Pure pitch-black AMOLED window background (no white flash on startup)
    css = Gtk.CssProvider()
    css.load_from_data(b"window { background-color: #000000; }")
    Gtk.StyleContext.add_provider_for_screen(
        Gdk.Screen.get_default(), css, Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION
    )

    # Dark header/titlebar hint on GTK desktops
    settings = Gtk.Settings.get_default()
    if settings is not None:
        try:
            settings.set_property("gtk-application-prefer-dark-theme", True)
        except Exception:
            pass

    webview = WebKit2.WebView()
    rgba = Gdk.RGBA()
    rgba.parse("#000000")
    webview.set_background_color(rgba)

    wsettings = webview.get_settings()
    wsettings.set_enable_developer_extras(False)
    wsettings.set_enable_smooth_scrolling(True)
    # Disable right-click browser context menu so it feels 100% like a native desktop app
    webview.connect("context-menu", lambda *_args: True)

    webview.load_uri(url)
    win.add(webview)

    # Closing the window exits ONLY this UI process; the OpenDPI engine & tray stay alive!
    win.connect("destroy", Gtk.main_quit)
    signal.signal(signal.SIGINT, lambda *_: Gtk.main_quit())
    signal.signal(signal.SIGTERM, lambda *_: Gtk.main_quit())

    win.show_all()
    Gtk.main()
    return True


def run_pywebview(url: str) -> bool:
    try:
        import webview  # type: ignore

        webview.create_window(
            "OpenDPI",
            url,
            width=468,
            height=790,
            min_size=(390, 560),
            background_color="#000000",
        )
        webview.start()
        return True
    except Exception:
        return False


def main() -> None:
    url = sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:18080"
    if sys.platform.startswith("linux"):
        if run_linux_webkit(url):
            return
    if run_pywebview(url):
        return
    sys.exit(2)


if __name__ == "__main__":
    main()
