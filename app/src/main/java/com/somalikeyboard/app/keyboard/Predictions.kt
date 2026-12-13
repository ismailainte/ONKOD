package com.somalikeyboard.app.keyboard

import java.text.Normalizer
import java.util.Locale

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

private val packagedSomaliWords = listOf(
    "waxaan", "waxaad", "waxay", "waxaa", "rabaa", "rabtaa", "rabaan", "doonayaa", "doonaysaa",
    "sameeyay", "sameynayaa", "sax", "saxay", "qor", "qoraal", "eray", "ereyada", "app",
    "keyboard", "luqad", "soomaali", "somali", "mahadsanid", "fadlan", "haye", "haa", "maya",
    "maanta", "berri", "shalay", "hadda", "marka", "haddii", "maxaa", "sidee", "halkee",
    "goorma", "guri", "guriga", "shaqo", "shaqada", "sawir", "video", "link", "google",
    "play", "store", "com", "ismailainte", "onkod",
    "Lix kor", "Todob", "Dirir", "Gu'soore", "Samoolad", "Sadbuux", "Karan", "Diraacgood",
    "Samalaho", "Sidataal", "Dambasame", "Baldaaq",
)

private val packagedSomaliNames = listOf(
    "Abdi", "Cabdi", "Abdul", "Cabdul", "Abdalla", "Cabdalla", "Abdalle", "Cabdalle",
    "Abdulkadir", "Cabdulkadir", "Abdulqaadir", "Cabdulqaadir", "Abdulkarim", "Cabdulkarim",
    "Abdulwadoud", "Cabdulwadoud", "Abdulwaduud", "Cabdulwaduud", "Abdulwahid", "Cabdulwahid",
    "Abdulmajid", "Cabdulmajid", "Abdulmalik", "Cabdulmalik", "Abdulaziz", "Cabdulaziz",
    "Abdulahi", "Cabdulahi", "Abdullahi", "Cabdullaahi", "Abdulrahman", "Cabdulraxmaan",
    "Abdiwahid", "Cabdiwaaxid", "Abdinajib", "Cabdinajiib", "Abdirahman", "Cabdiraxmaan",
    "Abdirahim", "Cabdiraxiim", "Abdikadir", "Cabdiqaadir", "Abdiqadir", "Cabdiqadir",
    "Abdikarim", "Cabdikariim", "Abdinasir", "Cabdinaasir", "Abdinur", "Cabdinuur",
    "Abdirizak", "Cabdirisaaq", "Abdiasis", "Cabdicasiis", "Abdishakur", "Cabdishakuur",
    "Abdisalam", "Cabdisalaan", "Abdifatah", "Cabdifataax", "Abdirashid", "Cabdirashiid",
    "Abdiqadar", "Cabdiqadar", "Ashwaq", "Ashwaaq",
    "Abdirisaq", "Cabdirisaaq", "Abdihakim", "Cabdixakiin", "Abdihamid", "Cabdixamiid",
    "Abdihafid", "Cabdixaafid", "Abdiwali", "Cabdiwali", "Abdiweli", "Cabdiweli",
    "Abdijabar", "Cabdijabaar", "Abdimajid", "Cabdimajiid", "Abdimalik", "Cabdimaalik",
    "Ahmed", "Axmed", "Ayanle", "Cayaanle", "Ali", "Cali", "Omar", "Cumar", "Osman", "Cusmaan",
    "Hassan", "Xasan", "Hussein", "Xuseen", "Mohamed", "Maxamed", "Muhammad", "Mahamed",
    "Mahad", "Mahamud", "Maxamuud", "Mustafa", "Mustafe", "Yusuf", "Yuusuf", "Yasin", "Yaasiin",
    "Ibrahim", "Ibraahim", "Iqra", "Iqro",  "Ismail", "Ismaaciil", "Isse", "Ciise", "Aden", "Aadan",
    "Jama", "Jaamac", "Jamac", "Jamaal", "Raage", "Roble", "Rooble", "Geedi", "Faarax", "Farah",
    "Warsame", "Warfaa", "Wacays", "Weheliye", "Samatar", "Shire", "Shiine",
    "Guuleed", "Guleed", "Bile", "Biixi", "Barre", "Bare", "Cawaale", "Awale", "Aweis", "Caweys",
    "Dahir", "Daahir", "Hirsi", "Xirsi", "Mire", "Miire", "Muse", "Muuse", "Nuur", "Nur",
    "Iimaan", "Iman", "Idriis", "Idris", "Isxaaq", "Ishaq", "Irfaan", "Irfan", "Ifan", "Ifaan", "Idil",   "Ilyaas",
    "Ilyas", "Ibraahin", "Ibraahim", "Iid", "Iidle", "Iimaanle", "Iimaanow", "Isaaq",
    "Said", "Saciid", "Saacid", "Salaad", "Salad", "Sugulle", "Sugaal", "Tuur", "Tukaale",
    "Qaasim", "Qasim", "Qorane", "Qalinle", "Qaybdiid", "Kayse", "Khadar", "Kheyre", "Khayre",
    "Liban", "Liibaan", "Mataan", "Nageeye", "Odawaa", "Rashiid", "Rashid",
    "Sahane", "Sahal", "Sharmaarke", "Sharmarke", "Suleiman", "Sulaymaan", "Siciid",
    "Tahlil", "Taliye", "Ugaas", "Wali", "Weli", "Yare", "Zaki",
    "Aamina", "Aminah", "Ayaan", "Ayan", "Asli", "Aslii", "Asha", "Caasha", "Aisha", "Caaisha",
    "Amal", "Amran", "Camran", "Anab", "Canab", "Anisa", "Aniisa", "Ardo", "Ardaa",
    "Barni", "Barwaaqo", "Bilan", "Bishaaro", "Bushra", "Busra", "Cawo", "Cibaado",
    "Deeqa", "Deeqo", "Deka", "Fadumo", "Faadumo", "Fartuun", "Fartun", "Farxiya", "Farhiya",
    "Fowsiya", "Fowsiyo", "Filsan", "Hibo", "Hodan", "Huda", "Ishwaq", "Ishwaaq", "Iimaan", "Iman", "Idriis",
    "Idris", "Isxaaq", "Ishaq", "Irfaan", "Irfan", "Ismahaan", "Ismahan", "Ilwaad", "Ilwad",
    "Ikhlaas", "Ikhlas", "Ifrah", "Ifraax", "Ikraan", "Ikram", "Ikran", "Ibtisam", "Ibtisaam",
    "Ilhaan", "Ilhan", "Iftin", "Iglan", "Istahil", "Istaahil", "Ifka", "Ifra", "Ifrah", "Ifraax",
    "Jamiila", "Jamila", "Juwaariya", "Khadra", "Khadija", "Khadiija",
    "Kaltuun", "Kaltun", "Leyla", "Leila", "Ladan", "Luul", "Maryan", "Mariam", "Muna",
    "Nadra", "Nadiifo", "Nafisa", "Nafiisa", "Nasteexo", "Nasteho", "Nimco",
    "Raxma", "Rahma", "Roda", "Rooda", "Sahra", "Sahro", "Samiira", "Samira", "Shukri",
    "Sucaad", "Suad", "Ubax", "Ubah", "Xaliimo", "Halima", "Xamdi", "Hamdi", "Xaawo", "Hawo",
    "Yusra", "Zahra", "Zaynab", "Zeynab",
)

private val allahAttributeNameRoots = listOf(
    "Rahman", "Raheem", "Malik", "Quddus", "Salam", "Mumin", "Muhaymin", "Aziz", "Jabbar",
    "Mutakabbir", "Khaliq", "Baari", "Musawwir", "Ghaffar", "Qahhar", "Wahhab", "Razzaq",
    "Fattah", "Alim", "Qabid", "Basit", "Khafid", "Rafi", "Muizz", "Mudhill", "Sami",
    "Basir", "Hakam", "Adl", "Latif", "Khabir", "Halim", "Azim", "Ghafur", "Shakur",
    "Ali", "Kabir", "Hafiz", "Muqit", "Hasib", "Jalil", "Karim", "Raqib", "Mujib",
    "Wasi", "Hakim", "Wadud", "Majid", "Baith", "Shahid", "Haqq", "Wakil", "Qawiyy",
    "Matin", "Wali", "Hamid", "Muhsi", "Mubdi", "Muid", "Muhyi", "Mumit", "Hayy",
    "Qayyum", "Wajid", "Maajid", "Wahid", "Ahad", "Samad", "Qadir", "Muqtadir",
    "Muqaddim", "Muakhkhir", "Awwal", "Akhir", "Zahir", "Batin", "Waali", "Mutaali",
    "Barr", "Tawwab", "Muntaqim", "Afuww", "Rauf", "Malikulmulk", "Dhuljalaliwalikram",
    "Muqsit", "Jaami", "Ghani", "Mughni", "Mani", "Darr", "Nafi", "Nur", "Hadi",
    "Badi", "Baqi", "Warith", "Rashid", "Sabur",
)

private val packagedAllahAbdNames = allahAttributeNameRoots.flatMap { root ->
    listOf("Abdul$root", "Cabdi$root")
}

private val packagedCountryNames: List<String> by lazy {
    Locale.getISOCountries()
        .map { code -> Locale("", code).getDisplayCountry(Locale.ENGLISH) }
        .filter { it.isNotBlank() }
        .distinct()
}

private val packagedSomaliPlaceNames = listOf(
    "Soomaaliya", "Somalia", "Jabuuti", "Djibouti", "Itoobiya", "Ethiopia", "Ereteriya", "Eritrea",
    "Kiiniya", "Kenya", "Uganda", "Tansaaniya", "Tanzania", "Suudaan", "Sudan", "Koonfur Suudaan",
    "South Sudan", "Masar", "Egypt", "Liibiya", "Libya", "Tuunis", "Tunisia", "Aljeeriya", "Algeria",
    "Marooko", "Morocco", "Muritaaniya", "Mauritania", "Nayjeeriya", "Nigeria", "Gaana", "Ghana",
    "Koonfur Afrika", "South Africa", "Turkiga", "Turkey", "Faransiiska", "France", "Ingiriiska",
    "United Kingdom", "Mareykanka", "United States", "Kanada", "Canada", "Shiinaha", "China", "Jabbaan",
    "Japan", "Hindiya", "India", "Bakistaan", "Pakistan", "Sacuudiga", "Saudi Arabia", "Imaaraadka",
    "United Arab Emirates", "Qadar", "Qatar", "Kuweyt", "Kuwait", "Baxrayn", "Bahrain", "Cumaan", "Oman",
    "Yemen", "Suuriya", "Syria", "Lubnaan", "Lebanon", "Urdun", "Jordan", "Falastiin", "Palestine",
    "Iiraan", "Iran", "Ciraaq", "Iraq", "Talyaaniga", "Italy", "Jarmalka", "Germany", "Isbayn", "Spain",
    "Bortuqaal", "Portugal", "Nederlaan", "Netherlands", "Biljam", "Belgium", "Iswiidhan", "Sweden",
    "Noorwey", "Norway", "Deenmark", "Denmark", "Finland", "Giriig", "Greece", "Ruushka", "Russia",
    "Yukrayn", "Ukraine", "Ostareeliya", "Australia", "Barasiil", "Brazil",
)

private val packagedCapitalNames = listOf(
    "Abu Dhabi", "Abuja", "Accra", "Addis Ababa", "Algiers", "Amman", "Amsterdam", "Andorra la Vella",
    "Ankara", "Antananarivo", "Apia", "Ashgabat", "Asmara", "Astana", "Asuncion", "Athens", "Baghdad",
    "Baku", "Bamako", "Bandar Seri Begawan", "Bangkok", "Bangui", "Banjul", "Basseterre", "Beijing",
    "Beirut", "Belgrade", "Belmopan", "Berlin", "Bern", "Bishkek", "Bissau", "Bogota", "Brasilia",
    "Bratislava", "Brazzaville", "Bridgetown", "Brussels", "Bucharest", "Budapest", "Buenos Aires",
    "Bujumbura", "Cairo", "Canberra", "Caracas", "Castries", "Chisinau", "Colombo", "Conakry",
    "Copenhagen", "Dakar", "Damascus", "Dhaka", "Dili", "Djibouti", "Dodoma", "Doha", "Dublin",
    "Dushanbe", "Freetown", "Funafuti", "Gaborone", "Georgetown", "Gitega", "Guatemala City",
    "Hanoi", "Harare", "Havana", "Helsinki", "Honiara", "Islamabad", "Jakarta", "Jerusalem", "Juba",
    "Kabul", "Kampala", "Kathmandu", "Khartoum", "Kigali", "Kingston", "Kingstown", "Kinshasa",
    "Kuala Lumpur", "Kuwait City", "Kyiv", "Libreville", "Lilongwe", "Lima", "Lisbon", "Ljubljana",
    "Lome", "London", "Luanda", "Lusaka", "Luxembourg", "Madrid", "Majuro", "Malabo", "Male",
    "Managua", "Manama", "Manila", "Maputo", "Maseru", "Mbabane", "Mexico City", "Minsk",
    "Mogadishu", "Monaco", "Monrovia", "Montevideo", "Moroni", "Moscow", "Muscat", "Nairobi",
    "Nassau", "Naypyidaw", "N'Djamena", "New Delhi", "Ngerulmud", "Niamey", "Nicosia", "Nouakchott",
    "Nuku'alofa", "Oslo", "Ottawa", "Ouagadougou", "Palikir", "Panama City", "Paramaribo", "Paris",
    "Phnom Penh", "Podgorica", "Port Louis", "Port Moresby", "Port of Spain", "Port Vila", "Port-au-Prince",
    "Porto-Novo", "Prague", "Praia", "Pretoria", "Pyongyang", "Quito", "Rabat", "Reykjavik", "Riga",
    "Riyadh", "Rome", "Roseau", "Saint George's", "Saint John's", "San Jose", "San Marino", "San Salvador",
    "Sanaa", "Santiago", "Santo Domingo", "Sao Tome", "Sarajevo", "Seoul", "Singapore", "Skopje",
    "Sofia", "South Tarawa", "Sri Jayawardenepura Kotte", "Stockholm", "Sucre", "Suva", "Tallinn",
    "Tashkent", "Tbilisi", "Tegucigalpa", "Tehran", "Thimphu", "Tirana", "Tokyo", "Tripoli", "Tunis",
    "Ulaanbaatar", "Vaduz", "Valletta", "Vatican City", "Victoria", "Vienna", "Vientiane", "Vilnius",
    "Warsaw", "Washington", "Wellington", "Windhoek", "Yamoussoukro", "Yaounde", "Yaren", "Yerevan",
    "Zagreb", "Mogadishu", "Muqdisho", "Hargeisa", "Garoowe", "Garowe",
)

private val permanentPlaceNames: List<String> by lazy {
    (packagedCountryNames + packagedSomaliPlaceNames + packagedCapitalNames)
        .distinctBy { it.lowercase(Locale.ROOT) }
}

private val permanentDictionaryByLanguage: Map<Lang, List<String>> by lazy {
    Lang.entries.associateWith { lang ->
        val words = when (lang) {
            Lang.SO -> packagedSomaliWords + packagedSomaliNames + packagedAllahAbdNames + permanentPlaceNames
            Lang.EN, Lang.EN_UK -> commonPredictions + permanentPlaceNames
            else -> predictionsByLanguage[lang].orEmpty() + permanentPlaceNames
        }
        words.distinctBy { it.lowercase(Locale.ROOT) }
    }
}

private fun permanentDictionaryWordsFor(lang: Lang): List<String> =
    permanentDictionaryByLanguage[lang].orEmpty()

fun permanentDictionarySuggestionsFor(
    token: String,
    lang: Lang,
    additionalPlaces: List<String> = emptyList(),
    maxSuggestions: Int = 30,
): List<String> {
    val cleanToken = token.trim()
    if (cleanToken.length < 2) return emptyList()
    return (permanentDictionaryWordsFor(lang).asSequence() + additionalPlaces.asSequence())
        .asSequence()
        .distinctBy { it.lowercase(Locale.ROOT) }
        .filter { it.length > cleanToken.length && it.startsWith(cleanToken, ignoreCase = true) }
        .map { it.matchNameCaseOf(cleanToken) }
        .take(maxSuggestions)
        .toList()
}

fun isPermanentDictionaryWord(
    word: String,
    lang: Lang,
    additionalPlaces: List<String> = emptyList(),
): Boolean {
    val cleanWord = word.trim()
    if (cleanWord.isEmpty()) return false
    return permanentDictionaryWordsFor(lang).any { it.equals(cleanWord, ignoreCase = true) } ||
        additionalPlaces.any { it.equals(cleanWord, ignoreCase = true) }
}

fun somaliNameSuggestionsFor(token: String, lang: Lang, maxSuggestions: Int = 12): List<String> {
    if (lang != Lang.SO) return emptyList()
    val cleanToken = token.trim()
    if (cleanToken.isEmpty()) return emptyList()
    return (packagedSomaliNames + packagedAllahAbdNames)
        .asSequence()
        .distinctBy { it.lowercase(Locale.ROOT) }
        .filter { name -> name.startsWith(cleanToken, ignoreCase = true) }
        .map { name -> name.matchNameCaseOf(cleanToken) }
        .distinct()
        .take(maxSuggestions)
        .toList()
}

private fun String.matchNameCaseOf(token: String): String {
    if (token.isNotEmpty() && token.all { !it.isLetter() || it.isUpperCase() }) {
        return uppercase(Locale.ROOT)
    }
    if (token.firstOrNull()?.isUpperCase() == true) {
        return replaceFirstChar { it.uppercase(Locale.ROOT) }
    }
    return lowercase(Locale.ROOT)
}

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

fun typingHistorySuggestionsFor(
    token: String,
    history: List<TypingHistoryItem>,
    lang: Lang,
    selectedLanguages: List<Lang>,
    multilingual: Boolean,
    maxSuggestions: Int = 3,
): List<String> {
    val cleanToken = token.trim()
    if (cleanToken.length < 2) return emptyList()
    val languages = if (multilingual) (listOf(lang) + selectedLanguages).distinct() else listOf(lang)
    return history
        .asSequence()
        .filter { item -> item.lang in languages }
        .filter { item ->
            item.text.length > cleanToken.length &&
                item.text.startsWith(cleanToken, ignoreCase = true)
        }
        .sortedWith(compareByDescending<TypingHistoryItem> { it.lastUsedAt }.thenByDescending { it.uses })
        .map { item -> item.text }
        .distinctBy { item -> item.lowercase(Locale.ROOT) }
        .map { candidate -> candidate.matchCaseOf(cleanToken) }
        .take(maxSuggestions)
        .toList()
}

fun nextWordSuggestionsFor(
    previousWord: String,
    history: List<NextWordPredictionItem>,
    lang: Lang,
    selectedLanguages: List<Lang>,
    multilingual: Boolean,
    maxSuggestions: Int = 3,
): List<String> {
    val cleanPrevious = previousWord.trim().lowercase(Locale.ROOT)
    if (cleanPrevious.length < 2) return emptyList()
    val languages = if (multilingual) (listOf(lang) + selectedLanguages).distinct() else listOf(lang)
    return history
        .asSequence()
        .filter { item -> item.lang in languages }
        .filter { item -> item.previous.lowercase(Locale.ROOT) == cleanPrevious }
        .sortedWith(compareByDescending<NextWordPredictionItem> { it.uses }.thenByDescending { it.lastUsedAt })
        .map { item -> item.next }
        .distinctBy { item -> item.lowercase(Locale.ROOT) }
        .take(maxSuggestions)
        .toList()
}

fun spellingCorrectionSuggestionsFor(
    token: String,
    history: List<TypingHistoryItem>,
    additionalPlaces: List<String> = emptyList(),
    lang: Lang,
    selectedLanguages: List<Lang>,
    multilingual: Boolean,
    maxSuggestions: Int = 3,
): List<String> {
    val cleanToken = token.trim()
    if (cleanToken.length < 3) return emptyList()
    val cleanKey = cleanToken.normalizedPredictionKey()
    val languages = if (multilingual) (listOf(lang) + selectedLanguages).distinct() else listOf(lang)
    val maxDistance = if (cleanKey.length <= 5) 1 else 2
    val usageByWord = buildMap {
        history.asSequence()
            .filter { it.lang in languages }
            .forEach { item ->
                val key = item.text.normalizedPredictionKey()
                put(key, maxOf(get(key) ?: 0, item.uses))
            }
    }
    val learnedCandidates = history.asSequence()
        .filter { item -> item.lang in languages }
        .map { it.text }
    val dictionaryCandidates = languages.asSequence()
        .flatMap { permanentDictionaryWordsFor(it).asSequence() } + additionalPlaces.asSequence()
    return (learnedCandidates + dictionaryCandidates)
        .asSequence()
        .filter { candidate -> candidate.length >= 3 }
        .filterNot { candidate -> candidate.equals(cleanToken, ignoreCase = true) }
        .distinctBy { candidate -> candidate.normalizedPredictionKey() }
        .filter { candidate ->
            kotlin.math.abs(candidate.normalizedPredictionKey().length - cleanKey.length) <= maxDistance
        }
        .mapNotNull { candidate ->
            val candidateKey = candidate.normalizedPredictionKey()
            val distance = levenshteinDistance(cleanKey, candidateKey, maxDistance)
            if (distance <= maxDistance) candidate to distance else null
        }
        .sortedWith(
            compareBy<Pair<String, Int>> { it.second }
                .thenByDescending { pair ->
                    usageByWord[pair.first.normalizedPredictionKey()] ?: 0
                }
                .thenBy { it.first.length },
        )
        .map { (candidate, _) -> candidate.matchCaseOf(cleanToken) }
        .take(maxSuggestions)
        .toList()
}

private val emojiKeywords: Map<String, List<String>> = mapOf(
    "happy" to listOf("😊", "😄"), "farax" to listOf("😊"), "farxad" to listOf("😊"), "smile" to listOf("😊"),
    "laugh" to listOf("😂", "🤣"), "haha" to listOf("😂"), "lol" to listOf("😂"), "qosol" to listOf("😂"),
    "sad" to listOf("😢"), "cry" to listOf("😭"), "oohin" to listOf("😭"), "sorry" to listOf("🙏", "😔"),
    "love" to listOf("❤️", "😍"), "jaceyl" to listOf("❤️"), "heart" to listOf("❤️"), "kiss" to listOf("😘"),
    "angry" to listOf("😡"), "mad" to listOf("😡"), "cool" to listOf("😎"), "fire" to listOf("🔥"),
    "ok" to listOf("👌"), "okay" to listOf("👌"), "yes" to listOf("✅"), "no" to listOf("❌"),
    "thanks" to listOf("🙏"), "thank" to listOf("🙏"), "mahadsanid" to listOf("🙏"), "please" to listOf("🙏"),
    "hello" to listOf("👋"), "hi" to listOf("👋"), "salaam" to listOf("👋"), "asc" to listOf("👋"),
    "good" to listOf("👍"), "great" to listOf("👍"), "nice" to listOf("👍"), "bad" to listOf("👎"),
    "birthday" to listOf("🎂", "🎉"), "party" to listOf("🎉"), "gift" to listOf("🎁"),
    "money" to listOf("💰"), "cash" to listOf("💵"), "phone" to listOf("📱"), "call" to listOf("📞"),
    "message" to listOf("💬"), "email" to listOf("📧"), "camera" to listOf("📷"), "photo" to listOf("📷"),
    "sawir" to listOf("📷"), "music" to listOf("🎵"), "song" to listOf("🎵"), "book" to listOf("📚"),
    "home" to listOf("🏠"), "house" to listOf("🏠"), "guri" to listOf("🏠"), "work" to listOf("💼"),
    "school" to listOf("🏫"), "car" to listOf("🚗"), "bus" to listOf("🚌"), "plane" to listOf("✈️"),
    "food" to listOf("🍽️"), "eat" to listOf("🍽️"), "coffee" to listOf("☕"), "tea" to listOf("🍵"),
    "pizza" to listOf("🍕"), "burger" to listOf("🍔"), "apple" to listOf("🍎"), "banana" to listOf("🍌"),
    "football" to listOf("⚽"), "soccer" to listOf("⚽"), "basketball" to listOf("🏀"), "game" to listOf("🎮"),
    "sun" to listOf("☀️"), "rain" to listOf("🌧️"), "cloud" to listOf("☁️"), "moon" to listOf("🌙"),
    "star" to listOf("⭐"), "world" to listOf("🌍"), "earth" to listOf("🌍"), "somali" to listOf("🇸🇴"),
    "soomaali" to listOf("🇸🇴"), "somalia" to listOf("🇸🇴"), "turkey" to listOf("🇹🇷"), "turkiye" to listOf("🇹🇷"),
    "france" to listOf("🇫🇷"), "uk" to listOf("🇬🇧"), "britain" to listOf("🇬🇧"), "usa" to listOf("🇺🇸"),
    "america" to listOf("🇺🇸"), "uae" to listOf("🇦🇪"), "emirates" to listOf("🇦🇪"),
)

private val countryFlagsByName: Map<String, String> by lazy {
    val aliases = mapOf(
        "usa" to "US", "us" to "US", "america" to "US", "unitedstates" to "US",
        "uk" to "GB", "britain" to "GB", "greatbritain" to "GB", "england" to "GB",
        "uae" to "AE", "emirates" to "AE", "turkiye" to "TR", "somali" to "SO", "soomaali" to "SO",
        "soomaaliya" to "SO", "somaliya" to "SO", "somalia" to "SO",
        "jabuuti" to "DJ", "djibouti" to "DJ",
        "itoobiya" to "ET", "ethiopia" to "ET",
        "kenya" to "KE", "kiinya" to "KE",
        "uganda" to "UG", "ugandha" to "UG",
        "tansaaniya" to "TZ", "tanzania" to "TZ",
        "suudaan" to "SD", "sudan" to "SD",
        "soomaaliya" to "SO", "somalia" to "SO", "somaliland" to "SO",
        "jabuuti" to "DJ", "jabuti" to "DJ", "djibouti" to "DJ",
        "itoobiya" to "ET", "ethiopia" to "ET", "xabashi" to "ET",
        "ereteriya" to "ER", "eritrea" to "ER",
        "koonfursuudaan" to "SS", "southsudan" to "SS",
        "masar" to "EG", "egypt" to "EG",
        "liibiya" to "LY", "libya" to "LY",
        "tuunis" to "TN", "tunisia" to "TN",
        "aljeeriya" to "DZ", "algeria" to "DZ",
        "marooko" to "MA", "morocco" to "MA",
        "muritaaniya" to "MR", "mauritania" to "MR",
        "nayjeeriya" to "NG", "nigeria" to "NG",
        "gaana" to "GH", "ghana" to "GH",
        "koonfurafrika" to "ZA", "southafrica" to "ZA",
        "turkiga" to "TR", "turki" to "TR", "turkey" to "TR",
        "faransiiska" to "FR", "france" to "FR",
        "ingiriiska" to "GB", "boqortooyadamidoobay" to "GB",
        "mareykanka" to "US", "maraykanka" to "US", "amerika" to "US",
        "kanada" to "CA", "canada" to "CA",
        "shiinaha" to "CN", "china" to "CN",
        "japan" to "JP", "jabbaan" to "JP",
        "hindiya" to "IN", "india" to "IN",
        "bakistaan" to "PK", "pakistan" to "PK",
        "bangladesh" to "BD", "bangaladesh" to "BD",
        "sacuudiga" to "SA", "sacuudi" to "SA", "saudiarabia" to "SA",
        "imaraadka" to "AE", "imaaraadka" to "AE", "emaraadka" to "AE",
        "qadar" to "QA", "qatar" to "QA",
        "kuwait" to "KW", "kuweyt" to "KW",
        "baxrayn" to "BH", "bahrain" to "BH",
        "cumaan" to "OM", "oman" to "OM",
        "yemen" to "YE", "suuriya" to "SY", "syria" to "SY",
        "lubnaan" to "LB", "lebanon" to "LB",
        "urdun" to "JO", "jordan" to "JO",
        "falastiin" to "PS", "palestine" to "PS",
        "israaiil" to "IL", "israel" to "IL",
        "iraan" to "IR", "iran" to "IR",
        "ciraaq" to "IQ", "iraq" to "IQ",
        "afgaanistaan" to "AF", "afghanistan" to "AF",
        "talyaaniga" to "IT", "italy" to "IT",
        "jarmalka" to "DE", "germany" to "DE",
        "isbayn" to "ES", "isbeyn" to "ES", "spain" to "ES",
        "bortuqaal" to "PT", "portugal" to "PT",
        "nederlaan" to "NL", "netherlands" to "NL",
        "biljam" to "BE", "belgium" to "BE",
        "sweden" to "SE", "iswiidhan" to "SE",
        "norway" to "NO", "noorwey" to "NO",
        "denmark" to "DK", "deenmark" to "DK",
        "finland" to "FI", "giriig" to "GR", "greece" to "GR",
        "ruushka" to "RU", "russia" to "RU",
        "yukrayn" to "UA", "ukraine" to "UA",
        "australia" to "AU", "ostareeliya" to "AU",
        "brazil" to "BR", "barasiil" to "BR",
        "argentina" to "AR", "mexico" to "MX", "meksiko" to "MX",
        "chile" to "CL", "jile" to "CL",
        "colombia" to "CO", "venezuela" to "VE",
        "malaysia" to "MY", "maleysiya" to "MY",
        "indonesia" to "ID", "induniisiya" to "ID",
        "korea" to "KR", "koonfurkorea" to "KR", "waqooyikorea" to "KP",
        "thailand" to "TH", "tayland" to "TH",
        "vietnam" to "VN", "fitnaam" to "VN",
        "singapore" to "SG", "singabuur" to "SG",
        "philippines" to "PH", "filibiin" to "PH",
        "rwanda" to "RW", "ruwanda" to "RW",
        "burundi" to "BI", "burundi" to "BI",
        "senegal" to "SN", "sinigaal" to "SN",
        "mali" to "ML", "maali" to "ML",
        "niger" to "NE", "nayjar" to "NE",
        "chad" to "TD", "jaad" to "TD",
        "cameroon" to "CM", "kameroon" to "CM",
        "angola" to "AO", "angoole" to "AO",
        "mozambique" to "MZ", "musaambiik" to "MZ",
        "madagascar" to "MG", "madagaskar" to "MG",
        "switzerland" to "CH", "iswisarland" to "CH",
        "austria" to "AT", "ostariya" to "AT",
        "ireland" to "IE", "ayrland" to "IE",
        "poland" to "PL", "booland" to "PL",
        "romania" to "RO", "roomaaniya" to "RO",
        "bulgaria" to "BG", "bulgaariya" to "BG",
        "albania" to "AL", "albaaniya" to "AL",
        "serbia" to "RS", "seeriya" to "RS",
    )
    val generated = Locale.getISOCountries().flatMap { code ->
        val locale = Locale("", code)
        listOf(locale.getDisplayCountry(Locale.ENGLISH), locale.displayCountry)
            .filter { it.isNotBlank() }
            .map { it.normalizedEmojiKey() to flagEmojiForCountryCode(code) }
    }
    generated.plus(aliases.map { (name, code) -> name.normalizedEmojiKey() to flagEmojiForCountryCode(code) }).toMap()
}

fun emojiSuggestionsFor(token: String, maxSuggestions: Int = 3): List<String> {
    val cleanToken = token.normalizedEmojiKey()
    if (cleanToken.length < 2) return emptyList()
    val exactMatches = buildList {
        emojiKeywords[cleanToken]?.let { addAll(it) }
        countryFlagsByName[cleanToken]?.let { add(it) }
    }
    val countryTypoMatches = countryFlagTypoSuggestions(cleanToken)
    val prefixMatches = buildList {
        emojiKeywords.entries
            .filterNot { (_, emojis) -> emojis.all { it.isCountryFlagEmoji() } }
            .filter { (keyword, _) -> keyword.startsWith(cleanToken) }
            .forEach { (_, emojis) -> addAll(emojis) }
    }
    return (exactMatches + countryTypoMatches + prefixMatches)
        .distinct()
        .take(maxSuggestions)
}

private fun countryFlagTypoSuggestions(cleanToken: String): List<String> {
    if (cleanToken.length < 4) return emptyList()
    val maxDistance = if (cleanToken.length <= 6) 1 else 2
    return countryFlagsByName.entries
        .asSequence()
        .filter { (country, _) -> kotlin.math.abs(country.length - cleanToken.length) <= maxDistance }
        .mapNotNull { (country, flag) ->
            val distance = levenshteinDistance(cleanToken, country, maxDistance)
            if (distance in 1..maxDistance) flag to distance else null
        }
        .sortedBy { it.second }
        .map { it.first }
        .distinct()
        .take(2)
        .toList()
}

private fun String.normalizedEmojiKey(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .filter { it.isLetterOrDigit() }

private fun String.isCountryFlagEmoji(): Boolean {
    if (codePointCount(0, length) != 2) return false
    val first = codePointAt(0)
    val second = codePointAt(Character.charCount(first))
    return first in 0x1F1E6..0x1F1FF && second in 0x1F1E6..0x1F1FF
}

private fun String.normalizedPredictionKey(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .filter { it.isLetterOrDigit() }

private fun levenshteinDistance(left: String, right: String, limit: Int): Int {
    if (kotlin.math.abs(left.length - right.length) > limit) return limit + 1
    if (left == right) return 0
    var previous = IntArray(right.length + 1) { it }
    var current = IntArray(right.length + 1)
    for (leftIndex in 1..left.length) {
        current[0] = leftIndex
        var rowMin = current[0]
        for (rightIndex in 1..right.length) {
            val cost = if (left[leftIndex - 1] == right[rightIndex - 1]) 0 else 1
            current[rightIndex] = minOf(
                current[rightIndex - 1] + 1,
                previous[rightIndex] + 1,
                previous[rightIndex - 1] + cost,
            )
            rowMin = minOf(rowMin, current[rightIndex])
        }
        if (rowMin > limit) return limit + 1
        val swap = previous
        previous = current
        current = swap
    }
    return previous[right.length]
}

private fun flagEmojiForCountryCode(countryCode: String): String =
    countryCode.uppercase(Locale.ROOT)
        .take(2)
        .map { codePoint -> Character.toChars(0x1F1E6 + (codePoint.code - 'A'.code)).concatToString() }
        .joinToString("")

private fun String.matchCaseOf(token: String): String {
    if (token.isEmpty()) return this
    return if (token.first().isUpperCase()) {
        replaceFirstChar { it.uppercase() }
    } else {
        this
    }
}
