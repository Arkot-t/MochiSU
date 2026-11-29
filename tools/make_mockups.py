#!/usr/bin/env python3
"""Draws MOCKUPS of the three MochiSU apps (common, Hoshi, Kitsune): home in four states, superuser, modules, settings.

These are NOT screenshots of the app. They are HTML re-drawings that follow the app's real layout, the real palette
colours (ui/theme/AnimePalette.kt), the real Nunito font and the real Spanish strings (res/values-es), with made-up
data (fake root apps, fake modules). Containers are approximated from the palette; mascots are the art-sheet versions.
Real renders of the composables need Roborazzi (see tools/screenshots/README.md).

  python3 tools/make_mockups.py <out_dir>        (needs playwright + chromium)
"""
import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_mascots as mm  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "manager/app/src/main/res"


def strings(folder):
    s = (RES / folder / "strings.xml").read_text(encoding="utf-8")
    return {m.group(1): re.sub(r"\s+", " ", m.group(2)).replace("\\'", "'").replace('\\"', '"').strip()
            for m in re.finditer(r'<string name="([^"]+)"[^>]*>(.*?)</string>', s, re.S)}


EN, ES = strings("values"), strings("values-es")


def S(key, default=None):
    return ES.get(key) or EN.get(key) or default or key


# ---- real palettes (ui/theme/AnimePalette.kt): primary, secondary, tertiary, background, onBackground, gradientEnd
PAL = {
    "sakura": {"light": ("D6457F", "8A63C9", "2A9D8F", "FFF6F9", "2B1A22", "9B6BE0"),
               "dark": ("FF9CC5", "CFB8FF", "8EE3D4", "1B1217", "F5E4EC", "C4A5FF")},
    "yoru": {"light": ("5458C8", "B0398A", "B86E00", "F7F6FF", "1C1B2E", "B0398A"),
             "dark": ("AEB2FF", "FF9BDD", "FFD27C", "0F0F1C", "E6E4FA", "FF9BDD")},
    "matcha": {"light": ("4C8A3B", "9C6E35", "C24E78", "F7FAF1", "1B2117", "2E9A86"),
               "dark": ("AAD98F", "E9C38E", "FFAFC9", "11160F", "E3EBDC", "8EDFC9")},
}


def hx(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    """a*(1-t) + b*t, both 'RRGGBB'."""
    x, y = hx(a), hx(b)
    return "%02X%02X%02X" % tuple(round(x[i] * (1 - t) + y[i] * t) for i in range(3))


def tokens(pal, mode):
    p, s, t, bg, on, ge = PAL[pal][mode]
    dark = mode == "dark"
    fg_target = "FFFFFF" if dark else "000000"
    def cont(c): return mix(bg, c, 0.30 if dark else 0.17)
    def onc(c): return mix(c, "FFFFFF", 0.55) if dark else mix(c, "000000", 0.55)
    return {
        "bg": bg, "on": on, "primary": p, "secondary": s, "tertiary": t, "gradEnd": ge,
        "pc": cont(p), "onpc": onc(p), "sc": cont(s), "onsc": onc(s), "tc": cont(t), "ontc": onc(t),
        "surf": mix(bg, on, 0.07 if dark else 0.045), "surfHi": mix(bg, on, 0.12 if dark else 0.08),
        "muted": mix(on, bg, 0.38), "outline": mix(bg, on, 0.2), "dark": dark,
        "onPrimary": "1B1217" if dark else "FFFFFF",
    }


# ---- mascot (head crop of the art-sheet cat)
def head(name, kind):
    gid = {"mochi": "gMochi", "hoshi": "gHoshi", "kitsune": "gKit"}[name]
    if name == "mochi":
        body = mm.cat(gid, "#c9ae98", "#ffc4d3", kind)
        body += ('<g transform="translate(-52,-84) rotate(-18)">' + "".join(
            f'<path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7" transform="rotate({r})"/>' for r in (0, 72, 144, 216, 288))
            + '<circle r="3.5" fill="#ff8fab"/></g>')
    elif name == "hoshi":
        body = mm.cat(gid, "#5a4a9c", "#ffc4d3", kind, belly="#efe9ff")
        body += mm.star(70, -55, 11)
    else:
        band = ('<rect x="-98" y="-46" width="196" height="26" rx="7" fill="#3a3a5e" stroke="#26264a" stroke-width="3"/>'
                '<rect x="-26" y="-49" width="52" height="32" rx="7" fill="#c9c3e6" stroke="#26264a" stroke-width="3"/>'
                '<path d="M-9,-33 Q0,-45 9,-33 Q0,-23 -9,-33 Z" fill="#3a3a5e"/>')
        body = mm.cat(gid, "#b4642a", "#3a2a35", "happy" if kind == "happy" else kind, fox=True, extras=band)
    return f'<svg viewBox="-112 -122 224 196" width="100%" height="100%"><defs>{mm.DEFS}</defs>{body}</svg>'


ICON = {
    "home": "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z",
    "shield": "M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4z",
    "ext": "M20.5 11H19V7c0-1.1-.9-2-2-2h-4V3.5C13 2.12 11.88 1 10.5 1S8 2.12 8 3.5V5H4c-1.1 0-1.99.9-1.99 2v3.8H3.5c1.49 0 2.7 1.21 2.7 2.7s-1.21 2.7-2.7 2.7H2V20c0 1.1.9 2 2 2h3.8v-1.5c0-1.49 1.21-2.7 2.7-2.7 1.49 0 2.7 1.21 2.7 2.7V22H17c1.1 0 2-.9 2-2v-4h1.5c1.38 0 2.5-1.12 2.5-2.5S21.88 11 20.5 11z",
    "gear": "M12 8a4 4 0 100 8 4 4 0 000-8zm8.9 5.1l1.6-1.2-1.7-3-1.9.7a7 7 0 00-1.6-.9L17 6.6h-3.4l-.3 2.1a7 7 0 00-1.6.9l-1.9-.7-1.7 3 1.6 1.2a7 7 0 000 1.8l-1.6 1.2 1.7 3 1.9-.7c.5.4 1 .7 1.6.9l.3 2.1H17l.3-2.1c.6-.2 1.1-.5 1.6-.9l1.9.7 1.7-3-1.6-1.2c.1-.6.1-1.2 0-1.8z",
    "check": "M9 16.2L4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4z",
    "minus": "M12 2a10 10 0 100 20 10 10 0 000-20zm5 11H7v-2h10v2z",
    "warn": "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z",
    "search": "M15.5 14h-.8l-.3-.3A6.5 6.5 0 109.5 16c1.6 0 3.1-.6 4.2-1.6l.3.3v.8l5 5 1.5-1.5-5-5zm-6 0a4.5 4.5 0 110-9 4.5 4.5 0 010 9z",
    "arrow": "M12 4l-1.4 1.4L16.2 11H4v2h12.2l-5.6 5.6L12 20l8-8z",
}


def ic(name, size=22, color="currentColor"):
    return f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" fill="{color}"><path d="{ICON[name]}"/></svg>'


FONTS = "".join(
    f"@font-face{{font-family:Nunito;font-weight:{w};src:url('file://{RES}/font/nunito_{n}.ttf')}}"
    for w, n in ((400, "regular"), (500, "semibold"), (700, "bold"), (800, "extrabold"), (900, "black")))

CSS = FONTS + """
*{box-sizing:border-box;margin:0;padding:0;animation:none!important;transition:none!important}
body{font-family:Nunito,sans-serif;background:#0d0c18;color:#fff;padding:36px 30px 28px}
h1{font-size:30px;font-weight:900;letter-spacing:.5px}.sub{color:#b9b3dd;font-size:16px;margin:4px 0 26px}
.row{display:flex;gap:34px;align-items:flex-start}.cell{display:flex;flex-direction:column;align-items:center;gap:14px}
.cap{font-size:17px;font-weight:800;color:#e8e4ff}.cap small{display:block;font-weight:500;color:#9a94c4;font-size:13px;text-align:center}
.phone{width:390px;height:844px;border-radius:44px;overflow:hidden;position:relative;border:7px solid #1d1b30;box-shadow:0 18px 50px #0008}
.stat{height:30px;display:flex;justify-content:space-between;align-items:center;padding:0 24px;font-size:13px;font-weight:800}
.bar{height:50px;display:flex;align-items:center;justify-content:space-between;padding:0 20px}
.bar b{font-size:22px;font-weight:900}
.scroll{padding:4px 16px 100px;display:flex;flex-direction:column;gap:14px;height:764px;overflow:hidden}
.card{border-radius:26px;padding:16px}
.hero{border-radius:34px;padding:20px 18px;display:flex;align-items:center;gap:16px;position:relative;overflow:hidden}
.mcirc{width:100px;height:100px;border-radius:50%;background:#ffffff38;border:2px solid #ffffff59;flex:none;display:flex;align-items:center;justify-content:center;padding:6px}
.hero .t{display:flex;flex-direction:column;gap:3px}.hero .g{font-size:14px;font-weight:700;opacity:.85}
.hero .h{font-size:24px;font-weight:900;line-height:1.1}.hero .p{font-size:14px;line-height:1.3}
.tb{margin-top:2px;font-weight:800;font-size:14px;text-transform:none;opacity:.95;text-decoration:underline}
.stats{display:flex;gap:14px}.sc{flex:1;border-radius:26px;padding:14px;display:flex;align-items:center;gap:12px}
.disc{width:42px;height:42px;border-radius:50%;display:flex;align-items:center;justify-content:center;flex:none}
.num{font-size:24px;font-weight:900;line-height:1}.lab{font-size:12px;font-weight:700;margin-top:2px}
.line{display:flex;align-items:center;gap:6px;font-size:12.5px;font-weight:600}
.info .r{display:flex;justify-content:space-between;padding:7px 0;font-size:13.5px}.info .r span:first-child{font-weight:700}
.nav{position:absolute;left:14px;right:14px;bottom:14px;height:66px;border-radius:33px;display:flex;align-items:center;justify-content:space-around;padding:0 8px}
.nv{display:flex;flex-direction:column;align-items:center;gap:2px;font-size:10.5px;font-weight:800;padding:7px 16px;border-radius:24px}
.item{border-radius:26px;padding:14px;display:flex;align-items:center;gap:13px}
.app{width:46px;height:46px;border-radius:15px;display:flex;align-items:center;justify-content:center;font-weight:900;font-size:20px;color:#fff;flex:none}
.chip{display:inline-block;border-radius:9px;padding:2px 8px;font-size:11px;font-weight:800;margin-right:5px}
.sw{width:46px;height:26px;border-radius:13px;position:relative;flex:none}.sw i{position:absolute;top:3px;width:20px;height:20px;border-radius:50%}
.grp{font-size:13px;font-weight:800;padding:8px 6px 0;letter-spacing:.3px}
.sitem{display:flex;align-items:center;gap:12px;padding:12px 4px}.sitem .tx{flex:1}.sitem b{font-size:15px;font-weight:700;display:block}.sitem small{font-size:12px}
"""

TIPS = {"mochi": S("home_failure_tip"), "hoshi": S("home_failure_tip_samsung"), "kitsune": S("home_failure_tip")}
NAMES = {"mochi": "MochiSU", "hoshi": "MochiSU Hoshi", "kitsune": "MochiSU Kitsune"}
DEFAULT_PAL = {"mochi": ("sakura", "light"), "hoshi": ("yoru", "dark"), "kitsune": ("matcha", "light")}


def sw(t, on):
    track = t["primary"] if on else mix(t["bg"], t["on"], 0.25)
    knob = t["onPrimary"] if on else mix(t["bg"], t["on"], 0.55)
    left = 23 if on else 3
    return f'<div class="sw" style="background:#{track}"><i style="left:{left}px;background:#{knob}"></i></div>'


def nav(t, active):
    items = [("home", S("home", "Inicio")), ("shield", S("superuser")), ("ext", S("module")), ("gear", S("settings"))]
    out = ""
    for key, label in items:
        on = key == active
        bg = f"background:#{t['pc']};color:#{t['onpc']}" if on else f"color:#{t['muted']}"
        out += f'<div class="nv" style="{bg}">{ic(key, 22)}<span>{html.escape(label)}</span></div>'
    return f'<div class="nav" style="background:#{t["surfHi"]};box-shadow:0 6px 20px #0004">{out}</div>'


def phone(t, title, body, active, extra_top=""):
    grad = f"linear-gradient(135deg,#{t['primary']},#{mix(t['primary'], t['gradEnd'], .5)},#{t['gradEnd']})"
    return (f'<div class="phone" style="background:#{t["bg"]};color:#{t["on"]}">'
            f'<div class="stat"><span>9:41</span><span>5G ▮▮▮ 87%</span></div>'
            f'<div class="bar"><b>{html.escape(title)}</b>{ic("gear", 22, "#" + t["muted"])}</div>'
            f'<div class="scroll">{body}</div>{nav(t, active)}</div>')


def hero(t, ed, state):
    kind, name = {"working": ("happy", S("home_working")), "notinst": ("sleep", S("home_not_installed")),
                  "silent": ("confused", S("home_failure"))}[state]
    kao = {"working": "(≧▽≦)", "notinst": "(-_-) zzZ", "silent": "(╥﹏╥)"}[state]
    sub = {"working": S("home_mascot_working"), "notinst": S("home_click_to_install"),
           "silent": TIPS[ed]}[state]
    if state == "working":
        bg = f"linear-gradient(135deg,#{t['primary']},#{mix(t['primary'], t['gradEnd'], .5)},#{t['gradEnd']})"
        fg = "#" + t["onPrimary"]
    elif state == "notinst":
        bg = f"linear-gradient(135deg,#{t['sc']},#{t['tc']})"; fg = "#" + t["onsc"]
    else:
        bg = f"linear-gradient(135deg,#{mix(t['bg'], 'E5484D', .22 if not t['dark'] else .35)},#{mix(t['bg'], 'E5484D', .12 if not t['dark'] else .22)})"
        fg = "#" + mix("7A1216", "FFFFFF", .6) if t["dark"] else "#7A1216"
    btn = f'<div class="tb">{html.escape(S("diag_button"))}</div>' if state != "working" else ""
    return (f'<div class="hero" style="background:{bg};color:{fg}"><div class="mcirc">{head(ed, kind)}</div>'
            f'<div class="t"><div class="g">{html.escape(S("greeting_morning"))}</div>'
            f'<div class="h">{html.escape(name)}</div><div class="p">{html.escape(sub)} {kao}</div>{btn}</div></div>')


def donut(t, on, off):
    total = on + off
    c = 2 * 3.14159 * 17
    a = c * on / total if total else 0
    return (f'<svg viewBox="0 0 42 42" width="42" height="42"><circle cx="21" cy="21" r="17" fill="none" stroke="#{t["ontc"]}" stroke-opacity=".3" stroke-width="4"/>'
            f'<circle cx="21" cy="21" r="17" fill="none" stroke="#{t["ontc"]}" stroke-width="4" stroke-dasharray="{a:.1f} {c:.1f}" transform="rotate(-90 21 21)"/>'
            f'<g transform="translate(9 9)" fill="#{t["ontc"]}"><svg viewBox="0 0 24 24" width="24" height="24"><path d="{ICON["ext"]}"/></svg></g></svg>')


def stats(t, su, mods_on, mods_off):
    return (f'<div class="stats"><div class="sc" style="background:#{t["pc"]};color:#{t["onpc"]}"><div class="disc" style="background:#{t["onpc"]}1f">{ic("shield", 22)}</div>'
            f'<div><div class="num">{su}</div><div class="lab">{html.escape(S("home_superuser_count_plural"))}</div></div></div>'
            f'<div class="sc" style="background:#{t["tc"]};color:#{t["ontc"]}">{donut(t, mods_on, mods_off)}'
            f'<div><div class="num">{mods_on + mods_off}</div><div class="lab">{html.escape(S("home_module_count_plural"))}</div></div></div></div>')


def susfs_card(t):
    def ln(ok, txt):
        return f'<div class="line">{ic("check" if ok else "minus", 15)}<span>{html.escape(txt)}</span></div>'
    return (f'<div class="card" style="background:#{t["sc"]};color:#{t["onsc"]};display:flex;gap:14px;align-items:center">'
            f'<div style="width:56px;height:56px;flex:none">{head("kitsune", "happy")}</div>'
            f'<div style="flex:1;display:flex;flex-direction:column;gap:4px"><b style="font-size:16px;font-weight:800">{html.escape(S("susfs_card_title"))}</b>'
            f'{ln(True, S("susfs_card_supported") + " (v2.0.0)")}{ln(True, S("susfs_card_guard_loaded"))}{ln(False, S("susfs_card_autoload_off"))}</div>{ic("arrow", 20)}</div>')


def info(t, ed, state):
    kern = {"mochi": "4.9.337-perf", "hoshi": "6.6.56-android15-8", "kitsune": "5.15.149-android13-8"}[ed]
    rows = [(S("home_kernel"), kern), (S("home_android"), {"mochi": "Android 15 (SDK 35)", "hoshi": "Android 15 (SDK 35)", "kitsune": "Android 14 (SDK 34)"}[ed]),
            (S("home_manager_version"), "v1.2.0 (35200)"), (S("home_abi"), "arm64-v8a"), (S("home_selinux_status"), "Enforcing")]
    body = "".join(f'<div class="r"><span>{html.escape(a)}</span><span style="color:#{t["muted"]}">{html.escape(b)}</span></div>' for a, b in rows)
    return f'<div class="card info" style="background:#{t["surf"]}">{body}</div>'


def warning(t):
    return (f'<div class="card" style="background:#{mix(t["bg"], "E5484D", .2 if not t["dark"] else .32)};color:#{"FFD9DA" if t["dark"] else "7A1216"};display:flex;gap:12px;align-items:center">'
            f'<span style="flex:none">{ic("warn", 28)}</span><div style="font-size:13.5px;font-weight:700;line-height:1.3">{html.escape(S("require_kernel_version").replace("%1$d", "5").replace("%2$d", "6").replace("%d", "5"))}</div></div>')


def home(ed, state):
    pal, mode = DEFAULT_PAL[ed]; t = tokens(pal, mode)
    ok = state in ("working", "error")
    body = hero(t, ed, "working" if state == "error" else state)
    if ok:
        body += stats(t, 5, 3, 1)
        if ed == "kitsune":
            body += susfs_card(t)
        if state == "error":
            body += warning(t)
    body += info(t, ed, state)
    return phone(t, NAMES[ed], body, "home")


FAKE_APPS = [("Termux", "com.termux", "T", "#2E7D32", ["ROOT"]), ("AdAway", "org.adaway", "A", "#C62828", ["ROOT", "PERSONALIZADO"]),
             ("Swift Backup", "org.swiftapps.swiftbackup", "S", "#1565C0", ["ROOT"]), ("Shizuku", "moe.shizuku.privileged.api", "Z", "#6A1B9A", ["ROOT", "SIN DESMONTAR"]),
             ("MiXplorer", "com.mixplorer.silver", "M", "#EF6C00", []), ("Calculadora", "com.demo.calculator", "C", "#546E7A", [])]


def superuser(ed):
    pal, mode = DEFAULT_PAL[ed]; t = tokens(pal, mode)
    items = ""
    for name, pkg, letter, col, chips in FAKE_APPS:
        ch = "".join(f'<span class="chip" style="background:#{t["pc"] if c == "ROOT" else t["tc"]};color:#{t["onpc"] if c == "ROOT" else t["ontc"]}">{c}</span>' for c in chips)
        items += (f'<div class="item" style="background:#{t["surf"]}"><div class="app" style="background:{col}">{letter}</div>'
                  f'<div style="flex:1"><b style="font-size:15.5px;font-weight:800">{name}</b><div style="font-size:12px;color:#{t["muted"]}">{pkg}</div><div style="margin-top:5px">{ch}</div></div></div>')
    srch = (f'<div class="card" style="background:#{t["surfHi"]};border-radius:30px;padding:11px 16px;display:flex;gap:10px;align-items:center;color:#{t["muted"]};font-size:14px">{ic("search", 20)}<span>{html.escape(S("search", "Buscar"))}</span></div>')
    return phone(t, S("superuser"), srch + items, "shield")


FAKE_MODS = [("Demo: Logo de arranque oscuro", "v1.2 · autor demo", "Cambia la animación de arranque por una más oscura. Módulo de ejemplo.", True, False),
             ("Demo: Paquete de fuentes", "v3.0 · autor demo", "Instala una fuente de ejemplo en todo el sistema.", True, True),
             ("Demo: Bloqueador de hosts", "v0.9 · autor demo", "Bloquea dominios de publicidad con un archivo hosts de ejemplo.", False, False),
             ("Demo: Ajustes de batería", "v2.1 · autor demo", "Ajustes de ahorro de energía de ejemplo.", True, False)]


def modules(ed):
    pal, mode = DEFAULT_PAL[ed]; t = tokens(pal, mode)
    items = ""
    for name, meta, desc, on, upd in FAKE_MODS:
        badge = f'<span class="chip" style="background:#{t["primary"]};color:#{t["onPrimary"]}">{html.escape(S("module_update_available", "Actualización"))}</span>' if upd else ""
        items += (f'<div class="card" style="background:#{t["surf"]};opacity:{1 if on else .62}"><div style="display:flex;align-items:flex-start;gap:10px">'
                  f'<div style="flex:1"><b style="font-size:15.5px;font-weight:800">{name}</b> {badge}<div style="font-size:12px;color:#{t["muted"]};margin-top:2px">{meta}</div></div>{sw(t, on)}</div>'
                  f'<div style="font-size:13px;margin:8px 0 10px;line-height:1.35">{html.escape(desc)}</div>'
                  f'<div style="display:flex;gap:8px"><span class="chip" style="background:#{t["pc"]};color:#{t["onpc"]};padding:6px 12px;font-size:12px">{html.escape(S("module_update", "Actualizar")) if upd else html.escape(S("launch_app", "Iniciar"))}</span>'
                  f'<span class="chip" style="background:#{t["sc"]};color:#{t["onsc"]};padding:6px 12px;font-size:12px">{html.escape(S("module_uninstall", "Desinstalar"))}</span></div></div>')
    return phone(t, S("module"), items, "ext")


def settings(ed, scrolled=False):
    pal, mode = DEFAULT_PAL[ed]; t = tokens(pal, mode)
    pname = {"sakura": "Sakura", "yoru": "Yoru", "matcha": "Matcha"}[pal]
    def item(title, summ, on=None, chevron=False):
        right = sw(t, on) if on is not None else (ic("arrow", 18, "#" + t["muted"]) if chevron else "")
        return f'<div class="sitem"><div class="tx"><b>{html.escape(title)}</b><small style="color:#{t["muted"]}">{html.escape(summ)}</small></div>{right}</div>'
    def grp(name): return f'<div class="grp" style="color:#{t["primary"]}">{html.escape(name)}</div>'
    body = (grp("Apariencia") + f'<div class="card" style="background:#{t["surf"]};padding:6px 14px">'
            + item("Paleta", pname, chevron=True) + item(S("settings_amoled_mode"), "Negro puro para pantallas AMOLED", on=False)
            + item("Mascota", "Muestra a la mascota en la pantalla de inicio", on=True) + item("Pétalos", "Pétalos que caen por la pantalla", on=True) + '</div>'
            + grp("MochiSU") + f'<div class="card" style="background:#{t["surf"]};padding:6px 14px">'
            + item(S("settings_profile_template"), "Gestiona plantillas del perfil de aplicación", chevron=True)
            + item(S("settings_umount_modules_default"), "Valor global predeterminado", on=True)
            + item("Copia de seguridad y restauración", "De módulos y perfiles", chevron=True) + '</div>')
    if ed == "kitsune":
        body += (grp("SuSFS") + f'<div class="card" style="background:#{t["surf"]};padding:6px 14px">'
                 + item("Cargar módulo de guardia", "Carga el módulo de SuSFS ahora", chevron=True)
                 + item("Carga automática", "Cargarlo en cada arranque", on=False) + '</div>')
    else:
        body += (grp("Acerca de") + f'<div class="card" style="background:#{t["surf"]};padding:6px 14px">'
                 + item("Diagnóstico", "Informe para entender un problema", chevron=True) + '</div>')
    if scrolled:
        body = f'<div style="margin-top:-370px">{body}</div>'
    return phone(t, S("settings"), body, "gear")


def sheet(title, sub, cells):
    row = "".join(f'<div class="cell">{p}<div class="cap">{html.escape(c)}<small>{html.escape(s)}</small></div></div>' for p, c, s in cells)
    return f'<!doctype html><meta charset="utf-8"><style>{mm.CSS.split("/* blink")[0]}{CSS}</style><h1>{html.escape(title)}</h1><div class="sub">{html.escape(sub)}</div><div class="row">{row}</div>'


def build_all(out):
    out.mkdir(parents=True, exist_ok=True)
    banner = "MAQUETA simulada: no son capturas de la app. Datos falsos. Colores, tipografía y textos salen del código."
    for ed in ("mochi", "hoshi", "kitsune"):
        who = {"mochi": "MochiSU (cualquier teléfono)", "hoshi": "MochiSU Hoshi (Samsung)", "kitsune": "MochiSU Kitsune (SuSFS)"}[ed]
        (out / f"{ed}_inicio.html").write_text(sheet(f"{who}: pantalla de inicio", banner, [
            (home(ed, "working"), "Funcionando", "kernel reconocido, root disponible"),
            (home(ed, "notinst"), "No instalado", "kernel GKI sin el driver"),
            (home(ed, "silent"), "El kernel no responde", "no es un kernel de MochiSU"),
            (home(ed, "error"), "Error / aviso", "funciona, pero el kernel es más viejo que el gestor"),
        ]))
        cells = [(superuser(ed), "Superusuario", "apps falsas con root"), (modules(ed), "Módulos", "módulos de ejemplo"),
                 (settings(ed), "Ajustes", "como con root")]
        if ed == "kitsune":
            cells.append((settings(ed, scrolled=True), "Ajustes (más abajo)", "el apartado de SuSFS"))
        (out / f"{ed}_pantallas.html").write_text(sheet(f"{who}: superusuario, módulos y ajustes", banner, cells))


if __name__ == "__main__":
    build_all(Path(sys.argv[1] if len(sys.argv) > 1 else "mockups"))
    print("html written")
