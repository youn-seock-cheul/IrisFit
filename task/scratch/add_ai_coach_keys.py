import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"
with open(filepath_loc, "r", encoding="utf-8") as f:
    text_loc = f.read()

coach_ko = """        "buddy_chat_title" to "AI 눈 코치 아이리",
        "buddy_chat_welcome" to "안녕하세요! 눈 건강 코치 아이리예요. 오늘 눈 컨디션은 어떠신가요? 편하게 물어보세요.",
        "buddy_chip_1" to "눈이 뻑뻑하고 침침해요",
        "buddy_chip_2" to "배터리 점수 올리는 법",
        "buddy_chip_3" to "지금 딱 좋은 20초 훈련",
        "buddy_inline_cta" to "▶ 지금 바로 20초 훈련하기",
        "buddy_disclaimer" to "본 답변은 의료 진단이 아닌 일반 건강 관리 정보입니다.",
        "buddy_input_hint" to "눈 건강 관련 질문을 입력하세요...",
"""

coach_en = """        "buddy_chat_title" to "AI Eye Coach Iri",
        "buddy_chat_welcome" to "Hello! I'm Iri, your eye health coach. How are your eyes feeling today? Ask me anything.",
        "buddy_chip_1" to "My eyes feel dry and dim",
        "buddy_chip_2" to "How to increase battery score",
        "buddy_chip_3" to "Perfect 20s training for now",
        "buddy_inline_cta" to "▶ Start 20s Training Now",
        "buddy_disclaimer" to "This is general health info, not a medical diagnosis.",
        "buddy_input_hint" to "Ask about eye health...",
"""

def inject(text, target, payload):
    idx = text.find(target)
    if idx != -1:
        return text[:idx + len(target)] + "\n" + payload + text[idx + len(target):]
    return text

text_loc = inject(text_loc, "internal val stringsKo = mapOf(", coach_ko)
text_loc = inject(text_loc, "internal val stringsEn = mapOf(", coach_en)
text_loc = inject(text_loc, "internal val stringsJa = mapOf(", coach_en)
text_loc = inject(text_loc, "internal val stringsEs = mapOf(", coach_en)
text_loc = inject(text_loc, "internal val stringsZh = mapOf(", coach_en)
text_loc = inject(text_loc, "internal val stringsFr = mapOf(", coach_en)

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text_loc)

print("AI Coach keys added to all 6 languages!")
