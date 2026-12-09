package com.example.ui.screens

import android.content.Context
import androidx.core.content.edit
import com.example.data.DynamicCategoryItem
import java.util.Locale

/**
 * Persists a normal user's personal category display order on the Main tab.
 * Keyed by UID (or guest session) so each user's arrangement is preserved locally without
 * affecting other users or overwriting Admin-defined categories.
 */
object MainCategoryOrderPreferences {
    private const val PREFS_NAME = "buletin_user_category_order"
    private const val KEY_PREFIX = "news_order_"
    private const val GUEST_SUFFIX = "__guest__"

    private fun keyFor(userId: String?): String {
        val clean = userId?.trim()?.takeIf { it.isNotEmpty() } ?: GUEST_SUFFIX
        return "$KEY_PREFIX$clean"
    }

    private fun prefs(context: Context) =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun warmUp(context: Context, userId: String? = null) {
        getOrderedCodes(context, userId)
    }

    fun getOrderedCodes(context: Context, userId: String?): List<String> {
        val raw = prefs(context).getString(keyFor(userId), "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.uppercase(Locale.ROOT) }
    }

    fun saveOrderedCodes(context: Context, userId: String?, codes: List<String>) {
        val normalized = codes
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.uppercase(Locale.ROOT) }
        prefs(context).edit {
            putString(keyFor(userId), normalized.joinToString("\n"))
        }
    }

    fun clearOrderedCodes(context: Context, userId: String?) {
        prefs(context).edit {
            remove(keyFor(userId))
        }
    }

    fun applyOrder(
        categories: List<DynamicCategoryItem>,
        customOrderedCodes: List<String>
    ): List<DynamicCategoryItem> {
        if (categories.size <= 1 || customOrderedCodes.isEmpty()) return categories
        val byNormalizedCode = LinkedHashMap<String, DynamicCategoryItem>(categories.size)
        categories.forEach { cat ->
            val key = cat.resolvedCode().uppercase(Locale.ROOT)
            if (key.isNotBlank() && !byNormalizedCode.containsKey(key)) {
                byNormalizedCode[key] = cat
            }
        }
        val ordered = ArrayList<DynamicCategoryItem>(categories.size)
        val consumedKeys = HashSet<String>(categories.size)

        customOrderedCodes.forEach { rawCode ->
            val key = rawCode.trim().uppercase(Locale.ROOT)
            val match = byNormalizedCode[key]
            if (match != null && consumedKeys.add(key)) {
                ordered.add(match)
            }
        }

        categories.forEach { cat ->
            val key = cat.resolvedCode().uppercase(Locale.ROOT)
            if (consumedKeys.add(key)) {
                ordered.add(cat)
            }
        }

        return ordered
    }
}
