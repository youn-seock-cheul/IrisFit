import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

fixed_text = re.sub(r'\\+n', '\n', text)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(fixed_text)

print("Fixed escaped newlines in AppLocalization.kt successfully!")
