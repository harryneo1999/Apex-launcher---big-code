package com.apex.primehome.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache

/**
 * Discovers installed icon packs, resolves component drawables with cache invalidation
 * on package updates, and composites masked/shaped bitmaps with LRU caching.
 */
class IconPackResolver(
    private val context: Context,
    cacheMaxEntries: Int = 256
) {
    private val mappingCache = HashMap<String, IconPackMapping>()
    private val bitmapCache = object : LruCache<String, Bitmap>(cacheMaxEntries) {}

    private var receiverRegistered = false
    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (pkg != null) invalidatePackage(pkg) else invalidateAll()
        }
    }

    fun registerPackageInvalidationReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        context.registerReceiver(pkgReceiver, filter)
        receiverRegistered = true
    }

    fun unregisterPackageInvalidationReceiver() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(pkgReceiver) }
        receiverRegistered = false
    }

    fun invalidatePackage(packageName: String) {
        mappingCache.remove(packageName)
        val prefix = "$packageName|"
        bitmapCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { bitmapCache.remove(it) }
    }

    fun invalidateAll() {
        mappingCache.clear()
        bitmapCache.evictAll()
    }

    fun discoverIconPacks(): List<IconPackMeta> {
        val pm = context.packageManager
        val actions = listOf(
            "com.novalauncher.THEME",
            "org.adw.launcher.THEMES",
            "com.anddoes.launcher.THEMES"
        )
        val result = LinkedHashMap<String, IconPackMeta>()
        for (action in actions) {
            val intent = Intent(action)
            val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                result[pkg] = IconPackMeta(packageName = pkg, label = label)
            }
        }
        return result.values.sortedBy { it.label.lowercase() }
    }

    fun loadMapping(packPackageName: String): IconPackMapping? {
        mappingCache[packPackageName]?.let { return it }
        val res: Resources = runCatching {
            context.packageManager.getResourcesForApplication(packPackageName)
        }.getOrNull() ?: return null

        val resId = res.getIdentifier("appfilter", "xml", packPackageName)
        if (resId == 0) return null
        val mapping = runCatching {
            res.openRawResource(resId).use { AppFilterParser.parse(it) }
        }.getOrNull() ?: return null
        mappingCache[packPackageName] = mapping
        return mapping
    }

    fun resolveDrawable(
        packPackageName: String?,
        componentKey: String,
        fallback: Drawable? = null
    ): Drawable? {
        val pack = packPackageName?.takeIf { it.isNotBlank() } ?: return fallback
        val mapping = loadMapping(pack) ?: return fallback
        val drawableName = mapping.componentMappings[AppFilterParser.normalizeComponent(componentKey)] ?: return fallback
        val res = runCatching { context.packageManager.getResourcesForApplication(pack) }.getOrNull() ?: return fallback
        val id = res.getIdentifier(drawableName, "drawable", pack)
        if (id == 0) return fallback
        return runCatching { res.getDrawable(id, null) }.getOrDefault(fallback)
    }

    fun resolveCompositedDrawable(
        policy: ThemePolicyConfig,
        componentKey: String,
        fallback: Drawable,
        sizePx: Int = 144
    ): Drawable {
        val pack = policy.iconPackPackage.orEmpty()
        val cacheKey = "$pack|$componentKey|${policy.iconShape.name}|${policy.uniformIconScale}|$sizePx"
        bitmapCache.get(cacheKey)?.let { return BitmapDrawable(context.resources, it) }

        val mapped = resolveDrawable(policy.iconPackPackage, componentKey, fallback = null)
        val mapping = policy.iconPackPackage?.let { loadMapping(it) }
        val scale = if (mapped != null) (mapping?.scaleFactor ?: 1.0f) else policy.uniformIconScale
        val upon = mapping?.uponDrawable?.let { name ->
            val res = runCatching { context.packageManager.getResourcesForApplication(pack) }.getOrNull()
            val id = res?.getIdentifier(name, "drawable", pack) ?: 0
            if (id != 0) runCatching { res?.getDrawable(id, null) }.getOrNull() else null
        }
        val shape = if (mapped != null) IconShapePolicy.SYSTEM_DEFAULT else policy.iconShape

        val bmp = IconCompositor.compose(
            source = mapped ?: fallback,
            sizePx = sizePx,
            scaleFactor = scale,
            shapePolicy = shape,
            uponDrawable = upon
        )
        bitmapCache.put(cacheKey, bmp)
        return BitmapDrawable(context.resources, bmp)
    }
}
