package com.apex.primehome.theme

import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses Nova/Apex-compatible `appfilter.xml` streams into [IconPackMapping].
 */
object AppFilterParser {

    fun parse(inputStream: InputStream): IconPackMapping {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val doc = factory.newDocumentBuilder().parse(inputStream)
        val root = doc.documentElement ?: return IconPackMapping(emptyMap())

        val map = LinkedHashMap<String, String>()
        val masks = ArrayList<String>()
        var scale = 1.0f
        var upon: String? = null

        val children = root.childNodes
        for (i in 0 until children.length) {
            val node = children.item(i)
            val attrs = node.attributes ?: continue
            when (node.nodeName) {
                "item" -> {
                    val component = attrs.getNamedItem("component")?.nodeValue.orEmpty()
                    val drawable = attrs.getNamedItem("drawable")?.nodeValue.orEmpty()
                    val normalized = normalizeComponent(component)
                    if (normalized.isNotEmpty() && drawable.isNotEmpty()) {
                        map[normalized] = drawable
                    }
                }
                "scale" -> {
                    scale = attrs.getNamedItem("factor")?.nodeValue?.toFloatOrNull()?.coerceIn(0.5f, 1.5f) ?: scale
                }
                "iconback", "iconmask" -> {
                    for (j in 0 until attrs.length) {
                        val attr = attrs.item(j)
                        if (attr.nodeName.startsWith("img") && attr.nodeValue.isNotBlank()) {
                            masks += attr.nodeValue
                        }
                    }
                }
                "iconupon" -> {
                    upon = attrs.getNamedItem("img1")?.nodeValue?.takeIf { it.isNotBlank() }
                }
            }
        }

        return IconPackMapping(
            componentMappings = map,
            scaleFactor = scale,
            maskDrawables = masks,
            uponDrawable = upon
        )
    }

    fun normalizeComponent(raw: String): String {
        val trimmed = raw.trim()
        val inner = if (trimmed.startsWith("ComponentInfo{") && trimmed.endsWith("}")) {
            trimmed.removePrefix("ComponentInfo{").removeSuffix("}")
        } else {
            trimmed
        }
        return inner.replace(" ", "")
    }
}
