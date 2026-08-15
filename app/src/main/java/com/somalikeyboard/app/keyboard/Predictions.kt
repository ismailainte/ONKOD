package com.somalikeyboard.app.keyboard

private val commonPredictions: List<String> = listOf(
    "hello", "thanks", "thank", "please", "okay", "yes", "no", "today", "tomorrow", "morning",
    "night", "work", "home", "message", "call", "send", "good", "great", "nice", "sorry",
    "love", "friend", "family", "time", "soon", "later", "where", "when", "what", "why",
)

private val predictionsByLanguage: Map<Lang, List<String>> = mapOf(
    Lang.SO to listOf(
        "waan", "waad", "waa", "wuu", "way", "waxaan", "waxaad", "waxay", "waxaa", "haye",
        "haa", "maya", "mahadsanid", "fadlan", "subax", "galab", "habeen", "maanta", "berri",
        "shalay", "guriga", "shaqada", "qof", "qoraal", "sawir", "keyboard", "luqad", "sidee",
        "maxaa", "goorma", "halkee", "waan fiicanahay", "insha allah", "asc", "wcs",
    ),
    Lang.EN to commonPredictions,
    Lang.EN_UK to commonPredictions,
    Lang.FR to listOf(
        "bonjour", "bonsoir", "merci", "oui", "non", "salut", "demain", "aujourd'hui", "travail",
        "maison", "message", "appeler", "envoyer", "bien", "désolé", "famille", "ami", "heure",
        "pourquoi", "comment", "quand", "où", "je", "vous", "nous",
    ),
    Lang.TR to listOf(
        "merhaba", "selam", "teşekkürler", "evet", "hayır", "bugün", "yarın", "iş", "ev",
        "mesaj", "gönder", "iyi", "aile", "arkadaş", "zaman", "neden", "nasıl", "nerede",
    ),
    Lang.FA to listOf(
        "سلام", "ممنون", "بله", "نه", "امروز", "فردا", "خانه", "کار", "پیام", "ارسال",
        "خوب", "دوست", "خانواده", "زمان", "چرا", "چگونه", "کجا",
    ),
    Lang.ES to listOf(
        "hola", "gracias", "sí", "no", "hoy", "mañana", "trabajo", "casa", "mensaje",
        "enviar", "bien", "familia", "amigo", "tiempo", "por qué", "cómo", "dónde",
    ),
    Lang.AR to listOf(
        "مرحبا", "شكرا", "نعم", "لا", "اليوم", "غدا", "البيت", "العمل", "رسالة", "إرسال",
        "جيد", "صديق", "عائلة", "وقت", "لماذا", "كيف", "أين",
    ),
    Lang.HI to listOf(
        "नमस्ते", "धन्यवाद", "हाँ", "नहीं", "आज", "कल", "घर", "काम", "संदेश", "भेजें",
        "अच्छा", "दोस्त", "परिवार", "समय", "क्यों", "कैसे", "कहाँ",
    ),
    Lang.PT to listOf(
        "olá", "obrigado", "sim", "não", "hoje", "amanhã", "trabalho", "casa", "mensagem",
        "enviar", "bom", "família", "amigo", "tempo", "porquê", "como", "onde",
    ),
    Lang.JA to listOf("こんにちは", "ありがとう", "はい", "いいえ", "今日", "明日", "家", "仕事", "メッセージ", "送信"),
    Lang.ZH to listOf("你好", "谢谢", "是", "不是", "今天", "明天", "家", "工作", "消息", "发送"),
    Lang.KO to listOf("안녕하세요", "감사합니다", "네", "아니요", "오늘", "내일", "집", "일", "메시지", "보내기"),
    Lang.RU to listOf("привет", "спасибо", "да", "нет", "сегодня", "завтра", "дом", "работа", "сообщение", "отправить"),
    Lang.UK to listOf("привіт", "дякую", "так", "ні", "сьогодні", "завтра", "дім", "робота", "повідомлення", "надіслати"),
)

fun predictionSuggestionsFor(
    token: String,
    lang: Lang,
    selectedLanguages: List<Lang>,
    multilingual: Boolean,
    maxSuggestions: Int = 3,
): List<String> {
    val cleanToken = token.trim()
    if (cleanToken.length < 2) return emptyList()
    val languages = if (multilingual) (listOf(lang) + selectedLanguages).distinct() else listOf(lang)
    val candidates = languages.flatMap { predictionsByLanguage[it].orEmpty() }
    return candidates
        .asSequence()
        .distinct()
        .filter { candidate -> candidate.length > cleanToken.length }
        .filter { candidate -> candidate.startsWith(cleanToken, ignoreCase = true) }
        .map { candidate -> candidate.matchCaseOf(cleanToken) }
        .take(maxSuggestions)
        .toList()
}

private fun String.matchCaseOf(token: String): String {
    if (token.isEmpty()) return this
    return if (token.first().isUpperCase()) {
        replaceFirstChar { it.uppercase() }
    } else {
        this
    }
}
