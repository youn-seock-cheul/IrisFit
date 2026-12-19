from PIL import Image, ImageDraw, ImageFilter
import os

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def draw_premium_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Colors
    snow_body = (250, 252, 255, 255)      # Bright, slightly cool white for SSS clay
    snow_shadow = (200, 210, 230, 255)    # Cool bluish ambient shadow
    blush_color = (255, 170, 180, 160)    # Soft pink blush
    eye_color = (40, 40, 40, 255)         # Dark grey/black for eyes
    carrot_color = (255, 140, 40, 255)    # Warm orange
    hat_red = (220, 80, 90, 255)          # Soft felt red
    hat_trim = (245, 240, 235, 255)       # Fluffy off-white

    cx = 256

    if stage >= 0:
        # Ground shadow / Base
        d.ellipse([cx-120, 430, cx+120, 460], fill=(0, 0, 0, 30))

    if stage >= 1:
        # Bottom Body (Plump, round 2-tier bottom)
        d.ellipse([cx-140, 250, cx+140, 440], fill=snow_shadow)
        d.ellipse([cx-135, 250, cx+135, 435], fill=snow_body)

        # IrisFit Eye Emblem on belly
        d.ellipse([cx+10, 310, cx+50, 340], fill=(220, 230, 245, 255))
        d.ellipse([cx+25, 320, cx+35, 330], fill=(100, 140, 220, 255))

    if stage >= 2:
        # Arms (Round snowballs instead of branches)
        d.ellipse([cx-180, 290, cx-120, 350], fill=snow_body, outline=snow_shadow, width=3)
        d.ellipse([cx+120, 290, cx+180, 350], fill=snow_body, outline=snow_shadow, width=3)

    if stage >= 3:
        # Head (Large, soft round shape overlapping body)
        d.ellipse([cx-130, 90, cx+130, 310], fill=snow_shadow)
        d.ellipse([cx-125, 90, cx+125, 305], fill=snow_body)

    if stage >= 4:
        # Blush
        d.ellipse([cx-90, 220, cx-50, 250], fill=blush_color)
        d.ellipse([cx+50, 220, cx+90, 250], fill=blush_color)

        # Eyes (Wide set, cute proportions)
        d.ellipse([cx-60, 200, cx-40, 225], fill=eye_color)
        d.ellipse([cx+40, 200, cx+60, 225], fill=eye_color)

        # Eye highlights
        d.ellipse([cx-53, 205, cx-47, 212], fill=(255,255,255,255))
        d.ellipse([cx+47, 205, cx+53, 212], fill=(255,255,255,255))

        # Carrot Nose (Round, small)
        d.ellipse([cx-10, 220, cx+15, 240], fill=carrot_color)

        # Smile
        d.arc([cx-15, 240, cx+15, 255], start=20, end=160, fill=eye_color, width=4)

    if stage >= 5:
        # Scarf (Thick, wrapping around the neck)
        d.ellipse([cx-135, 275, cx+135, 325], fill=hat_red)
        d.rectangle([cx-100, 285, cx+100, 315], fill=hat_red)
        # Scarf tail
        d.polygon([(cx-110, 310), (cx-80, 310), (cx-90, 370), (cx-120, 360)], fill=hat_red)

        # Hat Body (Beanie style)
        d.ellipse([cx-110, 40, cx+110, 160], fill=hat_red)
        d.rectangle([cx-110, 100, cx+110, 140], fill=hat_red)

        # Hat Trim (Fluffy rim)
        d.ellipse([cx-125, 120, cx+125, 170], fill=hat_trim)

        # Hat Pom-pom
        d.ellipse([cx-30, 10, cx+30, 70], fill=hat_red)
        d.ellipse([cx-25, 15, cx+25, 65], fill=(240, 100, 110, 255))

    return img

images = []
for i in range(6):
    img = draw_premium_snowman(i)
    path = os.path.join(out_dir, f"premium_snowman_stage_{i}.webp")
    img.save(path, format='WEBP', quality=95)
    images.append(img)

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "premium_snowman_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=95)

print("Premium mockups generated.")
