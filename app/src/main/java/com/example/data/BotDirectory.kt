package com.example.data

object BotDirectory {
    val allInterests = listOf(
        "Musik", "Travel", "Gaming", "Fotografi", "Kopi",
        "Kuliner", "Film", "Membaca", "Olahraga", "Pantai"
    )

    private val firstNames = listOf(
        "Ayu", "Nadia", "Putri", "Kirana", "Salsa", "Dinda", "Tari", "Rania", "Bella", "Cinta",
        "Hana", "Yuna", "Sakura", "Mina", "Sora", "Elena", "Sofia", "Maya", "Clara", "Lina",
        "Aulia", "Nabila", "Vania", "Fanny", "Gita", "Intan", "Laras", "Melati", "Novi", "Olivia",
        "Puspita", "Qory", "Raisa", "Sinta", "Tiara", "Utami", "Vera", "Winda", "Xena", "Yulia",
        "Zara", "Amira", "Bianca", "Chika", "Delia", "Erika", "Fiona", "Grace", "Helena", "Irene"
    )

    private val lastNames = listOf(
        "Samudra", "Karang", "Ombak", "Mutiara", "Pantai", "Biru", "Senja", "Lestari", "Pratiwi", "Kusuma",
        "Tanaka", "Kim", "Park", "Cruz", "Santos", "Morales", "Sari", "Wijaya", "Permata", "Cahaya",
        "Aoki", "Lee", "Chen", "Vega", "Luna", "Marina", "Koral", "Dewi", "Maheswari", "Anggraini"
    )

    private data class CitySpot(
        val country: String,
        val lat: Double,
        val lon: Double
    )

    private val locations = listOf(
        CitySpot("Indonesia", -6.2088, 106.8456),
        CitySpot("Indonesia", -6.9175, 107.6191),
        CitySpot("Indonesia", -7.2575, 112.7521),
        CitySpot("Indonesia", -8.6705, 115.2126),
        CitySpot("Indonesia", -7.7956, 110.3695),
        CitySpot("Japan", 35.6762, 139.6503),
        CitySpot("South Korea", 37.5665, 126.9780),
        CitySpot("Singapore", 1.3521, 103.8198),
        CitySpot("Malaysia", 3.1390, 101.6869),
        CitySpot("Thailand", 13.7563, 100.5018),
        CitySpot("Australia", -33.8688, 151.2093),
        CitySpot("Spain", 41.3874, 2.1686),
        CitySpot("France", 48.8566, 2.3522),
        CitySpot("United Kingdom", 51.5072, -0.1276),
        CitySpot("USA", 34.0522, -118.2437)
    )

    private val bios = listOf(
        "Suka dengar suara ombak dan ngobrol santai.",
        "Pecinta kopi pagi, perjalanan laut, dan musik akustik.",
        "Mencari teman baru untuk bertukar cerita & budaya.",
        "Hobi foto sunset di tepi pantai dan main game santai.",
        "Senang kenalan dengan teman baru dari mana saja!"
    )

    /**
     * Exactly 150 female bot profiles seeking male friends.
     */
    val bots: List<PublicProfile> by lazy {
        (1..150).map { index ->
            val first = firstNames[(index - 1) % firstNames.size]
            val last = lastNames[((index - 1) * 7) % lastNames.size]
            val spot = locations[(index - 1) % locations.size]
            val avatarIdx = ((index - 1) % 6) + 1
            val interestA = allInterests[(index - 1) % allInterests.size]
            val interestB = allInterests[(index + 2) % allInterests.size]
            val interestC = allInterests[(index + 5) % allInterests.size]
            // Slight coordinate jitter so nearby bots vary realistically
            val latOffset = ((index % 9) - 4) * 0.015
            val lonOffset = (((index / 9) % 9) - 4) * 0.015

            PublicProfile(
                userId = "bot_$index",
                displayName = "$first $last",
                gender = "FEMALE",
                preferredGender = "OPPOSITE", // Seeking male friends
                avatarId = "female_$avatarIdx",
                bio = bios[(index - 1) % bios.size],
                country = spot.country,
                interests = listOf(interestA, interestB, interestC).distinct(),
                latitude = spot.lat + latOffset,
                longitude = spot.lon + lonOffset,
                discoverable = true,
                fishingActive = true
            )
        }
    }

    fun pickRandomBot(
        preferredInterests: List<String>,
        excludeIds: Set<String>
    ): PublicProfile {
        val pool = bots.filterNot { it.userId in excludeIds }.ifEmpty { bots }
        val scored = if (preferredInterests.isNotEmpty()) {
            pool.sortedByDescending { bot ->
                bot.interests.count { it in preferredInterests }
            }.take(25)
        } else {
            pool
        }
        return scored.random()
    }
}
