package com.example.core

object ContentModeration {
    private val contactAndBankKeywords = listOf(
        "whatsapp", "wa.me", "wa ", " wa", "w.a", "instagram", "ig ", " ig", "@",
        "telegram", "t.me", "line", "tiktok", "facebook", "fb", "snapchat",
        "no bank", "rekening", "norek", "no rek", "bca", "bri", "bni", "mandiri",
        "gopay", "ovo", "dana", "paypal", "transfer", "nomor hp", "no hp", "telepon"
    )

    private val inappropriateKeywords = listOf(
        "anjing", "bangsat", "kontol", "memek", "babi", "goblok", "tolol",
        "fuck", "shit", "bitch", "asshole", "porn", "sex", "nude", "bokep", "bugil"
    )

    private val phoneRegex = Regex("(\\+?\\d[\\d\\s\\-]{7,}\\d)")

    data class ModerationResult(
        val flagged: Boolean,
        val reasons: List<String>
    )

    fun inspectMessage(text: String): ModerationResult {
        val lower = text.lowercase()
        val reasons = mutableListOf<String>()

        if (contactAndBankKeywords.any { lower.contains(it) } || phoneRegex.containsMatchIn(lower)) {
            reasons.add("Informasi kontak/akun pribadi atau nomor bank")
        }
        if (inappropriateKeywords.any { lower.contains(it) }) {
            reasons.add("Kata-kata kurang pantas")
        }
        return ModerationResult(flagged = reasons.isNotEmpty(), reasons = reasons)
    }
}
