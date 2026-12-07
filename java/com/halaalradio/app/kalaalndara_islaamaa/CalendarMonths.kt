
package com.halaalradio.app.kalaalndara_islaamaa

object CalendarMonths {

    const val OROMO = "om"
    const val ENGLISH = "en"
    const val ARABIC = "ar"

    data class Month(
        val number: Int,
        val oromo: String,
        val english: String,
        val arabic: String
    ) {
        fun translated(language: String): String {
            return when (language.lowercase()) {
                ARABIC -> arabic
                ENGLISH -> english
                else -> oromo
            }
        }
    }

    // =====================================
    // HIJRI CALENDAR - 12 MONTHS
    // =====================================

    val hijri = listOf(
        Month(1, "Muharram", "Muharram", "محرم"),
        Month(2, "Safar", "Safar", "صفر"),
        Month(3, "Rabi'ul Awwal", "Rabi al-Awwal", "ربيع الأول"),
        Month(4, "Rabi'ul Aakhir", "Rabi al-Thani", "ربيع الآخر"),
        Month(5, "Jumadal Ula", "Jumada al-Awwal", "جمادى الأولى"),
        Month(6, "Jumadal Aakhira", "Jumada al-Thani", "جمادى الآخرة"),
        Month(7, "Rajab", "Rajab", "رجب"),
        Month(8, "Sha'ban", "Sha'ban", "شعبان"),
        Month(9, "Ramadan", "Ramadan", "رمضان"),
        Month(10, "Shawwal", "Shawwal", "شوال"),
        Month(11, "Dhul Qi'dah", "Dhu al-Qi'dah", "ذو القعدة"),
        Month(12, "Dhul Hijjah", "Dhu al-Hijjah", "ذو الحجة")
    )

    // =====================================
    // ETHIOPIAN CALENDAR - 13 MONTHS
    // Oromo: Fulbaana -> Qaammee
    // =====================================

    val ethiopian = listOf(
        Month(1, "Fulbaana", "Meskerem", "مسكرم"),
        Month(2, "Onkololeessa", "Tikimt", "تقوم"),
        Month(3, "Sadaasa", "Hidar", "هدر"),
        Month(4, "Muddee", "Tahsas", "طساس"),
        Month(5, "Amajjii", "Tir", "طير"),
        Month(6, "Guraandhala", "Yekatit", "ياكاتيت"),
        Month(7, "Bitooteessa", "Megabit", "مغابيت"),
        Month(8, "Ebla", "Miyazya", "ميازيا"),
        Month(9, "Caamsaa", "Ginbot", "غنبوت"),
        Month(10, "Waxabajjii", "Sene", "سيني"),
        Month(11, "Adooleessa", "Hamle", "حَملي"),
        Month(12, "Hagayya", "Nehase", "نهَاسي"),
        Month(13, "Qaammee", "Pagume", "باغومي")
    )

    // =====================================
    // GREGORIAN CALENDAR - 12 MONTHS
    // =====================================

    val gregorian = listOf(
        Month(1, "Amajjii", "January", "يناير"),
        Month(2, "Guraandhala", "February", "فبراير"),
        Month(3, "Bitooteessa", "March", "مارس"),
        Month(4, "Ebla", "April", "أبريل"),
        Month(5, "Caamsaa", "May", "مايو"),
        Month(6, "Waxabajjii", "June", "يونيو"),
        Month(7, "Adooleessa", "July", "يوليو"),
        Month(8, "Hagayya", "August", "أغسطس"),
        Month(9, "Fulbaana", "September", "سبتمبر"),
        Month(10, "Onkololeessa", "October", "أكتوبر"),
        Month(11, "Sadaasa", "November", "نوفمبر"),
        Month(12, "Muddee", "December", "ديسمبر")
    )

    // =====================================
    // GET ONE MONTH
    // =====================================

    fun getHijriMonth(
        number: Int,
        language: String = OROMO
    ): String {
        return hijri.getOrNull(number - 1)
            ?.translated(language) ?: ""
    }

    fun getEthiopianMonth(
        number: Int,
        language: String = OROMO
    ): String {
        return ethiopian.getOrNull(number - 1)
            ?.translated(language) ?: ""
    }

    fun getGregorianMonth(
        number: Int,
        language: String = OROMO
    ): String {
        return gregorian.getOrNull(number - 1)
            ?.translated(language) ?: ""
    }

    // =====================================
    // GET ALL MONTHS
    // =====================================

    fun getAllHijri(
        language: String = OROMO
    ): List<String> {
        return hijri.map { it.translated(language) }
    }

    fun getAllEthiopian(
        language: String = OROMO
    ): List<String> {
        return ethiopian.map { it.translated(language) }
    }

    fun getAllGregorian(
        language: String = OROMO
    ): List<String> {
        return gregorian.map { it.translated(language) }
    }

    // =====================================
    // MONTH COUNT
    // =====================================

    fun getHijriMonthCount(): Int = hijri.size

    fun getEthiopianMonthCount(): Int = ethiopian.size

    fun getGregorianMonthCount(): Int = gregorian.size
}
