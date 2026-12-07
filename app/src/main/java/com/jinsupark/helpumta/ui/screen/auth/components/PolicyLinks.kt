package com.jinsupark.helpumta.ui.screen.auth.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import com.jinsupark.helpumta.ui.util.PolicyUrls

// "가입·로그인하면 동의로 본다"는 문장은 약관 본문에 있어 화면엔 링크만 둔다
@Composable
fun PolicyLinks(modifier: Modifier = Modifier) {
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)
    )

    Text(
        text = buildAnnotatedString {
            withLink(LinkAnnotation.Url(PolicyUrls.TERMS, linkStyle)) { append("이용약관") }
            append("  ·  ")
            withLink(LinkAnnotation.Url(PolicyUrls.PRIVACY, linkStyle)) { append("개인정보처리방침") }
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}