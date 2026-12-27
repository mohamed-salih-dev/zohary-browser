package com.mohamed.salih.zoharybrowser.core

/**
 * Latin to Arabic letters, rule based.
 *
 * The sports API carries no Arabic, so names arrive as "Haaland", "De Bruyne", "Vinicius".
 * A hand written list cannot keep up with a squad that changes every week, so this is a rule
 * engine: digraphs first (sh, ch, th, kh, oo, ee ...), then single letters, with accents folded
 * and a short list of very common names where the rules alone would read wrong.
 *
 * It is a transliteration, not a translation: the goal is a name an Arabic reader recognises,
 * never a guess at meaning.
 */
object Translit {

    private val common = mapOf(
        "mohamed" to "محمد", "mohammed" to "محمد", "muhammad" to "محمد", "mohamad" to "محمد",
        "ahmed" to "أحمد", "ahmet" to "أحمد", "mahmoud" to "محمود", "mahmud" to "محمود",
        "ali" to "علي", "omar" to "عمر", "amr" to "عمرو", "hassan" to "حسن",
        "hussein" to "حسين", "husain" to "حسين", "ibrahim" to "إبراهيم",
        "youssef" to "يوسف", "yousef" to "يوسف", "yusuf" to "يوسف",
        "karim" to "كريم", "tarek" to "طارق", "walid" to "وليد", "khaled" to "خالد",
        "khalid" to "خالد", "samir" to "سمير", "nasser" to "ناصر", "salem" to "سالم",
        "faisal" to "فيصل", "abdullah" to "عبدالله", "abdallah" to "عبدالله",
        "salah" to "صلاح", "mostafa" to "مصطفى", "mustafa" to "مصطفى",
        "ramadan" to "رمضان", "ashraf" to "أشرف", "sherif" to "شريف", "hany" to "هاني",
        "ziad" to "زياد", "marwan" to "مروان", "islam" to "إسلام", "emam" to "إمام",
        "trezeguet" to "تريزيجيه", "zizo" to "زيزو", "messi" to "ميسي",
        "ronaldo" to "رونالدو", "neymar" to "نيمار", "mbappe" to "مبابي",
        "haaland" to "هالاند", "benzema" to "بنزيمة", "modric" to "مودريتش",
        "kane" to "كين", "lewandowski" to "ليفاندوفسكي", "vinicius" to "فينيسيوس",
        "rodrygo" to "رودريجو", "bellingham" to "بيلينجهام", "griezmann" to "جريزمان",
        "elneny" to "النني", "marmoush" to "مرموش", "ashour" to "عاشور",
        "osimhen" to "أوسيمين", "hakimi" to "حكيمي", "saka" to "ساكا",
        "uefa" to "يويفا", "caf" to "كاف", "fifa" to "فيفا", "conmebol" to "كونميبول",
        "de" to "دي", "van" to "فان", "der" to "در", "den" to "دن", "ben" to "بن",
        "el" to "ال", "al" to "ال", "di" to "دي", "da" to "دا", "dos" to "دوس"
    )

    private val digraphs = listOf(
        "sch" to "ش", "tch" to "تش", "sh" to "ش", "ch" to "تش", "th" to "ث",
        "kh" to "خ", "gh" to "غ", "ph" to "ف", "ck" to "ك", "sz" to "س", "cz" to "تش",
        "qu" to "كو", "oo" to "و", "ee" to "ي", "ea" to "ي", "ou" to "و", "ow" to "و",
        "oh" to "و", "ai" to "اي", "ay" to "اي", "ei" to "ي", "ey" to "ي",
        "au" to "او", "aw" to "او", "ie" to "ي", "oa" to "و", "ue" to "و",
        "ui" to "وي", "oi" to "وي", "oy" to "وي", "ya" to "يا", "yo" to "يو",
        "ia" to "يا", "io" to "يو", "eu" to "يو", "kn" to "ن",
        "bb" to "ب", "cc" to "ك", "dd" to "د", "ff" to "ف", "gg" to "ج",
        "kk" to "ك", "ll" to "ل", "mm" to "م", "nn" to "ن", "pp" to "ب",
        "rr" to "ر", "ss" to "س", "tt" to "ت", "zz" to "ز"
    )

    private fun fold(c: Char): Char = when (c) {
        'á', 'à', 'â', 'ä', 'å', 'ã', 'ā' -> 'a'
        'é', 'è', 'ê', 'ë', 'ē' -> 'e'
        'í', 'ì', 'î', 'ï', 'ī' -> 'i'
        'ó', 'ò', 'ô', 'ö', 'õ', 'ø', 'ō' -> 'o'
        'ú', 'ù', 'û', 'ü', 'ū' -> 'u'
        'ç', 'ć', 'č' -> 'c'
        'ñ' -> 'n'; 'š' -> 's'; 'ž' -> 'z'; 'đ' -> 'd'; 'ß' -> 's'
        'æ' -> 'a'; 'ł' -> 'l'; 'ğ' -> 'g'; 'ı' -> 'i'
        else -> c
    }

    private fun single(c: Char, next: Char?, start: Boolean): String = when (c) {
        'a' -> if (start) "أ" else "ا"
        'e' -> if (start) "إ" else "ي"
        'i' -> if (start) "إ" else "ي"
        'o' -> if (start) "أ" else "و"
        'u' -> if (start) "أ" else "و"
        'b' -> "ب"
        'c' -> if (next == 'e' || next == 'i' || next == 'y') "س" else "ك"
        'd' -> "د"; 'f' -> "ف"; 'g' -> "ج"; 'h' -> "ه"
        'j' -> "ج"; 'k' -> "ك"; 'l' -> "ل"; 'm' -> "م"
        'n' -> "ن"; 'p' -> "ب"; 'q' -> "ق"; 'r' -> "ر"
        's' -> "س"; 't' -> "ت"; 'v' -> "ف"; 'w' -> "و"
        'x' -> "كس"; 'y' -> "ي"; 'z' -> "ز"
        else -> ""
    }

    /** A word, or a whole name with spaces. Anything already Arabic comes back unchanged. */
    fun arabic(input: String): String {
        val raw = input.trim()
        if (raw.isEmpty()) return raw
        if (raw.any { it in '\u0600'..'\u06FF' }) return raw
        val lowered = raw.lowercase().map { fold(it) }.joinToString("")
        val out = StringBuilder()
        var word = StringBuilder()
        var latin = StringBuilder()
        fun flush() {
            if (word.isEmpty() && latin.isEmpty()) return
            val ar = common[latin.toString()] ?: post(word.toString())
            out.append(ar)
            word = StringBuilder()
            latin = StringBuilder()
        }
        var i = 0
        while (i < lowered.length) {
            val c = lowered[i]
            if (!c.isLetterOrDigit() && c != '\'') {
                flush()
                if (c == '-') out.append("-") else if (c == ' ' || c == '/' || c == '.') out.append(" ")
                i++
                continue
            }
            if (c == '\'') { i++; continue }
            // a final "ue" is silent: League reads ليج, not ليجو
            if (lowered.startsWith("ue", i) && i + 2 == lowered.length) { i += 2; continue }
            val dg = digraphs.firstOrNull { lowered.startsWith(it.first, i) }
            if (dg != null) {
                word.append(dg.second)
                latin.append(dg.first)
                i += dg.first.length
                continue
            }
            // a trailing e is silent: Kane reads كان, not كاني
            val endsWord = i == lowered.length - 1 || !lowered[i + 1].isLetterOrDigit()
            if (c == 'e' && endsWord) { latin.append(c); i++; continue }
            word.append(single(c, lowered.getOrNull(i + 1), start = latin.isEmpty()))
            latin.append(c)
            i++
        }
        flush()
        return out.toString().replace(Regex(" +"), " ").trim()
    }

    /** Collapses the vowel pile-ups the rules leave behind, so a name stays readable. */
    private fun post(w: String): String {
        var s = w
        s = s.replace("اا", "ا").replace("يي", "ي").replace("وو", "و")
        s = s.replace("ىي", "ي").replace("يي", "ي")
        return s
    }
}
