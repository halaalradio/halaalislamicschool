
package com.halaalradio.app.kalaalndara_islaamaa

import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

object CalendarConverter {

    private const val MIN_YEAR = 1900
    private const val MAX_YEAR = 2060

    data class CalendarDate(
        val year: Int,
        val month: Int,
        val day: Int,
        val monthName: String
    )

    data class AllCalendars(
        val gregorian: CalendarDate,
        val hijri: CalendarDate,
        val ethiopian: CalendarDate
    )

    /**
     * Kalendara sadan walitti jijjiira.
     * Afaan durtii Afaan Oromoo dha.
     */
    fun convert(
        date: LocalDate,
        language: String = CalendarMonths.OROMO
    ): AllCalendars {

        validateDate(date)

        return AllCalendars(
            gregorian = convertToGregorian(date, language),
            hijri = convertToHijri(date, language),
            ethiopian = convertToEthiopian(date, language)
        )
    }

    /**
     * Gregorian calendar
     */
    fun convertToGregorian(
        date: LocalDate,
        language: String = CalendarMonths.OROMO
    ): CalendarDate {

        validateDate(date)

        return CalendarDate(
            year = date.year,
            month = date.monthValue,
            day = date.dayOfMonth,
            monthName = CalendarMonths.getGregorianMonth(
                date.monthValue,
                language
            )
        )
    }

    /**
     * Hijri calendar
     */
    fun convertToHijri(
        date: LocalDate,
        language: String = CalendarMonths.OROMO
    ): CalendarDate {

        validateDate(date)

        val hijri = try {
            HijrahDate.from(date)
        } catch (e: DateTimeException) {
            throw IllegalArgumentException(
                "Hijri date cannot be calculated for $date",
                e
            )
        }

        val month = hijri.get(ChronoField.MONTH_OF_YEAR)

        return CalendarDate(
            year = hijri.get(ChronoField.YEAR_OF_ERA),
            month = month,
            day = hijri.get(ChronoField.DAY_OF_MONTH),
            monthName = getHijriMonthName(month, language)
        )
    }

    /**
     * Ethiopian calendar
     *
     * Ethiopian year starts on September 11 or September 12.
     * Pagume has 5 or 6 days.
     */
    fun convertToEthiopian(
        date: LocalDate,
        language: String = CalendarMonths.OROMO
    ): CalendarDate {

        validateDate(date)

        val possibleYear = date.year - 7

        val year = if (
            date.isBefore(ethiopianNewYear(possibleYear))
        ) {
            possibleYear - 1
        } else {
            possibleYear
        }

        val startDate = ethiopianNewYear(year)

        val dayOfYear = (
            date.toEpochDay() - startDate.toEpochDay()
        ).toInt()

        val month = (dayOfYear / 30) + 1
        val day = (dayOfYear % 30) + 1

        val safeMonth = month.coerceIn(1, 13)

        return CalendarDate(
            year = year,
            month = safeMonth,
            day = day,
            monthName = getEthiopianMonthName(
                safeMonth,
                language
            )
        )
    }

    /**
     * Ethiopian New Year
     *
     * Example:
     * 2015 Ethiopian year -> September 11, 2022
     * 2016 Ethiopian year -> September 12, 2023
     */
    private fun ethiopianNewYear(
        ethiopianYear: Int
    ): LocalDate {

        val gregorianYear = ethiopianYear + 7
        val followingYear = gregorianYear + 1

        val isLeapYear =
            followingYear % 4 == 0 &&
            (
                followingYear % 100 != 0 ||
                followingYear % 400 == 0
            )

        return if (isLeapYear) {
            LocalDate.of(gregorianYear, 9, 12)
        } else {
            LocalDate.of(gregorianYear, 9, 11)
        }
    }

    /**
     * Hijri month name by language
     */
    fun getHijriMonthName(
        month: Int,
        language: String
    ): String {

        if (month !in 1..12) return ""

        return CalendarMonths.getHijriMonth(
            month,
            language
        )
    }

    /**
     * Ethiopian month name by language
     */
    fun getEthiopianMonthName(
        month: Int,
        language: String
    ): String {

        if (month !in 1..13) return ""

        return CalendarMonths.getEthiopianMonth(
            month,
            language
        )
    }

    /**
     * Gregorian month name by language
     */
    fun getGregorianMonthName(
        month: Int,
        language: String
    ): String {

        if (month !in 1..12) return ""

        return CalendarMonths.getGregorianMonth(
            month,
            language
        )
    }

    /**
     * Today
     */
    fun today(
        language: String = CalendarMonths.OROMO
    ): AllCalendars {

        return convert(
            LocalDate.now(),
            language
        )
    }

    /**
     * Format one calendar date
     */
    fun format(date: CalendarDate): String {
        return "${date.day} ${date.monthName} ${date.year}"
    }

    /**
     * Format all three calendars
     */
    fun formatAll(date: AllCalendars): String {

        return """
            Gregorian: ${format(date.gregorian)}
            Hijri: ${format(date.hijri)}
            Ethiopian: ${format(date.ethiopian)}
        """.trimIndent()
    }

    /**
     * Check supported Gregorian date range
     */
    private fun validateDate(date: LocalDate) {

        require(date.year in MIN_YEAR..MAX_YEAR) {
            "Date must be between $MIN_YEAR and $MAX_YEAR"
        }
    }
}
