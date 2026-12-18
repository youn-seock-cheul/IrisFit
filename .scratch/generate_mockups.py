from PIL import Image, ImageDraw
import os

out_dir = r"C:\Users\youns\AppData\Local\Google\AndroidStudio2026.2.2\projects\irisfit_laba.63dead6f\.artifacts\01fac22a-279b-4faf-817a-ae88527c1e93\scratch"
os.makedirs(out_dir, exist_ok=True)

def draw_snowman(stage):
    img = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    snow_color = (250, 240, 245, 255) # slight berry tint
    shadow_color = (220, 200, 210, 255)
    leaf_color = (100, 200, 100, 255)

    cx = 256

    if stage >= 0:
        d.ellipse([cx - 150, 420, cx + 150, 460], fill=(230, 240, 250, 200))
        if stage == 0:
            d.ellipse([cx - 10, 400, cx + 10, 420], fill=leaf_color)

    if stage >= 1:
        d.ellipse([cx - 120, 260, cx + 120, 440], fill=snow_color, outline=shadow_color, width=3)
        if stage == 1:
            d.ellipse([cx - 15, 250, cx + 15, 270], fill=leaf_color)

    if stage >= 2:
        d.ellipse([cx - 90, 150, cx + 90, 300], fill=snow_color, outline=shadow_color, width=3)

    if stage >= 3:
        d.ellipse([cx - 65, 50, cx + 65, 170], fill=snow_color, outline=shadow_color, width=3)
        d.ellipse([cx - 25, 90, cx - 10, 110], fill=(30, 30, 30, 255))
        d.ellipse([cx + 10, 90, cx + 25, 110], fill=(30, 30, 30, 255))
        d.arc([cx - 15, 110, cx + 15, 130], start=20, end=160, fill=(30,30,30,255), width=3)

    if stage >= 4:
        d.polygon([(cx, 115), (cx + 30, 125), (cx, 120)], fill=(255, 150, 50, 255))
        d.line([(cx - 85, 220), (cx - 160, 180)], fill=(100, 50, 20, 255), width=6)
        d.line([(cx + 85, 220), (cx + 160, 180)], fill=(100, 50, 20, 255), width=6)
        d.ellipse([cx - 8, 190, cx + 8, 206], fill=(220, 50, 80, 255))
        d.ellipse([cx - 8, 230, cx + 8, 246], fill=(220, 50, 80, 255))

    if stage >= 5:
        d.ellipse([cx - 20, 30, cx + 5, 60], fill=leaf_color)
        d.ellipse([cx - 5, 35, cx + 20, 55], fill=leaf_color)
        d.ellipse([cx - 10, 25, cx + 10, 45], fill=(250, 80, 100, 255))
        d.ellipse([cx - 120, 80, cx - 100, 100], fill=(255, 200, 200, 150))
        d.ellipse([cx + 120, 200, cx + 140, 220], fill=(255, 200, 200, 150))
        d.ellipse([cx - 150, 300, cx - 130, 320], fill=(255, 200, 200, 150))

    return img

images = []
stats = []
for i in range(6):
    img = draw_snowman(i)
    path = os.path.join(out_dir, f"forest_berry_stage_{i}.webp")
    img.save(path, format='WEBP', quality=85)
    size_kb = os.path.getsize(path) / 1024.0
    images.append(img)
    stats.append((i, size_kb))

sheet = Image.new('RGBA', (512 * 6, 512), (0, 0, 0, 0))
for i, img in enumerate(images):
    sheet.paste(img, (i * 512, 0))

sheet_path = os.path.join(out_dir, "forest_berry_sheet_1x6.webp")
sheet.save(sheet_path, format='WEBP', quality=85)
sheet_kb = os.path.getsize(sheet_path) / 1024.0

print("Generation complete.")
for st, kb in stats:
    print(f"Stage {st}: {kb:.2f} KB")
print(f"Sheet: {sheet_kb:.2f} KB")
