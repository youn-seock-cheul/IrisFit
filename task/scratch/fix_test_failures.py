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
zh = get_map("stringsZh")
fr = get_map("stringsFr")

# Fixes
zh["cheer_messenger_share_btn"] = "通过社交应用向好友发送鼓励"
fr["cheer_messenger_share_btn"] = "Envoyer un encouragement à un ami via messagerie"

zh["health_connect_disclosure_title"] = "允许健康数据关联"
zh["health_connect_disclosure_body"] = "允许后，将读取设备健康记录中的睡眠时间、深睡阶段、今日步数、登山记录、水分摄入量和心率。睡眠反映在初始电量(60~100%)中，步数/登山/水分反映在眼健康恢复奖励中。数据仅在本地计算使用，不会发送至IrisFit服务器。不测量日光照射本身。可随时关闭，基础屏幕使用计算将继续。"
zh["health_connect_unavailable"] = "此设备不支持健康数据关联。基础电池计算将继续。"
zh["health_permission_denied"] = "未授予权限，未开启健康数据关联。基础屏幕使用计算将继续。"

fr["health_connect_disclosure_title"] = "Autoriser la connexion des données de santé"
fr["health_connect_disclosure_body"] = "Autorise la lecture du sommeil, des pas, de la randonnée, de l'eau et du pouls. Utilisé uniquement pour les calculs locaux sans envoi vers les serveurs IrisFit. Pas de mesure de lumière naturelle. Désactivable à tout moment."
fr["health_connect_unavailable"] = "Cet appareil ne prend pas en charge la connexion des données de santé. Le calcul de batterie de base continue."
fr["health_permission_denied"] = "Autorisation non accordée pour les données de santé. Le calcul de batterie de base continue."

zh["global_challenge_body"] = "#今日30秒休息 公开挑战 · 准备中"
fr["global_challenge_body"] = "Défi public #30sDePauseAujourdhui · En préparation"

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k, v in ko.items():
        val = d.get(k, en.get(k, ko[k]))
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\n".join(lines)

new_zh_code = map_to_kotlin("stringsZh", zh)
new_fr_code = map_to_kotlin("stringsFr", fr)

# Replace in text
pattern_zh = r'    internal val stringsZh = mapOf\(.*?\)\n\n    internal val stringsFr = mapOf\(.*?\)\n\n'
m = re.search(pattern_zh, text, re.DOTALL)
if m:
    text = text[:m.start()] + new_zh_code + "\n\n" + new_fr_code + "\n\n" + text[m.end():]

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as f:
    f.write(text)

print("Updated stringsZh and stringsFr to fix test failures.")
