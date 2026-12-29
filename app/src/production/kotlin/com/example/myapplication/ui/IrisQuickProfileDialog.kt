package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import com.example.myapplication.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.myapplication.data.FirebaseCheerRepository
import com.example.myapplication.data.GlobalCheerManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.data.AppFontScaleManager
import com.example.myapplication.data.AppFontScaleStep
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.ProfileAvatarManager
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.session.AppLocalization
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.ui.theme.AppColorTone
import com.example.myapplication.ui.theme.irisColorScheme

val LocalQuickProfileLauncher = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Circular cropped face portrait of one of the 12-Zodiac 3D Snowman characters.
 * Zooms cleanly onto the knitted-hat animal face in the upper-center of the artwork.
 */
@Composable
fun ZodiacFaceAvatar(
    themeId: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    selected: Boolean = false
) {
    val spec = remember(themeId) { SnowmanZodiacCatalog.forThemeId(themeId) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        locked -> MaterialTheme.colorScheme.outlineVariant
        else -> spec.accentColor.copy(alpha = if (isDark) 0.72f else 0.55f)
    }
    val borderWidth = if (selected) 2.2.dp else 1.25.dp
    val bgTint = if (isDark) {
        spec.accentDark.copy(alpha = 0.34f)
    } else {
        spec.glowColor.copy(alpha = 0.52f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgTint, CircleShape)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val moodDrawable = ProfileAvatarManager.moodDrawableResOrNull(themeId)
        val isOriginLumi = themeId == ProfileAvatarManager.ORIGIN_LUMI_ID
        if (moodDrawable != null) {
            Image(
                painter = painterResource(id = moodDrawable),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .alpha(if (locked) 0.32f else 1f)
            )
        } else {
            Image(
                painter = painterResource(id = spec.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = if (isOriginLumi) BiasAlignment(0f, -0.06f) else BiasAlignment(0f, -0.58f),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val zoom = if (isOriginLumi) 1.24f else 1.48f
                        scaleX = zoom
                        scaleY = zoom
                    }
                    .alpha(if (locked) 0.32f else 1f)
            )
        }
    }
}

/**
 * Sleek circular top-right 12-Zodiac mini profile button shown across all 5 tabs.
 * Tapping opens IrisQuickProfileDialog (12-Zodiac Face + Text Size + Color Tone).
 */
@Composable
fun IrisProfileAvatarButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val launcher = LocalQuickProfileLauncher.current
    LaunchedEffect(Unit) {
        SnowmanGalleryManager.init(context)
        ProfileAvatarManager.init(context)
    }
    val selectedId by ProfileAvatarManager.selectedZodiacId.collectAsState()
    val collected by SnowmanGalleryManager.collectionList.collectAsState()
    val unlockedIds = remember(collected) { ProfileAvatarManager.unlockedZodiacIds(collected) }
    val effectiveId = ProfileAvatarManager.resolveEffectiveZodiacId(selectedId, unlockedIds)
    val lang = AppLocalization.resolveEffectiveLang(LanguageManager.effectiveLanguage(context))
    val cdText = AppLocalization.get(lang, "quick_profile_avatar_cd")
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Box(
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = cdText }
            .clickable(enabled = launcher != null) { launcher?.invoke() },
        contentAlignment = Alignment.Center
    ) {
        ZodiacFaceAvatar(
            themeId = effectiveId,
            size = 38.dp
        )
        // Subtle micro tune indicator at bottom-right so users immediately discover quick display controls
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(16.dp)
                .clip(CircleShape)
                .background(if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

/**
 * Quick Profile & Display Personalization Dialog:
 * 1. 12-Zodiac Face Avatar Picker (Option B: Starter 3 + Collected Snowman Unlocks)
 * 2. 1-Tap Font Scale Selector (100% / 115% / 130%)
 * 3. 1-Tap Color Tone Palette (6 tones, Pro tones link to Paywall)
 */
@Composable
fun IrisQuickProfileDialog(
    sessionModel: GuidedSessionViewModel,
    onOpenPaywall: () -> Unit,
    onNavigateToCheer: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    LaunchedEffect(Unit) {
        SnowmanGalleryManager.init(context)
        ProfileAvatarManager.init(context)
    }

    val selectedId by ProfileAvatarManager.selectedZodiacId.collectAsState()
    val collected by SnowmanGalleryManager.collectionList.collectAsState()
    val unlockedIds = remember(collected) { ProfileAvatarManager.unlockedZodiacIds(collected) }
    val effectiveId = ProfileAvatarManager.resolveEffectiveZodiacId(selectedId, unlockedIds)
    val currentFontStep by AppFontScaleManager.currentStep.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val systemDark = isSystemInDarkTheme()

    val liveNick by GlobalCheerManager.myNicknameState.collectAsState()
    val currentNickname = liveNick.ifBlank { prefs.userNickname.trim().ifBlank { sessionModel.tr("cheer_default_user") } }
    var isEditingName by remember { mutableStateOf(false) }
    var nameInput by remember(currentNickname) { mutableStateOf(currentNickname) }
    var isSavingName by remember { mutableStateOf(false) }

    val activeSpec = remember(effectiveId) { SnowmanZodiacCatalog.forThemeId(effectiveId) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp
        ) {
            val profileScrollState = rememberScrollState()
            IrisScrollMoreBox(
                scrollState = profileScrollState,
                fadeColor = MaterialTheme.colorScheme.surface,
                bottomPadding = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(profileScrollState)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                // 1. Header: Active Zodiac Portrait + Pure Nickname + Inline Name Editor + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZodiacFaceAvatar(
                        themeId = effectiveId,
                        size = 52.dp,
                        selected = true
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = sessionModel.tr("quick_profile_title"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentNickname,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isEditingName) {
                                OutlinedButton(
                                    onClick = {
                                        nameInput = currentNickname
                                        isEditingName = true
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 28.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(11.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    IrisAdaptiveButtonLabel(
                                        text = sessionModel.tr("btn_change_name"),
                                        baseFontSize = 11.sp,
                                        minFontSizeSp = 10f,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = sessionModel.tr(activeSpec.titleKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = sessionModel.tr("btn_close"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isEditingName) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { if (it.length <= 16) nameInput = it },
                                placeholder = { Text(sessionModel.tr("hint_enter_new_nickname"), fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = nameInput.trim()
                                    if (clean.isNotBlank()) {
                                        isSavingName = true
                                        val toastMsg = sessionModel.tr("profile_saved_toast_fmt").format(clean)
                                        GlobalCheerManager.updateMyProfile(context, clean, prefs.userTagCode) { _, _ ->
                                            isSavingName = false
                                            isEditingName = false
                                            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                enabled = nameInput.trim().isNotBlank() && !isSavingName,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (isSavingName) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(sessionModel.tr("btn_save"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = { isEditingName = false },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(sessionModel.tr("btn_cancel"), fontSize = 12.sp)
                            }
                        }
                    }

                    // 4 Lumi Mood Avatars (always unlocked starter expressions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileAvatarManager.MOOD_AVATAR_IDS.forEach { moodId ->
                            val isMoodSelected = effectiveId == moodId
                            val moodTitle = sessionModel.tr(ProfileAvatarManager.moodTitleKey(moodId))
                            Surface(
                                onClick = {
                                    ProfileAvatarManager.selectZodiac(context, moodId, unlockedIds)
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("quick_profile_avatar_changed_fmt").format(moodTitle),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMoodSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isMoodSelected) 1.6.dp else 1.dp,
                                    color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ZodiacFaceAvatar(
                                        themeId = moodId,
                                        size = 44.dp,
                                        selected = isMoodSelected
                                    )
                                    Text(
                                        text = moodTitle.substringBefore(" ("),
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isMoodSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // 2. Lumi & 12 Lumi Friends Face Avatar Selector (No.00 Original Lumi + 4x3 Lumi Friends)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sessionModel.tr("quick_profile_zodiac_section"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            val unlockedFriendsCount = unlockedIds.count { it in 1..SnowmanGalleryManager.TOTAL_ZODIAC_THEMES }
                            Text(
                                text = sessionModel.tr("quick_profile_unlocked_fmt")
                                    .format(unlockedFriendsCount, SnowmanGalleryManager.TOTAL_ZODIAC_THEMES),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Featured Starter Card: No.00 Original 3D Lumi (always unlocked)
                    val originSpec = SnowmanZodiacCatalog.originLumi
                    val isOriginSelected = effectiveId == ProfileAvatarManager.ORIGIN_LUMI_ID
                    Surface(
                        onClick = {
                            ProfileAvatarManager.selectZodiac(context, originSpec.themeId, unlockedIds)
                            Toast.makeText(
                                context,
                                sessionModel.tr("quick_profile_avatar_changed_fmt")
                                    .format(sessionModel.tr(originSpec.titleKey)),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isOriginSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                        },
                        border = BorderStroke(
                            width = if (isOriginSelected) 1.6.dp else 1.dp,
                            color = if (isOriginSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZodiacFaceAvatar(
                                themeId = originSpec.themeId,
                                size = 44.dp,
                                selected = isOriginSelected
                            )
                            Text(
                                text = sessionModel.tr(originSpec.titleKey),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isOriginSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4 Lumi Mood Avatars (always unlocked starter expressions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileAvatarManager.MOOD_AVATAR_IDS.forEach { moodId ->
                            val isMoodSelected = effectiveId == moodId
                            val moodTitle = sessionModel.tr(ProfileAvatarManager.moodTitleKey(moodId))
                            Surface(
                                onClick = {
                                    ProfileAvatarManager.selectZodiac(context, moodId, unlockedIds)
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("quick_profile_avatar_changed_fmt").format(moodTitle),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMoodSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isMoodSelected) 1.6.dp else 1.dp,
                                    color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ZodiacFaceAvatar(
                                        themeId = moodId,
                                        size = 44.dp,
                                        selected = isMoodSelected
                                    )
                                    Text(
                                        text = moodTitle.substringBefore(" ("),
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isMoodSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 4 columns x 3 rows crisp circular avatar grid for the 12 Lumi Friends
                    SnowmanZodiacCatalog.all.chunked(4).forEach { rowSpecs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowSpecs.forEach { spec ->
                                val isUnlocked = spec.themeId in unlockedIds
                                val isSelected = spec.themeId == effectiveId
                                val title = sessionModel.tr(spec.titleKey)
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clickable {
                                            if (isUnlocked) {
                                                ProfileAvatarManager.selectZodiac(context, spec.themeId, unlockedIds)
                                                Toast.makeText(
                                                    context,
                                                    sessionModel.tr("quick_profile_avatar_changed_fmt").format(title),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    sessionModel.tr("quick_profile_locked_toast_fmt").format(title),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    ZodiacFaceAvatar(
                                        themeId = spec.themeId,
                                        size = 54.dp,
                                        locked = !isUnlocked,
                                        selected = isSelected
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(2.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    } else if (!isUnlocked) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(2.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4 Lumi Mood Avatars (always unlocked starter expressions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileAvatarManager.MOOD_AVATAR_IDS.forEach { moodId ->
                            val isMoodSelected = effectiveId == moodId
                            val moodTitle = sessionModel.tr(ProfileAvatarManager.moodTitleKey(moodId))
                            Surface(
                                onClick = {
                                    ProfileAvatarManager.selectZodiac(context, moodId, unlockedIds)
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("quick_profile_avatar_changed_fmt").format(moodTitle),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMoodSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isMoodSelected) 1.6.dp else 1.dp,
                                    color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ZodiacFaceAvatar(
                                        themeId = moodId,
                                        size = 44.dp,
                                        selected = isMoodSelected
                                    )
                                    Text(
                                        text = moodTitle.substringBefore(" ("),
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isMoodSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (unlockedIds.count { it > 0 } < SnowmanGalleryManager.TOTAL_ZODIAC_THEMES) {
                        Surface(
                            onClick = {
                                onDismiss()
                                onNavigateToCheer()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.4f else 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sessionModel.tr("quick_profile_go_collect"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // 3. 1-Tap Font Size Control (100% / 115% / 130%)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = sessionModel.tr("quick_profile_font_section"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFontScaleStep.entries.forEach { step ->
                            val isSelected = currentFontStep == step
                            Surface(
                                onClick = {
                                    AppFontScaleManager.setStep(context, step)
                                    val lbl = sessionModel.tr(step.labelKey)
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("font_scale_changed_toast_fmt").format(lbl, step.percentLabel),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = sessionModel.tr(step.labelKey),
                                        fontSize = when (step) {
                                            AppFontScaleStep.NORMAL -> 12.sp
                                            AppFontScaleStep.LARGE -> 13.sp
                                            AppFontScaleStep.EXTRA_LARGE -> 14.sp
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = step.percentLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 4 Lumi Mood Avatars (always unlocked starter expressions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileAvatarManager.MOOD_AVATAR_IDS.forEach { moodId ->
                            val isMoodSelected = effectiveId == moodId
                            val moodTitle = sessionModel.tr(ProfileAvatarManager.moodTitleKey(moodId))
                            Surface(
                                onClick = {
                                    ProfileAvatarManager.selectZodiac(context, moodId, unlockedIds)
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("quick_profile_avatar_changed_fmt").format(moodTitle),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMoodSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isMoodSelected) 1.6.dp else 1.dp,
                                    color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ZodiacFaceAvatar(
                                        themeId = moodId,
                                        size = 44.dp,
                                        selected = isMoodSelected
                                    )
                                    Text(
                                        text = moodTitle.substringBefore(" ("),
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isMoodSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // 4. 1-Tap Personal Color Tone Swatches
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = sessionModel.tr("quick_profile_tone_section"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    AppColorTone.entries.chunked(2).forEach { rowTones ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTones.forEach { tone ->
                                val index = AppColorTone.entries.indexOf(tone)
                                val isUnlocked = sessionModel.entitlementManager.isColorToneUnlocked(index)
                                val isSelected = sessionModel.colorTone == tone
                                val previewColor = if (tone == AppColorTone.WHITE) {
                                    Color.White
                                } else {
                                    irisColorScheme(tone, systemDark).primary
                                }

                                Surface(
                                    onClick = {
                                        if (isUnlocked) {
                                            sessionModel.selectColorTone(tone)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                sessionModel.tr("quick_profile_color_locked_toast"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            onDismiss()
                                            onOpenPaywall()
                                        }
                                    },
                                    enabled = !sessionModel.colorToneBusy,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(13.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(previewColor, CircleShape)
                                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                                        )
                                        Text(
                                            text = sessionModel.tr(tone.labelKey),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        } else if (!isUnlocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = sessionModel.tr("pro_lock_desc"),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4 Lumi Mood Avatars (always unlocked starter expressions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileAvatarManager.MOOD_AVATAR_IDS.forEach { moodId ->
                            val isMoodSelected = effectiveId == moodId
                            val moodTitle = sessionModel.tr(ProfileAvatarManager.moodTitleKey(moodId))
                            Surface(
                                onClick = {
                                    ProfileAvatarManager.selectZodiac(context, moodId, unlockedIds)
                                    Toast.makeText(
                                        context,
                                        sessionModel.tr("quick_profile_avatar_changed_fmt").format(moodTitle),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMoodSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isMoodSelected) 1.6.dp else 1.dp,
                                    color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ZodiacFaceAvatar(
                                        themeId = moodId,
                                        size = 44.dp,
                                        selected = isMoodSelected
                                    )
                                    Text(
                                        text = moodTitle.substringBefore(" ("),
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isMoodSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMoodSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    sessionModel.colorToneError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // 5. System Notification Sound Settings
                Surface(
                    onClick = {
                        GlobalCheerManager.openNotificationChannelSettings(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sessionModel.tr("settings_sys_notif_sound_title"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = sessionModel.tr("settings_sys_notif_sound_desc"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "IrisFit v${com.example.myapplication.BuildConfig.VERSION_NAME} (${com.example.myapplication.BuildConfig.VERSION_CODE})",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                }
            }
        }
    }
}
