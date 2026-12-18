import os
from PIL import Image, ImageDraw, ImageFilter

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def create_3d_sphere(radius, base_color, highlight_color=(255,255,255,180), shadow_color=(0,0,0,90)):
    """Generates a pseudo-3D sphere using layered blurred ellipses (SDF approximation)."""
    size = radius * 2
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # Base circle
    draw.ellipse([0, 0, size, size], fill=base_color)

    # Inner glow / Highlight (Top Left)
    hl_layer = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    hl_draw = ImageDraw.Draw(hl_layer)
    hl_r = radius * 1.2
    hl_draw.ellipse([-radius*0.2, -radius*0.2, hl_r, hl_r], fill=highlight_color)
    hl_layer = hl_layer.filter(ImageFilter.GaussianBlur(radius * 0.35))

    # Ambient Core Shadow (Bottom Right)
    sh_layer = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    sh_draw = ImageDraw.Draw(sh_layer)
    sh_r = radius * 1.5
    sh_draw.ellipse([radius*0.6, radius*0.6, radius*0.6+sh_r, radius*0.6+sh_r], fill=shadow_color)
    sh_layer = sh_layer.filter(ImageFilter.GaussianBlur(radius * 0.4))

    # Composite layers
    img = Image.alpha_composite(img, hl_layer)
    img = Image.alpha_composite(img, sh_layer)

    # Mask out the overflow to keep a crisp edge
    mask = Image.new('L', (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size, size], fill=255)

    final = Image.new('RGBA', (size, size), (0,0,0,0))
    final.paste(img, (0,0), mask)

    # Crisp rim light
    rim = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(rim).arc([2, 2, size-2, size-2], start=180, end=270, fill=(255,255,255, 120), width=4)
    rim = rim.filter(ImageFilter.GaussianBlur(2))
    final = Image.alpha_composite(final, rim)

    return final

def draw_pro_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))

    # Draw Ground Shadow
    if stage >= 0:
        shadow = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shadow).ellipse([136, 410, 376, 450], fill=(0,0,0, 60))
        shadow = shadow.filter(ImageFilter.GaussianBlur(8))
        img = Image.alpha_composite(img, shadow)

    # Stage 1: Bottom Body
    if stage >= 1:
        body = create_3d_sphere(130, (245, 248, 255, 255), shadow_color=(160, 180, 210, 120))
        img.paste(body, (126, 190), body)

        # Emblem
        emb = create_3d_sphere(20, (200, 220, 245, 255))
        img.paste(emb, (280, 280), emb)
        pupil = create_3d_sphere(6, (80, 120, 200, 255))
        img.paste(pupil, (294, 294), pupil)

    # Stage 2: Arms (Snowballs)
    if stage >= 2:
        arm1 = create_3d_sphere(30, (245, 248, 255, 255), shadow_color=(160, 180, 210, 120))
        img.paste(arm1, (90, 270), arm1)
        arm2 = create_3d_sphere(30, (245, 248, 255, 255), shadow_color=(160, 180, 210, 120))
        img.paste(arm2, (360, 270), arm2)

    # Stage 3: Head
    if stage >= 3:
        # Cast shadow from head onto body
        h_shadow = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(h_shadow).ellipse([160, 220, 350, 280], fill=(0,0,0,40))
        h_shadow = h_shadow.filter(ImageFilter.GaussianBlur(10))
        img = Image.alpha_composite(img, h_shadow)

        head = create_3d_sphere(115, (245, 248, 255, 255), shadow_color=(160, 180, 210, 120))
        img.paste(head, (141, 60), head)

    # Stage 4: Face Details
    if stage >= 4:
        d = ImageDraw.Draw(img)
        # Blush
        blush = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(blush).ellipse([165, 175, 205, 205], fill=(255, 120, 140, 140))
        ImageDraw.Draw(blush).ellipse([305, 175, 345, 205], fill=(255, 120, 140, 140))
        blush = blush.filter(ImageFilter.GaussianBlur(6))
        img = Image.alpha_composite(img, blush)

        # Eyes (Deep black/brown with catchlights)
        eye1 = create_3d_sphere(12, (30, 25, 25, 255), highlight_color=(255,255,255,255), shadow_color=(0,0,0,0))
        img.paste(eye1, (190, 150), eye1)
        eye2 = create_3d_sphere(12, (30, 25, 25, 255), highlight_color=(255,255,255,255), shadow_color=(0,0,0,0))
        img.paste(eye2, (298, 150), eye2)

        # Carrot Nose (Cone shape simulated)
        nose = create_3d_sphere(12, (255, 140, 40, 255), highlight_color=(255, 200, 100, 180))
        img.paste(nose, (244, 168), nose)

        # Smile
        d.arc([235, 180, 277, 200], start=20, end=160, fill=(30, 25, 25, 255), width=4)

    # Stage 5: Premium Felt Hat & Scarf
    if stage >= 5:
        # Scarf
        scarf_base = Image.new('RGBA', (512, 512), (0,0,0,0))
        sd = ImageDraw.Draw(scarf_base)
        sd.rounded_rectangle([125, 245, 385, 290], radius=20, fill=(230, 60, 80, 255))
        sd.rounded_rectangle([150, 275, 200, 360], radius=15, fill=(230, 60, 80, 255))

        # Texture overlay for scarf (Noise simulation)
        noise = scarf_base.filter(ImageFilter.BoxBlur(1)) # Soften

        # Add 3D shading to scarf
        shading = Image.new('RGBA', (512, 512), (0,0,0,0))
        ImageDraw.Draw(shading).ellipse([250, 250, 400, 320], fill=(0,0,0, 60))
        shading = shading.filter(ImageFilter.GaussianBlur(15))

        scarf_final = Image.alpha_composite(scarf_base, shading)

        # Mask scarf shading
        mask = Image.new('L', (512, 512), 0)
        ImageDraw.Draw(mask).rounded_rectangle([125, 245, 385, 290], radius=20, fill=255)
        ImageDraw.Draw(mask).rounded_rectangle([150, 275, 200, 360], radius=15, fill=255)

        sf2 = Image.new('RGBA', (512, 512), (0,0,0,0))
        sf2.paste(scarf_final, (0,0), mask)
        img = Image.alpha_composite(img, sf2)

        # Hat
        hat = create_3d_sphere(105, (230, 60, 80, 255), highlight_color=(255,150,150,150), shadow_color=(100,0,0,100))
        # Mask lower half of hat to make it a beanie
        hmask = Image.new('L', (210, 210), 0)
        ImageDraw.Draw(hmask).ellipse([0,0, 210, 210], fill=255)
        ImageDraw.Draw(hmask).rectangle([0, 105, 210, 210], fill=0)

        hat_cropped = Image.new('RGBA', (210, 210), (0,0,0,0))
        hat_cropped.paste(hat, (0,0), hmask)
        img.paste(hat_cropped, (151, 10), hat_cropped)

        # Hat trim (white fluffy band)
        trim = create_3d_sphere(120, (250, 245, 240, 255), shadow_color=(150,150,150,80))
        # squash it
        trim = trim.resize((240, 60))
        img.paste(trim, (136, 95), trim)

        # Pom-pom
        pom = create_3d_sphere(35, (250, 245, 240, 255), shadow_color=(150,150,150,80))
        img.paste(pom, (221, -15), pom)

    return img

images = []
for i in range(6):
    img = draw_pro_snowman(i)
    path = os.path.join(out_dir, f"pro_snowman_stage_{i}.webp")
    img.save(path, format='WEBP', quality=95)
    images.append(img)

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "pro_snowman_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=95)

print("Pro-grade 2.5D mockups generated successfully.")
