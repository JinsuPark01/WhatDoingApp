package com.jinsupark.helpumta.data.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageSaver @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun saveToGallery(bitmap: Bitmap, fileName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    // Android 10+ : 앱 전용 폴더에 저장 (권한 불필요)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/헬품타"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val uri = resolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return@withContext Result.failure(Exception("저장 위치를 만들 수 없습니다"))

                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                } ?: return@withContext Result.failure(Exception("파일을 쓸 수 없습니다"))

                // 쓰는 도중엔 다른 앱(갤러리)에 보이지 않게 했다가 끝나면 공개
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }

                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * 공유용 — 갤러리가 아니라 캐시에 쓴다. 공유만 하려는 사람 갤러리에 쌓이지 않고 저장 권한도 필요 없다.
     * 공유 대상 앱이 언제 읽을지 몰라 덮어쓰지 않고 새 이름으로 만들되, 지난 파일은 지워 캐시에 쌓이지 않게 한다.
     */
    suspend fun saveForShare(bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }

                val file = File(dir, "helpumta_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }

                Result.success(
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private companion object {
        // res/xml/file_paths.xml 의 cache-path 와 같아야 한다
        const val SHARE_DIR = "shared"
    }
}