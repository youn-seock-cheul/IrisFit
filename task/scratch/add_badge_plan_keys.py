import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text_loc = f.read()

# Add plan badge keys to stringsKo
plan_ko = """        "badge_plan_free" to "FREE",
        "badge_plan_trial" to "PRO 체험 D-%d",
        "badge_plan_member" to "PRO · 동반자",
        "badge_plan_host" to "PRO · 호스트",
        "membership_guide_title" to "IrisFit 멤버십 안내",
        "membership_status_free" to "현재 무료 버전을 이용 중입니다",
        "membership_status_trial" to "90일 무료 체험 중 (잔여 %d일)",
        "membership_status_host" to "유료 Pro 멤버십 (주 결제자)",
        "membership_status_member" to "패밀리 공유로 Pro 혜택을 이용 중입니다",
        "membership_trial_notice" to "※ 체험 기간 중에는 동반자 초대가 불가합니다.",
        "membership_member_notice" to "※ 직접 유료 구독 시 독자적으로 3명을 초대할 수 있습니다.",
        "membership_member_upgrade_btn" to "나도 주 결제자로 전환하고 3명 초대하기",
"""

plan_en = """        "badge_plan_free" to "FREE",
        "badge_plan_trial" to "PRO Trial D-%d",
        "badge_plan_member" to "PRO · Member",
        "badge_plan_host" to "PRO · Host",
        "membership_guide_title" to "IrisFit Membership Guide",
        "membership_status_free" to "Currently using the Free version",
        "membership_status_trial" to "90-day Free Trial (%d days left)",
        "membership_status_host" to "Paid Pro Membership (Host)",
        "membership_status_member" to "Enjoying Pro benefits via Family Share",
        "membership_trial_notice" to "※ Inviting companions is not available during trial.",
        "membership_member_notice" to "※ Subscribe directly to invite 3 companions of your own.",
        "membership_member_upgrade_btn" to "Upgrade to Host & Invite 3 Friends",
"""

plan_ja = """        "badge_plan_free" to "FREE",
        "badge_plan_trial" to "PRO体験 D-%d",
        "badge_plan_member" to "PRO · メンバー",
        "badge_plan_host" to "PRO · ホスト",
        "membership_guide_title" to "IrisFitメンバーシップ案内",
        "membership_status_free" to "現在無料版をご利用中です",
        "membership_status_trial" to "90日間無料体験中（残り%d日）",
        "membership_status_host" to "有料Proメンバーシップ（ホスト）",
        "membership_status_member" to "ファミリー共有でPro特典を利用中です",
        "membership_trial_notice" to "※ 体験期間中はメンバーの招待ができません。",
        "membership_member_notice" to "※ 自分で購読すると新たに3人を招待できます。",
        "membership_member_upgrade_btn" to "ホストにアップグレードして3人招待する",
"""

plan_es = """        "badge_plan_free" to "FREE",
        "badge_plan_trial" to "Prueba PRO D-%d",
        "badge_plan_member" to "PRO · Miembro",
        "badge_plan_host" to "PRO · Anfitrión",
        "membership_guide_title" to "Guía de Membresía IrisFit",
        "membership_status_free" to "Usando la versión gratuita",
        "membership_status_trial" to "Prueba de 90 días (%d días restantes)",
        "membership_status_host" to "Membresía Pro Pagada (Anfitrión)",
        "membership_status_member" to "Disfrutando de Pro vía Family Share",
        "membership_trial_notice" to "※ No se pueden invitar acompañantes en la prueba.",
        "membership_member_notice" to "※ Suscríbete directamente para invitar a 3 acompañantes.",
        "membership_member_upgrade_btn" to "Convertirse en Anfitrión e invitar a 3 amigos",
"""

plan_zh = """        "badge_plan_free" to "FREE",
        "badge_plan_trial" to "PRO 体验 D-%d",
        "badge_plan_member" to "PRO · 成员",
        "badge_plan_host" to "PRO · 主办人",
        "membership_guide_title" to "IrisFit 会员指南",
        "membership_status_free" to "当前使用免费版",
        "membership_status_trial" to "90天免费体验（剩余%d天）",
        "membership_status_host" to "付费 Pro 会员（主办人）",
        "membership_status_member" to "通过家庭共享享受 Pro 特权",
        "membership_trial_notice" to "※ 体验期间无法邀请同伴。",
        "membership_member_notice" to "※ 直接订阅即可独立邀请3人。",
        "membership_member_upgrade_btn" to "升级为主办人并邀请3人",
"""

plan_fr = """        "badge_plan_free" to "FREE",
        "badge_plan_trial" to "Essai PRO J-%d",
        "badge_plan_member" to "PRO · Membre",
        "badge_plan_host" to "PRO · Hôte",
        "membership_guide_title" to "Guide d'Abonnement IrisFit",
        "membership_status_free" to "Vous utilisez la version gratuite",
        "membership_status_trial" to "Essai gratuit de 90 jours (%d j. restants)",
        "membership_status_host" to "Abonnement Pro Payant (Hôte)",
        "membership_status_member" to "Profite des avantages Pro via Family Share",
        "membership_trial_notice" to "※ L'invitation de compagnons est impossible durant l'essai.",
        "membership_member_notice" to "※ Abonnez-vous pour inviter 3 compagnons à vous.",
        "membership_member_upgrade_btn" to "Devenir Hôte et inviter 3 amis",
"""

def inject(text, target, payload):
    idx = text.find(target)
    if idx != -1:
        return text[:idx + len(target)] + "\n" + payload + text[idx + len(target):]
    return text

text_loc = inject(text_loc, "internal val stringsKo = mapOf(", plan_ko)
text_loc = inject(text_loc, "internal val stringsEn = mapOf(", plan_en)
text_loc = inject(text_loc, "internal val stringsJa = mapOf(", plan_ja)
text_loc = inject(text_loc, "internal val stringsEs = mapOf(", plan_es)
text_loc = inject(text_loc, "internal val stringsZh = mapOf(", plan_zh)
text_loc = inject(text_loc, "internal val stringsFr = mapOf(", plan_fr)

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text_loc)

print("Plan badge and membership keys added to all 6 languages!")
