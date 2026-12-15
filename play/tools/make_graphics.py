"""Makes Play Store graphics. Usage: python make_graphics.py <raw_screens_dir> <out_dir>"""
import sys, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

raw, out = sys.argv[1], sys.argv[2]
BG, FG, PINK = (233, 221, 255), (91, 75, 154), (242, 184, 181)
FONTS = "C:/Windows/Fonts/"
def font(size, bold=True):
    for f in (["seguisb.ttf", "segoeuib.ttf"] if bold else ["segoeui.ttf"]):
        if os.path.exists(FONTS + f): return ImageFont.truetype(FONTS + f, size)
    return ImageFont.load_default()

def draw_icon_glyph(d, ox, oy, s, fg=FG, bg=BG):
    """Draws the launcher foreground (108-unit viewport) at offset ox,oy with scale s."""
    P = lambda x, y: (ox + x * s, oy + y * s)
    d.rounded_rectangle([P(34, 32), P(72, 76)], radius=5 * s, fill=fg)
    d.rectangle([P(41, 38), P(45, 70)], fill=bg)
    for y, w in ((44, 16), (51, 16), (58, 11)):
        d.rectangle([P(50, y), P(50 + w, y + 3)], fill=bg)
    d.polygon([P(60, 32), P(67, 32), P(67, 48), P(63.5, 45), P(60, 48)], fill=PINK)

# 512x512 icon: full-bleed square (Play applies its own mask). Glyph scaled from the 108 viewport.
SS = 4
icon = Image.new("RGB", (512 * SS, 512 * SS), BG)
draw_icon_glyph(ImageDraw.Draw(icon), 0, 0, 512 * SS / 108)
icon.resize((512, 512), Image.LANCZOS).save(os.path.join(out, "icon-512.png"))

# Feature graphic 1024x500
fg = Image.new("RGB", (1024 * 2, 500 * 2), BG)
d = ImageDraw.Draw(fg)
d.ellipse([1300, -300, 2400, 800], fill=(222, 207, 255))
d.ellipse([-300, 600, 500, 1400], fill=(222, 207, 255))
draw_icon_glyph(d, 60, 160, 680 / 108 * 1.0)
d.text((760, 330), "My Journal", font=font(150), fill=FG)
d.text((768, 530), "Write, reflect and prepare for therapy.", font=font(56, False), fill=(60, 50, 100))
d.text((768, 610), "Private. Stays on your phone.", font=font(56, False), fill=(60, 50, 100))
fg.resize((1024, 500), Image.LANCZOS).save(os.path.join(out, "feature-graphic.png"))

# Phone screenshots 1080x1920 (9:16) with a caption
shots = [
    ("1-journal", "Check in with your day"),
    ("2-journal-scrolled", "Questions from your own words"),
    ("3-entry", "Reflect on each entry"),
    ("6-write", "Write freely, or just speak"),
    ("4-share", "Reports for your therapist"),
    ("5-privacy", "Private by design"),
]
W, H = 1080, 1920
for i, (name, caption) in enumerate(shots, 1):
    c = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(c)
    f = font(76)
    tw = d.textlength(caption, font=f)
    d.text(((W - tw) / 2, 110), caption, font=f, fill=FG)
    sc = Image.open(os.path.join(raw, name + ".png")).convert("RGB")
    sh = 1600; sw = int(sc.width * sh / sc.height)
    sc = sc.resize((sw, sh), Image.LANCZOS)
    x, y = (W - sw) // 2, 270
    shadow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle([x, y + 12, x + sw, y + sh + 12], radius=48, fill=90)
    shadow = shadow.filter(ImageFilter.GaussianBlur(24))
    c.paste((150, 130, 200), (0, 0), shadow)
    mask = Image.new("L", (sw, sh), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, sw - 1, sh - 1], radius=48, fill=255)
    c.paste(sc, (x, y), mask)
    c.save(os.path.join(out, f"phone-{i}.png"))
print("ok")
