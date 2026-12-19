import os
from PIL import Image, ImageDraw, ImageFilter

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def draw_sphere(w, h, base_color, shadow_color):
    img = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(img).ellipse([0, 0, w, h], fill=base_color)

    # Highlight
    hl = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(hl).ellipse([-w*0.1, -h*0.1, w*1.1, h*1.1], fill=(255,255,255,180))
    hl = hl.filter(ImageFilter.GaussianBlur(w*0.2))

    # Shadow
    sh = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(sh).ellipse([w*0.3, h*0.3, w*1.5, h*1.5], fill=shadow_color)
    sh = sh.filter(ImageFilter.GaussianBlur(w*0.25))

    img = Image.alpha_composite(img, hl)
    img = Image.alpha_composite(img, sh)

    # Mask
    mask = Image.new('L', (w, h), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, w, h], fill=255)

    final = Image.new('RGBA', (w, h), (0,0,0,0))
    final.paste(img, (0,0), mask)
    return final

def draw_character(ctype, angle, accessory=None):
    canvas = Image.new('RGBA', (400, 400), (0,0,0,0))
    cx, cy = 200, 200

    # Premium Matte Snow Colors
    snow_base = (250, 252, 255, 255)
    snow_sh = (205, 210, 220, 255)

    # Proportions
    if ctype == 'A': # Type A: Classic Balanced
        hw, hh = 190, 180
        bw, bh = 220, 200
        hy = 100
        by = 240
    elif ctype == 'B': # Type B: Chubby/Stable Bottom
        hw, hh = 170, 160
        bw, bh = 250, 190
        hy = 110
        by = 250
    else: # Type C: Soft Macaron (Squashed)
        hw, hh = 220, 160
        bw, bh = 240, 170
        hy = 120
        by = 250

    # Shadow on ground
    shadow = Image.new('RGBA', (400, 400), (0,0,0,0))
    ImageDraw.Draw(shadow).ellipse([cx - bw*0.6, by + bh*0.2, cx + bw*0.6, by + bh*0.45], fill=(0,0,0,30))
    shadow = shadow.filter(ImageFilter.GaussianBlur(8))
    canvas = Image.alpha_composite(canvas, shadow)

    # Draw Body
    body = draw_sphere(bw, bh, snow_base, snow_sh)
    canvas.paste(body, (cx - bw//2, by - bh//2), body)

    # Draw Head Cast Shadow
    h_sh = Image.new('RGBA', (400, 400), (0,0,0,0))
    ImageDraw.Draw(h_sh).ellipse([cx - hw//2 + 10, by - bh//2 - 20, cx + hw//2 - 10, by - bh//2 + 40], fill=(0,0,0,40))
    h_sh = h_sh.filter(ImageFilter.GaussianBlur(12))
    canvas = Image.alpha_composite(canvas, h_sh)

    # Draw Head
    head = draw_sphere(hw, hh, snow_base, snow_sh)
    canvas.paste(head, (cx - hw//2, hy - hh//2), head)

    # Features offset based on angle
    fx = cx
    if angle == 'side':
        fx = cx + int(hw * 0.25)

    # Face (Simple, comfortable, dot eyes, NO blush, NO irises)
    d = ImageDraw.Draw(canvas)
    eye_color = (45, 40, 40, 255)
    eye_r = 6
    eye_gap = 25 if angle == 'front' else 15

    # Left eye
    d.ellipse([fx - eye_gap - eye_r, hy - 15 - eye_r, fx - eye_gap + eye_r, hy - 15 + eye_r], fill=eye_color)
    # Right eye
    if angle in ['front', 'side']:
        d.ellipse([fx + eye_gap - eye_r, hy - 15 - eye_r, fx + eye_gap + eye_r, hy - 15 + eye_r], fill=eye_color)

    # Nose (Simple matte carrot)
    if angle == 'front':
        d.polygon([(fx-4, hy-2), (fx+4, hy-2), (fx, hy+15)], fill=(240, 130, 40, 255))
    else:
        d.polygon([(fx+2, hy-2), (fx+2, hy+6), (fx+25, hy+4)], fill=(240, 130, 40, 255))

    # Smile (Natural, not exaggerated)
    d.arc([fx - 12, hy + 10, fx + 12, hy + 25], start=20, end=160, fill=eye_color, width=3)

    # Accessories (Applied strictly to the existing body without modifying it)
    if accessory == 'red':
        # Scarf
        d.rounded_rectangle([cx-hw//2-5, hy+hh//2-25, cx+hw//2+5, hy+hh//2+5], radius=15, fill=(220, 70, 80, 255))
        d.rounded_rectangle([cx-30, hy+hh//2-10, cx+10, hy+hh//2+60], radius=12, fill=(220, 70, 80, 255))
        # Hat
        d.ellipse([cx-hw//2+15, hy-hh//2-30, cx+hw//2-15, hy-hh//2+40], fill=(220, 70, 80, 255))
        d.rounded_rectangle([cx-hw//2-10, hy-hh//2+10, cx+hw//2+10, hy-hh//2+45], radius=12, fill=(250, 245, 240, 255))
        d.ellipse([cx-25, hy-hh//2-50, cx+25, hy-hh//2], fill=(250, 245, 240, 255))
    elif accessory == 'blue':
        d.rounded_rectangle([cx-hw//2-5, hy+hh//2-25, cx+hw//2+5, hy+hh//2+5], radius=15, fill=(70, 130, 210, 255))
        d.rounded_rectangle([cx-hw//2+15, hy-hh//2-30, cx+hw//2-15, hy-hh//2+40], fill=(70, 130, 210, 255))
        d.rounded_rectangle([cx-hw//2-10, hy-hh//2+10, cx+hw//2+10, hy-hh//2+45], radius=12, fill=(70, 130, 210, 255))
        d.ellipse([cx-20, hy-hh//2-40, cx+20, hy-hh//2], fill=(255, 210, 60, 255))
    elif accessory == 'green':
        d.rounded_rectangle([cx-hw//2-5, hy+hh//2-25, cx+hw//2+5, hy+hh//2+5], radius=15, fill=(80, 170, 110, 255))
        d.ellipse([cx-hw//2+15, hy-hh//2-20, cx+hw//2-15, hy-hh//2+40], fill=(80, 170, 110, 255))
        d.ellipse([cx-hw//2-15, hy-hh//2+15, cx-hw//2+25, hy-hh//2+55], fill=(80, 170, 110, 255)) # ear flap
        d.ellipse([cx+hw//2-25, hy-hh//2+15, cx+hw//2+15, hy-hh//2+55], fill=(80, 170, 110, 255))

    return canvas

# Generate grid (3 columns x 3 rows)
sheet = Image.new('RGBA', (400*3, 400*3), (245, 245, 245, 255))

# Row 1: Type A, B, C (Front)
sheet.paste(draw_character('A', 'front'), (0, 0), draw_character('A', 'front'))
sheet.paste(draw_character('B', 'front'), (400, 0), draw_character('B', 'front'))
sheet.paste(draw_character('C', 'front'), (800, 0), draw_character('C', 'front'))

# Row 2: Type A, B, C (Side 45deg)
sheet.paste(draw_character('A', 'side'), (0, 400), draw_character('A', 'side'))
sheet.paste(draw_character('B', 'side'), (400, 400), draw_character('B', 'side'))
sheet.paste(draw_character('C', 'side'), (800, 400), draw_character('C', 'side'))

# Row 3: Same Body (Type A) + Different Accessories
sheet.paste(draw_character('A', 'front', 'red'), (0, 800), draw_character('A', 'front', 'red'))
sheet.paste(draw_character('A', 'front', 'blue'), (400, 800), draw_character('A', 'front', 'blue'))
sheet.paste(draw_character('A', 'front', 'green'), (800, 800), draw_character('A', 'front', 'green'))

# Add clear text labels for the presentation
d = ImageDraw.Draw(sheet)
def draw_text(xy, text):
    # Simple shadow for readability
    d.text((xy[0]+1, xy[1]+1), text, fill=(0,0,0,100))
    d.text(xy, text, fill=(50,50,50,255))

draw_text((10, 10), "[Type A] Classic Balanced (Rec.)")
draw_text((410, 10), "[Type B] Stable Chubby Base")
draw_text((810, 10), "[Type C] Soft Macaron (Squashed)")

draw_text((10, 410), "[Type A] Side View")
draw_text((410, 410), "[Type B] Side View")
draw_text((810, 410), "[Type C] Side View")

draw_text((10, 810), "[Type A + Red Beanie Set]")
draw_text((410, 810), "[Type A + Blue Pompom Set]")
draw_text((810, 810), "[Type A + Green Earflap Set]")

sheet.save(os.path.join(out_dir, "base_mascot_design_proposals.webp"), format='WEBP', quality=95)
print("Base mascot design proposals generated.")
