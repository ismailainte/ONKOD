package com.somalikeyboard.app.keyboard

/**
 * A single key on the "abc"/symbol pages. `id` is what gets passed to
 * [KeyboardController.onKeyDown] (mirrors the `data-k` attribute in the source design).
 *
 * `label` is shown when [KeyboardState.lang] is Somali; `enLabel` (if present) overrides it
 * for the SH/DH/KH digraph keys when the English layer is active.
 */
data class KeySpec(
    val id: String,
    val label: String,
    val enLabel: String? = null,
    val weight: Float = 1f,
    val special: Boolean = false,
    val fontSize: Float = 20f,
    val bottomAlign: Boolean = false,
)

sealed class RowItem {
    data class K(val spec: KeySpec) : RowItem()
    data class Blank(val weight: Float) : RowItem()
}

private fun key(id: String, label: String, weight: Float = 1f, fontSize: Float = 20f) =
    RowItem.K(KeySpec(id, label, weight = weight, fontSize = fontSize))

private fun digraph(id: String, soLabel: String, enLabel: String, weight: Float = 1f) =
    RowItem.K(KeySpec(id, soLabel, enLabel, weight = weight, fontSize = 14.5f))

private fun blank(weight: Float) = RowItem.Blank(weight)

object Layouts {

    val numberRow: List<RowItem> = (1..9).map { key(it.toString(), it.toString()) } +
        key("0", "0")

    private val arabicNumberRow: List<RowItem> =
        listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠").map { key(it, it) }

    private val persianNumberRow: List<RowItem> =
        listOf("۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰").map { key(it, it) }

    private val osmanyaNumberRow: List<RowItem> =
        listOf("𐒡", "𐒢", "𐒣", "𐒤", "𐒥", "𐒦", "𐒧", "𐒨", "𐒩", "𐒠").map { key(it, it, fontSize = 18f) }

    fun numberRow(lang: Lang, layout: KeyboardLayout): List<RowItem> = when {
        lang == Lang.SO && layout == KeyboardLayout.OSMANYA -> osmanyaNumberRow
        lang == Lang.AR -> arabicNumberRow
        lang == Lang.FA -> persianNumberRow
        else -> numberRow
    }

    fun numberRow(lang: Lang): List<RowItem> = when (lang) {
        Lang.AR -> arabicNumberRow
        Lang.FA -> persianNumberRow
        else -> numberRow
    }

    val qwerty: List<List<RowItem>> = listOf(
        listOf(
            key("q", "Q"), key("w", "W"), key("e", "E"), key("r", "R"), key("t", "T"),
            key("y", "Y"), key("u", "U"), key("i", "I"), key("o", "O"),
            digraph("kh", "KH", "P"),
        ),
        listOf(
            blank(0.5f),
            key("a", "A"), key("s", "S"), key("d", "D"), key("f", "F"), key("g", "G"),
            key("h", "H"), key("j", "J"), key("k", "K"), key("l", "L"),
            blank(0.5f),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            digraph("sh", "SH", "Z"), key("x", "X"), key("c", "C"),
            digraph("dh", "DH", "V"), key("b", "B"), key("n", "N"), key("m", "M"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val latinQwerty: List<List<RowItem>> = listOf(
        listOf(
            key("q", "Q"), key("w", "W"), key("e", "E"), key("r", "R"), key("t", "T"),
            key("y", "Y"), key("u", "U"), key("i", "I"), key("o", "O"), key("p", "P"),
        ),
        listOf(
            blank(0.5f),
            key("a", "A"), key("s", "S"), key("d", "D"), key("f", "F"), key("g", "G"),
            key("h", "H"), key("j", "J"), key("k", "K"), key("l", "L"),
            blank(0.5f),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("z", "Z"), key("x", "X"), key("c", "C"), key("v", "V"),
            key("b", "B"), key("n", "N"), key("m", "M"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val latinAbc: List<List<RowItem>> = listOf(
        listOf(
            key("a", "A"), key("b", "B"), key("c", "C"), key("d", "D"), key("e", "E"),
            key("f", "F"), key("g", "G"), key("h", "H"), key("i", "I"), key("j", "J"),
        ),
        listOf(
            key("k", "K"), key("l", "L"), key("m", "M"), key("n", "N"), key("o", "O"),
            key("p", "P"), key("q", "Q"), key("r", "R"), key("s", "S"), key("t", "T"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("u", "U"), key("v", "V"), key("w", "W"), key("x", "X"),
            key("y", "Y"), key("z", "Z"),
            blank(2f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val azerty: List<List<RowItem>> = listOf(
        listOf(
            key("a", "A"), key("z", "Z"), key("e", "E"), key("r", "R"), key("t", "T"),
            key("y", "Y"), key("u", "U"), key("i", "I"), key("o", "O"),
            key("p", "P"),
        ),
        listOf(
            key("q", "Q"), key("s", "S"), key("d", "D"), key("f", "F"), key("g", "G"),
            key("h", "H"), key("j", "J"), key("k", "K"), key("l", "L"), key("m", "M"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            blank(0.5f),
            key("w", "W"), key("x", "X"), key("c", "C"), key("v", "V"),
            key("b", "B"), key("n", "N"),
            blank(0.5f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val somaliAsherty: List<List<RowItem>> = listOf(
        listOf(
            key("a", "A"), digraph("sh", "SH", "Z"), key("e", "E"), key("r", "R"), key("t", "T"),
            key("y", "Y"), key("u", "U"), key("i", "I"), key("o", "O"),
            digraph("kh", "KH", "P"),
        ),
        listOf(
            key("q", "Q"), key("s", "S"), key("d", "D"), key("f", "F"), key("g", "G"),
            key("h", "H"), key("j", "J"), key("k", "K"), key("l", "L"), key("m", "M"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            blank(0.5f),
            key("w", "W"), key("x", "X"), key("c", "C"), digraph("dh", "DH", "V"),
            key("b", "B"), key("n", "N"),
            blank(0.5f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val btj: List<List<RowItem>> = listOf(
        listOf(
            key("b", "B"), key("t", "T"), key("j", "J"), key("x", "X"),
            digraph("kh", "KH", "P"), key("d", "D"), key("r", "R"), key("s", "S"),
            digraph("sh", "SH", "Z"), digraph("dh", "DH", "V"),
        ),
        listOf(
            key("c", "C"), key("g", "G"), key("f", "F"), key("q", "Q"), key("k", "K"),
            key("l", "L"), key("m", "M"), key("n", "N"), key("w", "W"), key("h", "H"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            blank(0.5f),
            key("y", "Y"), key("a", "A"), key("e", "E"), key("i", "I"), key("o", "O"),
            key("u", "U"),
            blank(0.5f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val osmanya: List<List<RowItem>> = listOf(
        listOf(
            key("𐒎", "𐒎", fontSize = 18f), key("𐒓", "𐒓", fontSize = 18f), key("𐒗", "𐒗", fontSize = 18f),
            key("𐒇", "𐒇", fontSize = 18f), key("𐒂", "𐒂", fontSize = 18f), key("𐒕", "𐒕", fontSize = 18f),
            key("𐒚", "𐒚", fontSize = 18f), key("𐒘", "𐒘", fontSize = 18f), key("𐒙", "𐒙", fontSize = 18f),
            key("𐒅", "𐒅", fontSize = 18f),
        ),
        listOf(
            blank(0.5f),
            key("𐒖", "𐒖", fontSize = 18f), key("𐒈", "𐒈", fontSize = 18f), key("𐒆", "𐒆", fontSize = 18f),
            key("𐒍", "𐒍", fontSize = 18f), key("𐒌", "𐒌", fontSize = 18f), key("𐒔", "𐒔", fontSize = 18f),
            key("𐒃", "𐒃", fontSize = 18f), key("𐒏", "𐒏", fontSize = 18f), key("𐒐", "𐒐", fontSize = 18f),
            blank(0.5f),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("𐒉", "𐒉", fontSize = 18f), key("𐒄", "𐒄", fontSize = 18f), key("𐒋", "𐒋", fontSize = 18f),
            key("𐒊", "𐒊", fontSize = 18f), key("𐒁", "𐒁", fontSize = 18f), key("𐒒", "𐒒", fontSize = 18f),
            key("𐒑", "𐒑", fontSize = 18f), key("𐒀", "𐒀", fontSize = 18f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val arabic: List<List<RowItem>> = listOf(
        listOf(
            key("ض", "ض"), key("ص", "ص"), key("ث", "ث"), key("ق", "ق"), key("ف", "ف"),
            key("غ", "غ"), key("ع", "ع"), key("ه", "ه"), key("خ", "خ"), key("ح", "ح"),
        ),
        listOf(
            key("ش", "ش"), key("س", "س"), key("ي", "ي"), key("ب", "ب"), key("ل", "ل"),
            key("ا", "ا"), key("ت", "ت"), key("ن", "ن"), key("م", "م"), key("ك", "ك"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("ظ", "ظ"), key("ط", "ط"), key("ذ", "ذ"), key("د", "د"),
            key("ز", "ز"), key("ر", "ر"), key("و", "و"), key("ى", "ى"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val persian: List<List<RowItem>> = listOf(
        listOf(
            key("ض", "ض"), key("ص", "ص"), key("ث", "ث"), key("ق", "ق"), key("ف", "ف"),
            key("غ", "غ"), key("ع", "ع"), key("ه", "ه"), key("خ", "خ"), key("ح", "ح"),
        ),
        listOf(
            key("ش", "ش"), key("س", "س"), key("ی", "ی"), key("ب", "ب"), key("ل", "ل"),
            key("ا", "ا"), key("ت", "ت"), key("ن", "ن"), key("م", "م"), key("ک", "ک"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("پ", "پ"), key("چ", "چ"), key("ژ", "ژ"), key("گ", "گ"),
            key("ظ", "ظ"), key("ط", "ط"), key("ر", "ر"), key("و", "و"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val japaneseKana: List<List<RowItem>> = listOf(
        listOf(
            key("あ", "あ"), key("い", "い"), key("う", "う"), key("え", "え"), key("お", "お"),
            key("か", "か"), key("き", "き"), key("く", "く"), key("け", "け"), key("こ", "こ"),
        ),
        listOf(
            key("さ", "さ"), key("し", "し"), key("す", "す"), key("せ", "せ"), key("そ", "そ"),
            key("た", "た"), key("ち", "ち"), key("つ", "つ"), key("て", "て"), key("と", "と"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("な", "な"), key("に", "に"), key("ぬ", "ぬ"), key("ね", "ね"),
            key("の", "の"), key("ま", "ま"), key("み", "み"), key("も", "も"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val greek: List<List<RowItem>> = listOf(
        listOf(
            key("ς", "ς"), key("ε", "ε"), key("ρ", "ρ"), key("τ", "τ"), key("υ", "υ"),
            key("θ", "θ"), key("ι", "ι"), key("ο", "ο"), key("π", "π"), key("ω", "ω"),
        ),
        listOf(
            blank(0.5f),
            key("α", "α"), key("σ", "σ"), key("δ", "δ"), key("φ", "φ"), key("γ", "γ"),
            key("η", "η"), key("ξ", "ξ"), key("κ", "κ"), key("λ", "λ"),
            blank(0.5f),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("ζ", "ζ"), key("χ", "χ"), key("ψ", "ψ"), key("β", "β"),
            key("ν", "ν"), key("μ", "μ"), key("ά", "ά"), key("έ", "έ"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val hindi: List<List<RowItem>> = listOf(
        listOf(
            key("ौ", "ौ"), key("ै", "ै"), key("ा", "ा"), key("ी", "ी"), key("ू", "ू"),
            key("ब", "ब"), key("ह", "ह"), key("ग", "ग"), key("द", "द"), key("ज", "ज"),
        ),
        listOf(
            key("ो", "ो"), key("े", "े"), key("्", "्"), key("ि", "ि"), key("ु", "ु"),
            key("प", "प"), key("र", "र"), key("क", "क"), key("त", "त"), key("च", "च"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("ं", "ं"), key("म", "म"), key("न", "न"), key("व", "व"),
            key("ल", "ल"), key("स", "स"), key("य", "य"), key("ष", "ष"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val turkish: List<List<RowItem>> = listOf(
        listOf(
            key("q", "Q"), key("w", "W"), key("e", "E"), key("r", "R"), key("t", "T"),
            key("y", "Y"), key("u", "U"), key("ı", "I"), key("o", "O"), key("p", "P"),
        ),
        listOf(
            blank(0.5f),
            key("a", "A"), key("s", "S"), key("d", "D"), key("f", "F"), key("g", "G"),
            key("h", "H"), key("j", "J"), key("k", "K"), key("l", "L"),
            blank(0.5f),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("z", "Z"), key("x", "X"), key("c", "C"), key("v", "V"),
            key("b", "B"), key("n", "N"), key("m", "M"), key("ğ", "Ğ"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val russian: List<List<RowItem>> = listOf(
        listOf(
            key("й", "й"), key("ц", "ц"), key("у", "у"), key("к", "к"), key("е", "е"),
            key("н", "н"), key("г", "г"), key("ш", "ш"), key("щ", "щ"), key("з", "з"),
        ),
        listOf(
            key("ф", "ф"), key("ы", "ы"), key("в", "в"), key("а", "а"), key("п", "п"),
            key("р", "р"), key("о", "о"), key("л", "л"), key("д", "д"), key("ж", "ж"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("я", "я"), key("ч", "ч"), key("с", "с"), key("м", "м"),
            key("и", "и"), key("т", "т"), key("ь", "ь"), key("б", "б"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val ukrainian: List<List<RowItem>> = listOf(
        listOf(
            key("й", "й"), key("ц", "ц"), key("у", "у"), key("к", "к"), key("е", "е"),
            key("н", "н"), key("г", "г"), key("ш", "ш"), key("щ", "щ"), key("з", "з"),
        ),
        listOf(
            key("ф", "ф"), key("і", "і"), key("в", "в"), key("а", "а"), key("п", "п"),
            key("р", "р"), key("о", "о"), key("л", "л"), key("д", "д"), key("ж", "ж"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("я", "я"), key("ч", "ч"), key("с", "с"), key("м", "м"),
            key("и", "и"), key("т", "т"), key("ь", "ь"), key("б", "б"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val chinese: List<List<RowItem>> = listOf(
        listOf(
            key("我", "我"), key("你", "你"), key("他", "他"), key("她", "她"), key("们", "们"),
            key("是", "是"), key("在", "在"), key("有", "有"), key("不", "不"), key("了", "了"),
        ),
        listOf(
            key("的", "的"), key("一", "一"), key("中", "中"), key("国", "国"), key("人", "人"),
            key("大", "大"), key("小", "小"), key("上", "上"), key("下", "下"), key("好", "好"),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("这", "这"), key("那", "那"), key("来", "来"), key("去", "去"),
            key("看", "看"), key("说", "说"), key("吗", "吗"), key("呢", "呢"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val korean: List<List<RowItem>> = listOf(
        listOf(
            key("ㅂ", "ㅂ"), key("ㅈ", "ㅈ"), key("ㄷ", "ㄷ"), key("ㄱ", "ㄱ"), key("ㅅ", "ㅅ"),
            key("ㅛ", "ㅛ"), key("ㅕ", "ㅕ"), key("ㅑ", "ㅑ"), key("ㅐ", "ㅐ"), key("ㅔ", "ㅔ"),
        ),
        listOf(
            blank(0.5f),
            key("ㅁ", "ㅁ"), key("ㄴ", "ㄴ"), key("ㅇ", "ㅇ"), key("ㄹ", "ㄹ"), key("ㅎ", "ㅎ"),
            key("ㅗ", "ㅗ"), key("ㅓ", "ㅓ"), key("ㅏ", "ㅏ"), key("ㅣ", "ㅣ"),
            blank(0.5f),
        ),
        listOf(
            RowItem.K(KeySpec("shift", "", weight = 1.5f, special = true)),
            key("ㅋ", "ㅋ"), key("ㅌ", "ㅌ"), key("ㅊ", "ㅊ"), key("ㅍ", "ㅍ"),
            key("ㅠ", "ㅠ"), key("ㅜ", "ㅜ"), key("ㅡ", "ㅡ"), key("ㅃ", "ㅃ"),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    fun layoutRows(lang: Lang, layout: KeyboardLayout): List<List<RowItem>> =
        if (lang == Lang.SO && layout == KeyboardLayout.OSMANYA) {
            osmanya
        } else {
            when (lang) {
                Lang.AR -> arabic
                Lang.FA -> persian
                Lang.JA -> japaneseKana
                Lang.EL -> greek
                Lang.HI -> hindi
                Lang.RU -> russian
                Lang.UK -> ukrainian
                Lang.ZH -> chinese
                Lang.KO -> korean
                Lang.TR -> when (layout) {
                    KeyboardLayout.AZERTY -> azerty
                    KeyboardLayout.ABC -> latinAbc
                    else -> turkish
                }
                Lang.FR -> when (layout) {
                    KeyboardLayout.AZERTY -> azerty
                    KeyboardLayout.QWERTY -> latinQwerty
                    KeyboardLayout.ABC -> latinAbc
                    else -> azerty
                }
                Lang.EN, Lang.EN_UK, Lang.ES, Lang.PT -> when (layout) {
                    KeyboardLayout.AZERTY -> azerty
                    KeyboardLayout.ABC -> latinAbc
                    else -> latinQwerty
                }
                else -> when (layout) {
                    KeyboardLayout.AZERTY -> somaliAsherty
                    else -> layoutRows(if (layout == KeyboardLayout.OSMANYA) KeyboardLayout.QWERTY else layout)
                }
            }
        }

    fun layoutRows(layout: KeyboardLayout): List<List<RowItem>> = when (layout) {
        KeyboardLayout.QWERTY -> qwerty
        KeyboardLayout.AZERTY -> azerty
        KeyboardLayout.BTJ -> btj
        KeyboardLayout.OSMANYA -> qwerty
        KeyboardLayout.ABC -> latinAbc
    }

    /** Bottom row for the "abc" page, adapted to the active editor kind. */
    fun abcBottomRow(fieldKind: InputFieldKind): List<RowItem> = when (fieldKind) {
        InputFieldKind.EMAIL -> listOf(
            RowItem.K(KeySpec("sym", "!#1", weight = 1.32f, special = true, fontSize = 17f)),
            RowItem.K(KeySpec("globe", "", weight = 0.9f, special = true)),
            RowItem.K(KeySpec("@", "@", weight = 1f, fontSize = 21f, bottomAlign = true)),
            RowItem.K(KeySpec("space", "", weight = 3.15f)),
            RowItem.K(KeySpec(".", ".", weight = 0.9f, fontSize = 21f, bottomAlign = true)),
            RowItem.K(KeySpec(".com", ".com", weight = 1.28f, fontSize = 15f)),
            RowItem.K(KeySpec("enter", "", weight = 1.42f, special = true)),
        )
        InputFieldKind.WEB -> listOf(
            RowItem.K(KeySpec("sym", "!#1", weight = 1.32f, special = true, fontSize = 17f)),
            RowItem.K(KeySpec("globe", "", weight = 0.9f, special = true)),
            RowItem.K(KeySpec("/", "/", weight = 1f, fontSize = 21f, bottomAlign = true)),
            RowItem.K(KeySpec("space", "", weight = 2.9f)),
            RowItem.K(KeySpec(".", ".", weight = 0.9f, fontSize = 21f, bottomAlign = true)),
            RowItem.K(KeySpec("webshortcut", "www.", weight = 1.28f, fontSize = 15f)),
            RowItem.K(KeySpec("enter", "", weight = 1.42f, special = true)),
        )
        InputFieldKind.NORMAL -> listOf(
            RowItem.K(KeySpec("sym", "!#1", weight = 1.45f, special = true, fontSize = 17f)),
            RowItem.K(KeySpec("globe", "", weight = 1f, special = true)),
            RowItem.K(KeySpec(",", ",", weight = 1.1f, fontSize = 21f, bottomAlign = true)),
            RowItem.K(KeySpec("space", "", weight = 4.75f)),
            RowItem.K(KeySpec(".", ".", weight = 1.1f, fontSize = 21f, bottomAlign = true)),
            RowItem.K(KeySpec("enter", "", weight = 1.62f, special = true)),
        )
    }

    /** Bottom row shared by the symbol pages (s1/s2): abc / globe / , / space / . / enter. */
    val symBottomRow: List<RowItem> = listOf(
        RowItem.K(KeySpec("abc", "ABC", weight = 1.45f, special = true, fontSize = 17f)),
        RowItem.K(KeySpec("globe", "", weight = 1f, special = true)),
        RowItem.K(KeySpec(",", ",", weight = 1.1f, fontSize = 21f, bottomAlign = true)),
        RowItem.K(KeySpec("space", "", weight = 4.75f)),
        RowItem.K(KeySpec(".", ".", weight = 1.1f, fontSize = 21f, bottomAlign = true)),
        RowItem.K(KeySpec("enter", "", weight = 1.62f, special = true)),
    )

    /** Bottom row for the emoji page: abc / globe / space / bs (no punctuation, no enter). */
    val emojiBottomRow: List<RowItem> = listOf(
        RowItem.K(KeySpec("abc", "ABC", weight = 1.45f, special = true, fontSize = 17f)),
        RowItem.K(KeySpec("globe", "", weight = 1f, special = true)),
        RowItem.K(KeySpec("space", "", weight = 5.9f)),
        RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
    )

    val symbolsPage1: List<List<RowItem>> = listOf(
        listOf(
            key("+", "+", fontSize = 19f), key("×", "×", fontSize = 19f), key("÷", "÷", fontSize = 19f),
            key("=", "=", fontSize = 19f), key("/", "/", fontSize = 19f), key("_", "_", fontSize = 19f),
            key("<", "<", fontSize = 19f), key(">", ">", fontSize = 19f),
            key("[", "[", fontSize = 19f), key("]", "]", fontSize = 19f),
        ),
        listOf(
            key("!", "!", fontSize = 19f), key("@", "@", fontSize = 19f), key("#", "#", fontSize = 19f),
            key("$", "$", fontSize = 19f), key("%", "%", fontSize = 19f), key("^", "^", fontSize = 19f),
            key("&", "&", fontSize = 19f), key("*", "*", fontSize = 19f),
            key("(", "(", fontSize = 19f), key(")", ")", fontSize = 19f),
        ),
        listOf(
            RowItem.K(KeySpec("page2", "1/2", weight = 1.5f, special = true, fontSize = 17f)),
            key("-", "-", fontSize = 19f), key("'", "'", fontSize = 19f), key("\"", "\"", fontSize = 19f),
            key(":", ":", fontSize = 19f), key(";", ";", fontSize = 19f), key(",", ",", fontSize = 19f),
            key("?", "?", fontSize = 19f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val symbolsPage2: List<List<RowItem>> = listOf(
        listOf(
            key("`", "`", fontSize = 19f), key("~", "~", fontSize = 19f), key("\\", "\\", fontSize = 19f),
            key("|", "|", fontSize = 19f), key("{", "{", fontSize = 19f), key("}", "}", fontSize = 19f),
            key("€", "€", fontSize = 19f), key("£", "£", fontSize = 19f),
            key("¥", "¥", fontSize = 19f), key("₩", "₩", fontSize = 19f),
        ),
        listOf(
            key("°", "°", fontSize = 19f), key("•", "•", fontSize = 19f), key("○", "○", fontSize = 19f),
            key("●", "●", fontSize = 19f), key("□", "□", fontSize = 19f), key("■", "■", fontSize = 19f),
            key("♤", "♤", fontSize = 19f), key("♡", "♡", fontSize = 19f),
            key("◇", "◇", fontSize = 19f), key("♧", "♧", fontSize = 19f),
        ),
        listOf(
            RowItem.K(KeySpec("page1", "2/2", weight = 1.5f, special = true, fontSize = 17f)),
            key("☆", "☆", fontSize = 19f), key("▪", "▪", fontSize = 19f), key("¤", "¤", fontSize = 19f),
            key("《", "《", fontSize = 19f), key("》", "》", fontSize = 19f), key("¡", "¡", fontSize = 19f),
            key("¿", "¿", fontSize = 19f),
            RowItem.K(KeySpec("bs", "", weight = 1.5f, special = true)),
        ),
    )

    val symbolsThreeByFourPage1: List<List<RowItem>> = listOf(
        listOf(key("1", "1", fontSize = 20f), key("2", "2", fontSize = 20f), key("3", "3", fontSize = 20f)),
        listOf(key("4", "4", fontSize = 20f), key("5", "5", fontSize = 20f), key("6", "6", fontSize = 20f)),
        listOf(key("7", "7", fontSize = 20f), key("8", "8", fontSize = 20f), key("9", "9", fontSize = 20f)),
        listOf(
            RowItem.K(KeySpec("page2", "1/2", weight = 1f, special = true, fontSize = 17f)),
            key("0", "0", fontSize = 20f),
            RowItem.K(KeySpec("bs", "", weight = 1f, special = true)),
        ),
    )

    val symbolsThreeByFourPage2: List<List<RowItem>> = listOf(
        listOf(key("+", "+", fontSize = 20f), key("-", "-", fontSize = 20f), key("×", "×", fontSize = 20f)),
        listOf(key("/", "/", fontSize = 20f), key("=", "=", fontSize = 20f), key("%", "%", fontSize = 20f)),
        listOf(key("@", "@", fontSize = 20f), key("#", "#", fontSize = 20f), key("$", "$", fontSize = 20f)),
        listOf(
            RowItem.K(KeySpec("page1", "2/2", weight = 1f, special = true, fontSize = 17f)),
            key("?", "?", fontSize = 20f),
            RowItem.K(KeySpec("bs", "", weight = 1f, special = true)),
        ),
    )
}
