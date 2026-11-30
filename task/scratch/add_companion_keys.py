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

companion_screen_additions = {
    "ko": {
        "paywall_select_plan_header": "플랜 선택 (언제든 변경 가능)",
        "companion_screen_title": "동반자 4명 공유 관리",
        "companion_host_title": "주 결제자: 동반자 초대 코드 생성",
        "companion_host_sub": "월 $4 결제자는 최대 4명의 가족/동반자에게 유료 기능을 공유할 수 있는 6자리 초대 코드를 생성할 수 있습니다.",
        "companion_host_btn": "내 동반자 초대 코드 생성/조회",
        "companion_guest_title": "동반자: 초대 코드 입력하기",
        "companion_guest_sub": "주 결제자에게 공유받은 6자리 초대 코드를 입력하면 동반자로 등록되어 유료 기능이 즉시 해제됩니다.",
        "companion_input_code_hint": "6자리 초대 코드 입력",
        "companion_input_email_hint": "내 이메일 주소 (선택)",
        "companion_btn_redeem": "동반자 연결 및 유료 기능 해제"
    },
    "en": {
        "paywall_select_plan_header": "Select Plan (Cancel Anytime)",
        "companion_screen_title": "1:4 Companion Share Management",
        "companion_host_title": "Host: Generate Companion Invite Code",
        "companion_host_sub": "Primary subscribers can generate a 6-digit code to share Pro features with up to 3 family members or companions.",
        "companion_host_btn": "Generate / View My Companion Code",
        "companion_guest_title": "Companion: Enter Invite Code",
        "companion_guest_sub": "Enter the 6-digit code received from the primary subscriber to unlock Pro features for free.",
        "companion_input_code_hint": "Enter 6-Digit Invite Code",
        "companion_input_email_hint": "My Email Address (Optional)",
        "companion_btn_redeem": "Link Companion & Unlock Pro"
    },
    "ja": {
        "paywall_select_plan_header": "プラン選択 (いつでも変更可能)",
        "companion_screen_title": "1:4 同伴共有管理",
        "companion_host_title": "ホスト: 同伴者招待コード生成",
        "companion_host_sub": "主決済者は最大4人の家族・同伴者にPro機能を共有できる6桁の招待コードを生成できます。",
        "companion_host_btn": "同伴者招待コードの生成/確認",
        "companion_guest_title": "同伴者: 招待コード入力",
        "companion_guest_sub": "主決済者から共有された6桁の招待コードを入力すると、同伴者として登録されPro機能が解除されます。",
        "companion_input_code_hint": "6桁の招待コードを入力",
        "companion_input_email_hint": "メールアドレス (任意)",
        "companion_btn_redeem": "同伴者連携 & Pro機能解除"
    },
    "es": {
        "paywall_select_plan_header": "Seleccionar plan (Cancela cuando quieras)",
        "companion_screen_title": "Gestión compartida 1:4",
        "companion_host_title": "Anfitrión: Generar código de invitación",
        "companion_host_sub": "El suscriptor principal puede generar un código de 6 dígitos para compartir Pro con hasta 3 familiares o compañeros.",
        "companion_host_btn": "Generar / Ver mi código de compañero",
        "companion_guest_title": "Compañero: Ingresar código de invitación",
        "companion_guest_sub": "Ingresa el código de 6 dígitos recibido del suscriptor principal para desbloquear Pro gratis.",
        "companion_input_code_hint": "Ingresa el código de 6 dígitos",
        "companion_input_email_hint": "Mi correo electrónico (Opcional)",
        "companion_btn_redeem": "Vincular compañero y desbloquear Pro"
    },
    "zh": {
        "paywall_select_plan_header": "选择套餐 (随时可变更)",
        "companion_screen_title": "1:4 同伴共享管理",
        "companion_host_title": "房主：生成同伴邀请码",
        "companion_host_sub": "主订阅用户可生成 6 位邀请码，与最多 3 位家人或同伴共享 Pro 权益。",
        "companion_host_btn": "生成 / 查看我的同伴邀请码",
        "companion_guest_title": "同伴：输入邀请码",
        "companion_guest_sub": "输入来自主订阅用户的 6 位邀请码，即可免费解锁 Pro 权益。",
        "companion_input_code_hint": "输入 6 位邀请码",
        "companion_input_email_hint": "我的电子邮箱 (可选)",
        "companion_btn_redeem": "关联同伴并解锁 Pro 权益"
    },
    "fr": {
        "paywall_select_plan_header": "Sélectionner un forfait (Annulable à tout moment)",
        "companion_screen_title": "Gestion du partage 1:4",
        "companion_host_title": "Hôte : Générer un code d'invitation",
        "companion_host_sub": "L'abonné principal peut générer un code à 6 chiffres pour partager Pro avec jusqu'à 3 proches.",
        "companion_host_btn": "Générer / Voir mon code compagnon",
        "companion_guest_title": "Compagnon : Entrer le code d'invitation",
        "companion_guest_sub": "Entrez le code à 6 chiffres reçu de l'abonné principal pour déverrouiller Pro gratuitement.",
        "companion_input_code_hint": "Entrer le code à 6 chiffres",
        "companion_input_email_hint": "Mon adresse e-mail (Optionnel)",
        "companion_btn_redeem": "Lier le compagnon & Déverrouiller Pro"
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in companion_screen_additions[lang_key].items():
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

print("Injected companion keys into AppLocalization.kt successfully!")
