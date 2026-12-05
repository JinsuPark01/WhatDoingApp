package com.jinsupark.helpumta.ui.screen.auth

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinsupark.helpumta.ui.screen.auth.components.BirthDateField
import com.jinsupark.helpumta.ui.theme.HelpumtaTheme

@Composable
fun AgeVerifyScreen(
    viewModel: AgeVerifyViewModel = hiltViewModel(),
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                AgeVerifyContract.SideEffect.NavigateToHome -> onNavigateToHome()
                is AgeVerifyContract.SideEffect.NavigateToLogin -> {
                    effect.message?.let {
                        Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                    }
                    onNavigateToLogin()
                }
            }
        }
    }

    AgeVerifyContent(
        uiState = uiState,
        onIntent = viewModel::handleIntent
    )
}

@Composable
private fun AgeVerifyContent(
    uiState: AgeVerifyContract.UiState,
    onIntent: (AgeVerifyContract.Intent) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // 키보드가 올라와도 확인 버튼이 가려지지 않게 ime까지 포함
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Spacer(Modifier.height(32.dp))

            Text(
                text = "생년월일을 알려주세요",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "나이 확인에만 쓰고, 생년월일은 저장하지 않아요.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(32.dp))

            BirthDateField(
                value = uiState.birthDate,
                onValueChange = { onIntent(AgeVerifyContract.Intent.UpdateBirthDate(it)) },
                enabled = !uiState.isLoading
            )

            uiState.errorMessage?.let { message ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = { onIntent(AgeVerifyContract.Intent.Submit) },
                enabled = uiState.isSubmitEnabled && !uiState.isLoading,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("확인", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(4.dp))

            TextButton(
                onClick = { onIntent(AgeVerifyContract.Intent.Logout) },
                enabled = !uiState.isLoading,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "로그아웃",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AgeVerifyContentPreview() {
    HelpumtaTheme {
        AgeVerifyContent(
            uiState = AgeVerifyContract.UiState(birthDate = "20080302"),
            onIntent = {}
        )
    }
}