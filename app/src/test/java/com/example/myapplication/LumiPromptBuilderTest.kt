package com.example.myapplication

import com.example.myapplication.ai.ChatMessage
import com.example.myapplication.ai.GeminiNanoCoachManager
import com.example.myapplication.ai.LumiAction
import com.example.myapplication.ai.LumiActionRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LumiPromptBuilderTest {

    @Test
    fun buildLumiPromptKeepsLastFourMessagesAndStripsActionTags() {
        val msgs = listOf(
            ChatMessage("user", "1번째 메시지"),
            ChatMessage("coach", "[ACTION:HAPPY_POP] 2번째 루미 답변"),
            ChatMessage("user", "3번째 메시지"),
            ChatMessage("coach", "[ACTION:SPARKLE] 4번째 깜빡임 제안"),
            ChatMessage("user", "그게 좋겠다")
        )
        val prompt = GeminiNanoCoachManager.buildLumiPrompt(
            systemPrompt = GeminiNanoCoachManager.KOREAN_LUMI_SYSTEM_PROMPT,
            messages = msgs,
            contextLine = "eye_battery=94%, rests=0",
            isKorean = true
        )
        val recentSection = prompt.substringAfter("[최근 대화]")
        assertFalse("Oldest message should be dropped by takeLast(4)", recentSection.contains("1번째 메시지"))
        assertTrue(recentSection.contains("루미: 2번째 루미 답변"))
        assertTrue(recentSection.contains("사용자: 3번째 메시지"))
        assertTrue(recentSection.contains("루미: 4번째 깜빡임 제안"))
        assertTrue(recentSection.contains("사용자: 그게 좋겠다"))
        assertTrue(prompt.contains("[상태 컨텍스트]"))
        assertTrue(prompt.contains("eye_battery=94%, rests=0"))
        assertFalse("History should strip [ACTION:*] prefixes", recentSection.contains("[ACTION:"))
        assertTrue(prompt.endsWith("루미:"))
    }

    @Test
    fun koreanPromptContainsGuideRulesAndExamples() {
        val p = GeminiNanoCoachManager.KOREAN_LUMI_SYSTEM_PROMPT
        assertTrue(p.contains("아직 그건 못 봐요"))
        assertTrue(p.contains("휴식 0회거나 화면 사용 1시간 이상이면"))
        assertTrue(p.contains("[유머/장난 대응 규칙]"))
        assertTrue(p.contains("수리수리 마수리~"))
        assertTrue(p.contains("눈감아 드릴게요"))
        assertTrue(p.contains("[ACTION:HAPPY_POP]"))
        assertTrue(p.contains("[ACTION:CHEER]"))
        assertTrue(p.contains("[ACTION:SPARKLE]"))
        assertTrue(p.contains("[ACTION:ANALYZE_GLASSES]"))
    }

    @Test
    fun actionRouterDispatchesNewSixStepAndSixteenModes() {
        assertEquals(LumiAction.OpenEyeClarityCheck, LumiActionRouter.parse("바둑판 검사 해줘"))
        assertEquals(LumiAction.StartFocusShift(4), LumiActionRouter.parse("두 눈 모으기 훈련 시작"))
        assertEquals(LumiAction.StartFocusShift(6), LumiActionRouter.parse("창밖 6m 먼 곳 휴식"))
        assertEquals(LumiAction.StartSmoothPursuit(4), LumiActionRouter.parse("대각선 X자 스트레칭"))
        assertEquals(LumiAction.StartSmoothPursuit(5), LumiActionRouter.parse("달팽이 나선 운동"))
    }
}
