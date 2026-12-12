package org.cygnusx1.openbu.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Looks up the fork's newest GitHub release. */
object UpdateCheck {
    const val ReleasePage = "https://github.com/tchavei/openbu/releases/latest"
    private const val LatestReleaseApi = "https://api.github.com/repos/tchavei/openbu/releases/latest"

    // "1.0.30-debug" -> [1, 0, 30]
    private fun versionNumbers(version: String): List<Int> =
        version.takeWhile { it.isDigit() || it == '.' }.split('.').mapNotNull { it.toIntOrNull() }

    fun isNewer(latest: String, installed: String): Boolean {
        val a = versionNumbers(latest)
        val b = versionNumbers(installed)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Tag of the newest release, which equals its versionName. Blocks on the network. */
    fun fetchLatestReleaseTag(): String {
        val connection = URL(LatestReleaseApi).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getString("tag_name")
        } finally {
            connection.disconnect()
        }
    }
}
