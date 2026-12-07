@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.ui.screen.plan.components.PlanPreviewList
import com.jinsupark.helpumta.ui.screen.plan.components.PlanReportSheet

// 형식을 강제하지 않는다 — 어떤 답이 와도 서버가 정리하므로 사용자가 채울 빈칸만 준다
private const val ASK_AI_PROMPT = """아래 정보에 맞춰 일주일 운동 계획을 짜줘.
- 운동 목표:
- 운동 경력:
- 일주일에 운동할 수 있는 날:
- 한 번에 운동할 수 있는 시간:
- 할 수 있는 운동이나 장소:

요일별로 어떤 운동을 몇 세트 몇 회(또는 몇 분, 몇 km) 할지 알려줘."""

private const val PLACEHOLDER = "예) 월요일 하체 - 스쿼트 4세트 8회, 레그프레스 3x12\n수요일 러닝 5km 30분"

@Composable
fun PlanImportScreen(
    viewModel: PlanImportViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showReplaceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is PlanImportContract.SideEffect.ShowToast ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                PlanImportContract.SideEffect.Applied -> onNavigateBack()
            }
        }
    }

    BackHandler(enabled = uiState.preview != null) {
        viewModel.handleIntent(PlanImportContract.Intent.BackToInput)
    }

    val preview = uiState.preview

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (preview == null) "AI로 계획 가져오기" else "정리 결과",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (preview != null) viewModel.handleIntent(PlanImportContract.Intent.BackToInput)
                            else onNavigateBack()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (preview == null) {
            InputContent(
                text = uiState.text,
                isStructuring = uiState.isStructuring,
                isTextValid = uiState.isTextValid,
                onTextChange = { viewModel.handleIntent(PlanImportContract.Intent.UpdateText(it)) },
                onStructure = { viewModel.handleIntent(PlanImportContract.Intent.Structure) },
                modifier = Modifier.padding(paddingValues)
            )
        } else {
            PreviewContent(
                preview = preview,
                isApplying = uiState.isApplying,
                isReported = uiState.isReported,
                onReport = { viewModel.handleIntent(PlanImportContract.Intent.OpenReport) },
                onEdit = { viewModel.handleIntent(PlanImportContract.Intent.BackToInput) },
                onApply = {
                    if (uiState.hasExistingPlan) showReplaceDialog = true
                    else viewModel.handleIntent(PlanImportContract.Intent.Apply)
                },
                modifier = Modifier.padding(paddingValues)
            )
        }
    }

    if (uiState.isReportSheetOpen) {
        PlanReportSheet(
            selectedReason = uiState.reportReason,
            memo = uiState.reportMemo,
            isSubmitting = uiState.isReporting,
            onSelectReason = { viewModel.handleIntent(PlanImportContract.Intent.SelectReportReason(it)) },
            onMemoChange = { viewModel.handleIntent(PlanImportContract.Intent.UpdateReportMemo(it)) },
            onSubmit = { viewModel.handleIntent(PlanImportContract.Intent.SubmitReport) },
            onDismiss = { viewModel.handleIntent(PlanImportContract.Intent.DismissReport) }
        )
    }

    if (showReplaceDialog) {
        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            title = { Text("지금 계획을 바꿀까요?") },
            text = { Text("플래너에 있던 계획이 이 계획으로 바뀌어요.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReplaceDialog = false
                        viewModel.handleIntent(PlanImportContract.Intent.Apply)
                    }
                ) { Text("바꾸기") }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceDialog = false }) { Text("취소") }
            }
        )
    }
}

@Composable
private fun InputContent(
    text: String,
    isStructuring: Boolean,
    isTextValid: Boolean,
    onTextChange: (String) -> Unit,
    onStructure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = "ChatGPT 같은 AI에게 받은 운동 계획을 붙여넣으면\n플래너에 맞게 정리해줘요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // 클립보드는 사용자가 누를 때만 읽는다 (자동으로 읽으면 OS가 알림을 띄운다)
            AssistChip(
                onClick = { clipboard.getText()?.text?.let(onTextChange) },
                enabled = !isStructuring,
                label = { Text("붙여넣기") },
                leadingIcon = {
                    Icon(
                        Icons.Default.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                }
            )
            AssistChip(
                onClick = { context.shareText(ASK_AI_PROMPT) },
                label = { Text("AI에게 계획 부탁하기") },
                leadingIcon = {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            enabled = !isStructuring,
            placeholder = { Text(PLACEHOLDER) },
            supportingText = {
                Text(
                    text = "${text.length}/${PlanPolicy.MAX_IMPORT_TEXT_LENGTH}",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Text(
            text = "붙여넣은 글은 정리를 위해 AI(Anthropic Claude)로 전송돼요. 하루 ${PlanPolicy.DAILY_IMPORT_LIMIT}번까지 쓸 수 있어요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onStructure,
            enabled = isTextValid,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
                .height(52.dp)
        ) {
            if (isStructuring) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current
                )
            } else {
                Text("AI로 정리하기", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PreviewContent(
    preview: ImportedPlan,
    isApplying: Boolean,
    isReported: Boolean,
    onReport: () -> Unit,
    onEdit: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        PlanPreviewList(
            imported = preview,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        ReportRow(
            isReported = isReported,
            enabled = !isApplying,
            onReport = onReport
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onEdit,
                enabled = !isApplying,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("다시 입력", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onApply,
                enabled = !isApplying,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                if (isApplying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("플래너에 적용", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ReportRow(
    isReported: Boolean,
    enabled: Boolean,
    onReport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isReported) {
            // TextButton과 높이를 맞춰야 보낸 뒤 아래 버튼이 튀지 않는다
            Box(
                modifier = Modifier.heightIn(min = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "알려줘서 고마워요",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                text = "정리가 이상한가요?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onReport, enabled = enabled) {
                Text("알려주기", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(send, null))
}