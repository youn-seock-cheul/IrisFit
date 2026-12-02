package com.example.myapplication.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.example.myapplication.R

@Preview(showBackground = true)
@Composable
fun BeforeAfterDesignPreview() {
    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {

            Text("BEFORE (현재 제각각인 하드코딩 스타일)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)

            // 기존 카드 느낌 (모서리 12dp, 커스텀 하드코딩 색상)
            Card(shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("따뜻한 응원 보내기", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {},
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("눈송이 보내기", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            HorizontalDivider()

            Text("AFTER (IrisComponents 규격 통일)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            IrisCard {
                IrisCardHeader(
                    icon = R.drawable.ic_ms_snowflake,
                    title = "따뜻한 응원 보내기",
                    subtitle = "지인과 따뜻한 눈송이를 나눠요"
                )
                IrisBodyText("친구를 선택하고 응원을 보내보세요.")
                IrisPrimaryButton(
                    text = "눈송이 보내기",
                    icon = null,
                    onClick = {}
                )
            }
        }
    }
}
