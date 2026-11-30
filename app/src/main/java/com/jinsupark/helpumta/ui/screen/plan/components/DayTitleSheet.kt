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
import com.jinsupark.helpumta.domain.model.PlanPolicy
import com.jinsupark.helpumta.ui.components.PillChip
import com.jinsupark.helpumta.ui.util.WEEKDAY_FULL
import kotlinx.coroutines.launch

private val TITLE_SUGGESTIONS = listOf("상체", "하체", "전신", "가슴", "등", "어깨", "러닝", "유산소")

@Composable
fun DayTitleSheet(
    weekday: Int,
    current: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(current) }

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
                text = "${WEEKDAY_FULL[weekday]} 이름",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "그날 무슨 운동을 하는지 한눈에 보이게",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(PlanPolicy.MAX_TITLE_LENGTH) },
                placeholder = { Text("하체, 러닝, 주짓수") },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("저장", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}