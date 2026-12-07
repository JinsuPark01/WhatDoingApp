package com.jinsupark.helpumta.ui.screen.home.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.TodayPlan
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.ui.components.PlanCheckRow
import com.jinsupark.helpumta.ui.util.formatElapsed
import com.jinsupark.helpumta.ui.util.rememberNow

/**
 * 계획이 없으면 '계획 짜기'로 안내, 있으면 오늘 체크리스트.
 * 체크를 플래너 화면이 아니라 홈에서 바로 하게 둔다 — 매일 여는 곳에서 체크해야 계속 쓴다.
 * 운동 중이면 맨 위에 진행 배너를 두고, 시작 버튼은 숨긴다 (운동은 한 번에 하나).
 */
@Composable
fun TodayPlanSection(
    plan: TodayPlan?,
    activeSession: WorkoutSession?,
    onToggle: (itemId: String) -> Unit,
    onOpenPlanner: () -> Unit,
    onStartSession: (blockId: String) -> Unit,
    onOpenSession: () -> Unit,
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

        Spacer(Modifier.height(6.dp))

        if (activeSession != null) {
            ActiveSessionBanner(session = activeSession, onClick = onOpenSession)
        }

        when {
            plan == null -> Text(
                text = "계획을 세워두면 여기서 바로 체크할 수 있어요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            plan.isRestDay -> Text(
                text = "오늘은 쉬는 날이에요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            // 접힘 상태가 블록을 따라가게 key로 묶는다 — 위치로만 기억하면 블록을 지웠을 때 옆 블록 상태가 넘어간다
            else -> plan.blocks.forEach { block ->
                key(block.id) {
                    BlockChecklist(
                        block = block,
                        checked = plan.checked,
                        canStart = activeSession == null,
                        onToggle = onToggle,
                        onStart = { onStartSession(block.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSessionBanner(
    session: WorkoutSession,
    onClick: () -> Unit
) {
    val now = rememberNow()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "운동 중",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = session.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatElapsed(now - session.startedAt),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "진행 화면으로",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun BlockChecklist(
    block: PlanBlock,
    checked: Set<String>,
    canStart: Boolean,
    onToggle: (String) -> Unit,
    onStart: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val done = block.items.count { it.id in checked }
    val total = block.items.size
    val hasItems = total > 0

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .then(if (hasItems) Modifier.clickable { expanded = !expanded } else Modifier)
                // 시작 버튼이 숨겨져도(운동 중) 줄 높이가 같아야 아래 목록이 들썩이지 않는다
                .heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = block.title.ifBlank { "운동" },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$done/$total",
                style = MaterialTheme.typography.bodySmall,
                color = if (hasItems && done == total) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            if (canStart) {
                TextButton(
                    onClick = onStart,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text("시작", style = MaterialTheme.typography.labelLarge)
                }
            }
            if (hasItems) {
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded && hasItems) {
            Column {
                block.items.forEach { item ->
                    PlanCheckRow(
                        item = item,
                        checked = item.id in checked,
                        onToggle = { onToggle(item.id) }
                    )
                }
            }
        }
    }
}
