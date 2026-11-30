package com.jinsupark.helpumta.ui.screen.extract.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// 라벨은 고정, 칩 줄만 가로 스크롤. 라벨 폭을 고정해 줄마다 칩 시작점을 맞춘다
// 그룹 추출·개인 카드 두 화면이 같이 쓴다
@Composable
internal fun ControlRow(
    label: String,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp)
        )
        Spacer(Modifier.width(8.dp))
        // 오른쪽 여백은 스크롤 안쪽에 둔다 — 끝까지 밀었을 때 마지막 칩이 화면 끝에 붙지 않게
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}