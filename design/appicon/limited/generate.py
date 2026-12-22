"""Generate Kardo limited-edition app icons — Fine series (Tactile Neo-Pop, 簡約精緻).

Run: python3 design/appicon/limited/generate.py
Outputs kardo-icon-limited-fine-*.svg plus showcase.html in this folder.
Glyph: Lucide "scan-barcode" (ISC License), same as kardo-icon-v1.svg.
"""
from pathlib import Path

OUT = Path(__file__).parent
INK = "#18181B"
GOLD = "#E8C15A"
CREAM = "#FAF7F0"

GLYPH_PATHS = """
    <path d="M3 7V5a2 2 0 0 1 2-2h2"/>
    <path d="M17 3h2a2 2 0 0 1 2 2v2"/>
    <path d="M21 17v2a2 2 0 0 1-2 2h-2"/>
    <path d="M7 21H5a2 2 0 0 1-2-2v-2"/>
    <path d="M8 7v10"/>
    <path d="M12 7v10"/>
    <path d="M17 7v10"/>"""


def svg(body, comment):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="1080" height="1080" viewBox="0 0 108 108">\n'
            f'  <!-- {comment} Glyph: Lucide "scan-barcode" (ISC License). -->\n  {body}\n</svg>\n')


def fine(bg, fill, stroke, shadow, ink, sw=2):
    """42dp 卡匣置中、細描邊、2.5 短硬陰影，只保留卡匣與掃描圖形。"""
    stroke_attr = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return "\n  ".join([
        f'<rect width="108" height="108" fill="{bg}"/>',
        f'<rect x="33.5" y="33.5" width="42" height="42" rx="9" fill="{shadow}"/>',
        f'<rect x="31" y="31" width="42" height="42" rx="9" fill="{fill}"{stroke_attr}/>',
        f'<g transform="translate(37.6 37.6) scale(1.2)" fill="none" stroke="{ink}" stroke-width="1.7" '
        f'stroke-linecap="round" stroke-linejoin="round">{GLYPH_PATHS}\n  </g>',
    ])


def px_card(dx, dy, color):
    """3dp 網格的階梯圓角卡匣。"""
    return (f'<rect x="{33 + dx}" y="{30 + dy}" width="39" height="45" fill="{color}"/>'
            f'<rect x="{30 + dx}" y="{33 + dy}" width="45" height="39" fill="{color}"/>')


PX_GLYPH = [  # 像素版 scan-barcode：四角括號＋三條條碼
    (39, 39, 9, 3), (39, 39, 3, 9), (57, 39, 9, 3), (63, 39, 3, 9),
    (39, 63, 9, 3), (39, 57, 3, 9), (57, 63, 9, 3), (63, 57, 3, 9),
    (45, 45, 3, 15), (51, 45, 3, 15), (57, 45, 3, 15),
]


def px_fine(bg, fill, shadow, ink):
    return "\n  ".join([
        '<g shape-rendering="crispEdges">',
        f'<rect width="108" height="108" fill="{bg}"/>',
        px_card(3, 3, shadow), px_card(0, 0, fill),
        "".join(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{ink}"/>' for x, y, w, h in PX_GLYPH),
        '</g>',
    ])


EDITIONS = [
    ("noir-gold", "黑金", "Noir Gold", "深墨底、金色細描邊與短硬陰影",
     fine("#111113", INK, GOLD, GOLD, GOLD)),
    ("champagne", "香檳白", "Champagne", "奶油底、白卡匣、香檳金硬陰影",
     fine("#EFE9DC", "#FFFFFF", INK, "#C9A54A", INK)),
    ("midnight", "午夜", "Midnight", "深墨底、無描邊白卡匣、黃色硬陰影",
     fine("#141316", "#FFFFFF", None, "#FFD43B", INK)),
    ("pixel", "像素", "Pixel", "深墨底、奶油色像素卡匣、金色硬陰影",
     px_fine(INK, CREAM, GOLD, INK)),
    ("stealth", "全黑", "Stealth", "同色系黑：低調描邊與更深的影子",
     fine("#1C1C1F", "#1C1C1F", "#3F3F46", "#0A0A0B", CREAM, sw=1.5)),
    ("supporter", "贊助者限定", "Supporter", "實心金卡匣＋深金影子，不加任何徽章",
     fine("#111113", GOLD, None, "#8C6D1F", INK)),
]

tiles = []
for slug, zh, en, desc, body in EDITIONS:
    content = svg(body, f"Kardo Limited Fine: {en}.")
    (OUT / f"kardo-icon-limited-fine-{slug}.svg").write_text(content)
    icon = lambda shape: f'<div class="icon {shape}"><svg viewBox="0 0 108 108">{body}</svg></div>'
    tiles.append(f'''<div class="tile">
      <div class="row">{icon('squircle')}{icon('circle')}{icon('small squircle')}</div>
      <div class="name">{zh} <span>{en}</span></div><div class="desc">{desc}</div></div>''')

(OUT / "showcase.html").write_text(f'''<!doctype html><html><head><meta charset="utf-8"><style>
body{{margin:0;background:#F6F0DF;font-family:"PingFang TC","Noto Sans TC",sans-serif;color:{INK};padding:40px}}
h1{{margin:0 0 4px;font-size:30px}} p.sub{{margin:0 0 28px;color:#52525B}}
.grid{{display:grid;grid-template-columns:repeat(3,1fr);gap:22px}}
.tile{{background:#FFFDF7;border:2px solid {INK};border-radius:18px;box-shadow:4px 4px 0 {INK};padding:20px}}
.row{{display:flex;gap:14px;align-items:flex-end}}
.icon{{width:96px;height:96px;overflow:hidden}} .icon svg{{width:150%;height:150%;margin:-25%}}
.squircle{{border-radius:24px}} .circle{{border-radius:50%}} .small{{width:48px;height:48px;border-radius:12px}}
.name{{margin-top:14px;font-weight:800;font-size:19px}} .name span{{font-weight:600;color:#52525B;font-size:14px}}
.desc{{font-size:13px;color:#52525B;margin-top:4px}}
</style></head><body><h1>Kardo 限定圖示 · Fine 簡約精緻系列</h1>
<p class="sub">Tactile Neo-Pop · 零模糊硬陰影 · 每款展示：方圓角遮罩／圓形遮罩／小尺寸</p>
<div class="grid">{"".join(tiles)}</div></body></html>''')
print("done")
