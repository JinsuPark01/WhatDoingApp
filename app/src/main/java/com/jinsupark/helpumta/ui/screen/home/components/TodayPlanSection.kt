package com.jinsupark.helpumta.ui.screen.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.PlanBlock
import com.jinsupark.helpumta.domain.model.PlanItem
import com.jinsupark.helpumta.domain.model.TodayPlan
import com.jinsupark.helpumta.ui.util.detailText

/**
 * 계획이 없으면 '계획 짜기'로 안내, 있으면 오늘 체크리스트.
 * 체크를 플래너 화면이 아니라 홈에서 바로 하게 둔다 — 매일 여는 곳에서 체크해야 계속 쓴다.
 */
@Composable
fun TodayPlanSection(
    plan: TodayPlan?,
    onToggle: (itemId: String) -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "오늘의 계획",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenPlanner)
                    .padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (plan == null) "계획 짜기" else "플래너",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            plan == null -> Text(
                text = "계획을 세워두면 여기서 바로 체크할 수 있어요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            plan.isRestDay -> Text(
                text = "오늘은 쉬는 날이에요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            else -> plan.blocks.forEachIndexed { index, block ->
                if (index > 0) Spacer(Modifier.height(12.dp))
                BlockChecklist(
                    block = block,
                    checked = plan.checked,
                    onToggle = onToggle
                )
            }
        }
    }
}

@Composable
private fun BlockChecklist(
    block: PlanBlock,
    checked: Set<String>,
    onToggle: (String) -> Unit
) {
    val done = block.items.count { it.id in checked }
    val total = block.items.size

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = block.title.ifBlank { "운동" },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 이름만 있고 항목이 없는 블록("러닝")은 셀 게 없어서 숫자를 뺀다
        if (total > 0) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$done/$total",
                style = MaterialTheme.typography.bodySmall,
                color = if (done == total) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (total > 0) Spacer(Modifier.height(4.dp))
    block.items.forEach { item ->
        PlanCheckRow(
            item = item,
            checked = item.id in checked,
            onToggle = { onToggle(item.id) }
        )
    }
}

@Composable
private fun PlanCheckRow(
    item: PlanItem,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val detail = item.detailText()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckCircle(checked = checked)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CheckCircle(checked: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(
                if (checked) Modifier.background(MaterialTheme.colorScheme.primary)
                else Modifier.border(
                    1.5.dp,
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    CircleShape
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}