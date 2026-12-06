@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.group.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.group.GroupPolicy
import kotlinx.coroutines.launch

/**
 * 주간 목표 바텀시트.
 * 스위치를 두지 않는다 — '목표 없음'이 곧 OFF라서, 켜기 = 목표 정하기, 끄기 = 목표 끄기 버튼.
 * on/off와 횟수를 따로 조작하던 다이얼로그보다 단계가 하나 줄어든다.
 */
@Composable
fun WeeklyGoalSheet(
    currentGoal: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit      // null이면 목표 끄기
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var goal by remember { mutableIntStateOf(currentGoal ?: GroupPolicy.DEFAULT_WEEKLY_GOAL) }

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
        ) {
            Text(
                text = "일주일에 며칠 운동할까요?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "월요일부터 일요일까지, 기록한 날을 세요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(32.dp))

            // 고른 값을 크게 — 선택지 줄만으로는 '지금 몇 일인지'가 한눈에 안 들어온다
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "주 ",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$goal",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "일",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (GroupPolicy.MIN_WEEKLY_GOAL..GroupPolicy.MAX_WEEKLY_GOAL).forEach { n ->
                    DayCountOption(
                        count = n,
                        selected = goal == n,
                        onClick = { goal = n },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            Button(
                onClick = {
                    val picked = goal
                    closeThen { onSave(picked) }
                },
                // 값이 그대로면 저장할 게 없다
                enabled = goal != currentGoal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (currentGoal == null) "목표 정하기" else "저장",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            if (currentGoal != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { closeThen { onSave(null) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "목표 끄기",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCountOption(
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}