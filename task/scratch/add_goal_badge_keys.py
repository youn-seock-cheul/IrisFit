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
ja = get_map("stringsJa")
es = get_map("stringsEs")
zh = get_map("stringsZh")
fr = get_map("stringsFr")

goal_badge_additions = {
    "ko": {
        "badge_plan_host": "Pro 방장 👑",
        "badge_plan_member": "Pro 멤버 👥",
        "badge_plan_trial": "Pro 90일 체험 D-%d",
        "badge_plan_free": "기본 평생무료 🔒",
        "goal_lvl_1_title": "Lv.1 입문: 눈 배터리 50% 이상 유지",
        "goal_lvl_1_desc": "오늘 눈 배터리를 50% 이상으로 유지하세요.",
        "goal_lvl_2_title": "Lv.2 기초: 하루 30초 눈 휴식 1회",
        "goal_lvl_2_desc": "오늘 30초간 눈 휴식을 최소 1회 달성하세요.",
        "goal_lvl_3_title": "Lv.3 초급: 3일 연속 눈 휴식 실천",
        "goal_lvl_3_desc": "3일 연속으로 매일 30초 이상 눈을 쉬어보세요.",
        "goal_lvl_4_title": "Lv.4 중급: 안구 운동 훈련 1회 완료",
        "goal_lvl_4_desc": "원근 조절 또는 시선 추적 훈련을 1회 완료하세요.",
        "goal_lvl_5_title": "Lv.5 실전: 눈 배터리 70% 이상 유지",
        "goal_lvl_5_desc": "오늘 하루 눈 배터리를 70% 이상 청정 상태로 유지하세요.",
        "goal_lvl_6_title": "Lv.6 숙련: 하루 30초 눈 휴식 3회",
        "goal_lvl_6_desc": "하루 동안 30초 눈 휴식을 총 3회 완주하세요.",
        "goal_lvl_7_title": "Lv.7 고수: 7일 연속 눈 휴식 완주",
        "goal_lvl_7_desc": "일주일(7일) 동안 빠짐없이 눈 휴식을 실천하세요.",
        "goal_lvl_8_title": "Lv.8 마스터: 눈 배터리 85% 이상 유지",
        "goal_lvl_8_desc": "눈 배터리를 최상 상태인 85% 이상으로 보존하세요.",
        "goal_lvl_9_title": "Lv.9 달인: 안구 운동 훈련 2회 이상",
        "goal_lvl_9_desc": "원근 조절과 시선 추적 훈련을 모두 완료하세요.",
        "goal_lvl_10_title": "Lv.10 전설: 14일 연속 완벽한 눈 보호",
        "goal_lvl_10_desc": "14일 동안 꾸준히 눈 건강 습관을 완성하세요."
    },
    "en": {
        "badge_plan_host": "Pro Host 👑",
        "badge_plan_member": "Pro Member 👥",
        "badge_plan_trial": "Pro Trial D-%d",
        "badge_plan_free": "Free Lifetime 🔒",
        "goal_lvl_1_title": "Lv.1 Novice: Keep Eye Battery 50%+",
        "goal_lvl_1_desc": "Maintain your eye battery above 50% today.",
        "goal_lvl_2_title": "Lv.2 Basic: 1 Eye Rest Today (30s)",
        "goal_lvl_2_desc": "Complete at least one 30-second eye rest today.",
        "goal_lvl_3_title": "Lv.3 Beginner: 3-Day Rest Streak",
        "goal_lvl_3_desc": "Take 30s eye rests 3 days in a row.",
        "goal_lvl_4_title": "Lv.4 Intermediate: 1 Eye Workout",
        "goal_lvl_4_desc": "Complete 1 Focus Shift or Smooth Pursuit session.",
        "goal_lvl_5_title": "Lv.5 Advanced: Keep Eye Battery 70%+",
        "goal_lvl_5_desc": "Maintain a fresh 70%+ eye battery today.",
        "goal_lvl_6_title": "Lv.6 Skilled: 3 Eye Rests Today",
        "goal_lvl_6_desc": "Complete 3 eye rests during the day.",
        "goal_lvl_7_title": "Lv.7 Expert: 7-Day Rest Streak",
        "goal_lvl_7_desc": "Maintain your daily eye rest habit for 7 straight days.",
        "goal_lvl_8_title": "Lv.8 Master: Keep Eye Battery 85%+",
        "goal_lvl_8_desc": "Keep your eye battery in peak condition at 85%+.",
        "goal_lvl_9_title": "Lv.9 Master: 2+ Eye Workouts",
        "goal_lvl_9_desc": "Complete both Focus Shift and Smooth Pursuit workouts.",
        "goal_lvl_10_title": "Lv.10 Legend: 14-Day Perfect Habit",
        "goal_lvl_10_desc": "Sustain a perfect eye care habit for 14 straight days."
    },
    "ja": {
        "badge_plan_host": "Pro ホスト 👑",
        "badge_plan_member": "Pro メンバー 👥",
        "badge_plan_trial": "Pro 無料体験 D-%d",
        "badge_plan_free": "基本 永久無料 🔒",
        "goal_lvl_1_title": "Lv.1 初心者: 目のバッテリー50%以上維持",
        "goal_lvl_1_desc": "本日、目のバッテリーを50%以上に保ちましょう。",
        "goal_lvl_2_title": "Lv.2 基礎: 本日30秒目の休憩1回",
        "goal_lvl_2_desc": "本日、30秒間の目の休憩を1回以上達成しましょう。",
        "goal_lvl_3_title": "Lv.3 初级: 3日連続目の休憩実践",
        "goal_lvl_3_desc": "3日連続で毎日30秒以上目を休めましょう。",
        "goal_lvl_4_title": "Lv.4 中級: 眼球トレーニング1回完了",
        "goal_lvl_4_desc": "遠近調節または視線追跡トレーニングを1回完了しましょう。",
        "goal_lvl_5_title": "Lv.5 実战: 目のバッテリー70%以上維持",
        "goal_lvl_5_desc": "本日1日、目のバッテリーを70%以上良好に維持しましょう。",
        "goal_lvl_6_title": "Lv.6 熟练: 本日30秒目の休憩3回",
        "goal_lvl_6_desc": "1日の間に30秒間の目の休憩を計3回完走しましょう。",
        "goal_lvl_7_title": "Lv.7 上級: 7日連続目の休憩完走",
        "goal_lvl_7_desc": "1週間(7日間)欠かさず目の休憩を実践しましょう。",
        "goal_lvl_8_title": "Lv.8 マスター: 目のバッテリー85%以上維持",
        "goal_lvl_8_desc": "目のバッテリーを最高状態の85%以上に保ちましょう。",
        "goal_lvl_9_title": "Lv.9 達人: 眼球トレーニング2回以上",
        "goal_lvl_9_desc": "遠近調節と視線追跡トレーニングを両方完了しましょう。",
        "goal_lvl_10_title": "Lv.10 伝説: 14日連続完璧な目の保護",
        "goal_lvl_10_desc": "14日間継続して目の健康習慣を完成させましょう。"
    },
    "es": {
        "badge_plan_host": "Pro Anfitrión 👑",
        "badge_plan_member": "Pro Miembro 👥",
        "badge_plan_trial": "Pro Prueba D-%d",
        "badge_plan_free": "Gratis para siempre 🔒",
        "goal_lvl_1_title": "Lv.1 Principiante: Mantén la batería al 50%+",
        "goal_lvl_1_desc": "Mantén tu batería ocular por encima del 50% hoy.",
        "goal_lvl_2_title": "Lv.2 Básico: 1 Descanso de 30s hoy",
        "goal_lvl_2_desc": "Completa al menos un descanso ocular de 30 segundos hoy.",
        "goal_lvl_3_title": "Lv.3 Inicial: Racha de descanso de 3 días",
        "goal_lvl_3_desc": "Toma descansos oculares de 30s durante 3 días seguidos.",
        "goal_lvl_4_title": "Lv.4 Intermedio: 1 Entrenamiento ocular",
        "goal_lvl_4_desc": "Completa una sesión de enfoque o seguimiento.",
        "goal_lvl_5_title": "Lv.5 Avanzado: Mantén la batería al 70%+",
        "goal_lvl_5_desc": "Mantén una batería ocular fresca al 70%+ hoy.",
        "goal_lvl_6_title": "Lv.6 Experto: 3 Descansos oculares hoy",
        "goal_lvl_6_desc": "Completa 3 descansos oculares a lo largo del día.",
        "goal_lvl_7_title": "Lv.7 Maestro: Racha de descanso de 7 días",
        "goal_lvl_7_desc": "Mantén tu hábito de descanso diario durante 7 días seguidos.",
        "goal_lvl_8_title": "Lv.8 Gran Maestro: Mantén la batería al 85%+",
        "goal_lvl_8_desc": "Conserva tu batería ocular en óptimas condiciones al 85%+.",
        "goal_lvl_9_title": "Lv.9 Leyenda: 2+ Entrenamientos oculares",
        "goal_lvl_9_desc": "Completa entrenamientos de ajuste focal y seguimiento 3D.",
        "goal_lvl_10_title": "Lv.10 Mítico: 14 Días de hábito perfecto",
        "goal_lvl_10_desc": "Mantén un hábito de cuidado ocular perfecto durante 14 días seguidos."
    },
    "zh": {
        "badge_plan_host": "Pro 房主 👑",
        "badge_plan_member": "Pro 成员 👥",
        "badge_plan_trial": "Pro 体验 D-%d",
        "badge_plan_free": "基础永久免费 🔒",
        "goal_lvl_1_title": "Lv.1 入门: 眼电量保持在 50% 以上",
        "goal_lvl_1_desc": "今天将眼健康电量保持在 50% 以上。",
        "goal_lvl_2_title": "Lv.2 基础: 今日闭眼休息 30秒 1次",
        "goal_lvl_2_desc": "今天完成至少 1 次 30 秒闭眼休息。",
        "goal_lvl_3_title": "Lv.3 初级: 连续 3 天践行护眼休息",
        "goal_lvl_3_desc": "连续 3 天每天至少让眼睛休息 30 秒。",
        "goal_lvl_4_title": "Lv.4 中级: 完成 1 次眼肌训练",
        "goal_lvl_4_desc": "完成 1 次调节聚焦或视线追踪训练。",
        "goal_lvl_5_title": "Lv.5 实战: 眼电量保持在 70% 以上",
        "goal_lvl_5_desc": "今天全天将眼电量保持在 70% 以上的清爽状态。",
        "goal_lvl_6_title": "Lv.6 熟练: 今日闭眼休息 30秒 3次",
        "goal_lvl_6_desc": "一天内累计完成 3 次 30 秒眼部休息。",
        "goal_lvl_7_title": "Lv.7 高手: 连续 7 天完成护眼休息",
        "goal_lvl_7_desc": "一整周(7天)坚持不懈地践行护眼休息。",
        "goal_lvl_8_title": "Lv.8 大师: 眼电量保持在 85% 以上",
        "goal_lvl_8_desc": "将眼电量维持在 85% 以上的最佳状态。",
        "goal_lvl_9_title": "Lv.9 达人: 完成 2 次以上眼肌训练",
        "goal_lvl_9_desc": "完成调节聚焦和视线追踪全部训练。",
        "goal_lvl_10_title": "Lv.10 传奇: 连续 14 天完美护眼",
        "goal_lvl_10_desc": "连续 14 天持之以恒地养成良好护眼习惯。"
    },
    "fr": {
        "badge_plan_host": "Pro Hôte 👑",
        "badge_plan_member": "Pro Membre 👥",
        "badge_plan_trial": "Pro Essai J-%d",
        "badge_plan_free": "Gratuit à vie 🔒",
        "goal_lvl_1_title": "Niv.1 Débutant : Garder la batterie oculaire à 50%+",
        "goal_lvl_1_desc": "Maintenez votre batterie oculaire au-dessus de 50% aujourd'hui.",
        "goal_lvl_2_title": "Niv.2 De Base : 1 Pause oculaire de 30s aujourd'hui",
        "goal_lvl_2_desc": "Effectuez au moins une pause oculaire de 30 secondes aujourd'hui.",
        "goal_lvl_3_title": "Niv.3 Élémentaire : Série de pauses de 3 jours",
        "goal_lvl_3_desc": "Faites des pauses oculaires de 30s pendant 3 jours consécutifs.",
        "goal_lvl_4_title": "Niv.4 Intermédiaire : 1 Entraînement oculaire",
        "goal_lvl_4_desc": "Effectuez une session d'accommodation ou de poursuite.",
        "goal_lvl_5_title": "Niv.5 Avancé : Garder la batterie oculaire à 70%+",
        "goal_lvl_5_desc": "Maintenez une batterie oculaire fraîche à 70%+ aujourd'hui.",
        "goal_lvl_6_title": "Niv.6 Confirmé : 3 Pauses oculaires aujourd'hui",
        "goal_lvl_6_desc": "Effectuez 3 pauses oculaires au cours de la journée.",
        "goal_lvl_7_title": "Niv.7 Expert : Série de pauses de 7 jours",
        "goal_lvl_7_desc": "Maintenez votre habitude de pause quotidienne pendant 7 jours consécutifs.",
        "goal_lvl_8_title": "Niv.8 Maître : Garder la batterie oculaire à 85%+",
        "goal_lvl_8_desc": "Conservez votre batterie oculaire dans un état optimal à 85%+.",
        "goal_lvl_9_title": "Niv.9 Légende : 2+ Entraînements oculaires",
        "goal_lvl_9_desc": "Effectuez les entraînements d'accommodation et de poursuite.",
        "goal_lvl_10_title": "Niv.10 Mythique : 14 Jours d'habitude parfaite",
        "goal_lvl_10_desc": "Maintenez une habitude de soin oculaire parfaite pendant 14 jours consécutifs."
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in goal_badge_additions[lang_key].items():
        d[k] = v

def map_to_kotlin(name, d):
    lines = [f"    internal val {name} = mapOf("]
    for k in ko.keys():
        val = d[k]
        val_escaped = val.replace('\\', '\\\\').replace('"', '\\"').replace('\n', '\\n')
        lines.append(f'        "{k}" to "{val_escaped}",')
    lines.append("    )")
    return "\n".join(lines)

new_ko = map_to_kotlin("stringsKo", ko)
new_en = map_to_kotlin("stringsEn", en)
new_ja = map_to_kotlin("stringsJa", ja)
new_es = map_to_kotlin("stringsEs", es)
new_zh = map_to_kotlin("stringsZh", zh)
new_fr = map_to_kotlin("stringsFr", fr)

body = new_ko + "\n\n" + new_en + "\n\n" + new_ja + "\n\n" + new_es + "\n\n" + new_zh + "\n\n" + new_fr + "\n\n"

pos = text.find("    fun resolveEffectiveLang")
methods = text[pos:]

full_content = "package com.example.myapplication.session\n\nobject AppLocalization {\n\n" + body + methods

with open("app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt", "w", encoding="utf-8") as out:
    out.write(full_content)

print("Injected goal and badge keys into AppLocalization.kt successfully!")
