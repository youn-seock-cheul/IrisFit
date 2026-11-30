with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

new_text = text.replace("🔋", "").replace("  ", " ")

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(new_text)

print("Removed battery emoji from AppLocalization.kt successfully!")
