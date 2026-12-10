import re

filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerCard3Send.kt"

with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

target_send_badge = """            // 선택된 수신 대상 뱃지
            Surface(
                color = if (currentTarget != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = if (currentTarget != null) R.drawable.ic_ms_check_circle else R.drawable.ic_ms_info),
                        contentDescription = null,
                        tint = if (currentTarget != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${sessionModel.tr("cheer_target_label")}: ${currentTarget ?: sessionModel.tr("cheer_target_none")}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (currentTarget != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }"""

if target_send_badge in text:
    text = text.replace(target_send_badge, "")
    with open(filepath, "w", encoding="utf-8") as out:
        out.write(text)
    print("Duplicate receiver row successfully removed from CheerCard3Send!")
else:
    print("Warning: target_send_badge not found")

