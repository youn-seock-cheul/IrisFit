import re

filepath_loc = "app/src/production/kotlin/com/example/myapplication/session/AppLocalization.kt"

with open(filepath_loc, "r", encoding="utf-8") as f:
    text_loc = f.read()

# Remove emojis from specific localization keys
replacements = {
    '"✨ 갤러리에 보관하고 새 눈사람 시작"': '"갤러리에 보관하고 새 눈사람 시작"',
    '"✨ Archive to Gallery & Start New Snowman"': '"Archive to Gallery & Start New Snowman"',
    '"ℹ️ 5단계 안내"': '"5단계 안내"',
    '"ℹ️ Stage Guide"': '"Stage Guide"',
    '"❄️ 따뜻한 눈송이 보내기"': '"따뜻한 눈송이 보내기"',
    '"❄️ Send Snowflake Cheer"': '"Send Snowflake Cheer"',
    '"⛄ 내 눈사람에 눈 보태주기 (친구 초대)"': '"내 눈사람에 눈 보태주기 (친구 초대)"',
    '"⛄ Help Build My Snowman (Invite)"': '"Help Build My Snowman (Invite)"'
}

for old, new in replacements.items():
    text_loc = text_loc.replace(old, new)

with open(filepath_loc, "w", encoding="utf-8") as out:
    out.write(text_loc)

# Fix CheerTab hardcoded emojis and inject Material Icons
filepath_tab = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"

with open(filepath_tab, "r", encoding="utf-8") as f:
    text_tab = f.read()

# 1. Gallery Badge: "⛄ " + sessionModel.tr("gallery_badge_fmt") -> Row with Icon
old_badge = """                        Text(
                            text = "⛄ " + sessionModel.tr("gallery_badge_fmt").format(collectionList.size),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )"""

new_badge = """                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_collections),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = sessionModel.tr("gallery_badge_fmt").format(collectionList.size),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }"""
text_tab = text_tab.replace(old_badge, new_badge)

# 2. Guide Button: Add info outline icon
old_guide = """                        Text(
                            text = sessionModel.tr("cheer_card1_guide_btn"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )"""

new_guide = """                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_info),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = sessionModel.tr("cheer_card1_guide_btn"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }"""
text_tab = text_tab.replace(old_guide, new_guide)

# 3. Gallery Archive Button: Add save icon
old_archive_btn = """                Button(
                    onClick = {
                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)
                        GlobalCheerManager.consumePendingCheerAfterArchive(context)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(sessionModel.tr("gallery_archive_btn"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }"""

new_archive_btn = """                Button(
                    onClick = {
                        val item = com.example.myapplication.data.SnowmanGalleryManager.archiveCurrentSnowman(context, recentFriends)
                        Toast.makeText(context, sessionModel.tr("gallery_archived_toast"), Toast.LENGTH_LONG).show()
                        GlobalCheerManager.resetSentCountForTesting(context)
                        GlobalCheerManager.consumePendingCheerAfterArchive(context)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_collections),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(sessionModel.tr("gallery_archive_btn"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }"""
text_tab = text_tab.replace(old_archive_btn, new_archive_btn)

with open(filepath_tab, "w", encoding="utf-8") as out:
    out.write(text_tab)

print("Emojis removed and vector icons applied to all buttons in CheerTab!")
