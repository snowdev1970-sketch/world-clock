package com.example.houstonclock

import android.graphics.Color

data class WTheme(
    val name: String, val c1: Int, val c2: Int,
    val bg: Int, val pill: Int, val time: Int, val text: Int, val sub: Int
)

object Themes {
    private fun c(s: String) = Color.parseColor(s)
    val all = listOf(
        WTheme("Midnight", c("#0F2027"), c("#2C5364"), R.drawable.bg_midnight, R.drawable.pill_dark, c("#7DF9FF"), c("#FFFFFF"), c("#B0BEC5")),
        WTheme("Sunset",   c("#FF512F"), c("#DD2476"), R.drawable.bg_sunset,   R.drawable.pill_dark, c("#FFFFFF"), c("#FFFFFF"), c("#FFE0E6")),
        WTheme("Ocean",    c("#2193B0"), c("#6DD5ED"), R.drawable.bg_ocean,    R.drawable.pill_dark, c("#FFFFFF"), c("#FFFFFF"), c("#E0F7FA")),
        WTheme("Forest",   c("#134E5E"), c("#71B280"), R.drawable.bg_forest,   R.drawable.pill_dark, c("#FFFFFF"), c("#FFFFFF"), c("#E0F2E9")),
        WTheme("Aurora",   c("#5B247A"), c("#1BCEDF"), R.drawable.bg_aurora,   R.drawable.pill_dark, c("#FFFFFF"), c("#FFFFFF"), c("#F3E5F5")),
        WTheme("Neon",     c("#000000"), c("#1A1A1A"), R.drawable.bg_neon,     R.drawable.pill_dark, c("#39FF14"), c("#CFFFCF"), c("#8BC98B")),
        WTheme("Light",    c("#FFFFFF"), c("#DCE6F2"), R.drawable.bg_light,    R.drawable.pill_light, c("#1B2A41"), c("#1B2A41"), c("#5B6B80"))
    )
    fun get(i: Int) = all[i.coerceIn(0, all.size - 1)]
}
