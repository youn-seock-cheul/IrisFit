import re

filepath = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

missing_ko = """        "gallery_title" to "스노우 갤러리 (아트토이 컬렉션)",
        "gallery_badge_fmt" to "%d개 수집",
        "gallery_archive_btn" to "✨ 갤러리에 보관하고 새 눈사람 시작",
        "snowman_theme_01_title" to "No.01 포레스트 베리",
        "snowman_theme_02_title" to "No.02 코지 캐시미어",
        "snowman_theme_03_title" to "No.03 문라이트 펄",
        "snowman_theme_04_title" to "No.04 미스티 라벤더",
        "snowman_theme_05_title" to "No.05 딥 슬립 에디션",
        "snowman_theme_06_title" to "No.06 오로라 크리스탈",
        "gallery_archived_toast" to "🎉 눈사람이 스노우 갤러리에 영구 보관되었습니다!",
"""

missing_en = """        "gallery_title" to "Snow Gallery (Art Toy Collection)",
        "gallery_badge_fmt" to "%d Collected",
        "gallery_archive_btn" to "✨ Archive to Gallery & Start New Snowman",
        "snowman_theme_01_title" to "No.01 Forest Berry",
        "snowman_theme_02_title" to "No.02 Cozy Cashmere",
        "snowman_theme_03_title" to "No.03 Moonlight Pearl",
        "snowman_theme_04_title" to "No.04 Misty Lavender",
        "snowman_theme_05_title" to "No.05 Deep Sleep Edition",
        "snowman_theme_06_title" to "No.06 Aurora Crystal",
        "gallery_archived_toast" to "🎉 Snowman archived to Snow Gallery!",
"""

# Insert into stringsKo
target_ko = "internal val stringsKo = mapOf("
idx_ko = text.find(target_ko)
if idx_ko != -1:
    insert_pos = idx_ko + len(target_ko)
    text = text[:insert_pos] + "\n" + missing_ko + text[insert_pos:]

# Insert into stringsEn
target_en = "internal val stringsEn = mapOf("
idx_en = text.find(target_en)
if idx_en != -1:
    insert_pos = idx_en + len(target_en)
    text = text[:insert_pos] + "\n" + missing_en + text[insert_pos:]

for target_name in ["internal val stringsJa = mapOf(", "internal val stringsEs = mapOf("]:
    idx = text.find(target_name)
    if idx != -1:
        insert_pos = idx + len(target_name)
        text = text[:insert_pos] + "\n" + missing_en + text[insert_pos:]

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Added Art Toy Gallery keys to AppLocalization.kt!")
