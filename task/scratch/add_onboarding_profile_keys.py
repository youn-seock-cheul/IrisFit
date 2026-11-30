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

additions = {
    "ko": {
        "onboarding_title": "IrisFit에 오신 것을 환영합니다! 👁️✨",
        "onboarding_sub": "눈 건강 관리를 시작하기 전, 응원과 소통에 사용할 닉네임을 정해 주세요.",
        "onboarding_input_hint": "닉네임 입력 (2~12자)",
        "onboarding_btn_start": "IrisFit 시작하기",
        "onboarding_error_length": "닉네임은 2자 이상 12자 이하로 입력해 주세요.",
        "settings_profile_row_title": "내 프로필 관리",
        "settings_profile_row_sub": "현재 닉네임: %s · 고유 태그 코드 확인 및 수정",
        "profile_dialog_title": "내 프로필 및 고유 코드 관리",
        "profile_copy_code_btn": "내 ID 복사 (%s)",
        "profile_copied_toast": "내 ID (%s)가 클립보드에 복사되었습니다!",
        "profile_btn_save": "프로필 저장"
    },
    "en": {
        "onboarding_title": "Welcome to IrisFit! 👁️✨",
        "onboarding_sub": "Before managing your eye health, set a nickname for cheers and connection.",
        "onboarding_input_hint": "Enter nickname (2-12 chars)",
        "onboarding_btn_start": "Get Started with IrisFit",
        "onboarding_error_length": "Please enter a nickname between 2 and 12 characters.",
        "settings_profile_row_title": "My Profile Management",
        "settings_profile_row_sub": "Current: %s · View & edit your unique ID tag",
        "profile_dialog_title": "Manage Profile & Unique ID",
        "profile_copy_code_btn": "Copy My ID (%s)",
        "profile_copied_toast": "My ID (%s) copied to clipboard!",
        "profile_btn_save": "Save Profile"
    },
    "ja": {
        "onboarding_title": "IrisFitへようこそ！👁️✨",
        "onboarding_sub": "目の健康管理を始める前に、応援で使用するニックネームを設定してください。",
        "onboarding_input_hint": "ニックネーム入力 (2〜12文字)",
        "onboarding_btn_start": "IrisFitを始める",
        "onboarding_error_length": "ニックネームは2文字以上12文字以下で入力してください。",
        "settings_profile_row_title": "マイプロフィール管理",
        "settings_profile_row_sub": "現在のニックネーム: %s · 固有タグコード確認・変更",
        "profile_dialog_title": "プロフィール＆固有コード管理",
        "profile_copy_code_btn": "IDをコピー (%s)",
        "profile_copied_toast": "ID (%s) がクリップボードにコピーされました！",
        "profile_btn_save": "プロフィール保存"
    },
    "es": {
        "onboarding_title": "¡Bienvenido a IrisFit! 👁️✨",
        "onboarding_sub": "Antes de empezar, elige un apodo para enviar y recibir ánimos.",
        "onboarding_input_hint": "Ingresa apodo (2-12 caracteres)",
        "onboarding_btn_start": "Comenzar IrisFit",
        "onboarding_error_length": "Ingresa un apodo entre 2 y 12 caracteres.",
        "settings_profile_row_title": "Gestión de mi perfil",
        "settings_profile_row_sub": "Actual: %s · Ver y editar tu código de ID único",
        "profile_dialog_title": "Gestionar perfil y código único",
        "profile_copy_code_btn": "Copiar mi ID (%s)",
        "profile_copied_toast": "¡Mi ID (%s) se ha copiado al portapapeles!",
        "profile_btn_save": "Guardar perfil"
    },
    "zh": {
        "onboarding_title": "欢迎来到 IrisFit！👁️✨",
        "onboarding_sub": "在开始眼健康管理前，请设置用于雪花鼓励的昵称。",
        "onboarding_input_hint": "输入昵称 (2-12字符)",
        "onboarding_btn_start": "开始体验 IrisFit",
        "onboarding_error_length": "请输入 2 到 12 个字符的昵称。",
        "settings_profile_row_title": "我的个人资料管理",
        "settings_profile_row_sub": "当前昵称：%s · 查看并修改唯一标签码",
        "profile_dialog_title": "管理个人资料及唯一代码",
        "profile_copy_code_btn": "复制我的ID (%s)",
        "profile_copied_toast": "我的 ID (%s) 已复制到剪贴板！",
        "profile_btn_save": "保存个人资料"
    },
    "fr": {
        "onboarding_title": "Bienvenue sur IrisFit ! 👁️✨",
        "onboarding_sub": "Avant de commencer, choisissez un pseudo pour envoyer et recevoir des flocons.",
        "onboarding_input_hint": "Entrez votre pseudo (2-12 car.)",
        "onboarding_btn_start": "Démarrer IrisFit",
        "onboarding_error_length": "Veuillez entrer un pseudo entre 2 et 12 caractères.",
        "settings_profile_row_title": "Gestion de mon profil",
        "settings_profile_row_sub": "Actuel : %s · Voir et modifier votre code d'ID",
        "profile_dialog_title": "Gérer le profil et le code ID",
        "profile_copy_code_btn": "Copier mon ID (%s)",
        "profile_copied_toast": "Mon ID (%s) a été copié dans le presse-papiers !",
        "profile_btn_save": "Enregistrer le profil"
    }
}

for lang_key, d in [("ko", ko), ("en", en), ("ja", ja), ("es", es), ("zh", zh), ("fr", fr)]:
    for k, v in additions[lang_key].items():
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

print("Injected onboarding & profile keys into AppLocalization.kt successfully!")
