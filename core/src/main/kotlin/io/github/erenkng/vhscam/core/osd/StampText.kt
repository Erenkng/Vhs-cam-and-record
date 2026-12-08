package io.github.erenkng.vhscam.core.osd

import java.text.Normalizer
import java.util.Locale

/** Colour of the date stamp: each look's own, or one the user picked, as ARGB. */
enum class StampColor(val argb: Int?) {
    LOOK(null),
    WHITE(0xFFFFFFFF.toInt()),
    YELLOW(0xFFFFE03A.toInt()),

    /** The film data back's LED orange. */
    ORANGE(0xFFFF6A1A.toInt()),
    RED(0xFFFF3B30.toInt()),
    GREEN(0xFF4CFF6E.toInt()),
}

/**
 * The user's own words on the date stamp, e.g. "YAZ TATİLİ". They go above the date, or take
 * its place when the date stamp is off, in the look's own lettering.
 */
object StampText {

    const val MAX_LENGTH = 24

    /** What may be stored while typing: one line, at most [MAX_LENGTH] characters. */
    fun typed(text: String): String = text.replace(LINE_BREAKS, " ").take(MAX_LENGTH)

    /** What is printed: [typed], without spaces at either end or doubled; null when nothing is left. */
    fun printed(text: String): String? = typed(text).replace(SPACES, " ").trim().ifEmpty { null }

    /**
     * [text] the way a segment display can show it: upper case Latin letters, digits and a few
     * marks. Letters with accents lose them (Ş prints as S, İ and ı as I); anything else is a gap.
     */
    fun forSegments(text: String): String {
        val plain = Normalizer.normalize(text.replace('ı', 'i').replace('İ', 'I'), Normalizer.Form.NFD)
            .replace(MARKS, "")
            .uppercase(Locale.ROOT)
        return plain.map { if (SegmentFont.segments(it) != null) it else ' ' }.joinToString("")
    }

    private val LINE_BREAKS = Regex("[\\r\\n\\t]")
    private val SPACES = Regex(" {2,}")
    private val MARKS = Regex("\\p{Mn}+")
}

/**
 * The lit segments of each character a 35 mm data back's LED display prints. Digits keep the
 * seven segments the date always used; letters use fourteen.
 *
 * Segments: `a` top, `b` upper right, `c` lower right, `d` bottom, `e` lower left, `f` upper
 * left, `g` and `G` the left and right halves of the middle bar, `h` `i` `j` the upper-left
 * diagonal, upper middle and upper-right diagonal, `k` `l` `m` the lower-left diagonal, lower
 * middle and lower-right diagonal. A space and the year's apostrophe light nothing; the
 * painter draws the apostrophe as a tick.
 */
object SegmentFont {

    fun segments(ch: Char): String? = GLYPHS[ch]

    private val GLYPHS: Map<Char, String> = mapOf(
        ' ' to "", '\'' to "",
        '0' to "abcdef", '1' to "bc", '2' to "abgGed", '3' to "abgGcd", '4' to "fgGbc",
        '5' to "afgGcd", '6' to "afgGedc", '7' to "abc", '8' to "abcdefgG", '9' to "abcdfgG",
        'A' to "abcefgG", 'B' to "abcdilG", 'C' to "adef", 'D' to "abcdil", 'E' to "adefg",
        'F' to "aefg", 'G' to "acdefG", 'H' to "bcefgG", 'I' to "adil", 'J' to "bcde",
        'K' to "efgjm", 'L' to "def", 'M' to "bcefhj", 'N' to "bcefhm", 'O' to "abcdef",
        'P' to "abefgG", 'Q' to "abcdefm", 'R' to "abefgGm", 'S' to "acdfgG", 'T' to "ail",
        'U' to "bcdef", 'V' to "efkj", 'W' to "bcefkm", 'X' to "hjkm", 'Y' to "hjl", 'Z' to "adjk",
        '-' to "gG", '+' to "gGil", '/' to "jk", '*' to "gGhijklm", '=' to "dgG", '_' to "d",
        '.' to "", ':' to "", '!' to "i",
    )

    /** Characters drawn as dots instead of segments. */
    val DOTTED: Set<Char> = setOf('.', ':', '!')
}
