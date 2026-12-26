package com.aesoltec.khatamraml.khatam

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class PlanetaryCityPreset(
    val name: String,
    val region: String,
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val timeZoneId: String
)

data class PlanetaryHourInfo(
    val hourIndex: Int, // 1..12
    val isDayHour: Boolean,
    val planetFr: String,
    val planetAr: String,
    val startMinutesLocal: Int,
    val endMinutesLocal: Int,
    val isCurrent: Boolean,
    val fawatihDaySpec: FawatihDaySpec
) {
    val startFormatted: String get() = PlanetaryHoursCalculator.formatMinutes(startMinutesLocal)
    val endFormatted: String get() = PlanetaryHoursCalculator.formatMinutes(endMinutesLocal)
}

data class PlanetaryDaySchedule(
    val city: PlanetaryCityPreset,
    val dayRulerFr: String,
    val sunriseMinutes: Int,
    val sunsetMinutes: Int,
    val currentHour: PlanetaryHourInfo,
    val hours: List<PlanetaryHourInfo>
)

/**
 * Astronomical planetary hours calculator (Chaldean order, 12 unequal day hours
 * from sunrise to sunset and 12 unequal night hours from sunset to next sunrise).
 * Uses curated city presets so zero GPS permission is required.
 */
object PlanetaryHoursCalculator {

    val cityPresets: List<PlanetaryCityPreset> = listOf(
        PlanetaryCityPreset("Bamako", "Mali", 12.6392, -8.0029, "Africa/Bamako"),
        PlanetaryCityPreset("Dakar", "Sénégal", 14.7167, -17.4677, "Africa/Dakar"),
        PlanetaryCityPreset("Abidjan", "Côte d'Ivoire", 5.3600, -4.0083, "Africa/Abidjan"),
        PlanetaryCityPreset("Conakry", "Guinée", 9.6412, -13.5784, "Africa/Conakry"),
        PlanetaryCityPreset("Ouagadougou", "Burkina Faso", 12.3714, -1.5197, "Africa/Ouagadougou"),
        PlanetaryCityPreset("Niamey", "Niger", 13.5127, 2.1128, "Africa/Niamey"),
        PlanetaryCityPreset("Casablanca", "Maroc", 33.5731, -7.5898, "Africa/Casablanca"),
        PlanetaryCityPreset("Tombouctou", "Mali", 16.7666, -3.0026, "Africa/Bamako"),
        PlanetaryCityPreset("La Mecque", "Arabie Saoudite", 21.3891, 39.8579, "Asia/Riyadh"),
        PlanetaryCityPreset("Le Caire", "Égypte", 30.0444, 31.2357, "Africa/Cairo"),
        PlanetaryCityPreset("Paris", "France", 48.8566, 2.3522, "Europe/Paris")
    )

    // Chaldean order: Saturn -> Jupiter -> Mars -> Sun -> Venus -> Mercury -> Moon
    private val chaldeanSpecs: List<Triple<String, String, Int>> = listOf(
        Triple("Saturne", "زحل", 6),
        Triple("Jupiter", "المشتري", 4),
        Triple("Mars", "المريخ", 2),
        Triple("Soleil", "الشمس", 0),
        Triple("Vénus", "الزهرة", 5),
        Triple("Mercure", "عطارد", 3),
        Triple("Lune", "القمر", 1)
    )

    // Map Calendar.DAY_OF_WEEK (1=Sunday..7=Saturday) to starting Chaldean index
    private val dayStartChaldean: Map<Int, Int> = mapOf(
        Calendar.SUNDAY to 3,    // Sun
        Calendar.MONDAY to 6,    // Moon
        Calendar.TUESDAY to 2,   // Mars
        Calendar.WEDNESDAY to 5, // Mercury
        Calendar.THURSDAY to 1,  // Jupiter
        Calendar.FRIDAY to 4,    // Venus
        Calendar.SATURDAY to 0   // Saturn
    )

    fun compute(
        city: PlanetaryCityPreset = cityPresets.first(),
        nowMs: Long = System.currentTimeMillis()
    ): PlanetaryDaySchedule {
        val tz = TimeZone.getTimeZone(city.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMs }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val tzOffsetHours = tz.getOffset(nowMs) / 3_600_000.0
        val currentMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val (sunrise, sunset) = computeSunriseSunsetMinutes(
            dayOfYear = dayOfYear,
            latDeg = city.latitudeDeg,
            lonDeg = city.longitudeDeg,
            tzOffsetHours = tzOffsetHours
        )

        val dayLen = (sunset - sunrise).coerceIn(360, 1080)
        val nightLen = (1440 - dayLen).coerceIn(360, 1080)
        val dayHourLen = dayLen / 12.0
        val nightHourLen = nightLen / 12.0

        // Before sunrise belongs to previous planetary day
        val dow = if (currentMins < sunrise) {
            Calendar.getInstance(tz).apply {
                timeInMillis = nowMs - 86_400_000L
            }.get(Calendar.DAY_OF_WEEK)
        } else {
            cal.get(Calendar.DAY_OF_WEEK)
        }
        val startIdx = dayStartChaldean[dow] ?: 3
        val dayRuler = chaldeanSpecs[startIdx].first

        val hours = ArrayList<PlanetaryHourInfo>(24)
        for (i in 0 until 12) {
            val s = sunrise + (i * dayHourLen).toInt()
            val e = sunrise + ((i + 1) * dayHourLen).toInt()
            val (pFr, pAr, weekIdx) = chaldeanSpecs[(startIdx + i) % 7]
            val active = currentMins in s until e
            hours.add(
                PlanetaryHourInfo(
                    hourIndex = i + 1,
                    isDayHour = true,
                    planetFr = pFr,
                    planetAr = pAr,
                    startMinutesLocal = s % 1440,
                    endMinutesLocal = e % 1440,
                    isCurrent = active,
                    fawatihDaySpec = khatamWeekSpecs[weekIdx]
                )
            )
        }
        for (i in 0 until 12) {
            val sRaw = sunset + (i * nightHourLen).toInt()
            val eRaw = sunset + ((i + 1) * nightHourLen).toInt()
            val s = sRaw % 1440
            val e = eRaw % 1440
            val (pFr, pAr, weekIdx) = chaldeanSpecs[(startIdx + 12 + i) % 7]
            val active = if (sRaw < 1440 && eRaw <= 1440) {
                currentMins in sRaw until eRaw
            } else if (sRaw < 1440 && eRaw > 1440) {
                currentMins >= sRaw || currentMins < e
            } else {
                currentMins in s until e
            }
            hours.add(
                PlanetaryHourInfo(
                    hourIndex = i + 1,
                    isDayHour = false,
                    planetFr = pFr,
                    planetAr = pAr,
                    startMinutesLocal = s,
                    endMinutesLocal = e,
                    isCurrent = active,
                    fawatihDaySpec = khatamWeekSpecs[weekIdx]
                )
            )
        }

        val currentHour = hours.firstOrNull { it.isCurrent } ?: hours.first()
        return PlanetaryDaySchedule(
            city = city,
            dayRulerFr = dayRuler,
            sunriseMinutes = sunrise,
            sunsetMinutes = sunset,
            currentHour = currentHour,
            hours = hours
        )
    }

    /**
     * NOAA-style compact solar equation computing local sunrise & sunset minutes from midnight.
     */
    internal fun computeSunriseSunsetMinutes(
        dayOfYear: Int,
        latDeg: Double,
        lonDeg: Double,
        tzOffsetHours: Double
    ): Pair<Int, Int> {
        val gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)
        val latRad = Math.toRadians(latDeg.coerceIn(-66.0, 66.0))
        val zenithRad = Math.toRadians(90.833)
        val cosHa = ((cos(zenithRad) / (cos(latRad) * cos(decl))) - tan(latRad) * tan(decl))
            .coerceIn(-0.999, 0.999)
        val haDeg = Math.toDegrees(acos(cosHa))
        val sunriseUtc = 720.0 - 4.0 * (lonDeg + haDeg) - eqTime
        val sunsetUtc = 720.0 - 4.0 * (lonDeg - haDeg) - eqTime
        val sr = (floor(sunriseUtc + tzOffsetHours * 60.0).toInt() + 1440) % 1440
        val ss = (floor(sunsetUtc + tzOffsetHours * 60.0).toInt() + 1440) % 1440
        return sr to ss
    }

    fun formatMinutes(minutes: Int): String {
        val norm = ((minutes % 1440) + 1440) % 1440
        val h = norm / 60
        val m = norm % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    /**
     * Generates a mathematically perfect odd-order magic square using the Siamese method.
     */
    fun siameseMagicSquare(n: Int): List<Int> {
        require(n % 2 == 1 && n >= 3) { "L'ordre doit être impair >= 3" }
        val grid = IntArray(n * n)
        var r = 0
        var c = n / 2
        for (v in 1..(n * n)) {
            grid[r * n + c] = v
            val nr = (r - 1 + n) % n
            val nc = (c + 1) % n
            if (grid[nr * n + nc] != 0) {
                r = (r + 1) % n
            } else {
                r = nr
                c = nc
            }
        }
        return grid.toList()
    }
}
