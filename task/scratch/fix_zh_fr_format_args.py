import re

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "r", encoding="utf-8") as f:
    text = f.read()

def get_map(var_name):
    pattern = r'internal val ' + var_name + r'\s*=\s*mapOf\((.*?)\)\n\n'
    m = re.search(pattern, text, re.DOTALL)
    if not m:
        return {}
    res = {}
    for line in m.group(1).splitlines():
        line = line.strip()
        if line.startswith('"'):
            idx = line.find('" to "')
            if idx != -1:
                k = line[1:idx]
                v = line[idx+6:]
                if v.endswith('",'):
                    v = v[:-2]
                elif v.endswith('"'):
                    v = v[:-1]
                res[k] = v
    return res

ko = get_map("stringsKo")
en = get_map("stringsEn")

fmt_regex = re.compile(r'%[ds]|\%\.1f')

# Fixes for ZH & FR based on EN's exact format arguments
zh_overrides = {
    "fmt_rest_completed": "%d 次 (%d秒)",
    "camera_exam_too_close": "距离太近 (%dcm)！请稍微退后。",
    "camera_exam_too_far": "距离太远 (%dcm)！请稍微靠近。",
    "camera_exam_stage_level_fmt": "阶段 %d / %d (视标指数: %s)",
    "camera_exam_result_acuity_fmt": "推测指数 %s",
    "camera_exam_result_score_fmt": "答对 %d / %d个 · 眼电量 +10%% 充能！",
    "cheer_inbox_new_arrived": "收到新雪花！(%d个)",
    "check_last_level": "最后观察阶段: %d",
    "check_trial": "大小阶段 %d · 响应 %d / 3"
}

fr_overrides = {
    "fmt_rest_completed": "%d pauses (%ds)",
    "camera_exam_too_close": "Trop près (%dcm) ! Reculez un peu.",
    "camera_exam_too_far": "Trop loin (%dcm) ! Rapprochez-vous un peu.",
    "camera_exam_stage_level_fmt": "Étape %d / %d (Niveau : %s)",
    "camera_exam_result_acuity_fmt": "Niveau d'optotype estimé : %s",
    "camera_exam_result_score_fmt": "%d / %d réponses correctes · Recharge oculaire +10%% !",
    "cheer_inbox_new_arrived": "Nouveau flocon reçu ! (%d)",
    "check_last_level": "Dernier niveau observé : %d",
    "check_trial": "Taille niveau %d · Réponse %d / 3",
    "health_connect_disclosure_body": "Autorise la lecture du sommeil, des pas, de la randonnée, de l'eau et du pouls. Utilisé uniquement pour les calculs locaux sans envoi vers les serveurs IrisFit. Pas de mesure de lumière naturelle. Désactivable à tout moment."
}

# Update text in AppLocalization.kt
zh_map = get_map("stringsZh")
fr_map = get_map("stringsFr")

for k, v in zh_overrides.items():
    zh_map[k] = v

for k, v in fr_overrides.items():
    fr_map[k] = v

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k, v in ko.items():
        val = d.get(k, en.get(k, ko[k]))
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\n".join(lines)

new_zh_code = map_to_kotlin("stringsZh", zh_map)
new_fr_code = map_to_kotlin("stringsFr", fr_map)

# Replace in text
pattern_zh = r'    internal val stringsZh = mapOf\(.*?\)\n\n    internal val stringsFr = mapOf\(.*?\)\n\n'
m = re.search(pattern_zh, text, re.DOTALL)
if m:
    text = text[:m.start()] + new_zh_code + "\n\n" + new_fr_code + "\n\n" + text[m.end():]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as f:
    f.write(text)

print("Updated stringsZh and stringsFr with exact format args.")
