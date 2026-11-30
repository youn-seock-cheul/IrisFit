with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

fixed = text.replace("\\\\\\\\n", "\n").replace("\\\\n", "\n")

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(fixed)

print("Safely fixed newlines!")
