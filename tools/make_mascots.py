#!/usr/bin/env python3
"""Generates mascotas-v2.svg: Mochi, Kuro and Kitsune, with app states.

Motion rules taken from the emil-design-eng / animate / animation-performance skills:
  * animate only with purpose: a blink every few seconds (state: alive) and a one-shot sparkle
    for "root granted"; no constant bobbing on a screen people look at many times a day
  * ease-out curves (cubic-bezier(.23,1,.32,1)); only transform and opacity are animated
  * transform-origin on the eye centre (transform-box: fill-box), never on the SVG origin
  * prefers-reduced-motion: no movement, opacity only
"""
import sys

W, H = 1200, 860

CSS = """
:root { --ease-out: cubic-bezier(.23, 1, .32, 1); }
text { font-family: 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; }
.title { fill:#fff; font-size:36px; font-weight:700; letter-spacing:1px; }
.sub   { fill:#c9c3e6; font-size:17px; }
.name  { fill:#fff; font-size:24px; font-weight:700; text-anchor:middle; }
.role  { fill:#c9c3e6; font-size:14.5px; text-anchor:middle; }
.small-name { fill:#fff; font-size:19px; font-weight:700; text-anchor:middle; }
.mouth { fill:none; stroke:#2b2540; stroke-width:3; stroke-linecap:round; stroke-linejoin:round; }
.whisk { stroke:#2b2540; stroke-width:2.4; stroke-linecap:round; opacity:.45; }
.eye-dark { fill:#2b2540; }
.shine { fill:#fff; }
.nose { fill:#ff8fa8; }
.zz { fill:#c9c3e6; font-weight:700; }
.q  { fill:#ffe27a; font-weight:800; }

/* blink: eyes close in ~120 ms and reopen, every 5.5 s. transform + opacity only. */
.blink { transform-box: fill-box; transform-origin: center; animation: blink 5.5s var(--ease-out) infinite; }
.blink.late { animation-delay: 1.7s; }
@keyframes blink { 0%, 93%, 100% { transform: scaleY(1); } 96% { transform: scaleY(.08); } }

/* one-shot sparkle when root is granted: scale 0.9 -> 1, never from 0 */
.pop { transform-box: fill-box; transform-origin: center; animation: pop .5s var(--ease-out) both; }
@keyframes pop { from { opacity: 0; transform: scale(.9); } to { opacity: 1; transform: scale(1); } }
.twinkle { transform-box: fill-box; transform-origin: center; animation: twinkle 3.2s var(--ease-out) infinite; }
@keyframes twinkle { 0%, 70%, 100% { opacity: 1; transform: scale(1); } 85% { opacity: .55; transform: scale(.88); } }

@media (prefers-reduced-motion: reduce) {
  .blink, .twinkle { animation: none; }
  .pop { animation: popfade .2s ease both; }
  @keyframes popfade { from { opacity: 0; } to { opacity: 1; } }
}
"""


def grad(gid, light, base, dark):
    return (f'<radialGradient id="{gid}" cx="38%" cy="28%" r="85%">'
            f'<stop offset="0" stop-color="{light}"/><stop offset=".62" stop-color="{base}"/>'
            f'<stop offset="1" stop-color="{dark}"/></radialGradient>')


DEFS = (
    grad("gMochi", "#ffffff", "#fff7ea", "#f1dcc8") +
    grad("gHoshi", "#f4f0ff", "#cdbdfb", "#a18fe6") +
    grad("gKit", "#ffc27d", "#f4a259", "#d9803a") +
    grad("gFoxBelly", "#ffffff", "#fff4e3", "#f3d9bd") +
    '<linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2a2540"/><stop offset="1" stop-color="#191730"/></linearGradient>'
    '<radialGradient id="blush" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#ff8fab" stop-opacity=".75"/><stop offset="1" stop-color="#ff8fab" stop-opacity="0"/></radialGradient>'
    '<radialGradient id="glow" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#ffe27a" stop-opacity=".9"/><stop offset="1" stop-color="#ffe27a" stop-opacity="0"/></radialGradient>'
)


def star(cx, cy, r, fill="#ffe27a", stroke="#3a3354", cls=""):
    import math
    pts = []
    for i in range(10):
        ang = -math.pi / 2 + i * math.pi / 5
        rad = r if i % 2 == 0 else r * 0.46
        pts.append(f"{cx + rad * math.cos(ang):.1f},{cy + rad * math.sin(ang):.1f}")
    c = f' class="{cls}"' if cls else ""
    return f'<polygon{c} points="{" ".join(pts)}" fill="{fill}" stroke="{stroke}" stroke-width="3" stroke-linejoin="round"/>'


def ear(side, fill, inner, outline):
    s = -1 if side == "l" else 1
    outer = f"M{s*84},-26 Q{s*94},-98 {s*70},-114 Q{s*40},-98 {s*22},-68 Z"
    inn = f"M{s*74},-44 Q{s*80},-90 {s*68},-98 Q{s*50},-88 {s*40},-68 Z"
    return (f'<path d="{outer}" fill="{fill}" stroke="{outline}" stroke-width="4" stroke-linejoin="round"/>'
            f'<path d="{inn}" fill="{inner}"/>')


def eyes(kind, color="#2b2540", iris=None, late=False):
    cls = "blink late" if late else "blink"
    if kind == "happy":
        e = ""
        for x in (-36, 36):
            e += f'<ellipse cx="{x}" cy="6" rx="11" ry="15" fill="{color}"/>'
            if iris:
                e += f'<ellipse cx="{x}" cy="7" rx="4" ry="11" fill="#2b2540"/>'
            else:
                e += (f'<circle cx="{x-3}" cy="-0.5" r="4.4" class="shine"/>'
                      f'<circle cx="{x+4}" cy="12" r="2" class="shine" opacity=".8"/>')
        return f'<g class="{cls}">{e}</g>'
    if kind == "sleep":
        return ('<path d="M-50,8 Q-36,20 -22,8" class="mouth"/><path d="M22,8 Q36,20 50,8" class="mouth"/>')
    if kind == "confused":
        e = ('<ellipse cx="-36" cy="8" rx="11" ry="15" fill="#2b2540"/><circle cx="-39" cy="1.5" r="4.4" class="shine"/>'
             '<ellipse cx="36" cy="8" rx="8" ry="11" fill="#2b2540"/><circle cx="34" cy="3" r="3.2" class="shine"/>'
             '<path d="M-52,-18 Q-36,-26 -20,-16" class="mouth"/><path d="M22,-10 Q36,-22 52,-24" class="mouth"/>')
        return f'<g class="{cls} late">{e}</g>'
    if kind == "determined":
        return ('<g class="' + cls + '"><path d="M-54,6 Q-36,-8 -18,6" fill="none" stroke="#2b2540" stroke-width="5.5" stroke-linecap="round"/>'
                '<path d="M18,6 Q36,-8 54,6" fill="none" stroke="#2b2540" stroke-width="5.5" stroke-linecap="round"/></g>')
    return ""


def cat(gid, outline, ear_in, kind="happy", eye_color="#2b2540", iris=None, belly=None,
        mouth_color=None, cheeks=True, tail_color=None, fox=False, extras="", late=False):
    mc = f' stroke="{mouth_color}"' if mouth_color else ""
    tail = ""
    tc = tail_color or f"url(#{gid})"
    if fox:
        tail = (f'<path d="M50,138 Q132,128 128,56" fill="none" stroke="{outline}" stroke-width="40" stroke-linecap="round"/>'
                f'<path d="M50,138 Q132,128 128,56" fill="none" stroke="#f4a259" stroke-width="32" stroke-linecap="round"/>'
                f'<circle cx="128" cy="56" r="16" fill="#fff4e3"/>')
    else:
        tail = (f'<path d="M52,140 Q120,138 120,84" fill="none" stroke="{outline}" stroke-width="26" stroke-linecap="round"/>'
                f'<path d="M52,140 Q120,138 120,84" fill="none" stroke="{tc}" stroke-width="19" stroke-linecap="round"/>')
    out = f'<ellipse cx="0" cy="176" rx="82" ry="12" fill="#000" opacity=".28"/>'  # ground shadow
    out += tail
    out += f'<ellipse cx="0" cy="116" rx="66" ry="58" fill="url(#{gid})" stroke="{outline}" stroke-width="4"/>'
    if belly:
        out += f'<ellipse cx="0" cy="126" rx="38" ry="38" fill="{belly}" opacity=".9"/>'
    out += (f'<ellipse cx="-27" cy="166" rx="23" ry="14" fill="url(#{gid})" stroke="{outline}" stroke-width="3.5"/>'
            f'<ellipse cx="27" cy="166" rx="23" ry="14" fill="url(#{gid})" stroke="{outline}" stroke-width="3.5"/>')
    out += ear("l", f"url(#{gid})", ear_in, outline) + ear("r", f"url(#{gid})", ear_in, outline)
    out += f'<ellipse cx="0" cy="0" rx="98" ry="80" fill="url(#{gid})" stroke="{outline}" stroke-width="4"/>'
    if fox:
        out += (f'<path d="M-98,12 Q-70,70 0,74 Q70,70 98,12 Q60,30 0,26 Q-60,30 -98,12 Z" fill="url(#gFoxBelly)" stroke="{outline}" stroke-width="3" stroke-linejoin="round"/>')
    if cheeks:
        out += '<circle cx="-62" cy="30" r="17" fill="url(#blush)"/><circle cx="62" cy="30" r="17" fill="url(#blush)"/>'
    out += eyes(kind, eye_color, iris, late)
    out += '<polygon points="-7,23 7,23 0,32" class="nose"/>'
    out += f'<path d="M-12,40 Q-6,48 0,40 Q6,48 12,40" class="mouth"{mc}/>'
    wc = f' stroke="{mouth_color}"' if mouth_color else ""
    for sx in (-1, 1):
        out += (f'<line x1="{sx*86}" y1="28" x2="{sx*112}" y2="21" class="whisk"{wc}/>'
                f'<line x1="{sx*86}" y1="38" x2="{sx*112}" y2="41" class="whisk"{wc}/>')
    return out + extras


def at(x, y, scale, body):
    return f'<g transform="translate({x},{y}) scale({scale})">{body}</g>'


def build():
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
             f"<defs>{DEFS}</defs><style>{CSS}</style>",
             f'<rect width="{W}" height="{H}" rx="28" fill="url(#bg)"/>',
             '<text x="48" y="66" class="title">MochiSU</text>',
             '<text x="48" y="94" class="sub">Mascotas v3 · concepto animado (parpadeo cada ~5 s, chispa al conceder root) · se redibujan a mano antes de lanzar</text>']

    # --- main row ---
    mochi = cat("gMochi", "#c9ae98", "#ffc4d3", "happy")
    sakura = ('<g transform="translate(-52,-84) rotate(-18)"><path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7"/>'
              '<path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7" transform="rotate(72)"/>'
              '<path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7" transform="rotate(144)"/>'
              '<path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7" transform="rotate(216)"/>'
              '<path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7" transform="rotate(288)"/>'
              '<circle r="3.5" fill="#ff8fab"/></g>')
    parts.append(at(210, 270, 1.0, mochi + sakura))
    parts.append('<text x="210" y="498" class="name">Mochi</text>')
    parts.append('<text x="210" y="522" class="role">Principal · edición común (cualquier teléfono)</text>')
    parts.append('<text x="210" y="543" class="role">Funcionando</text>')

    hoshi_extra = ('<path d="M-52,82 Q0,108 52,82" fill="none" stroke="#4a3d8c" stroke-width="11" stroke-linecap="round"/>'
                   '<path d="M-52,82 Q0,108 52,82" fill="none" stroke="#7b67d6" stroke-width="6.5" stroke-linecap="round"/>'
                   + star(0, 108, 15, cls="twinkle"))
    hoshi = cat("gHoshi", "#5a4a9c", "#ffc4d3", "happy", belly="#efe9ff", extras=hoshi_extra)
    parts.append(at(600, 270, 1.0, hoshi))
    parts.append('<text x="600" y="498" class="name">Hoshi</text>')
    parts.append('<text x="600" y="522" class="role">Edición Hoshi · Samsung</text>')
    parts.append('<text x="600" y="543" class="role">collar con estrella = edición Samsung</text>')

    band = ('<rect x="-98" y="-46" width="196" height="26" rx="7" fill="#3a3a5e" stroke="#26264a" stroke-width="3"/>'
            '<rect x="-26" y="-49" width="52" height="32" rx="7" fill="#c9c3e6" stroke="#26264a" stroke-width="3"/>'
            '<path d="M-9,-33 Q0,-45 9,-33 Q0,-23 -9,-33 Z" fill="#3a3a5e"/>')
    kit = cat("gKit", "#b4642a", "#3a2a35", "determined", fox=True, extras=band)
    parts.append(at(990, 270, 1.0, kit))
    parts.append('<text x="990" y="498" class="name">Kitsune</text>')
    parts.append('<text x="990" y="522" class="role">Modo oculto (SuSFS) · fase 2</text>')
    parts.append('<text x="990" y="543" class="role">cinta ninja = el root no se deja ver</text>')

    # --- states row ---
    parts.append('<line x1="48" y1="580" x2="1152" y2="580" stroke="#4a4470" stroke-width="2"/>')
    parts.append('<text x="48" y="614" class="sub" font-weight="700" fill="#fff">Estados de la app</text>')

    sleep = cat("gMochi", "#c9ae98", "#ffc4d3", "sleep", cheeks=True)
    zz = ('<text x="92" y="-96" class="zz" font-size="34">z</text><text x="124" y="-128" class="zz" font-size="26">z</text>')
    parts.append(at(180, 700, .56, sleep + zz))
    parts.append('<text x="180" y="826" class="small-name">No instalado</text>')

    conf = cat("gMochi", "#c9ae98", "#ffc4d3", "confused", late=True)
    q = '<text x="96" y="-86" class="q" font-size="56">?</text><path d="M70,-6 q8,14 0,22 q-8,-8 0,-22z" fill="#8fd3ff"/>'
    parts.append(at(430, 700, .56, conf + q))
    parts.append('<text x="430" y="826" class="small-name">Kernel no responde</text>')

    ok = cat("gMochi", "#c9ae98", "#ffc4d3", "happy")
    chk = '<g transform="translate(78,-70)"><circle r="26" fill="#58d68d" stroke="#1e6f45" stroke-width="3"/><path d="M-12,1 L-3,11 L13,-9" fill="none" stroke="#fff" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/></g>'
    parts.append(at(680, 700, .56, ok + chk))
    parts.append('<text x="680" y="826" class="small-name">Funcionando</text>')

    sp = cat("gMochi", "#c9ae98", "#ffc4d3", "happy")
    sparks = ('<g class="pop"><circle cx="0" cy="0" r="140" fill="url(#glow)" opacity=".35"/>'
              + star(-92, -78, 17) + star(96, -62, 13) + star(84, 70, 10) + '</g>')
    parts.append(at(930, 700, .56, sparks + sp))
    parts.append('<text x="930" y="826" class="small-name">Root concedido</text>')

    parts.append("</svg>")
    return "\n".join(parts)


def _single_body(name):
    if name == "mochi":
        sak = ('<g transform="translate(-52,-84) rotate(-18)">' + "".join(f'<path d="M0,0 Q-9,-10 0,-19 Q9,-10 0,0 Z" fill="#ffb3c7" transform="rotate({r})"/>' for r in (0, 72, 144, 216, 288)) + '<circle r="3.5" fill="#ff8fab"/></g>')
        return cat("gMochi", "#c9ae98", "#ffc4d3", "happy") + sak
    if name == "hoshi":
        extra = ('<path d="M-52,82 Q0,108 52,82" fill="none" stroke="#4a3d8c" stroke-width="11" stroke-linecap="round"/>'
                 '<path d="M-52,82 Q0,108 52,82" fill="none" stroke="#7b67d6" stroke-width="6.5" stroke-linecap="round"/>' + star(0, 108, 15, cls="twinkle"))
        return cat("gHoshi", "#5a4a9c", "#ffc4d3", "happy", belly="#efe9ff", extras=extra)
    if name == "kitsune":
        band = ('<rect x="-98" y="-46" width="196" height="26" rx="7" fill="#3a3a5e" stroke="#26264a" stroke-width="3"/>'
                '<rect x="-26" y="-49" width="52" height="32" rx="7" fill="#c9c3e6" stroke="#26264a" stroke-width="3"/>'
                '<path d="M-9,-33 Q0,-45 9,-33 Q0,-23 -9,-33 Z" fill="#3a3a5e"/>')
        return cat("gKit", "#b4642a", "#3a2a35", "determined", fox=True, extras=band)
    raise SystemExit("unknown mascot " + name)


def build_single(name):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="-150 -140 300 330" width="600" height="660">'
            f"<defs>{DEFS}</defs><style>{CSS}</style>{_single_body(name)}</svg>")


def build_banner():
    parts = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1280 380" width="1280" height="380">',
             f"<defs>{DEFS}</defs><style>{CSS}"
             ".big{fill:#fff;font-size:92px;font-weight:800;letter-spacing:2px}.tag{fill:#d9d3f5;font-size:28px}.tag2{fill:#a9a1d6;font-size:20px}</style>",
             '<rect width="1280" height="380" rx="30" fill="url(#bg)"/>',
             '<circle cx="1010" cy="190" r="230" fill="#8a7bd6" opacity=".10"/>',
             '<text x="70" y="170" class="big">MochiSU</text>',
             '<text x="76" y="222" class="tag">Kernel-based root for Android</text>',
             '<text x="76" y="268" class="tag2">Three apps, one codebase</text>',
             '<text x="76" y="300" class="tag2">Mochi: any phone  ·  Hoshi: Samsung  ·  Kitsune: SuSFS</text>',
             '<text x="76" y="340" class="tag2" opacity=".75">Tested on a Galaxy A06, a Poco F1 and a Galaxy A56</text>']
    for x, n in ((850, "mochi"), (1015, "hoshi"), (1180, "kitsune")):
        parts.append(f'<g transform="translate({x},170) scale(.56)">{_single_body(n)}</g>')
    parts.append("</svg>")
    return "\n".join(parts)


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "single":
        open(sys.argv[3], "w").write(build_single(sys.argv[2])); sys.exit()
    if len(sys.argv) > 2 and sys.argv[1] == "banner":
        open(sys.argv[2], "w").write(build_banner()); sys.exit()
    out = sys.argv[1] if len(sys.argv) > 1 else "mascotas-v2.svg"
    open(out, "w").write(build())
    print("wrote", out)
