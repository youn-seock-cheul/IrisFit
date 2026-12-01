import subprocess

# 1. Run fix_cheer_tab_final_pm_requests.py first
subprocess.run(["python", "task/scratch/fix_cheer_tab_final_pm_requests.py"], check=True)

# 2. Replace emoji in received cheer card with vector icon
filepath = "app/src/production/kotlin/com/example/myapplication/ui/CheerTab.kt"
with open(filepath, "r", encoding="utf-8") as f:
    text = f.read()

old_received_text = """                                Text(
                                    text = "❄️ ${item.maskedUserId} · ${item.message}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )"""

new_received_row = """                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_snowflake),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${item.maskedUserId} · ${item.message}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }"""

if old_received_text in text:
    text = text.replace(old_received_text, new_received_row)
else:
    print("Warning: old_received_text not found")

with open(filepath, "w", encoding="utf-8") as out:
    out.write(text)

print("Received cheer vector icon applied successfully!")
