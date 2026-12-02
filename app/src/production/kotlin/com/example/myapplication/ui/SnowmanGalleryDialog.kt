package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.SnowmanCollectionItem
import com.example.myapplication.data.SnowmanGalleryManager
import com.example.myapplication.session.AppLocalization

@Composable
fun SnowmanGalleryDialog(
    lang: String = "",
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        SnowmanGalleryManager.init(context)
    }

    val collectionList by SnowmanGalleryManager.collectionList.collectAsState()
    fun tr(key: String): String = AppLocalization.get(lang, key)

    // 6가지 아트토이 테마 정의
    val themes = listOf(
        1 to "snowman_theme_01_title",
        2 to "snowman_theme_02_title",
        3 to "snowman_theme_03_title",
        4 to "snowman_theme_04_title",
        5 to "snowman_theme_05_title",
        6 to "snowman_theme_06_title"
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⛄", fontSize = 22.sp)
                        Text(
                            text = tr("gallery_title"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = tr("gallery_badge_fmt").format(collectionList.size),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Grid Showcase (Pedestal Stand)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(themes.size, key = { it }) { index ->
                        val themeId = index + 1
                        val themeTitleKey = themes[index].second
                        val collectedItem = collectionList.find { it.themeId == themeId }

                        ArtToyPedestalCard(
                            themeId = themeId,
                            themeTitle = tr(themeTitleKey),
                            item = collectedItem,
                            tr = { tr(it) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = onDismissRequest) {
                    Text(tr("btn_close"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ArtToyPedestalCard(
    themeId: Int,
    themeTitle: String,
    item: SnowmanCollectionItem?,
    tr: (String) -> String
) {
    val isCollected = item != null

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCollected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isCollected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = Modifier.fillMaxWidth().height(210.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "No.0$themeId",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCollected) MaterialTheme.colorScheme.primary else Color.Gray
                )

                if (isCollected) {
                    Text("✨ 수집 완료", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                } else {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.Gray)
                }
            }

            // Pedestal & 3D Arttoy Figure
            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isCollected) {
                    SnowmanBuilderCanvas(progressStage = 5)
                } else {
                    // Silhouette Pedestal
                    Surface(
                        color = Color.Black.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(70.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color.LightGray)
                        }
                    }
                }
            }

            // Theme Name & Friends List
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isCollected) themeTitle else "??? (미수집)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = if (isCollected) MaterialTheme.colorScheme.onSurfaceVariant else Color.Gray
                )

                if (isCollected && item != null) {
                    Text(
                        text = "🗓️ ${item.completedAtStr}",
                        fontSize = 9.5.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "👥 ${item.friendsList.take(2).joinToString(", ")} 외",
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
