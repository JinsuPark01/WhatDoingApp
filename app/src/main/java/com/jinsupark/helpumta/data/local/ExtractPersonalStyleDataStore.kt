package com.jinsupark.helpumta.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalTemplate
import com.jinsupark.helpumta.domain.model.extract.ExtractRatio
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.extractPersonalStyleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "extract_personal_style"
)

@Singleton
class ExtractPersonalStyleDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.extractPersonalStyleDataStore

    val style: Flow<ExtractPersonalStyle> = dataStore.data
        // 읽기 실패 시 앱이 죽지 않도록 기본값으로 복구
        .catch { e ->
            if (e is IOException) emit(emptyPreferences())
            else throw e
        }
        .map { prefs ->
            val default = ExtractPersonalStyle()
            ExtractPersonalStyle(
                template = prefs[KEY_TEMPLATE]
                    ?.let { runCatching { ExtractPersonalTemplate.valueOf(it) }.getOrNull() }
                    ?: default.template,
                ratio = prefs[KEY_RATIO]
                    ?.let { runCatching { ExtractRatio.valueOf(it) }.getOrNull() }
                    ?: default.ratio,
                showLogo = prefs[KEY_SHOW_LOGO] ?: default.showLogo,
                fillOutsideDays = prefs[KEY_FILL_OUTSIDE_DAYS] ?: default.fillOutsideDays,
                showPhoto = prefs[KEY_SHOW_PHOTO] ?: default.showPhoto,
                palettes = ExtractPersonalTemplate.entries.mapNotNull { template ->
                    prefs[paletteKey(template)]
                        ?.let(ExtractPaletteCodec::decode)
                        ?.let { template to it }
                }.toMap()
            )
        }

    suspend fun save(style: ExtractPersonalStyle) {
        dataStore.edit { prefs ->
            prefs[KEY_TEMPLATE] = style.template.name
            prefs[KEY_RATIO] = style.ratio.name
            prefs[KEY_SHOW_LOGO] = style.showLogo
            prefs[KEY_FILL_OUTSIDE_DAYS] = style.fillOutsideDays
            prefs[KEY_SHOW_PHOTO] = style.showPhoto
            ExtractPersonalTemplate.entries.forEach { template ->
                val key = paletteKey(template)
                val palette = style.palettes[template]
                if (palette != null) prefs[key] = ExtractPaletteCodec.encode(palette)
                else prefs.remove(key)
            }
        }
    }

    private companion object {
        val KEY_TEMPLATE = stringPreferencesKey("template")
        val KEY_RATIO = stringPreferencesKey("ratio")
        val KEY_SHOW_LOGO = booleanPreferencesKey("show_logo")
        val KEY_FILL_OUTSIDE_DAYS = booleanPreferencesKey("fill_outside_days")
        val KEY_SHOW_PHOTO = booleanPreferencesKey("show_photo")

        fun paletteKey(template: ExtractPersonalTemplate) =
            stringPreferencesKey("palette_${template.name}")
    }
}