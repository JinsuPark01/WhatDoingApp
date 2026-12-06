package com.jinsupark.helpumta.ui.screen.group.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.group.GoalProgress
import com.jinsupark.helpumta.domain.model.group.GroupStats
import com.jinsupark.helpumta.domain.model.group.MemberStat

@Composable
fun StatsContent(
    stats: GroupStats,
    todayIndex: Int,
    memberNames: Map<String, String>,      // uid → 닉네임
    isSavingGoal: Boolean,
    onSaveGoal: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showGoalSheet by remember { mutableStateOf(false) }
    val openSheet = { if (!isSavingGoal) showGoalSheet = true }

    // 목표 줄의 이름: 프로필 → 이번 주 기록의 이름 → 기본값
    fun nameOf(uid: String): String =
        memberNames[uid]
            ?: stats.memberRanking.find { it.userId == uid }?.userName
            ?: "멤버"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 40.dp),
        // 섹션 사이 = 24dp + 구분선 + 24dp
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // ── 이번 주 목표: 그룹원끼리 서로의 진행도를 본다
        //    설정 버튼을 따로 두지 않는다 — 목표가 없으면 '정하기' 줄, 있으면 내 줄의 진행 수치가 입구.
        StatsSection(title = "이번 주 목표") {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (stats.myWeeklyGoal == null) {
                    SetGoalRow(onClick = openSheet)
                }
                stats.goalProgress.forEach { progress ->
                    GoalRow(
                        name = nameOf(progress.userId),
                        progress = progress,
                        onEdit = if (progress.isMe) openSheet else null
                    )
                }
            }
        }

        SectionDivider()

        // ── 이번 주: 시간이 주인공, 차트가 본체
        StatsSection(title = "이번 주") {
            Text(
                text = formatMinutes(stats.myWeeklyMinutesTotal),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (stats.myWeeklyDays == 0) "아직 기록이 없어요"
                else "${stats.myWeeklyDays}일 운동했어요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            WeeklyBarChart(
                minutesPerDay = stats.myWeeklyMinutes,
                todayIndex = todayIndex
            )
        }

        SectionDivider()

        // ── 이번 달: 꾸준함이 주인공.
        //    주간과 같은 "시간+일수" 2개 메트릭을 쓰면 복사한 것처럼 보이므로
        //    큰 숫자를 일수로 바꾸고 시간을 보조로 내린다.
        StatsSection(title = "이번 달") {
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                MetricItem(value = "${stats.myMonthlyDays}일", label = "운동한 날")
                MetricItem(
                    value = formatMinutes(stats.myMonthlyMinutes),
                    label = "운동 시간"
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "최근 30일 중 ${stats.myActiveDaysLast30}일 운동했어요",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionDivider()

        // ── 그룹원 비교
        StatsSection(title = "이번 주 그룹원") {
            if (stats.memberRanking.isEmpty()) {
                Text(
                    text = "아직 이번 주 기록이 없어요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val topMinutes = stats.memberRanking.first().totalMinutes.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    stats.memberRanking.forEachIndexed { index, member ->
                        MemberRankRow(
                            rank = index + 1,
                            member = member,
                            ratio = member.totalMinutes.toFloat() / topMinutes
                        )
                    }
                }
            }
        }
    }

    if (showGoalSheet) {
        WeeklyGoalSheet(
            currentGoal = stats.myWeeklyGoal,
            onDismiss = { showGoalSheet = false },
            onSave = { goal ->
                showGoalSheet = false
                onSaveGoal(goal)
            }
        )
    }
}

/**
 * 카드를 쓰지 않는다.
 * 기록 탭에서 카드를 걷어냈는데 통계 탭만 회색 블록이 쌓이면 같은 화면의 두 탭이 따로 논다.
 * 구분은 섹션 사이 얇은 구분선(기록 탭과 같은 선)이 맡는다.
 */
@Composable
private fun StatsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}

// 기록 탭 구분선과 같은 규격 — 두 탭이 같은 문법을 쓰도록
@Composable
private fun SectionDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    )
}

@Composable
private fun MetricItem(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// 목표가 없을 때의 입구 — 버튼이 아니라 한 줄 전체가 눌린다 (토스 설정 줄 문법)
@Composable
private fun SetGoalRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "내 목표 정하기",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * 목표 한 줄 — 그룹원 비교 줄과 같은 문법(이름 / 수치 / 막대).
 * 막대는 목표 일수만큼 칸을 나눈다 — 비율 막대보다 '몇 번 남았는지'가 바로 보인다.
 * 내 줄은 오른쪽 '0/3일 >'만 눌린다. 줄 전체에 클립을 걸면 아래 막대 양끝이 둥근 모서리에 깎인다.
 */
@Composable
private fun GoalRow(
    name: String,
    progress: GoalProgress,
    onEdit: (() -> Unit)?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (progress.isMe) "$name (나)" else name,
                style = if (progress.isMe) MaterialTheme.typography.titleSmall
                else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Spacer(Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (progress.isAchieved) {
                    Text(
                        text = "달성",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                }

                Row(
                    modifier = if (onEdit != null) Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onEdit)
                        .padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                    else Modifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${progress.days}/${progress.goal}일",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onEdit != null) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "목표 수정",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        SegmentBar(
            total = progress.goal,
            filled = progress.days,
            color = if (progress.isMe) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        )
    }
}

// 목표 일수만큼 나눈 칸 막대. 목표를 넘겨도 전부 찬 상태로 끝난다
@Composable
private fun SegmentBar(total: Int, filled: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (index < filled) color
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
            )
        }
    }
}

@Composable
private fun MemberRankRow(
    rank: Int,
    member: MemberStat,
    ratio: Float
) {
    Row(verticalAlignment = Alignment.Top) {
        // 주황 원을 뺐다. 순위는 순서를 알려주는 정보지 강조할 대상이 아니다.
        Text(
            text = "$rank",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(20.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (member.isMe) "${member.userName} (나)" else member.userName,
                    // fontWeight를 덮어쓰지 않고 타이포 슬롯으로 구분한다.
                    // titleSmall(SemiBold)과 bodyMedium(Normal)은 둘 다 14sp.
                    style = if (member.isMe) MaterialTheme.typography.titleSmall
                    else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = "${formatMinutes(member.totalMinutes)} · ${member.recordCount}회",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            RatioBar(
                ratio = ratio,
                // outlineVariant는 트랙(surfaceContainerHigh)과 명도가 거의 같아 채움이 사라진다.
                color = if (member.isMe) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            )
        }
    }
}

/**
 * LinearProgressIndicator 대신 Box 두 개.
 * gapSize·drawStopIndicator 같은 파라미터가 Material3 버전마다 달라서
 * 단순한 막대 하나에 버전 의존성을 만들 이유가 없다.
 */
@Composable
private fun RatioBar(ratio: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}

private fun formatMinutes(minutes: Int): String =
    if (minutes >= 60) {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0) "${h}시간" else "${h}시간 ${m}분"
    } else {
        "${minutes}분"
    }