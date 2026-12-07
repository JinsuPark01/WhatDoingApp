@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.session

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanItemKind
import com.jinsupark.helpumta.domain.model.session.SessionPolicy
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.domain.model.session.targetSets
import com.jinsupark.helpumta.ui.theme.HelpumtaTheme
import com.jinsupark.helpumta.ui.util.detailText
import com.jinsupark.helpumta.ui.util.formatClock
import com.jinsupark.helpumta.ui.util.formatElapsed
import com.jinsupark.helpumta.ui.util.rememberNow

@Composable
fun SessionScreen(
    viewModel: SessionViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val now = rememberNow()
    var showFinishDialog by remember { mutableStateOf(false) }

    // 운동 중엔 폰을 내려놨다 다시 보는 일이 잦다 — 이 화면에 있는 동안은 화면이 꺼지지 않게
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is SessionContract.SideEffect.ShowToast ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                SessionContract.SideEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    SessionContent(
        uiState = uiState,
        now = now,
        onIntent = viewModel::handleIntent,
        onBack = onNavigateBack,
        onFinishClick = { showFinishDialog = true }
    )

    if (showFinishDialog) {
        val minutes = uiState.session?.let { ((now - it.startedAt) / 60_000L).toInt() } ?: 0
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("운동을 끝낼까요?") },
            text = { Text("지금까지 ${minutes}분, ${uiState.doneSets}/${uiState.totalSets}세트를 했어요.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinishDialog = false
                        viewModel.handleIntent(SessionContract.Intent.Finish)
                    }
                ) { Text("끝내기") }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("계속하기") }
            }
        )
    }
}

@Composable
private fun SessionContent(
    uiState: SessionContract.UiState,
    now: Long,
    onIntent: (SessionContract.Intent) -> Unit,
    onBack: () -> Unit,
    onFinishClick: () -> Unit
) {
    val session = uiState.session

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = session?.title.orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        BetaBadge()
                    }
                },
                navigationIcon = {
                    // 뒤로 가도 운동은 계속된다 — 홈 배너와 알림으로 돌아올 수 있다
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (session == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                SummarySection(
                    elapsedMillis = now - session.startedAt,
                    doneSets = uiState.doneSets,
                    totalSets = uiState.totalSets
                )

                Spacer(Modifier.height(20.dp))

                val current = uiState.currentItem
                if (current != null) {
                    CurrentExerciseCard(
                        item = current,
                        doneSets = session.doneSets(current, uiState.checked),
                        canSkip = uiState.items.count { !session.isDone(it, uiState.checked) } > 1,
                        onComplete = { onIntent(SessionContract.Intent.CompleteSet(current.id)) },
                        onUndo = { onIntent(SessionContract.Intent.UndoSet(current.id)) },
                        onSkip = { onIntent(SessionContract.Intent.SkipItem) }
                    )
                } else {
                    AllDoneCard(hasItems = uiState.items.isNotEmpty())
                }

                Spacer(Modifier.height(16.dp))

                RestCard(
                    session = session,
                    now = now,
                    onSelectSeconds = { onIntent(SessionContract.Intent.SetRestSeconds(it)) },
                    onStart = { onIntent(SessionContract.Intent.StartRest) },
                    onAdjust = { onIntent(SessionContract.Intent.AdjustRest(it)) },
                    onCancel = { onIntent(SessionContract.Intent.CancelRest) }
                )

                if (uiState.items.isNotEmpty()) {
                    Spacer(Modifier.height(28.dp))
                    ExerciseList(
                        items = uiState.items,
                        session = session,
                        checked = uiState.checked,
                        currentId = current?.id,
                        onSelect = { onIntent(SessionContract.Intent.SelectItem(it)) },
                        onUndo = { onIntent(SessionContract.Intent.UndoSet(it)) }
                    )
                }

                Spacer(Modifier.height(24.dp))
            }

            OutlinedButton(
                onClick = onFinishClick,
                enabled = !uiState.isFinishing,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                    .height(52.dp)
            ) {
                Text("운동 끝내기", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun BetaBadge() {
    Text(
        text = "베타",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun SummarySection(
    elapsedMillis: Long,
    doneSets: Int,
    totalSets: Int
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryValue(label = "운동 시간", value = formatElapsed(elapsedMillis), modifier = Modifier.weight(1f))
            SummaryValue(
                label = "완료 세트",
                value = if (totalSets > 0) "$doneSets/$totalSets" else "-",
                modifier = Modifier.weight(1f)
            )
        }
        if (totalSets > 0) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { doneSets.toFloat() / totalSets },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CurrentExerciseCard(
    item: PlanItem,
    doneSets: Int,
    canSkip: Boolean,
    onComplete: () -> Unit,
    onUndo: () -> Unit,
    onSkip: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val target = item.targetSets()
    val hasSets = target > 1
    val detail = listOf(item.detailText(), item.note).filter { it.isNotBlank() }.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
    ) {
        Text(
            text = "지금 할 운동",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (detail.isNotBlank()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (hasSets) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${doneSets + 1}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = " / $target 세트째",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            SetDots(done = doneSets, total = target)
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onComplete()
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = if (hasSets) "세트 완료" else "완료",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onUndo, enabled = doneSets > 0) { Text("한 세트 되돌리기") }
            TextButton(onClick = onSkip, enabled = canSkip) { Text("다음 운동 먼저") }
        }
    }
}

@Composable
private fun SetDots(done: Int, total: Int) {
    // 세트가 많으면 점 대신 진행 막대 하나로 — 한 줄을 넘기면 오히려 안 읽힌다
    if (total > MAX_DOTS) {
        LinearProgressIndicator(
            progress = { done.toFloat() / total },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            trackColor = MaterialTheme.colorScheme.background
        )
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            index < done -> MaterialTheme.colorScheme.primary
                            index == done -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.background
                        }
                    )
            )
        }
    }
}

@Composable
private fun AllDoneCard(hasItems: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .padding(20.dp)
    ) {
        Text(
            text = if (hasItems) "오늘 운동을 다 했어요" else "계획에 운동 항목이 없어요",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (hasItems) "아래 운동 끝내기로 마무리하세요" else "시간만 재고, 끝나면 운동 끝내기를 눌러주세요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RestCard(
    session: WorkoutSession,
    now: Long,
    onSelectSeconds: (Int) -> Unit,
    onStart: () -> Unit,
    onAdjust: (Int) -> Unit,
    onCancel: () -> Unit
) {
    // 끝난 휴식은 저장값이 남아 있어도 지난 시각이라 대기 상태로 보인다
    val remainingSeconds = session.restEndsAt
        ?.let { ((it - now + 999L) / 1_000L).toInt() }
        ?.takeIf { it > 0 }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp)
    ) {
        if (remainingSeconds != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "휴식 중",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatClock(remainingSeconds),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(onClick = { onAdjust(-SessionPolicy.REST_STEP_SECONDS) }) {
                    Text("-${SessionPolicy.REST_STEP_SECONDS}초")
                }
                TextButton(onClick = { onAdjust(SessionPolicy.REST_STEP_SECONDS) }) {
                    Text("+${SessionPolicy.REST_STEP_SECONDS}초")
                }
            }
            TextButton(onClick = onCancel) { Text("휴식 건너뛰기") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "휴식",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onStart) { Text("지금 쉬기") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SessionPolicy.REST_SECONDS.forEach { seconds ->
                    FilterChip(
                        selected = session.restSeconds == seconds,
                        onClick = { onSelectSeconds(seconds) },
                        label = { Text(formatClock(seconds)) }
                    )
                }
            }
            Text(
                text = "세트를 끝내면 자동으로 시작해요. 화면이 꺼져도 진동으로 알려줘요.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp, end = 8.dp)
            )
        }
    }
}

@Composable
private fun ExerciseList(
    items: List<PlanItem>,
    session: WorkoutSession,
    checked: Set<String>,
    currentId: String?,
    onSelect: (String) -> Unit,
    onUndo: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "전체 운동",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        items.forEach { item ->
            val done = session.doneSets(item, checked)
            val target = item.targetSets()
            ExerciseRow(
                item = item,
                done = done,
                target = target,
                isCurrent = item.id == currentId,
                // 끝난 운동을 누르면 한 세트를 되돌려 다시 할 수 있게, 남은 운동은 지금 할 운동으로
                onClick = { if (done >= target) onUndo(item.id) else onSelect(item.id) }
            )
        }
        Text(
            text = "운동을 누르면 순서를 바꿀 수 있어요. 끝낸 운동을 누르면 한 세트를 되돌려요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun ExerciseRow(
    item: PlanItem,
    done: Int,
    target: Int,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val isDone = done >= target

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusMark(isDone = isDone, isCurrent = isCurrent)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.SemiBold else null,
                color = when {
                    isDone -> MaterialTheme.colorScheme.onSurfaceVariant
                    isCurrent -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            val detail = item.detailText()
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (target > 1) {
            Text(
                text = "$done/$target",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDone) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusMark(isDone: Boolean, isCurrent: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(
                when {
                    isDone -> Modifier.background(MaterialTheme.colorScheme.primary)
                    isCurrent -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    else -> Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        CircleShape
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isDone) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private const val MAX_DOTS = 10

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SessionContentPreview() {
    val now = System.currentTimeMillis()
    HelpumtaTheme {
        SessionContent(
            uiState = SessionContract.UiState(
                session = WorkoutSession(
                    blockId = "b1",
                    title = "하체",
                    startedAt = now - 32 * 60_000L,
                    currentItemId = "2",
                    completedSets = mapOf("1" to 4, "2" to 1)
                ),
                block = PlanBlock(
                    id = "b1",
                    title = "하체",
                    items = listOf(
                        PlanItem(id = "1", name = "스쿼트", kind = PlanItemKind.STRENGTH, sets = 4, reps = "8"),
                        PlanItem(id = "2", name = "레그프레스", kind = PlanItemKind.STRENGTH, sets = 3, reps = "12", note = "120kg"),
                        PlanItem(id = "3", name = "레그컬", kind = PlanItemKind.STRENGTH, sets = 3, reps = "15"),
                        PlanItem(id = "4", name = "사이클", kind = PlanItemKind.CARDIO, minutes = 15)
                    )
                ),
                checked = setOf("1")
            ),
            now = now,
            onIntent = {},
            onBack = {},
            onFinishClick = {}
        )
    }
}
