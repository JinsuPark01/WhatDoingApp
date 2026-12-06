@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanItemKind
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.ui.components.PillChip
import com.jinsupark.helpumta.ui.util.formatNumber
import com.jinsupark.helpumta.ui.util.label
import kotlinx.coroutines.launch
import java.util.UUID

/** initial == null 이면 추가, 아니면 수정 (id 유지) */
@Composable
fun PlanItemSheet(
    initial: PlanItem?,
    onDismiss: () -> Unit,
    onSave: (PlanItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var kind by remember { mutableStateOf(initial?.kind ?: PlanItemKind.STRENGTH) }
    var sets by remember { mutableStateOf(initial?.sets?.toString().orEmpty()) }
    var reps by remember { mutableStateOf(initial?.reps.orEmpty()) }
    var minutes by remember { mutableStateOf(initial?.minutes?.toString().orEmpty()) }
    var distance by remember { mutableStateOf(initial?.distanceKm?.let(::formatNumber).orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }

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
                text = if (initial == null) "항목 추가" else "항목 수정",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(PlanPolicy.MAX_NAME_LENGTH) },
                label = { Text("이름") },
                placeholder = { Text("벤치프레스, 이지런, 주짓수 수업") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlanItemKind.entries.forEach { k ->
                    PillChip(
                        text = k.label(),
                        selected = kind == k,
                        onClick = { kind = k }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            when (kind) {
                PlanItemKind.STRENGTH -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(
                        value = sets,
                        onValueChange = { sets = it.filter(Char::isDigit).take(2) },
                        label = "세트",
                        modifier = Modifier.weight(1f)
                    )
                    // "8-12"처럼 범위도 받는다
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { input ->
                            reps = input.filter { it.isDigit() || it == '-' }.take(PlanPolicy.MAX_REPS_LENGTH)
                        },
                        label = { Text("횟수") },
                        placeholder = { Text("10 또는 8-12") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.weight(1f)
                    )
                }
                PlanItemKind.CARDIO -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(
                        value = distance,
                        onValueChange = { input -> distance = input.toDecimalInput() },
                        label = "거리(km)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    NumberField(
                        value = minutes,
                        onValueChange = { minutes = it.filter(Char::isDigit).take(3) },
                        label = "시간(분)",
                        modifier = Modifier.weight(1f)
                    )
                }
                PlanItemKind.SESSION -> NumberField(
                    value = minutes,
                    onValueChange = { minutes = it.filter(Char::isDigit).take(3) },
                    label = "시간(분)",
                    modifier = Modifier.fillMaxWidth(0.5f)
                )
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(PlanPolicy.MAX_NOTE_LENGTH) },
                label = { Text("메모 (선택)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    // 종류를 바꿨다면 다른 종류의 칸에 남은 값은 버린다
                    val item = PlanItem(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        kind = kind,
                        sets = sets.toIntOrNull().takeIf { kind == PlanItemKind.STRENGTH },
                        reps = reps.ifBlank { null }.takeIf { kind == PlanItemKind.STRENGTH },
                        minutes = minutes.toIntOrNull().takeIf { kind != PlanItemKind.STRENGTH },
                        distanceKm = distance.toDoubleOrNull().takeIf { kind == PlanItemKind.CARDIO },
                        note = note.trim()
                    )
                    closeThen { onSave(item) }
                },
                enabled = name.isNotBlank(),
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

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Number
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
    )
}

// 숫자와 소수점 하나만, 소수 첫째 자리까지
private fun String.toDecimalInput(): String {
    val filtered = filter { it.isDigit() || it == '.' }
    val dot = filtered.indexOf('.')
    if (dot < 0) return filtered.take(3)
    val whole = filtered.substring(0, dot).take(3)
    val fraction = filtered.substring(dot + 1).filter(Char::isDigit).take(1)
    return "$whole.$fraction"
}