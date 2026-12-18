from PIL import Image, ImageDraw, ImageFilter
import os

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def draw_rounded_poly(draw, points, fill, radius=15):
    """Draw a crude rounded polygon by drawing circles at vertices and lines between them."""
    for p in points:
        draw.ellipse([p[0]-radius, p[1]-radius, p[0]+radius, p[1]+radius], fill=fill)
    for i in range(len(points)):
        p1 = points[i]
        p2 = points[(i+1)%len(points)]
        draw.line([p1, p2], fill=fill, width=radius*2)
    draw.polygon(points, fill=fill)

def apply_shading(img):
    """Apply a simple soft shading gradient to simulate clay rim light/shadow."""
    width, height = img.size
    shadow = Image.new('RGBA', img.size, (0,0,0,0))
    d = ImageDraw.Draw(shadow)

    # Global soft shadow gradient from bottom-left
    for y in range(height):
        for x in range(width):
            alpha = img.getpixel((x,y))[3]
            if alpha > 0:
                dist_from_bl = ((x - 0)**2 + (y - height)**2)**0.5
                shade_val = int(min(60, dist_from_bl * 0.1))
                shadow.putpixel((x,y), (0, 0, 0, shade_val))

    shadow_blurred = shadow.filter(ImageFilter.GaussianBlur(15))
    return Image.alpha_composite(img, shadow_blurred)

def draw_clay_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    clay_base = (245, 245, 240, 255) # Matte clay off-white
    clay_shadow = (220, 215, 210, 255)
    carrot_color = (235, 130, 50, 255)
    branch_color = (80, 50, 30, 255)
    button_color = (60, 40, 30, 255)

    cx = 256

    if stage >= 1:
        # Base body: somewhat asymmetrical, chunky clay polygon
        base_points = [(cx-110, 450), (cx+90, 460), (cx+115, 340), (cx+60, 280), (cx-90, 300)]
        draw_rounded_poly(d, base_points, clay_base, 35)

    if stage >= 2:
        # Mid body: asymmetrical
        mid_points = [(cx-85, 310), (cx+70, 330), (cx+80, 230), (cx-60, 190)]
        draw_rounded_poly(d, mid_points, clay_base, 30)

        # Buttons
        d.ellipse([cx, 260, cx+15, 275], fill=button_color)
        d.ellipse([cx-5, 210, cx+10, 225], fill=button_color)

    if stage >= 3:
        # Head: boxy/rounded clay shape
        head_points = [(cx-90, 190), (cx+50, 210), (cx+60, 110), (cx-80, 80)]
        draw_rounded_poly(d, head_points, clay_base, 30)

    if stage >= 4:
        # Eyes
        d.ellipse([cx+10, 120, cx+25, 135], fill=button_color)
        d.ellipse([cx+40, 110, cx+55, 125], fill=button_color)

        # Carrot nose (pointing right)
        d.polygon([(cx+25, 140), (cx+85, 155), (cx+25, 165)], fill=carrot_color)
        d.ellipse([cx+20, 140, cx+30, 165], fill=carrot_color) # rounded base

        # Branch arm (right side)
        d.line([(cx+70, 210), (cx+140, 160)], fill=branch_color, width=12)
        d.line([(cx+115, 178), (cx+115, 140)], fill=branch_color, width=10)

        # Branch arm (left side, slightly visible)
        d.line([(cx-80, 220), (cx-130, 190)], fill=branch_color, width=10)

    # Apply global clay shading to the whole figure
    img = apply_shading(img)

    return img

images = []
for i in range(6):
    img = draw_clay_snowman(i)
    path = os.path.join(out_dir, f"clay_snowman_stage_{i}.webp")
    img.save(path, format='WEBP', quality=90)
    images.append(img)

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "clay_snowman_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=90)

print("Clay styling mockups generated.")
