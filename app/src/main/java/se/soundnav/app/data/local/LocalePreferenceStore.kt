package se.soundnav.app.data.local

import android.content.Context
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import se.soundnav.app.R

enum class AppLanguage(
    val storageValue: String,
    /** BCP 47 tag passed to [LocaleListCompat]; null means follow the system. */
    val localeTag: String?,
    @StringRes val labelRes: Int,
) {
    SYSTEM("system", null, R.string.settings_language_system),
    ENGLISH("en", "en", R.string.settings_language_english),
    SWEDISH("sv", "sv", R.string.settings_language_swedish),
    DANISH("da", "da", R.string.settings_language_danish),
    NORWEGIAN("nb", "nb", R.string.settings_language_norwegian),
    FINNISH("fi", "fi", R.string.settings_language_finnish),
    ICELANDIC("is", "is", R.string.settings_language_icelandic),
    GERMAN("de", "de", R.string.settings_language_german),
    FRENCH("fr", "fr", R.string.settings_language_french),
    SPANISH("es", "es", R.string.settings_language_spanish),
    ITALIAN("it", "it", R.string.settings_language_italian),
    PORTUGUESE("pt", "pt", R.string.settings_language_portuguese),
    DUTCH("nl", "nl", R.string.settings_language_dutch),
    POLISH("pl", "pl", R.string.settings_language_polish),
    CZECH("cs", "cs", R.string.settings_language_czech),
    SLOVAK("sk", "sk", R.string.settings_language_slovak),
    SLOVENIAN("sl", "sl", R.string.settings_language_slovenian),
    CROATIAN("hr", "hr", R.string.settings_language_croatian),
    HUNGARIAN("hu", "hu", R.string.settings_language_hungarian),
    ROMANIAN("ro", "ro", R.string.settings_language_romanian),
    BULGARIAN("bg", "bg", R.string.settings_language_bulgarian),
    GREEK("el", "el", R.string.settings_language_greek),
    ESTONIAN("et", "et", R.string.settings_language_estonian),
    LATVIAN("lv", "lv", R.string.settings_language_latvian),
    LITHUANIAN("lt", "lt", R.string.settings_language_lithuanian),
    MALTESE("mt", "mt", R.string.settings_language_maltese),
    IRISH("ga", "ga", R.string.settings_language_irish),
    CHINESE("zh", "zh-CN", R.string.settings_language_chinese),
    HINDI("hi", "hi", R.string.settings_language_hindi),
    ;

    companion object {
        fun fromStorage(value: String?): AppLanguage {
            return entries.firstOrNull { it.storageValue == value } ?: SYSTEM
        }

        /** Languages shown in Settings, System first then the rest in declaration order. */
        fun pickerEntries(): List<AppLanguage> = entries
    }
}

class LocalePreferenceStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage {
        return AppLanguage.fromStorage(prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.storageValue))
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.storageValue).apply()
        applyLanguage(language)
    }

    fun applyStoredLanguage() {
        applyLanguage(getLanguage())
    }

    private fun applyLanguage(language: AppLanguage) {
        val locales = language.localeTag
            ?.let { LocaleListCompat.forLanguageTags(it) }
            ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }

    private companion object {
        const val PREFS_NAME = "soundnav_locale_prefs"
        const val KEY_LANGUAGE = "app_language"
    }
}
