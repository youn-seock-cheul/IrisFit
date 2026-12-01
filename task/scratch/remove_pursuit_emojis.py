import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text = f.read()

# Remove emojis from pursuit badges
text = text.replace('💻 모니터 집중 후', '모니터 집중 후')
text = text.replace('💻 After Screen Work', 'After Screen Work')
text = text.replace('💻 モニター集中後', 'モニター集中後')
text = text.replace('💻 Tras el monitor', 'Tras el monitor')
text = text.replace('💻 盯着屏幕后', '盯着屏幕后')
text = text.replace('💻 Après écran', 'Après écran')

text = text.replace('📱 스마트폰 사용 후', '스마트폰 사용 후')
text = text.replace('📱 After Smartphone Use', 'After Smartphone Use')
text = text.replace('📱 スマホ使用後', 'スマホ使用後')
text = text.replace('💻 Tras el móvil', 'Tras el móvil') # Fix copy-paste error from previous py
text = text.replace('📱 Tras el móvil', 'Tras el móvil')
text = text.replace('📱 使用智能手机后', '使用智能手机后')
text = text.replace('📱 Après smartphone', 'Après smartphone')

text = text.replace('👀 눈이 뻑뻑할 때', '눈이 뻑뻑할 때')
text = text.replace('👀 When Eyes Feel Dry', 'When Eyes Feel Dry')
text = text.replace('👀 目が乾くとき', '目が乾くとき')
text = text.replace('👀 Ojos secos', 'Ojos secos')
text = text.replace('👀 眼睛干涩时', '眼睛干涩时')
text = text.replace('👀 Yeux secs', 'Yeux secs')

text = text.replace('🌿 취침 전 힐링', '취침 전 힐링')
text = text.replace('🌿 Bedtime Healing', 'Bedtime Healing')
text = text.replace('🌿 就寝前のヒーリング', '就寝前のヒーリング')
text = text.replace('🌿 Sanación nocturna', 'Sanación nocturna')
text = text.replace('🌿 睡前治愈', '睡前治愈')
text = text.replace('🌿 Guérison nocturne', 'Guérison nocturne')


with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text)

print("Pursuit rx badge emojis removed!")
