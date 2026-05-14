package com.raithabharosa.hub.ui.util

import androidx.annotation.StringRes
import com.raithabharosa.hub.R

object CropCatalog {
    const val SUGARCANE = "sugarcane"
    const val RAGI = "ragi"
    const val PADDY = "paddy"
    const val MAIZE = "maize"
    const val COTTON = "cotton"
    const val GROUNDNUT = "groundnut"
    const val RED_GRAM = "red_gram"
    const val CHICKPEA = "chickpea"
    const val TOMATO = "tomato"
    const val ONION = "onion"
    const val BANANA = "banana"
    const val TURMERIC = "turmeric"

    val all = listOf(
        SUGARCANE,
        RAGI,
        PADDY,
        MAIZE,
        COTTON,
        GROUNDNUT,
        RED_GRAM,
        CHICKPEA,
        TOMATO,
        ONION,
        BANANA,
        TURMERIC,
    )
}

@StringRes
fun cropLabelRes(cropKey: String): Int = when (cropKey) {
    CropCatalog.SUGARCANE -> R.string.crop_sugarcane
    CropCatalog.RAGI -> R.string.crop_ragi
    CropCatalog.PADDY -> R.string.crop_paddy
    CropCatalog.MAIZE -> R.string.crop_maize
    CropCatalog.COTTON -> R.string.crop_cotton
    CropCatalog.GROUNDNUT -> R.string.crop_groundnut
    CropCatalog.RED_GRAM -> R.string.crop_red_gram
    CropCatalog.CHICKPEA -> R.string.crop_chickpea
    CropCatalog.TOMATO -> R.string.crop_tomato
    CropCatalog.ONION -> R.string.crop_onion
    CropCatalog.BANANA -> R.string.crop_banana
    CropCatalog.TURMERIC -> R.string.crop_turmeric
    else -> R.string.crop_sugarcane
}
