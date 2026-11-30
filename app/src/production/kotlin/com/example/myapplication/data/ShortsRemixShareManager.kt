package com.example.myapplication.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * 무료 회원 전용 세로형(9:16) 유튜브 쇼츠(Shorts) 리믹스 & 바이럴 공유 매니저
 */
object ShortsRemixShareManager {

    private const val VIRAL_HASHTAGS = "#EyeBattery #RechargeYourEyes #EyeCareChallenge"
    private const val STORE_DEEP_LINK = "https://play.google.com/store/apps/details?id=com.eyeoverlay.app"

    /**
     * 9:16 세로형 쇼츠 리믹스 인증 공유 Intent 생성 및 실행
     */
    fun shareToShortsAndSns(context: Context, currentBatteryLevel: Int) {
        val shareText = """
            내 눈 건강 배터리 완충 완료! ($currentBatteryLevel%)
            지친 눈에 30초 상쾌한 휴식을 선물하세요 ✨

            $VIRAL_HASHTAGS
            📲 앱 다운로드: $STORE_DEEP_LINK
        """.trimIndent()

        // 1. 클립보드에 스토어 딥링크 & 해시태그 복사
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("IrisFit Shorts Link", STORE_DEEP_LINK)
        clipboard.setPrimaryClip(clip)

        // 2. 안드로이드 시스템 공유 Intent 생성
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        val shareIntent = Intent.createChooser(sendIntent, "유튜브 쇼츠 / SNS에 내 배터리 공유하기")
        try {
            context.startActivity(shareIntent)
            Toast.makeText(context, "딥링크 및 해시태그가 복사되었습니다! 쇼츠에 붙여넣어 보세요.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(context, "공유할 수 있는 앱이 설치되어 있지 않습니다.", Toast.LENGTH_SHORT).show()
        }
    }
}
