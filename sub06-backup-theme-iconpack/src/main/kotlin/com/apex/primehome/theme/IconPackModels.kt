package com.apex.primehome.theme

data class IconPackMeta(
    val packageName: String,
    val label: String
)

data class IconPackMapping(
    val componentMappings: Map<String, String>,
    val scaleFactor: Float = 1.0f,
    val maskDrawables: List<String> = emptyList(),
    val uponDrawable: String? = null
)
