package com.kana.settings

import androidx.annotation.StringRes
import com.kana.R

enum class AppLanguage(val code: String, @param:StringRes val displayNameRes: Int) {
    ENGLISH("en", R.string.language_english),
    INDONESIAN("in", R.string.language_indonesian);

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase()) {
                "id", "in" -> INDONESIAN
                else -> ENGLISH
            }
        }
    }
}
