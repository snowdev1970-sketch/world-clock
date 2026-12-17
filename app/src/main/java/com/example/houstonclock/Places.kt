package com.example.houstonclock

import java.time.ZoneId
import java.util.Locale

data class Place(
    val country: String, val region: String, val zone: String,
    val flag: String, val search: String
) {
    val label get() = "$flag $region, $country"
}

data class CountryItem(val name: String, val flag: String, val count: Int, val key: String)

object Places {
    private const val C = "America/Chicago"
    private const val N = "America/New_York"
    private const val D = "America/Denver"
    private const val L = "America/Los_Angeles"

    private val usStates = listOf(
        "Alabama" to C, "Alaska" to "America/Anchorage", "Arizona" to "America/Phoenix",
        "Arkansas" to C, "California" to L, "Colorado" to D, "Connecticut" to N,
        "Delaware" to N, "District of Columbia" to N, "Florida" to N, "Georgia" to N,
        "Hawaii" to "Pacific/Honolulu", "Idaho" to "America/Boise", "Illinois" to C,
        "Indiana" to "America/Indiana/Indianapolis", "Iowa" to C, "Kansas" to C,
        "Kentucky" to "America/Kentucky/Louisville", "Louisiana" to C, "Maine" to N,
        "Maryland" to N, "Massachusetts" to N, "Michigan" to "America/Detroit",
        "Minnesota" to C, "Mississippi" to C, "Missouri" to C, "Montana" to D,
        "Nebraska" to C, "Nevada" to L, "New Hampshire" to N, "New Jersey" to N,
        "New Mexico" to D, "New York" to N, "North Carolina" to N, "North Dakota" to C,
        "Ohio" to N, "Oklahoma" to C, "Oregon" to L, "Pennsylvania" to N,
        "Rhode Island" to N, "South Carolina" to N, "South Dakota" to C,
        "Tennessee" to C, "Texas" to C, "Utah" to D, "Vermont" to N,
        "Virginia" to N, "Washington" to L, "West Virginia" to N, "Wisconsin" to C,
        "Wyoming" to D
    )

    // so people can search by well-known US cities (e.g. "houston")
    private val cityHints = mapOf(
        "Texas" to "houston dallas austin san antonio el paso fort worth",
        "California" to "los angeles san francisco san diego san jose sacramento",
        "New York" to "new york city nyc brooklyn manhattan buffalo",
        "Florida" to "miami orlando tampa jacksonville",
        "Illinois" to "chicago", "Washington" to "seattle spokane", "Georgia" to "atlanta",
        "Massachusetts" to "boston", "Nevada" to "las vegas reno", "Arizona" to "phoenix tucson",
        "Colorado" to "denver", "Pennsylvania" to "philadelphia pittsburgh",
        "Michigan" to "detroit", "Tennessee" to "nashville memphis",
        "Louisiana" to "new orleans", "Oregon" to "portland", "Minnesota" to "minneapolis",
        "Missouri" to "st louis kansas city", "Hawaii" to "honolulu",
        "District of Columbia" to "washington dc", "Ohio" to "columbus cleveland cincinnati"
    )

    private fun flag(code: String) = code.uppercase().map {
        String(Character.toChars(0x1F1E6 + (it - 'A')))
    }.joinToString("")

    val all: List<Place> by lazy {
        val valid = ZoneId.getAvailableZoneIds()
        val out = mutableListOf<Place>()

        for ((state, zone) in usStates) {
            out.add(Place("United States", state, zone, "🇺🇸",
                "$state united states usa america $zone ${cityHints[state] ?: ""}".lowercase()))
        }

        val others = mutableListOf<Place>()
        for (code in Locale.getISOCountries()) {
            if (code == "US") continue
            val name = Locale("", code).getDisplayCountry(Locale.ENGLISH)
            val ids = android.icu.util.TimeZone.getAvailableIDs(code)
                .filter { it.contains("/") && it in valid }.distinct()
            for (id in ids) {
                val city = id.substringAfterLast('/').replace('_', ' ')
                others.add(Place(name, city, id, flag(code), "$city $name $code $id".lowercase()))
            }
        }
        // also keep US cities/zones searchable by IANA name (e.g. Anchorage, Honolulu already covered by states)
        others.sortWith(compareBy({ it.country }, { it.region }))
        out.addAll(others)

        // UTC and fixed offsets for anyone who wants them
        out.add(Place("World", "UTC", "UTC", "🌐", "utc gmt world coordinated universal"))
        for (n in -12..14) {
            if (n == 0) continue
            val id = "Etc/GMT" + (if (n > 0) "-" else "+") + kotlin.math.abs(n)
            if (id in valid) {
                val lbl = "UTC" + (if (n > 0) "+" else "-") + kotlin.math.abs(n)
                out.add(Place("World", lbl, id, "🌐", "$lbl gmt offset world $id".lowercase()))
            }
        }
        out
    }

    fun find(country: String, region: String) =
        all.firstOrNull { it.country == country && it.region == region }

    /** Countries (US first, "World"/UTC last), searchable by any city/state inside them. */
    val countryList: List<CountryItem> by lazy {
        all.groupBy { it.country }.map { (n, ps) ->
            CountryItem(n, ps[0].flag, ps.size, ps.joinToString(" ") { it.search })
        }.sortedWith(compareBy({ when (it.name) { "United States" -> 0; "World" -> 2; else -> 1 } }, { it.name }))
    }
}
