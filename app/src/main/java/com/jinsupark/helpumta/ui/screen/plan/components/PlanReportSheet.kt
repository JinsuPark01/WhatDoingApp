@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.plan.PlanReportPolicy
import com.jinsupark.helpumta.domain.model.plan.PlanReportReason

@Composable
fun PlanReportSheet(
    selectedReason: PlanReportReason?,
    memo: String,
    isSubmitting: Boolean,
    onSelectReason: (PlanReportReason) -> Unit,
    onMemoChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Text(
                text = "어떤 점이 이상한가요?",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(12.dp))

            PlanReportReason.entries.forEach { reason ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = reason == selectedReason,
                            enabled = !isSubmitting,
                            role = Role.RadioButton,
                            onClick = { onSelectReason(reason) }
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = reason == selectedReason,
                        onClick = null,
                        enabled = !isSubmitting
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = reason.label(), style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = memo,
                onValueChange = onMemoChange,
                enabled = !isSubmitting,
                placeholder = { Text("자세히 알려주면 더 도움이 돼요 (선택)") },
                supportingText = {
                    Text(
                        text = "${memo.length}/${PlanReportPolicy.MAX_MEMO_LENGTH}",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "입력한 글과 정리 결과가 함께 전송돼요.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onSubmit,
                enabled = selectedReason != null && !isSubmitting,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("보내기", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun PlanReportReason.label(): String = when (this) {
    PlanReportReason.MISSING_ITEM -> "빠진 운동이 있어요"
    PlanReportReason.WRONG_VALUE -> "요일이나 숫자가 틀렸어요"
    PlanReportReason.NOT_A_PLAN -> "운동 계획이 아닌 글이에요"
    PlanReportReason.INAPPROPRIATE -> "부적절한 내용이 있어요"
    PlanReportReason.OTHER -> "기타"
}