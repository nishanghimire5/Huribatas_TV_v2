package com.huribatas.tv

data class Channel(
    val id: String,
    val name: String,
    val logo: String,
    var category: String = Category.OTHER
)

object Category {
    // Display names with emoji prefix for visual scanning
    const val FAVORITES = "⭐ Favorites"
    const val NEPALI = "🇳🇵 Nepali TV"
    const val NEWS = "📰 News"
    const val ENTERTAINMENT = "🎭 Entertainment"
    const val MOVIES = "🎬 Movies"
    const val SPORTS = "🏏 Sports"
    const val KIDS = "🧸 Kids"
    const val MUSIC = "🎵 Music"
    const val DOCUMENTARY = "🌿 Discovery"
    const val RELIGIOUS = "🕉 Religious"
    const val INTERNATIONAL = "🌍 International"
    const val OTHER = "📺 Other"
    const val ALL = "📋 All Channels"

    // Order shown on home screen
    val displayOrder = listOf(
        FAVORITES, NEPALI, NEWS, ENTERTAINMENT, MOVIES,
        SPORTS, KIDS, MUSIC, DOCUMENTARY, RELIGIOUS,
        INTERNATIONAL, OTHER, ALL
    )

    /**
     * Classify a channel by name. First matching category wins.
     * Specific categories checked before general "Nepali" catch-all.
     */
    fun classify(name: String): String {
        val n = name.lowercase().trim()

        // Sports — very distinct vocabulary
        if (containsAny(n, "sport", "espn", "ten 1", "ten 2", "ten 3", "ten 5",
                "1 sport", "setanta", "dd sports", "ptv sports", "action sports",
                "a sports", "npl live")) return SPORTS

        // Kids
        if (containsAny(n, "cbeebies", "baby tv", "nick", "cartoon", "pogo",
                "disney", "hungama", "discovery kids", "lolly kids", "sonic")) return KIDS

        // Music
        if (containsAny(n, "music", "mtv", "vh1", "9x", "mastii", "sangeet",
                "j music", "nat geo music", "b4u music", "sony mix", "zoom",
                "zing", "etc bollywood", "e 24", "ary musik", "insync",
                "bindass", "m tunes", "i love")) return MUSIC

        // Documentary / Discovery
        if (containsAny(n, "discovery", "nat geo", "national geographic",
                "animal planet", "tlc", "history tv", "bbc earth",
                "cgtn doc", "investigation", "kangba")) return DOCUMENTARY

        // Religious
        if (containsAny(n, "bhakti", "darshan", "deep tv", "dharma", "omkar",
                "satsang", "shadhna", "aastha", "sanskar", "peace tv",
                "peace of mind", "madani", "daystar", "tbn", "angel tv",
                "god tv", "ary qtv", "divya", "siddhababa")) return RELIGIOUS

        // Movies
        if (containsAny(n, "hbo", "cinemax", "cinema", " movies", "movie ",
                "max hd", "max ", "sony pix", "pix ", "wb", "filmy",
                "lotus", "pictures", "gold", "cineplex", "manoranjan",
                "house full", "utv movies", "dabangg", "bhojpuri cinema",
                "b4u", "sony max", "zee bollywood", "zee classic",
                "zee action", "and pictures", "cinemaworld",
                "star utsav movies", "star gold")) return MOVIES

        // News (Nepali + Indian + International)
        if (containsAny(n, "news", "samachar", "tv today", "abc news", "abc news",
                "cnn", "bbc news", "ndtv", "aajtak", "republic", "ary news",
                "ptv world", "trt", "al jazeera", "france 24", "dw-tv",
                "rt english", "times now", "cgtn", "voa", "earth news",
                "satya tathya", "sarokar", "news x", "abp", "zee news",
                "india news", "india tv", "dd news", "ndtv profit",
                "ntv news", "abc ", "ntv kohalpur", "ntv itahari",
                "ntv plus", "araniko", "rapti darpan", "capital tv",
                "global tv", "business plus", "btv business", "zee business",
                "good times", "samaya", "dd kishan")) return NEWS

        // International (foreign-language, non-Indian)
        if (containsAny(n, "nhk", "arirang", "tv 5 monde", "cuba", "tve",
                "kbs korea", "abc australia", "xizang", "ua tv",
                "ptv world", "ary digital", "ary family", "ary zindagi",
                "hum sitaray", "akash bangla", "fashion tv", "cinemachi",
                "wow ", "smile ", "go to luxe", "gtv")) return INTERNATIONAL

        // Indian Entertainment
        if (containsAny(n, "colors", "zee tv", "zee anmol", "zee cafe",
                "star plus", "star bharat", "star world", "star life",
                "star jalsha", "star utsav", "sony entertainment",
                "sony sab", "sony pal", "and tv", "rishtey", "anjan",
                "hum masala", "sahara", "dangal", "dd national",
                "dd bharati", "ptc punjabi", "disney international",
                "comedy central", "axn", "nari hd", "and pictures hd")) return ENTERTAINMENT

        // Nepali (broad catch — anything with Nepal/Nepali context)
        if (containsAny(n, "nepal", "kantipur", "ap1", "himalaya", "sagarmatha",
                "avenues", "mountain tv", "galaxy 4k", "prime times",
                "janata", "makalu", "metv", "yoho", "ntv", "image hd",
                "gandaki", "itv nepal", "trishuli", "nice television",
                "bagmati", "everest tv", "mithila", "deuti", "kisan tv",
                "paryawaran", "rajya", "kalika", "fewa", "kastamandap",
                "indegenous", "education tv", "krishi", "newa",
                "bhadgaun", "channel 4 nepal", "tharu", "sajha tv",
                "team tv", "moonlight", "namaste tv", "buddha",
                "bhairahawa", "tv 1 hd", "lumbini", "tv birgunj",
                "janakpur", "zee nepal", "bhojpuri", "suryodaya",
                "aam nepali", "gnnhd", "akash television", "a1 tv",
                "subhayatra", "saptarangi", "red tv", "yes tv",
                "gorkha", "indreni", "prithivi", "m star",
                "bijaykilla", "janaki", "tilotamma", "devdaha",
                "city one", "samata", "pokhara", "channel ace",
                "arena", "birat", "appan", "my tv", "mukundasen",
                "national gold", "jansanchar", "fewa", "him shikhar",
                "space 4k", "himalaya premium", "bm hd", "health television",
                "vidyalaya", "bodhi", "mega tv", "universal tv",
                "life ok nepal", "nepal mandal", "nari", "sanghu",
                "buddha awaaz", "earth news", "news 24")) return NEPALI

        return OTHER
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean {
        for (needle in needles) if (needle in haystack) return true
        return false
    }
}
