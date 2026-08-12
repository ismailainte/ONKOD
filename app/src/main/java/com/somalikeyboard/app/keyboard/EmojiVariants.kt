package com.somalikeyboard.app.keyboard

private val skinToneModifiers = listOf("🏻", "🏼", "🏽", "🏾", "🏿")

object EmojiVariants {
    private val variantsByCategory: Map<EmojiCategory, Map<String, List<String>>> =
        EmojiCategory.entries.associateWith { category ->
            EmojiData.forCategory(category)
                .groupBy(::baseFor)
                .mapValues { (_, variants) -> variants.distinct() }
        }

    fun displayForCategory(
        category: EmojiCategory,
        preferredVariants: Map<String, String>,
        recentEmojis: List<String>,
    ): List<String> {
        if (category == EmojiCategory.RECENT) return recentEmojis

        val seen = LinkedHashSet<String>()
        val display = mutableListOf<String>()
        EmojiData.forCategory(category).forEach { emoji ->
            val base = baseFor(emoji)
            if (seen.add(base)) {
                display += preferredVariants[base] ?: base
            }
        }
        return display
    }

    fun baseFor(emoji: String): String {
        if (emoji.contains("🫱") && emoji.contains("🫲")) return "🤝"
        return skinToneModifiers.fold(emoji) { text, modifier -> text.replace(modifier, "") }
    }

    fun variantsFor(category: EmojiCategory, emoji: String): List<String> {
        val base = baseFor(emoji)
        val variants = variantsByCategory[category]?.get(base)
            ?: variantsByCategory.values.firstNotNullOfOrNull { it[base] }
            ?: emptyList()
        return variants.takeIf { it.size > 1 }.orEmpty()
    }
}
