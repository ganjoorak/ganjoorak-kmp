package net.ganjoorak.app.data

import net.ganjoorak.app.data.remote.VerseDto

private val AI_PREFIX = Regex("^هوش مصنوعی:\\s*")

// Harakat, Quranic marks, tatweel, and punctuation that Ganjoor's verse text often has and the displayed lines drop.
private val MARKS = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200C\\u200F،؛,!?؟.:\"'«»()\\[\\]{}]")

private fun cleanSummary(raw: String?): String? =
    raw?.replace('\u00a0', ' ')?.trim()?.replace(AI_PREFIX, "")?.trim()?.ifEmpty { null }

private fun normalize(text: String): String =
    text.replace('\u00a0', ' ')
        .replace(Regex("[يىئ]"), "ی")
        .replace('ك', 'ک')
        .replace(MARKS, " ")
        .replace(Regex("\\s+"), " ")
        .trim()

/**
 * Plain-Persian meaning of the couplet made of [lines], from Ganjoor's verses endpoint (same matching as the website):
 * a full text match first, then any single matching mesra, then the 0-based [pairIndex].
 */
fun meaningForCouplet(verses: List<VerseDto>, lines: List<String>, pairIndex: Int?): String? {
    val meanings = mutableMapOf<Int, String>()
    val keys = mutableMapOf<Int, MutableList<String>>()
    for (verse in verses) {
        cleanSummary(verse.coupletSummary)?.let { if (verse.coupletIndex !in meanings) meanings[verse.coupletIndex] = it }
        normalize(verse.text.orEmpty()).takeIf { it.isNotEmpty() }?.let { keys.getOrPut(verse.coupletIndex) { mutableListOf() } += it }
    }
    val needle = lines.map(::normalize).filter { it.isNotEmpty() }
    if (needle.isNotEmpty()) {
        keys.entries.firstOrNull { (_, k) -> needle.size == k.size && needle.indices.all { needle[it] == k[it] } }
            ?.let { return meanings[it.key] }
        keys.entries.firstOrNull { (_, k) -> needle.any { it in k } }?.let { return meanings[it.key] }
    }
    return pairIndex?.let { meanings[it] }
}
