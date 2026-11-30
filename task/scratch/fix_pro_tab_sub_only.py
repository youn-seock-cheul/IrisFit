with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

lines = text.splitlines()
new_lines = []
for line in lines:
    if '"pro_tab_sub" to' in line:
        # replace any sequence of backslashes before n with \n
        import re
        fixed_line = re.sub(r'\\+n', '\n', line)
        new_lines.append(fixed_line)
    else:
        new_lines.append(line)

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write("\n".join(new_lines))

print("Fixed pro_tab_sub safely!")
