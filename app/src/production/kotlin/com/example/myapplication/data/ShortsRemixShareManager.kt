package com.example.myapplication.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.myapplication.session.AppLocalization

/**
 * 무료 회원 전용 세로형(9:16) 유튜브 쇼츠(Shorts) 리믹스 & 바이럴 공유 매니저
 */
object ShortsRemixShareManager {

    private const val VIRAL_HASHTAGS = "#EyeBattery #RechargeYourEyes #EyeCareChallenge"
    private const val STORE_DEEP_LINK = "https://play.google.com/store/apps/details?id=com.irisfit.app"

    /**
     * 9:16 세로형 쇼츠 리믹스 인증 공유 Intent 생성 및 실행
     */
    fun shareToShortsAndSns(context: Context, currentBatteryLevel: Int) {
        val lang = LanguageManager.effectiveLanguage(context)
        val shareText = AppLocalization.get(lang, "share_shorts_body_fmt")
            .format(currentBatteryLevel, VIRAL_HASHTAGS, STORE_DEEP_LINK)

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

        val shareIntent = Intent.createChooser(sendIntent, AppLocalization.get(lang, "share_shorts_chooser"))
        try {
            context.startActivity(shareIntent)
            Toast.makeText(context, AppLocalization.get(lang, "share_shorts_copied_toast"), Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(context, AppLocalization.get(lang, "share_no_app_toast"), Toast.LENGTH_SHORT).show()
        }
    }
}
