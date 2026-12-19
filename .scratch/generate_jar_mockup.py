import os
from PIL import Image, ImageDraw, ImageFilter

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def apply_knit_texture(mask_img, base_color):
    w, h = mask_img.size
    tex = Image.new('RGBA', (w, h), base_color)
    draw = ImageDraw.Draw(tex)
    darker = (max(0, base_color[0]-40), max(0, base_color[1]-40), max(0, base_color[2]-40), 255)
    for i in range(0, w, 8):
        draw.line([(i, 0), (i, h)], fill=darker, width=2)
    for i in range(0, h, 8):
        draw.line([(0, i), (w, i)], fill=darker, width=2)
    tex = tex.filter(ImageFilter.GaussianBlur(1))

    sh = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(sh).ellipse([w*0.2, h*0.2, w*1.5, h*1.5], fill=(0,0,0, 90))
    sh = sh.filter(ImageFilter.GaussianBlur(15))
    tex = Image.alpha_composite(tex, sh)

    res = Image.new('RGBA', (w, h), (0,0,0,0))
    res.paste(tex, (0,0), mask_img)
    return res

def draw_jar_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    snow_body = (252, 250, 248, 255)  # Warm, organic white
    snow_shadow = (210, 195, 185, 255)
    blush_color = (255, 150, 160, 140)
    eye_color = (40, 35, 30, 255)
    carrot_color = (255, 130, 40, 255)
    hat_red = (210, 60, 70, 255)

    cx = 256

    if stage >= 0:
        shadow = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shadow).ellipse([120, 420, 392, 460], fill=(0,0,0, 45))
        shadow = shadow.filter(ImageFilter.GaussianBlur(12))
        img = Image.alpha_composite(img, shadow)

    if stage >= 1:
        # Create a Jar-shaped (Moon Jar / 항아리) smooth organic body
        # We use a custom path instead of simple ellipses
        body_layer = Image.new('RGBA', (512, 512), (0,0,0,0))
        bd = ImageDraw.Draw(body_layer)

        # Jar shape coordinates (smooth bezier-like curve using polygon with many points)
        # Top neck: narrow, Middle: wide and round, Bottom: slightly narrower flat base
        pts = [
            (166, 190), (346, 190), # Neck
            (366, 220), (396, 270), (406, 320), # Right curve out
            (386, 380), (346, 420), (296, 440), # Right curve in to base
            (216, 440), (166, 420), (126, 380), # Left curve in to base
            (106, 320), (116, 270), (146, 220)  # Left curve out
        ]
        bd.polygon(pts, fill=snow_body)
        body_layer = body_layer.filter(ImageFilter.GaussianBlur(2)) # Smooth edges

        # Apply volume shading (AO and highlights) to jar shape
        shade = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shade).ellipse([220, 260, 450, 480], fill=(0,0,0,40))
        ImageDraw.Draw(shade).ellipse([50, 150, 250, 350], fill=(255,255,255,180))
        shade = shade.filter(ImageFilter.GaussianBlur(25))

        body_layer = Image.alpha_composite(body_layer, shade)

        # Mask back to jar shape
        mask = Image.new('L', (512, 512), 0)
        ImageDraw.Draw(mask).polygon(pts, fill=255)
        mask = mask.filter(ImageFilter.GaussianBlur(2))

        final_body = Image.new('RGBA', (512, 512), (0,0,0,0))
        final_body.paste(body_layer, (0,0), mask)

        img = Image.alpha_composite(img, final_body)

    if stage >= 2:
        # Organic, soft round arms blending into the jar
        d.ellipse([90, 260, 150, 320], fill=snow_body, outline=snow_shadow, width=2)
        d.ellipse([362, 260, 422, 320], fill=snow_body, outline=snow_shadow, width=2)

    if stage >= 3:
        # Head (Soft organic sphere, overlapping neck seamlessly)
        hw, hh = 230, 200
        # Shadow cast by head
        h_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(h_sh).ellipse([160, 200, 352, 250], fill=(0,0,0,30))
        h_sh = h_sh.filter(ImageFilter.GaussianBlur(12))
        img = Image.alpha_composite(img, h_sh)

        head_layer = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(head_layer).ellipse([cx-hw//2, 20, cx+hw//2, 20+hh], fill=snow_body)

        shade = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shade).ellipse([cx, 80, cx+hw, 80+hh], fill=(0,0,0,35))
        ImageDraw.Draw(shade).ellipse([cx-hw, -20, cx, 100], fill=(255,255,255,180))
        shade = shade.filter(ImageFilter.GaussianBlur(20))
        head_layer = Image.alpha_composite(head_layer, shade)

        mask = Image.new('L', (512, 512), 0)
        ImageDraw.Draw(mask).ellipse([cx-hw//2, 20, cx+hw//2, 20+hh], fill=255)

        final_head = Image.new('RGBA', (512, 512), (0,0,0,0))
        final_head.paste(head_layer, (0,0), mask)
        img = Image.alpha_composite(img, final_head)

    if stage >= 4:
        d = ImageDraw.Draw(img)
        # Soft Blush
        blush = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(blush).ellipse([160, 140, 210, 170], fill=blush_color)
        ImageDraw.Draw(blush).ellipse([302, 140, 352, 170], fill=blush_color)
        blush = blush.filter(ImageFilter.GaussianBlur(8))
        img = Image.alpha_composite(img, blush)

        # Eyes
        d.ellipse([185, 115, 201, 131], fill=eye_color)
        d.ellipse([311, 115, 327, 131], fill=eye_color)
        # Highlights
        d.ellipse([189, 118, 193, 122], fill=(255,255,255,255))
        d.ellipse([315, 118, 319, 122], fill=(255,255,255,255))

        # Nose (Soft cone)
        d.ellipse([243, 132, 269, 150], fill=carrot_color)
        d.polygon([(243, 141), (230, 155), (256, 141)], fill=carrot_color)

        # Smile
        d.arc([235, 145, 277, 165], start=20, end=160, fill=eye_color, width=3)

    if stage >= 5:
        # TILTED SCARF (Knit)
        scarf_layer = Image.new('RGBA', (512, 512), (0,0,0,0))
        s_mask = Image.new('L', (512, 512), 0)
        sm_d = ImageDraw.Draw(s_mask)
        # Flowing organic curve for scarf
        sm_d.rounded_rectangle([130, 205, 390, 245], radius=20, fill=255)
        sm_d.rounded_rectangle([140, 230, 190, 310], radius=15, fill=255)

        scarf_tex = apply_knit_texture(s_mask, hat_red)
        scarf_layer.paste(scarf_tex, (0,0), scarf_tex)
        scarf_layer = scarf_layer.rotate(-8, center=(cx, 220), resample=Image.BICUBIC)
        img = Image.alpha_composite(img, scarf_layer)

        # TILTED HAT
        hat_layer = Image.new('RGBA', (512, 512), (0,0,0,0))
        h_mask = Image.new('L', (512, 512), 0)
        hm_d = ImageDraw.Draw(h_mask)
        hm_d.ellipse([146, -40, 366, 100], fill=255)
        hm_d.rectangle([146, 35, 366, 100], fill=0)

        hat_tex = apply_knit_texture(h_mask, hat_red)
        hat_layer.paste(hat_tex, (0,0), hat_tex)

        # Fluffy trim
        trim = Image.new('RGBA', (512, 512), (0,0,0,0))
        td = ImageDraw.Draw(trim)
        td.ellipse([130, 35, 382, 75], fill=(0,0,0,40))
        trim = trim.filter(ImageFilter.GaussianBlur(3))
        hat_layer = Image.alpha_composite(hat_layer, trim)

        trim2 = Image.new('RGBA', (512, 512), (0,0,0,0))
        t2d = ImageDraw.Draw(trim2)
        for x in range(135, 375, 8):
            for y in range(20, 50, 8):
                t2d.ellipse([x, y, x+22, y+22], fill=(255, 250, 240, 255))

        t_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(t_sh).ellipse([190, 40, 390, 80], fill=(0,0,0,50))
        t_sh = t_sh.filter(ImageFilter.GaussianBlur(8))
        trim2 = Image.alpha_composite(trim2, t_sh)
        hat_layer.paste(trim2, (0,0), trim2)

        # Fluffy Pom-pom leaning
        pom = Image.new('RGBA', (512, 512), (0,0,0,0))
        pd = ImageDraw.Draw(pom)
        for x in range(215, 255, 6):
            for y in range(-65, -25, 6):
                dist = ((x-235)**2 + (y+45)**2)**0.5
                if dist < 22:
                    pd.ellipse([x, y, x+15, y+15], fill=(255, 250, 240, 255))

        p_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(p_sh).ellipse([230, -55, 270, -20], fill=(0,0,0,50))
        p_sh = p_sh.filter(ImageFilter.GaussianBlur(6))
        pom = Image.alpha_composite(pom, p_sh)
        hat_layer.paste(pom, (0,0), pom)

        # Jaunty tilt
        hat_layer = hat_layer.rotate(-15, center=(cx, 35), resample=Image.BICUBIC)
        img = Image.alpha_composite(img, hat_layer)

    return img

images = []
for i in range(6):
    img = draw_jar_snowman(i)
    path = os.path.join(out_dir, f"jar_snowman_stage_{i}.webp")
    img.save(path, format='WEBP', quality=95)
    images.append(img)

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "jar_snowman_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=95)

print("Organic Jar-shaped mockups generated successfully.")
