package se.soundnav.app.data.network

import java.security.MessageDigest
import java.util.UUID

object NavidromeAuth {

    const val CLIENT_ID = "soundnav-android"
    const val API_VERSION = "1.16.0"
    const val FORMAT = "json"

    fun authParams(username: String, password: String): Map<String, String> {
        val salt = UUID.randomUUID().toString().replace("-", "").take(12)
        val token = md5(password + salt)
        return mapOf(
            "u" to username,
            "t" to token,
            "s" to salt,
            "v" to API_VERSION,
            "c" to CLIENT_ID,
            "f" to FORMAT,
        )
    }

    fun streamParams(username: String, password: String): Map<String, String> {
        val salt = UUID.randomUUID().toString().replace("-", "").take(12)
        val token = md5(password + salt)
        return mapOf(
            "u" to username,
            "t" to token,
            "s" to salt,
            "v" to API_VERSION,
            "c" to CLIENT_ID,
        )
    }

    private fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5")
        val hash = digest.digest(input.toByteArray())
        return hash.joinToString("") { "%02x".format(it) }
    }
}
