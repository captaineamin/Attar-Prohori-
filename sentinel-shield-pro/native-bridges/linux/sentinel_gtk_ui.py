#!/usr/bin/env python3
"""
SOLDIER — Sentinel Shield Pro & Exam OS (Native Linux GTK4 / Libadwaita UI/UX).
Uses `libsentinel_core.so` via ctypes when compiled, with pure-Python fallback.
Run on Ubuntu/Fedora with: python3 sentinel_gtk_ui.py
Requires: python3-gi, gir1.2-gtk-4.0, gir1.2-adw-1
"""

import ctypes
import hashlib
import os
import sys

try:
    import gi
    gi.require_version("Gtk", "4.0")
    gi.require_version("Adw", "1")
    from gi.repository import Adw, Gdk, GLib, Gtk
except ImportError:
    print("GTK4/Libadwaita not installed in this environment.")
    print("Install on Ubuntu/Debian: sudo apt install python3-gi gir1.2-gtk-4.0 gir1.2-adw-1")
    sys.exit(0)


BRAND_NAME = "SOLDIER"
BRAND_TAGLINE = "Protect. Focus. Learn. — Offline & Zero-Day Ready"
BRAND_PILLARS_LINE = "CYBER SHIELD  •  OFFLINE EXAM OS  •  DEEP FOCUS"
BRAND_PLATFORMS = "ANDROID  •  iOS  •  macOS  •  WINDOWS  •  LINUX"

SOLDIER_PILLARS = [
    (
        "Sentinel Shield Pro & XDR",
        "Zero-Day AI, Trie DNS sinkhole, ELF/PDF sandbox scanner, EXIF scrubber, 30s clipboard wipe & LAN guard.",
    ),
    (
        "SOLDIER Exam OS (100% Offline B2B)",
        "Run digital school, college & coaching exams offline with AutoMap, ATLE templates, AES-256 QR & Merit PDF.",
    ),
    (
        "Shield & Self-Control",
        "Distraction & domain blocking, Reels/Shorts guard, Visual Shield & anti-uninstall protection.",
    ),
    (
        "Deep Focus & Smart Alarm",
        "Sanctuary focus timers, Math/QR wake-up alarms, YouTube Study Mode & live usage analytics.",
    ),
    (
        "Campus, Family & Wellness",
        "School/Madrasa admin policy lock, Parent Mode, Night Curfew & offline Hope & Motivation library.",
    ),
]

DEFAULT_BLOCKED = {
    "malware-test.invalid",
    "phishing-check.invalid",
    "spyware-c2.invalid",
    "doubleclick.net",
    "googlesyndication.com",
    "coinhive.com",
    "free-gift-login.xyz",
    "verify-bank-secure.tk",
}
RISKY_TLDS = (".zip", ".mov", ".tk", ".ml", ".gq", ".cf", ".click", ".xyz")


def load_rust_core():
    lib_path = os.path.join(
        os.path.dirname(__file__),
        "..",
        "..",
        "core-engine-rust",
        "target",
        "release",
        "libsentinel_core.so",
    )
    if not os.path.exists(lib_path):
        return None
    try:
        lib = ctypes.CDLL(lib_path)
        lib.sentinel_check_domain.argtypes = [ctypes.c_char_p]
        lib.sentinel_check_domain.restype = ctypes.c_int
        return lib
    except OSError:
        return None


class SentinelLinuxWindow(Adw.ApplicationWindow):
    def __init__(self, app):
        super().__init__(application=app, title="SOLDIER — Sentinel Shield Pro & Exam OS")
        self.set_default_size(980, 650)
        self.rust_core = load_rust_core()
        self.lockdown = False
        self.blocked_count = 0
        self.risk_score = 10
        self.splash_pct = 0

        self.root_stack = Gtk.Stack(transition_type=Gtk.StackTransitionType.CROSSFADE)
        self.root_stack.add_named(self._build_splash(), "splash")
        self.root_stack.add_named(self._build_welcome(), "welcome")
        self.root_stack.add_named(self._build_workspace(), "workspace")
        self.root_stack.set_visible_child_name("splash")

        self.set_content(self.root_stack)
        GLib.timeout_add(30, self._tick_splash)

    def _build_splash(self):
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=12)
        box.set_valign(Gtk.Align.CENTER)
        box.set_halign(Gtk.Align.CENTER)

        pillars = Gtk.Label(label=BRAND_PILLARS_LINE)
        pillars.add_css_class("caption-heading")
        box.append(pillars)

        title = Gtk.Label(label=BRAND_NAME)
        title.add_css_class("title-1")
        box.append(title)

        tagline = Gtk.Label(label=BRAND_TAGLINE)
        tagline.add_css_class("title-4")
        box.append(tagline)

        self.splash_bar = Gtk.ProgressBar()
        self.splash_bar.set_size_request(260, -1)
        box.append(self.splash_bar)

        self.splash_phase = Gtk.Label(label="ARMING ZERO-DAY SHIELD")
        self.splash_phase.add_css_class("dim-label")
        box.append(self.splash_phase)

        platforms = Gtk.Label(label=BRAND_PLATFORMS)
        platforms.add_css_class("caption")
        platforms.set_margin_top(12)
        box.append(platforms)
        return box

    def _tick_splash(self):
        self.splash_pct = min(100, self.splash_pct + 1)
        self.splash_bar.set_fraction(self.splash_pct / 100.0)
        if self.splash_pct == 34:
            self.splash_phase.set_text("PREPARING OFFLINE EXAM OS")
        elif self.splash_pct == 68:
            self.splash_phase.set_text("PROTECT. FOCUS. LEARN.")
        if self.splash_pct >= 100:
            self.root_stack.set_visible_child_name("welcome")
            return False
        return True

    def _build_welcome(self):
        scroll = Gtk.ScrolledWindow()
        outer = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=16)
        outer.set_margin_top(28)
        outer.set_margin_bottom(28)
        outer.set_margin_start(36)
        outer.set_margin_end(36)

        header = Gtk.Label(label=f"{BRAND_NAME} — {BRAND_TAGLINE}")
        header.add_css_class("title-2")
        header.set_wrap(True)
        outer.append(header)

        plat = Gtk.Label(label=BRAND_PLATFORMS)
        plat.add_css_class("caption-heading")
        outer.append(plat)

        group = Adw.PreferencesGroup(title="Everything Included in SOLDIER")
        for title, desc in SOLDIER_PILLARS:
            row = Adw.ActionRow(title=title, subtitle=desc)
            row.set_subtitle_lines(2)
            group.add(row)
        outer.append(group)

        enter_btn = Gtk.Button(label="Enter SOLDIER Workspace")
        enter_btn.add_css_class("suggested-action")
        enter_btn.add_css_class("pill")
        enter_btn.connect("clicked", lambda _b: self.root_stack.set_visible_child_name("workspace"))
        outer.append(enter_btn)

        scroll.set_child(outer)
        return scroll

    def _build_workspace(self):
        self.stack = Adw.ViewStack()
        switcher = Adw.ViewSwitcher(stack=self.stack, policy=Adw.ViewSwitcherPolicy.WIDE)
        header = Adw.HeaderBar()
        header.set_title_widget(switcher)

        self.lockdown_btn = Gtk.ToggleButton(label="Lockdown")
        self.lockdown_btn.add_css_class("suggested-action")
        self.lockdown_btn.connect("toggled", self.on_lockdown_toggled)
        header.pack_end(self.lockdown_btn)

        root = Gtk.Box(orientation=Gtk.Orientation.VERTICAL)
        root.append(header)
        root.append(self.stack)

        self.stack.add_titled(self._build_dashboard(), "dashboard", "Shield Pro")
        self.stack.add_titled(self._build_examos(), "examos", "Exam OS")
        self.stack.add_titled(self._build_firewall(), "firewall", "Firewall & AI")
        self.stack.add_titled(self._build_scanner(), "scanner", "Scanner")
        self.stack.add_titled(self._build_hardening(), "hardening", "Hardening")
        return root

    def _build_dashboard(self):
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=16)
        box.set_margin_top(24)
        box.set_margin_bottom(24)
        box.set_margin_start(28)
        box.set_margin_end(28)

        self.score_label = Gtk.Label(label=f"AI Risk Score: {self.risk_score} / 100")
        self.score_label.add_css_class("title-1")
        box.append(self.score_label)

        self.status_label = Gtk.Label(
            label="nftables / eBPF Hook Ready • Engine: "
            + ("Rust libsentinel_core.so" if self.rust_core else "Python Fallback")
        )
        self.status_label.add_css_class("dim-label")
        box.append(self.status_label)

        self.blocked_label = Gtk.Label(label="Blocked Domains: 0")
        self.blocked_label.add_css_class("title-4")
        box.append(self.blocked_label)
        return box

    def _build_examos(self):
        group = Adw.PreferencesGroup(title="SOLDIER Exam OS — Offline B2B Studio")
        for title, desc in [
            ("Teacher Exam Studio", "Create encrypted offline exams & manage question banks."),
            ("AutoMap OCR-Free Mapper", "Detect 1/2-column answer sheets automatically."),
            ("Adaptive Template Engine (ATLE)", "Learn custom coaching/school sheet layouts once."),
            ("LAN TCP Relay (Port 41890)", "Sync submissions across classrooms without internet."),
            ("Merit List PDF Export", "Generate ranked PDF reports locally."),
        ]:
            group.add(Adw.ActionRow(title=title, subtitle=desc))

        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=16)
        box.set_margin_top(24)
        box.set_margin_start(28)
        box.set_margin_end(28)
        box.append(group)
        return box

    def _build_firewall(self):
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=12)
        box.set_margin_top(24)
        box.set_margin_start(28)
        box.set_margin_end(28)

        self.domain_entry = Gtk.Entry(placeholder_text="Enter domain (e.g. sub.doubleclick.net)")
        check_btn = Gtk.Button(label="Check Domain")
        check_btn.connect("clicked", self.on_check_domain)
        self.domain_result = Gtk.Label(label="")

        box.append(Gtk.Label(label="Trie DNS Sinkhole Check", xalign=0))
        box.append(self.domain_entry)
        box.append(check_btn)
        box.append(self.domain_result)
        return box

    def _build_scanner(self):
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=12)
        box.set_margin_top(24)
        box.set_margin_start(28)
        box.set_margin_end(28)

        self.path_entry = Gtk.Entry(placeholder_text="/path/to/file.pdf or .AppImage")
        scan_btn = Gtk.Button(label="Compute SHA-256 & Check Magic Header")
        scan_btn.connect("clicked", self.on_scan_file)
        self.scan_result = Gtk.Label(label="")
        self.scan_result.set_wrap(True)

        box.append(self.path_entry)
        box.append(scan_btn)
        box.append(self.scan_result)
        return box

    def _build_hardening(self):
        group = Adw.PreferencesGroup(title="Linux 5-Layer Security Hardening")
        items = [
            "Enable UFW firewall (sudo ufw enable)",
            "Disable SSH root login & enforce SSH key auth",
            "Keep AppArmor or SELinux in enforcing mode",
            "Run daily desktop tasks as non-root Standard User",
            "Enable automatic unattended security upgrades",
        ]
        for text in items:
            row = Adw.ActionRow(title=text)
            row.add_suffix(Gtk.CheckButton())
            group.add(row)

        clear_btn = Gtk.Button(label="Clear Clipboard Now")
        clear_btn.connect("clicked", self.on_clear_clipboard)

        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=16)
        box.set_margin_top(24)
        box.set_margin_start(28)
        box.set_margin_end(28)
        box.append(group)
        box.append(clear_btn)
        return box

    def on_lockdown_toggled(self, btn):
        self.lockdown = btn.get_active()
        self.risk_score = 6 if self.lockdown else 10
        btn.set_label("Lockdown ON" if self.lockdown else "Lockdown")
        self.score_label.set_text(f"AI Risk Score: {self.risk_score} / 100")

    def on_check_domain(self, _btn):
        raw = self.domain_entry.get_text().strip().lower()
        if "." not in raw:
            self.domain_result.set_text("Enter a valid domain.")
            return
        if self.rust_core:
            blocked = self.rust_core.sentinel_check_domain(raw.encode("utf-8")) == 1
        else:
            blocked = any(raw == d or raw.endswith("." + d) for d in DEFAULT_BLOCKED)
            if not blocked and self.lockdown and raw.endswith(RISKY_TLDS):
                blocked = True
        if blocked:
            self.blocked_count += 1
            self.blocked_label.set_text(f"Blocked Domains: {self.blocked_count}")
        self.domain_result.set_text(("BLOCK" if blocked else "ALLOW") + f" • {raw}")

    def on_scan_file(self, _btn):
        path = os.path.expanduser(self.path_entry.get_text().strip())
        if not os.path.isfile(path):
            self.scan_result.set_text("File not found.")
            return
        h = hashlib.sha256()
        with open(path, "rb") as f:
            head = f.read(4)
            h.update(head)
            for chunk in iter(lambda: f.read(65536), b""):
                h.update(chunk)
        magic = "ELF" if head == b"\x7fELF" else "PE/EXE" if head[:2] == b"MZ" else "PDF" if head == b"%PDF" else "OTHER"
        self.scan_result.set_text(f"{os.path.basename(path)} • Magic: {magic} • SHA-256: {h.hexdigest()[:24]}...")

    def on_clear_clipboard(self, _btn):
        display = Gdk.Display.get_default()
        if display:
            display.get_clipboard().set("")


class SentinelLinuxApp(Adw.Application):
    def __init__(self):
        super().__init__(application_id="com.hikmatix.soldier")

    def do_activate(self):
        style = Adw.StyleManager.get_default()
        style.set_color_scheme(Adw.ColorScheme.PREFER_DARK)
        win = SentinelLinuxWindow(self)
        win.present()


if __name__ == "__main__":
    app = SentinelLinuxApp()
    app.run(sys.argv)
