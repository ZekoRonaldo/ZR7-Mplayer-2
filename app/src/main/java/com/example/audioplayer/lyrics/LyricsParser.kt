
package com.example.audioplayer.lyrics

class LyricsParser {
    private val timeTagPattern = Regex("\\[(\\d+):(\\d{1,2})(?:\\.(\\d{1,3}))?\\]")
    private val metadataTagPattern = Regex("\\[[A-Za-z#]+:[^\\]]*\\]")

    fun parse(lrcContent: String): List<LyricsLine> {
        val result = mutableListOf<LyricsLine>()
        lrcContent.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            val tags = timeTagPattern.findAll(line).toList()
            if (tags.isEmpty()) return@forEach
            val text = timeTagPattern.replace(line, "").trim()
            if (text.isEmpty()) return@forEach
            tags.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fractionText = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fractionText.length) {
                    1 -> (fractionText.toLongOrNull() ?: 0L) * 100L
                    2 -> (fractionText.toLongOrNull() ?: 0L) * 10L
                    3 -> fractionText.toLongOrNull() ?: 0L
                    else -> 0L
                }
                result += LyricsLine((minutes * 60L + seconds) * 1000L + millis, text)
            }
        }
        return result.sortedBy { it.timeMs }
    }

    /**
     * Reads lyrics that carry no timestamps, which is what the public lyrics source returns when it
     * has no synced version. Metadata tags such as [ar:...] are still skipped, and every remaining
     * line becomes a lyric line at time 0 so it can be shown as a block.
     */
    fun parsePlainText(content: String): List<LyricsLine> {
        val result = mutableListOf<LyricsLine>()
        content.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            if (metadataTagPattern.matches(line)) return@forEach
            result += LyricsLine(0L, line)
        }
        return result
    }

    fun parseFile(filePath: String): List<LyricsLine> = parse(java.io.File(filePath).readText())
}

