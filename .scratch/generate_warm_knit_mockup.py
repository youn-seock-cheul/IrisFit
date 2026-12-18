import os
from PIL import Image, ImageDraw, ImageFilter

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def create_squashed_3d_element(w, h, base_color, highlight_color, shadow_color):
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # Base
    draw.ellipse([0, 0, w, h], fill=base_color)

    # Highlight (Top Left, Warm)
    hl = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(hl).ellipse([-w*0.1, -h*0.1, w*1.1, h*1.1], fill=highlight_color)
    hl = hl.filter(ImageFilter.GaussianBlur(w*0.25))

    # Shadow (Bottom Right, Warm/Earth)
    sh = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(sh).ellipse([w*0.4, h*0.4, w*1.4, h*1.4], fill=shadow_color)
    sh = sh.filter(ImageFilter.GaussianBlur(w*0.3))

    # Composite
    img = Image.alpha_composite(img, hl)
    img = Image.alpha_composite(img, sh)

    # Mask to bounds
    mask = Image.new('L', (w, h), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, w, h], fill=255)

    final = Image.new('RGBA', (w, h), (0,0,0,0))
    final.paste(img, (0,0), mask)

    # Warm Rim light
    rim = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(rim).arc([2, 2, w-2, h-2], start=180, end=270, fill=(255, 250, 220, 150), width=4)
    rim = rim.filter(ImageFilter.GaussianBlur(2))
    final = Image.alpha_composite(final, rim)

    return final

def apply_knit_texture(mask_img, base_color):
    w, h = mask_img.size
    tex = Image.new('RGBA', (w, h), base_color)
    draw = ImageDraw.Draw(tex)

    # Draw knit lines (crosshatch)
    darker = (max(0, base_color[0]-40), max(0, base_color[1]-40), max(0, base_color[2]-40), 255)
    for i in range(0, w, 8):
        draw.line([(i, 0), (i, h)], fill=darker, width=2)
    for i in range(0, h, 8):
        draw.line([(0, i), (w, i)], fill=darker, width=2)

    tex = tex.filter(ImageFilter.GaussianBlur(1))

    # Add 3d shading on texture
    sh = Image.new('RGBA', (w, h), (0,0,0,0))
    ImageDraw.Draw(sh).ellipse([w*0.2, h*0.2, w*1.5, h*1.5], fill=(0,0,0, 90))
    sh = sh.filter(ImageFilter.GaussianBlur(15))
    tex = Image.alpha_composite(tex, sh)

    res = Image.new('RGBA', (w, h), (0,0,0,0))
    res.paste(tex, (0,0), mask_img)
    return res

def draw_warm_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))

    # Warm sunlight colors
    # Base: creamy white. Highlight: bright warm yellow. Shadow: peachy/orange brown
    c_base = (255, 250, 242, 255)
    c_hl = (255, 245, 210, 200)
    c_sh = (180, 150, 130, 140)

    cx = 256

    # Ground shadow (Warm, soft)
    if stage >= 0:
        shadow = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shadow).ellipse([120, 420, 392, 465], fill=(120, 100, 90, 80))
        shadow = shadow.filter(ImageFilter.GaussianBlur(12))
        img = Image.alpha_composite(img, shadow)

    # Stage 1: Squashed bottom body
    if stage >= 1:
        bw, bh = 280, 210
        body = create_squashed_3d_element(bw, bh, c_base, c_hl, c_sh)
        img.paste(body, (cx - bw//2, 230), body)
        # Eye symbol on belly removed per request

    # Stage 2: Arms
    if stage >= 2:
        aw, ah = 50, 50
        arm1 = create_squashed_3d_element(aw, ah, c_base, c_hl, c_sh)
        img.paste(arm1, (90, 300), arm1)
        arm2 = create_squashed_3d_element(aw, ah, c_base, c_hl, c_sh)
        img.paste(arm2, (372, 300), arm2)

    # Stage 3: Head (squashed, warm)
    if stage >= 3:
        # Cast shadow from head
        h_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(h_sh).ellipse([170, 230, 342, 280], fill=(120, 90, 80, 70))
        h_sh = h_sh.filter(ImageFilter.GaussianBlur(10))
        img = Image.alpha_composite(img, h_sh)

        hw, hh = 230, 190
        head = create_squashed_3d_element(hw, hh, c_base, c_hl, c_sh)
        img.paste(head, (cx - hw//2, 60), head)

    # Stage 4: Face Details
    if stage >= 4:
        d = ImageDraw.Draw(img)
        # Blush (warm peach)
        blush = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(blush).ellipse([160, 170, 210, 200], fill=(255, 140, 120, 160))
        ImageDraw.Draw(blush).ellipse([302, 170, 352, 200], fill=(255, 140, 120, 160))
        blush = blush.filter(ImageFilter.GaussianBlur(8))
        img = Image.alpha_composite(img, blush)

        # Eyes (Warm dark brown)
        ew, eh = 18, 18
        eye = create_squashed_3d_element(ew, eh, (60, 40, 30, 255), (255,255,255,200), (0,0,0,0))
        img.paste(eye, (190, 145), eye)
        img.paste(eye, (304, 145), eye)

        # Nose
        nw, nh = 26, 18
        nose = create_squashed_3d_element(nw, nh, (255, 130, 40, 255), (255, 200, 100, 200), (150, 60, 20, 150))
        img.paste(nose, (243, 165), nose)

        # Smile (brown)
        d.arc([235, 180, 277, 200], start=20, end=160, fill=(60, 40, 30, 255), width=4)

    # Stage 5: Knit Hat & Scarf
    if stage >= 5:
        hat_red = (220, 70, 70, 255)

        # Scarf base mask
        s_mask = Image.new('L', (512, 512), 0)
        sm_d = ImageDraw.Draw(s_mask)
        sm_d.rounded_rectangle([135, 225, 377, 270], radius=22, fill=255)
        sm_d.rounded_rectangle([160, 250, 210, 350], radius=15, fill=255)

        scarf_tex = apply_knit_texture(s_mask, hat_red)
        img = Image.alpha_composite(img, scarf_tex)

        # Hat body mask
        h_mask = Image.new('L', (512, 512), 0)
        hm_d = ImageDraw.Draw(h_mask)
        hm_d.ellipse([156, 20, 356, 150], fill=255)
        hm_d.rectangle([156, 85, 356, 150], fill=0)

        hat_tex = apply_knit_texture(h_mask, hat_red)
        img = Image.alpha_composite(img, hat_tex)

        # Fluffy trim (using overlapping circles)
        trim = Image.new('RGBA', (512, 512), (0,0,0,0))
        td = ImageDraw.Draw(trim)
        td.ellipse([140, 90, 372, 130], fill=(0,0,0,40))
        trim = trim.filter(ImageFilter.GaussianBlur(3))
        img = Image.alpha_composite(img, trim)

        trim2 = Image.new('RGBA', (512, 512), (0,0,0,0))
        t2d = ImageDraw.Draw(trim2)
        for x in range(145, 365, 8):
            for y in range(75, 105, 8):
                t2d.ellipse([x, y, x+22, y+22], fill=(255, 250, 240, 255))

        t_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(t_sh).ellipse([200, 95, 380, 135], fill=(0,0,0,50))
        t_sh = t_sh.filter(ImageFilter.GaussianBlur(8))
        trim2 = Image.alpha_composite(trim2, t_sh)
        img.paste(trim2, (0,0), trim2)

        # Pom-pom (Fluffy)
        pom = Image.new('RGBA', (512, 512), (0,0,0,0))
        pd = ImageDraw.Draw(pom)
        for x in range(235, 275, 6):
            for y in range(-15, 25, 6):
                dist = ((x-255)**2 + (y-5)**2)**0.5
                if dist < 22:
                    pd.ellipse([x, y, x+15, y+15], fill=(255, 250, 240, 255))

        p_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(p_sh).ellipse([250, 5, 290, 40], fill=(0,0,0,50))
        p_sh = p_sh.filter(ImageFilter.GaussianBlur(6))
        pom = Image.alpha_composite(pom, p_sh)
        img.paste(pom, (0,0), pom)

    return img

images = []
for i in range(6):
    img = draw_warm_snowman(i)
    path = os.path.join(out_dir, f"warm_snowman_stage_{i}.webp")
    img.save(path, format='WEBP', quality=95)
    images.append(img)

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "warm_snowman_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=95)

print("Warm, squashed, knit snowman mockups generated.")
