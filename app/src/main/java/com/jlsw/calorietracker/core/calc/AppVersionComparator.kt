package com.jlsw.calorietracker.core.calc

object AppVersionComparator {

    fun isNewer(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseSegments(remoteTag)
        val current = parseSegments(currentVersion)
        if (remote.isEmpty()) return false
        val len = maxOf(remote.size, current.size)
        for (i in 0 until len) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseSegments(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val core = cleaned.substringBefore('-').substringBefore('+')
        return core.split('.').mapNotNull { it.trim().toIntOrNull() }
    }
}
