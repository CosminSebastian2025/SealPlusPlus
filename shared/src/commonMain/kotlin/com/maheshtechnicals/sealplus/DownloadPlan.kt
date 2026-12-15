package com.maheshtechnicals.sealplus

public enum class DownloadFormat {
    BEST,
    AUDIO,
    MP4,
}

public data class DownloadPlan(
    val url: String,
    val outputDirectory: String,
    val format: DownloadFormat = DownloadFormat.BEST,
) {
    public fun arguments(): List<String> =
        buildList {
            add("-P")
            add(outputDirectory)
            add("--newline")
            add("--no-warnings")
            if (format == DownloadFormat.AUDIO) {
                add("--extract-audio")
            } else if (format == DownloadFormat.MP4) {
                add("--merge-output-format")
                add("mp4")
            }
            add(url)
        }
}

public object UrlValidator {
    public fun isSupportedHttpUrl(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return false
        val schemeSeparator = trimmed.indexOf("://")
        if (schemeSeparator <= 0) return false
        val scheme = trimmed.substring(0, schemeSeparator).lowercase()
        if (scheme != "http" && scheme != "https") return false
        val authority =
            trimmed.substring(schemeSeparator + 3).substringBefore('/').substringBefore('?')
        return authority.isNotBlank() && "." in authority
    }
}
