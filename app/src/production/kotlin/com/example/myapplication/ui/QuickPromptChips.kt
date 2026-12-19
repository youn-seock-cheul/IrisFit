package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.session.AppLocalization

@Composable
fun QuickPromptChips(
    lang: String,
    onChipClick: (String) -> Unit
) {
    val chips = listOf(
        AppLocalization.get(lang, "buddy_suggestion_font_bigger"),
        AppLocalization.get(lang, "buddy_suggestion_1"),
        AppLocalization.get(lang, "buddy_suggestion_2"),
        AppLocalization.get(lang, "buddy_suggestion_3")
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        items(chips) { prompt ->
            FilterChip(
                selected = false,
                onClick = { onChipClick(prompt) },
                label = { Text(text = prompt, fontSize = 12.sp) },
                shape = CircleShape,
                modifier = Modifier.height(32.dp)
            )
        }
    }
}
