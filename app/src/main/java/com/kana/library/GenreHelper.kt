package com.kana.library

import androidx.compose.ui.graphics.Color

object GenreHelper {

    // Standard ID3v1 & extended ID3v2 genre numbers
    val ID3_GENRES: Map<Int, String> = mapOf(
        0 to "Blues", 1 to "Classic Rock", 2 to "Country", 3 to "Dance", 4 to "Disco",
        5 to "Funk", 6 to "Grunge", 7 to "Hip-Hop", 8 to "Jazz", 9 to "Metal",
        10 to "New Age", 11 to "Oldies", 12 to "Other", 13 to "Pop", 14 to "R&B",
        15 to "Rap", 16 to "Reggae", 17 to "Rock", 18 to "Techno", 19 to "Industrial",
        20 to "Alternative", 21 to "Ska", 22 to "Death Metal", 23 to "Pranks",
        24 to "Soundtrack", 25 to "Euro-Techno", 26 to "Ambient", 27 to "Trip-Hop",
        28 to "Vocal", 29 to "Jazz+Funk", 30 to "Fusion", 31 to "Trance",
        32 to "Classical", 33 to "Instrumental", 34 to "Acid", 35 to "House",
        36 to "Game", 37 to "Sound Clip", 38 to "Gospel", 39 to "Noise",
        40 to "Alternative Rock", 41 to "Bass", 42 to "Soul", 43 to "Punk",
        44 to "Space", 45 to "Meditative", 46 to "Instrumental Pop", 47 to "Instrumental Rock",
        48 to "Ethnic", 49 to "Gothic", 50 to "Darkwave", 51 to "Techno-Industrial",
        52 to "Electronic", 53 to "Pop-Folk", 54 to "Eurodance", 55 to "Dream",
        56 to "Southern Rock", 57 to "Comedy", 58 to "Cult", 59 to "Gangsta",
        60 to "Top 40", 61 to "Christian Rap", 62 to "Pop/Funk", 63 to "Jungle",
        64 to "Native American", 65 to "Cabaret", 66 to "New Wave", 67 to "Psychadelic",
        68 to "Rave", 69 to "Showtunes", 70 to "Trailer", 71 to "Lo-Fi",
        72 to "Tribal", 73 to "Acid Punk", 74 to "Acid Jazz", 75 to "Polka",
        76 to "Retro", 77 to "Musical", 78 to "Rock & Roll", 79 to "Hard Rock",
        80 to "Folk", 81 to "Folk-Rock", 82 to "National Folk", 83 to "Swing",
        84 to "Fast Fusion", 85 to "Bebob", 86 to "Latin", 87 to "Revival",
        88 to "Celtic", 89 to "Bluegrass", 90 to "Avantgarde", 91 to "Gothic Rock",
        92 to "Progressive Rock", 93 to "Psychedelic Rock", 94 to "Symphonic Rock",
        95 to "Slow Rock", 96 to "Big Band", 97 to "Chorus", 98 to "Easy Listening",
        99 to "Acoustic", 100 to "Humour", 101 to "Speech", 102 to "Chanson",
        103 to "Opera", 104 to "Chamber Music", 105 to "Sonata", 106 to "Symphony",
        107 to "Booty Bass", 108 to "Primus", 109 to "Porn Groove", 110 to "Satire",
        111 to "Slow Jam", 112 to "Club", 113 to "Tango", 114 to "Samba",
        115 to "Folklore", 116 to "Ballad", 117 to "Power Ballad", 118 to "Rhythmic Soul",
        119 to "Freestyle", 120 to "Duet", 121 to "Punk Rock", 122 to "Drum Solo",
        123 to "A capella", 124 to "Euro-House", 125 to "Dance Hall", 126 to "Goa",
        127 to "Drum & Bass", 128 to "Club-House", 129 to "Hardcore", 130 to "Terror",
        131 to "Indie", 132 to "BritPop", 133 to "Afro-Punk", 134 to "Polsk Punk",
        135 to "Beat", 136 to "Christian Gangsta Rap", 137 to "Heavy Metal",
        138 to "Black Metal", 139 to "Crossover", 140 to "Contemporary Christian",
        141 to "Christian Rock", 142 to "Merengue", 143 to "Salsa", 144 to "Thrash Metal",
        145 to "Anime", 146 to "J-Pop", 147 to "Synthpop", 148 to "Abstract",
        149 to "Art Rock", 150 to "Baroque", 151 to "Bhangra", 152 to "Big Beat",
        153 to "Breakbeat", 154 to "Chillout", 155 to "Downtempo", 156 to "Dub",
        157 to "EBM", 158 to "Eclectic", 159 to "Electro", 160 to "Electroclash",
        161 to "Emo", 162 to "Experimental", 163 to "Garage", 164 to "Global",
        165 to "IDM", 166 to "Illbient", 167 to "Industro-Goth", 168 to "Jam Band",
        169 to "Krautrock", 170 to "Leftfield", 171 to "Lounge", 172 to "Math Rock",
        173 to "New Romantic", 174 to "Nu-Breakz", 175 to "Post-Punk", 176 to "Post-Rock",
        177 to "Psytrance", 178 to "Shoegaze", 179 to "Space Rock", 180 to "Trop Rock",
        181 to "World Music", 182 to "Neoclassical", 183 to "Audiobook", 184 to "Audio Theatre",
        185 to "Neue Deutsche Welle", 186 to "Podcast", 187 to "Indie Rock", 188 to "G-Funk",
        189 to "Dubstep", 190 to "Garage Rock", 191 to "Psybient"
    )

    private val DELIMITER_REGEX = Regex("""[;/|,]|\s+/\s+|\s+&\s+""")
    private val PAREN_NUM_REGEX = Regex("""^\((\d+)\)""")
    private val NUMERIC_REGEX = Regex("""^\d+$""")

    // Predefined gradient color pairs for instant lookup without allocations
    private val GRAD_POP = listOf(Color(0xFFE91E63), Color(0xFF880E4F))
    private val GRAD_JPOP = listOf(Color(0xFF00BCD4), Color(0xFF006064))
    private val GRAD_KPOP = listOf(Color(0xFFAB47BC), Color(0xFF4A148C))
    private val GRAD_ROCK = listOf(Color(0xFFD32F2F), Color(0xFF3E2723))
    private val GRAD_METAL = listOf(Color(0xFF455A64), Color(0xFF212121))
    private val GRAD_ANIME = listOf(Color(0xFFFF4081), Color(0xFF7B1FA2))
    private val GRAD_HIPHOP = listOf(Color(0xFFFF6D00), Color(0xFFBF360C))
    private val GRAD_RNB = listOf(Color(0xFFEC407A), Color(0xFFAD1457))
    private val GRAD_JAZZ = listOf(Color(0xFFFFB300), Color(0xFF4E342E))
    private val GRAD_CLASSICAL = listOf(Color(0xFF5C6BC0), Color(0xFF1A237E))
    private val GRAD_SOUNDTRACK = listOf(Color(0xFFFFB74D), Color(0xFFE65100))
    private val GRAD_ELECTRONIC = listOf(Color(0xFF7C4DFF), Color(0xFF311B92))
    private val GRAD_LOFI = listOf(Color(0xFF26A69A), Color(0xFF004D40))
    private val GRAD_ACOUSTIC = listOf(Color(0xFF8D6E63), Color(0xFF3E2723))
    private val GRAD_INDIE = listOf(Color(0xFF66BB6A), Color(0xFF1B5E20))

    private val splitGenreCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private val gradientCache = java.util.concurrent.ConcurrentHashMap<String, List<Color>>()

    @Volatile
    private var cachedSongsRef: java.lang.ref.WeakReference<List<Song>>? = null
    @Volatile
    private var cachedGenreMap: Map<String, List<Song>>? = null
    @Volatile
    private var cachedGenreSummaries: List<GenreSummary>? = null

    /**
     * Clean and normalize a raw genre string from ID3 tags or MediaStore with fast paths.
     */
    fun normalizeGenre(raw: String?): String {
        if (raw.isNullOrBlank()) return "Unknown Genre"
        var trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Unknown Genre"

        // 1. Fast path for numeric format e.g. "13", "145"
        if (trimmed.all { it.isDigit() }) {
            val code = trimmed.toIntOrNull()
            if (code != null && ID3_GENRES.containsKey(code)) {
                return ID3_GENRES[code]!!
            }
        }

        // 2. Fast path for parenthesized format e.g. "(13)"
        if (trimmed.startsWith('(') && trimmed.contains(')')) {
            val parenMatch = PAREN_NUM_REGEX.find(trimmed)
            if (parenMatch != null) {
                val code = parenMatch.groupValues[1].toIntOrNull()
                if (code != null && ID3_GENRES.containsKey(code)) {
                    return ID3_GENRES[code]!!
                }
                trimmed = trimmed.substring(parenMatch.range.last + 1).trim()
            }
        }

        if (trimmed.isBlank()) return "Unknown Genre"
        val lower = trimmed.lowercase()

        // Standardize known genre variations
        return when (lower) {
            "jpop", "j-pop", "j pop" -> "J-Pop"
            "kpop", "k-pop", "k pop" -> "K-Pop"
            "cpop", "c-pop", "c pop" -> "C-Pop"
            "r&b", "rnb", "r and b" -> "R&B"
            "lofi", "lo-fi", "lo fi" -> "Lo-Fi"
            "hip hop", "hiphop", "hip-hop" -> "Hip-Hop"
            "ost", "original soundtrack" -> "Soundtrack"
            "edm" -> "EDM"
            "pop" -> "Pop"
            "rock" -> "Rock"
            "metal", "heavy metal" -> "Metal"
            "jazz" -> "Jazz"
            "blues" -> "Blues"
            "classical" -> "Classical"
            "electronic", "electro" -> "Electronic"
            "anime" -> "Anime"
            "vocaloid" -> "Vocaloid"
            "synthpop", "synth-pop" -> "Synthpop"
            "city pop", "citypop" -> "City Pop"
            "acoustic" -> "Acoustic"
            "folk" -> "Folk"
            "indie", "indie rock", "indie pop" -> "Indie"
            "general", "all genres", "unknown" -> "Unknown Genre"
            else -> {
                if (lower.contains("soundtrack")) {
                    "Soundtrack"
                } else {
                    // Title-case every word properly
                    trimmed.split(" ").filter { it.isNotBlank() }.joinToString(" ") { word ->
                        word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    }
                }
            }
        }
    }

    /**
     * Splits a genre string into distinct normalized genre names if multiple genres are embedded
     * (e.g. "Pop / Rock", "Anime; J-Pop", "Soundtrack, Instrumental") with caching.
     */
    fun splitGenres(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return listOf("Unknown Genre")
        return splitGenreCache.getOrPut(raw) {
            if (!raw.contains(';') && !raw.contains('/') && !raw.contains('|') && !raw.contains(',') && !raw.contains('&')) {
                listOf(normalizeGenre(raw))
            } else {
                val parts = raw.split(DELIMITER_REGEX)
                    .map { normalizeGenre(it) }
                    .filter { it.isNotBlank() }
                    .distinct()
                if (parts.isEmpty()) listOf("Unknown Genre") else parts
            }
        }
    }

    /**
     * Check if a song matches a given target genre (supporting multi-genre tags with fast path).
     */
    fun songMatchesGenre(song: Song, targetGenre: String): Boolean {
        if (targetGenre.equals("Unknown Genre", ignoreCase = true)) {
            return song.genre.isBlank() || song.genre.equals("Unknown Genre", ignoreCase = true)
        }
        if (song.genre.equals(targetGenre, ignoreCase = true)) return true
        val genres = splitGenres(song.genre)
        return genres.any { it.equals(targetGenre, ignoreCase = true) } ||
                song.genre.contains(targetGenre, ignoreCase = true)
    }

    /**
     * Precompute a single-pass genre mapping and summaries for instant UI performance.
     */
    fun getGenreData(songs: List<Song>): Pair<Map<String, List<Song>>, List<GenreSummary>> {
        val cachedRef = cachedSongsRef?.get()
        val gMap = cachedGenreMap
        val gSums = cachedGenreSummaries
        if (cachedRef === songs && gMap != null && gSums != null) {
            return Pair(gMap, gSums)
        }

        val map = LinkedHashMap<String, ArrayList<Song>>()
        val unknown = ArrayList<Song>()

        for (song in songs) {
            val splits = splitGenres(song.genre)
            var hasValid = false
            for (g in splits) {
                if (g.isNotBlank() && !g.equals("Unknown Genre", ignoreCase = true)) {
                    hasValid = true
                    map.getOrPut(g) { ArrayList() }.add(song)
                }
            }
            if (!hasValid) {
                unknown.add(song)
            }
        }

        val summaries = ArrayList<GenreSummary>(map.size + 1)
        val sortedKeys = map.keys.sorted()
        for (k in sortedKeys) {
            val sList = map[k]!!
            val albumIdSet = HashSet<Long>(sList.size)
            var topArt: android.net.Uri? = null
            for (s in sList) {
                albumIdSet.add(s.albumId)
                if (topArt == null && s.artworkUri != null) {
                    topArt = s.artworkUri
                }
            }
            summaries.add(
                GenreSummary(
                    genre = k,
                    songCount = sList.size,
                    albumCount = albumIdSet.size,
                    topArtworkUri = topArt ?: sList.firstOrNull()?.mediaUri
                )
            )
        }

        if (unknown.isNotEmpty()) {
            map["Unknown Genre"] = unknown
            val albumIdSet = HashSet<Long>(unknown.size)
            var topArt: android.net.Uri? = null
            for (s in unknown) {
                albumIdSet.add(s.albumId)
                if (topArt == null && s.artworkUri != null) {
                    topArt = s.artworkUri
                }
            }
            summaries.add(
                GenreSummary(
                    genre = "Unknown Genre",
                    songCount = unknown.size,
                    albumCount = albumIdSet.size,
                    topArtworkUri = topArt ?: unknown.firstOrNull()?.mediaUri
                )
            )
        } else if (summaries.isEmpty() && songs.isNotEmpty()) {
            map["General"] = ArrayList(songs)
            val albumIdSet = HashSet<Long>(songs.size)
            for (s in songs) albumIdSet.add(s.albumId)
            summaries.add(
                GenreSummary(
                    genre = "General",
                    songCount = songs.size,
                    albumCount = albumIdSet.size,
                    topArtworkUri = songs.firstOrNull()?.artworkUri ?: songs.firstOrNull()?.mediaUri
                )
            )
        }

        cachedSongsRef = java.lang.ref.WeakReference(songs)
        cachedGenreMap = map
        cachedGenreSummaries = summaries
        return Pair(map, summaries)
    }

    /**
     * Provide a tailored gradient background for genre cards with memoization.
     */
    fun getGenreGradient(genre: String): List<Color> {
        return gradientCache.getOrPut(genre) {
            val lower = genre.lowercase()
            when {
                lower.contains("pop") && !lower.contains("k-pop") && !lower.contains("j-pop") -> GRAD_POP
                lower.contains("j-pop") -> GRAD_JPOP
                lower.contains("k-pop") -> GRAD_KPOP
                lower.contains("rock") -> GRAD_ROCK
                lower.contains("metal") -> GRAD_METAL
                lower.contains("anime") || lower.contains("vocaloid") -> GRAD_ANIME
                lower.contains("hip-hop") || lower.contains("rap") -> GRAD_HIPHOP
                lower.contains("r&b") || lower.contains("soul") -> GRAD_RNB
                lower.contains("jazz") || lower.contains("blues") -> GRAD_JAZZ
                lower.contains("classical") -> GRAD_CLASSICAL
                lower.contains("soundtrack") || lower.contains("ost") -> GRAD_SOUNDTRACK
                lower.contains("electronic") || lower.contains("edm") || lower.contains("dance") -> GRAD_ELECTRONIC
                lower.contains("lo-fi") || lower.contains("ambient") || lower.contains("chill") -> GRAD_LOFI
                lower.contains("acoustic") || lower.contains("folk") -> GRAD_ACOUSTIC
                lower.contains("indie") -> GRAD_INDIE
                else -> {
                    // Deterministic gradient from genre name hash
                    val hash = kotlin.math.abs(genre.hashCode())
                    val hue1 = (hash % 360).toFloat()
                    val hue2 = ((hash + 45) % 360).toFloat()
                    listOf(
                        Color.hsl(hue1, 0.75f, 0.45f),
                        Color.hsl(hue2, 0.85f, 0.25f)
                    )
                }
            }
        }
    }
}

data class GenreSummary(
    val genre: String,
    val songCount: Int,
    val albumCount: Int,
    val topArtworkUri: android.net.Uri?
)
