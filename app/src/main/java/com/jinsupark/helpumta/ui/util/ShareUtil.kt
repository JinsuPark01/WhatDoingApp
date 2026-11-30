package com.jinsupark.helpumta.ui.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

fun Context.shareImage(uri: Uri) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        // EXTRA_STREAM만으로는 선택기를 거쳐 고른 앱에 읽기 권한이 안 넘어가는 기기가 있다 → ClipData에도 싣는다
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, null))
}