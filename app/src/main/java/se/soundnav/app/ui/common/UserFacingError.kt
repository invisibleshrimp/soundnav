package se.soundnav.app.ui.common

import android.content.Context
import androidx.annotation.StringRes

/** User-visible error text — never expose raw exception messages. */
fun Context.userFacingError(@StringRes fallbackRes: Int): String = getString(fallbackRes)
