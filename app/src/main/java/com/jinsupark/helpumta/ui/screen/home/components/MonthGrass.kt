package com.jinsupark.helpumta.ui.screen.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jinsupark.helpumta.domain.model.record.MonthActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 화면 폭에 맞춰 늘리면 큰 화면에서 넓적한 표가 된다 → 고정 크기
private val DOT_CELL = 16.dp
private val DOT_GAP = 6.dp
private val OUTSIDE_DOT = 4.dp
private val CELL_SHAPE = RoundedCornerShape(4.dp)
private val TODAY_BORDER = 1.5.dp
private val TOP_ROW_HEIGHT = 28.dp

@Composable
fun MonthGrass(
    activity: MonthActivity,
    onMakeCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Row 높이를 달력 쪽에 맞춰야 왼쪽 열의 fillMaxHeight가 그 높이를 따른다
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.height(TOP_ROW_HEIGHT),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = formatToday(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                Row {
                    Text(
                        text = "${activity.activeDays}",
                        fontSize = 44.sp,
                        lineHeight = 44.sp,
                        letterSpacing = (-1.5).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activity.activeDays > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = "일",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.alignByBaseline()
                    )
                }
                Text(
                    text = "운동했어요",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(16.dp))

        Column {
            Box(
                modifier = Modifier
                    .height(TOP_ROW_HEIGHT)
                    .align(Alignment.End),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onMakeCard)
                        .padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "카드 만들기",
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
            Spacer(Modifier.height(12.dp))
            DotCalendar(activity = activity)
        }
    }
}

@Composable
private fun DotCalendar(activity: MonthActivity) {
    // 칸마다 읽으면 30번 넘게 울린다 → 요약 한 문장으로
    Column(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "${activity.month}월 ${activity.activeDays}일 운동"
        },
        verticalArrangement = Arrangement.spacedBy(DOT_GAP)
    ) {
        repeat(activity.weekCount) { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(DOT_GAP)) {
                repeat(7) { weekday ->
                    val day = activity.dayAt(week, weekday)
                    Box(
                        modifier = Modifier.size(DOT_CELL),
                        contentAlignment = Alignment.Center
                    ) {
                        // 그 달이 아닌 칸도 채워야 첫·마지막 주가 비어 보이지 않는다
                        if (day != null) DayCell(day = day, activity = activity)
                        else OutsideDot()
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: Int, activity: MonthActivity) {
    val fill = if (activity.isActive(day)) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
    // 홈은 항상 이번 달이라 lastDay가 곧 오늘
    val isToday = day == activity.lastDay

    Box(
        Modifier
            .size(DOT_CELL)
            .clip(CELL_SHAPE)
            .background(fill)
            .then(
                if (isToday) Modifier.border(TODAY_BORDER, MaterialTheme.colorScheme.onSurface, CELL_SHAPE)
                else Modifier
            )
    )
}

@Composable
private fun OutsideDot() {
    Box(
        Modifier
            .size(OUTSIDE_DOT)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
    )
}

private fun formatToday(): String =
    SimpleDateFormat("M월 d일 EEEE", Locale.KOREA).format(Date())