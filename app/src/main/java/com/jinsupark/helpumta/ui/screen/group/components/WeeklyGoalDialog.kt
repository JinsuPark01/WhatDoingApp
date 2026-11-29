package com.jinsupark.helpumta.ui.screen.group.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.GroupPolicy

/**
 * 주간 목표 설정 — on/off와 횟수를 한 곳에서.
 * 스위치를 끄고 저장하면 목표가 지워진다(null).
 */
@Composable
fun WeeklyGoalDialog(
    currentGoal: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit
) {
    var enabled by remember { mutableStateOf(currentGoal != null) }
    var goal by remember { mutableIntStateOf(currentGoal ?: GroupPolicy.DEFAULT_WEEKLY_GOAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("이번 주 목표") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "목표 사용",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "그룹원에게 내 진행도가 보여요",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                if (enabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "일주일에 운동할 날",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // 7개를 칩으로 두면 좁은 다이얼로그에서 넘친다 → 같은 폭으로 나눈 원
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (GroupPolicy.MIN_WEEKLY_GOAL..GroupPolicy.MAX_WEEKLY_GOAL).forEach { n ->
                                DayCountOption(
                                    count = n,
                                    selected = goal == n,
                                    onClick = { goal = n }
                                )
                            }
                        }
                        Text(
                            text = "월요일부터 일요일까지, 기록한 날을 세요",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = if (enabled) goal else null
                if (result == currentGoal) onDismiss() else onSave(result)
            }) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun DayCountOption(
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}