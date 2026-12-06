package com.jinsupark.helpumta.ui.screen.auth.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jinsupark.helpumta.domain.model.auth.BirthDate

@Composable
fun BirthDateField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val parsed = BirthDate.parse(value)

    Column(modifier = modifier) {
        AuthTextField(
            label = "생년월일 8자리 (예: 20000101)",
            value = value,
            onValueChange = { input ->
                onValueChange(input.filter { it in '0'..'9' }.take(BirthDate.INPUT_LENGTH))
            },
            keyboardType = KeyboardType.Number,
            enabled = enabled,
            errorMessage = if (value.length == BirthDate.INPUT_LENGTH && parsed == null) {
                "올바른 생년월일이 아니에요"
            } else null
        )

        // 숫자 8자리는 잘못 쳐도 눈에 안 띈다 → 읽히는 날짜로 한 번 더 보여준다
        if (parsed != null) {
            Text(
                text = "${parsed.year}년 ${parsed.month}월 ${parsed.day}일",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }
    }
}