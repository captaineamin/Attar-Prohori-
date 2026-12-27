package com.example.ui

import com.attarprohori.shared.GlobalLanguageCatalog

object Strings {
    fun pick(lang: String, en: String, bn: String): String {
        return if (GlobalLanguageCatalog.normalizeCode(lang) == "bn") bn else en
    }
}
