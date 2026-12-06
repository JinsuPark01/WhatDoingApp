@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.ui.components.PillChip
import kotlinx.coroutines.launch

private val TITLE_SUGGESTIONS = listOf("헬스", "러닝", "상체", "하체", "전신", "유산소", "수영", "요가")

@Composable
fun BlockTitleSheet(
    initialTitle: String,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(initialTitle) }

    // 닫힘 애니메이션이 끝난 뒤에 콜백 — 바로 콜백하면 시트가 애니메이션 없이 사라진다
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { action() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp)
                .imePadding()
        ) {
            Text(
                text = if (isNew) "운동 추가" else "운동 이름",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "기록을 따로 남기는 운동끼리 나눠두면 편해요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(PlanPolicy.MAX_TITLE_LENGTH) },
                placeholder = { Text("헬스, 러닝, 주짓수") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TITLE_SUGGESTIONS.forEach { suggestion ->
                    PillChip(
                        text = suggestion,
                        selected = title == suggestion,
                        onClick = { title = suggestion }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    val trimmed = title.trim()
                    closeThen { onSave(trimmed) }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (isNew) "추가" else "저장", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}