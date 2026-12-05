package com.jinsupark.helpumta.ui.screen.planimport.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.ImportedPlan
import com.jinsupark.helpumta.domain.model.PlanDay
import com.jinsupark.helpumta.domain.model.PlanItem
import com.jinsupark.helpumta.ui.util.WEEKDAY_FULL
import com.jinsupark.helpumta.ui.util.detailText

@Composable
fun PlanPreviewList(
    imported: ImportedPlan,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
    ) {
        item(key = "header") {
            PreviewHeader(autoAssigned = imported.autoAssignedWeekdays)
        }
        imported.plan.days.forEach { day ->
            item(key = "day_${day.weekday}") { DayBlock(day) }
        }
    }
}

// 미성년자 가이드의 'AI 사용 고지' — 결과가 사람이 아니라 AI가 만든 것임을 화면에서 밝힌다
@Composable
private fun PreviewHeader(autoAssigned: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "AI가 정리했어요",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "틀린 곳이 없는지 확인해주세요. 적용한 뒤에도 플래너에서 고칠 수 있어요.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (autoAssigned) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "요일이 없는 계획이라 일주일에 고르게 배치했어요.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DayBlock(day: PlanDay) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = WEEKDAY_FULL[day.weekday],
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (day.title.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = day.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        day.items.forEach { item -> PreviewItemRow(item) }
    }
}

@Composable
private fun PreviewItemRow(item: PlanItem) {
    val sub = listOf(item.detailText(), item.note).filter { it.isNotBlank() }.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (sub.isNotBlank()) {
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}