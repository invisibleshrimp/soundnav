package se.soundnav.app.data.local

import java.security.MessageDigest

/** Stable account identity, without persisting tokens, passwords or raw server addresses. */
internal fun connectionScope(vararg parts: String): String = MessageDigest.getInstance("SHA-256")
    .digest(parts.joinToString("\u0000").toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it) }

internal fun AudiobookshelfCredentials.progressScope(): String =
    connectionScope(serverUrl.trimEnd('/'), username, libraryId)
