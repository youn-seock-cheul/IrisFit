import os
import math
from PIL import Image, ImageDraw, ImageFilter

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def create_3d_sphere(radius, base_color, highlight_color=(255,255,255,180), shadow_color=(0,0,0,90)):
    size = radius * 2
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw.ellipse([0, 0, size, size], fill=base_color)

    hl_layer = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    hl_draw = ImageDraw.Draw(hl_layer)
    hl_r = radius * 1.2
    hl_draw.ellipse([-radius*0.2, -radius*0.2, hl_r, hl_r], fill=highlight_color)
    hl_layer = hl_layer.filter(ImageFilter.GaussianBlur(radius * 0.35))

    sh_layer = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    sh_draw = ImageDraw.Draw(sh_layer)
    sh_r = radius * 1.5
    sh_draw.ellipse([radius*0.6, radius*0.6, radius*0.6+sh_r, radius*0.6+sh_r], fill=shadow_color)
    sh_layer = sh_layer.filter(ImageFilter.GaussianBlur(radius * 0.4))

    img = Image.alpha_composite(img, hl_layer)
    img = Image.alpha_composite(img, sh_layer)

    mask = Image.new('L', (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size, size], fill=255)

    final = Image.new('RGBA', (size, size), (0,0,0,0))
    final.paste(img, (0,0), mask)

    rim = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(rim).arc([2, 2, size-2, size-2], start=180, end=270, fill=(255,255,255, 120), width=4)
    rim = rim.filter(ImageFilter.GaussianBlur(2))
    final = Image.alpha_composite(final, rim)
    return final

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

def draw_final_mix_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))

    # Premium Snowman Base Body Colors (No warm yellow, just pure cool premium white)
    snow_body = (250, 252, 255, 255)
    snow_shadow = (200, 210, 230, 255)
    blush_color = (255, 170, 180, 160)
    eye_color = (40, 40, 40, 255)
    carrot_color = (255, 140, 40, 255)

    # Warm Knit Hat/Scarf Colors
    hat_red = (220, 70, 70, 255)

    cx = 256

    # Ground shadow
    if stage >= 0:
        shadow = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shadow).ellipse([136, 410, 376, 450], fill=(0,0,0, 60))
        shadow = shadow.filter(ImageFilter.GaussianBlur(8))
        img = Image.alpha_composite(img, shadow)

    # Stage 1: Bottom Body (Premium proportions)
    if stage >= 1:
        body = create_3d_sphere(130, snow_body, shadow_color=(160, 180, 210, 120))
        img.paste(body, (126, 190), body)
        # Emblem REMOVED per instruction

    # Stage 2: Arms (Premium snowballs)
    if stage >= 2:
        arm1 = create_3d_sphere(30, snow_body, shadow_color=(160, 180, 210, 120))
        img.paste(arm1, (90, 270), arm1)
        arm2 = create_3d_sphere(30, snow_body, shadow_color=(160, 180, 210, 120))
        img.paste(arm2, (360, 270), arm2)

    # Stage 3: Head (Premium proportions)
    if stage >= 3:
        h_shadow = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(h_shadow).ellipse([160, 220, 350, 280], fill=(0,0,0,40))
        h_shadow = h_shadow.filter(ImageFilter.GaussianBlur(10))
        img = Image.alpha_composite(img, h_shadow)

        head = create_3d_sphere(115, snow_body, shadow_color=(160, 180, 210, 120))
        img.paste(head, (141, 60), head)

    # Stage 4: Face Details (Premium)
    if stage >= 4:
        d = ImageDraw.Draw(img)
        blush = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(blush).ellipse([165, 175, 205, 205], fill=blush_color)
        ImageDraw.Draw(blush).ellipse([305, 175, 345, 205], fill=blush_color)
        blush = blush.filter(ImageFilter.GaussianBlur(6))
        img = Image.alpha_composite(img, blush)

        eye1 = create_3d_sphere(12, eye_color, highlight_color=(255,255,255,255), shadow_color=(0,0,0,0))
        img.paste(eye1, (190, 150), eye1)
        eye2 = create_3d_sphere(12, eye_color, highlight_color=(255,255,255,255), shadow_color=(0,0,0,0))
        img.paste(eye2, (298, 150), eye2)

        nose = create_3d_sphere(12, carrot_color, highlight_color=(255, 200, 100, 180))
        img.paste(nose, (244, 168), nose)

        d.arc([235, 180, 277, 200], start=20, end=160, fill=eye_color, width=4)

    # Stage 5: Warm Knit Hat & Scarf tilted!
    if stage >= 5:
        # TILTED SCARF
        scarf_layer = Image.new('RGBA', (512, 512), (0,0,0,0))
        s_mask = Image.new('L', (512, 512), 0)
        sm_d = ImageDraw.Draw(s_mask)
        # Shifted slightly right and angled
        sm_d.rounded_rectangle([130, 255, 390, 295], radius=20, fill=255)
        # Tail swung to the side
        sm_d.rounded_rectangle([140, 280, 190, 360], radius=15, fill=255)

        scarf_tex = apply_knit_texture(s_mask, hat_red)
        scarf_layer.paste(scarf_tex, (0,0), scarf_tex)

        # Tilt the scarf slightly
        scarf_layer = scarf_layer.rotate(-5, center=(cx, 270), resample=Image.BICUBIC)
        img = Image.alpha_composite(img, scarf_layer)

        # TILTED HAT
        hat_layer = Image.new('RGBA', (512, 512), (0,0,0,0))

        h_mask = Image.new('L', (512, 512), 0)
        hm_d = ImageDraw.Draw(h_mask)
        hm_d.ellipse([146, -10, 366, 130], fill=255)
        hm_d.rectangle([146, 65, 366, 130], fill=0) # Make it a beanie

        hat_tex = apply_knit_texture(h_mask, hat_red)
        hat_layer.paste(hat_tex, (0,0), hat_tex)

        # Fluffy trim
        trim = Image.new('RGBA', (512, 512), (0,0,0,0))
        td = ImageDraw.Draw(trim)
        td.ellipse([130, 65, 382, 105], fill=(0,0,0,40))
        trim = trim.filter(ImageFilter.GaussianBlur(3))
        hat_layer = Image.alpha_composite(hat_layer, trim)

        trim2 = Image.new('RGBA', (512, 512), (0,0,0,0))
        t2d = ImageDraw.Draw(trim2)
        for x in range(135, 375, 8):
            for y in range(50, 80, 8):
                t2d.ellipse([x, y, x+22, y+22], fill=(255, 250, 240, 255))

        t_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(t_sh).ellipse([190, 70, 390, 110], fill=(0,0,0,50))
        t_sh = t_sh.filter(ImageFilter.GaussianBlur(8))
        trim2 = Image.alpha_composite(trim2, t_sh)
        hat_layer.paste(trim2, (0,0), trim2)

        # Fluffy Pom-pom leaning
        pom = Image.new('RGBA', (512, 512), (0,0,0,0))
        pd = ImageDraw.Draw(pom)
        for x in range(215, 255, 6):
            for y in range(-35, 5, 6):
                dist = ((x-235)**2 + (y+15)**2)**0.5
                if dist < 22:
                    pd.ellipse([x, y, x+15, y+15], fill=(255, 250, 240, 255))

        p_sh = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(p_sh).ellipse([230, -25, 270, 10], fill=(0,0,0,50))
        p_sh = p_sh.filter(ImageFilter.GaussianBlur(6))
        pom = Image.alpha_composite(pom, p_sh)
        hat_layer.paste(pom, (0,0), pom)

        # Apply jaunt tilt to the whole hat assembly
        hat_layer = hat_layer.rotate(-12, center=(cx, 65), resample=Image.BICUBIC)

        # Paste hat onto main image
        img = Image.alpha_composite(img, hat_layer)

    return img

images = []
for i in range(6):
    img = draw_final_mix_snowman(i)
    path = os.path.join(out_dir, f"final_mix_snowman_stage_{i}.webp")
    img.save(path, format='WEBP', quality=95)
    images.append(img)

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "final_mix_snowman_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=95)

print("Final Mixed Mockup (Premium Base + Jaunty Warm Knit) generated.")
