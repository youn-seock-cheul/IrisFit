import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerCard1Snowman.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

target_small_btn = """            if (snowmanStage < 5) {
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = {
                        val shareTitle = sessionModel.tr("cheer_viral_share_btn")
                        val shareMsg = sessionModel.tr("cheer_viral_share_msg").format(myNick, snowmanStage * 20)
                        val inviteUrl = "https://irisfit.app/cheer?handle=${java.net.URLEncoder.encode(myHandle, "UTF-8")}"
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "$shareMsg ❄️\\n\\n링크를 눌러 눈사람 완성하기:\\n$inviteUrl")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, shareTitle).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            context.startActivity(shareIntent)
                            GlobalCheerManager.recordShareCooldown(context)
                        } catch (_: Exception) {}
                    },
                    modifier = Modifier.height(28.dp),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "친구 초대",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }"""

if target_small_btn in text:
    text = text.replace(target_small_btn, "")
    with open(filepath, "w", encoding="utf-8") as out:
        out.write(text)
    print("Small invite button successfully removed from CheerCard1Snowman!")
else:
    print("Warning: target_small_btn not found")
