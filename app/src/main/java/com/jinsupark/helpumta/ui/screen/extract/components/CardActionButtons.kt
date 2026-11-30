package com.jinsupark.helpumta.ui.screen.extract.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 그룹 카드·개인 카드 하단 버튼. 카드를 만드는 목적이 결국 공유라 공유를 주 버튼으로.
 * busy 동안엔 둘 다 막는다 — 저장·공유가 같은 캡처를 쓰고, 이미지가 덜 로드된 채 찍히면 안 된다.
 */
@Composable
internal fun CardActionButtons(
    busy: Boolean,
    enabled: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = { if (!busy) onSave() },
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Text("저장", style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = { if (!busy) onShare() },
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            // 버튼을 스피너로 갈아끼우면 높이가 달라져 화면이 들썩인다 → 내용만 교체
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("공유", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}