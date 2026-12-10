@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.plan.ApplyMode
import com.jinsupark.helpumta.domain.model.plan.PlanScope

/**
 * 기본값은 가장 덜 위험한 쪽 — 이번 주에만, 결과에 있는 요일만.
 * 잘못 골라도 플래너의 되돌리기로 바로 복구된다.
 */
@Composable
fun ApplyPlanSheet(
    isApplying: Boolean,
    onApply: (PlanScope, ApplyMode) -> Unit,
    onDismiss: () -> Unit
) {
    var scope by remember { mutableStateOf(PlanScope.WEEK) }
    var mode by remember { mutableStateOf(ApplyMode.REPLACE_DAYS) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Text(text = "어디에 적용할까요?", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            OptionRow(
                title = "이번 주에만",
                description = "기본 루틴은 그대로 두고 이번 주만 바꿔요",
                selected = scope == PlanScope.WEEK,
                enabled = !isApplying,
                onClick = { scope = PlanScope.WEEK }
            )
            OptionRow(
                title = "기본 루틴으로",
                description = "다음 주부터도 매주 이 계획이 깔려요",
                selected = scope == PlanScope.ROUTINE,
                enabled = !isApplying,
                onClick = { scope = PlanScope.ROUTINE }
            )

            Spacer(Modifier.height(16.dp))

            Text(text = "어떻게 적용할까요?", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            OptionRow(
                title = "겹치는 요일만 바꾸기",
                description = "AI 결과에 있는 요일만 바꾸고, 나머지 요일은 그대로 둬요",
                selected = mode == ApplyMode.REPLACE_DAYS,
                enabled = !isApplying,
                onClick = { mode = ApplyMode.REPLACE_DAYS }
            )
            OptionRow(
                title = "전체 바꾸기",
                description = "일주일 계획을 AI 결과로 통째로 바꿔요",
                selected = mode == ApplyMode.REPLACE_ALL,
                enabled = !isApplying,
                onClick = { mode = ApplyMode.REPLACE_ALL }
            )

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { onApply(scope, mode) },
                enabled = !isApplying,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isApplying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("적용하기", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    description: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
