package com.miniten.launcher.installer

import com.miniten.launcher.core.MinecraftManifestRepository
import org.json.JSONObject

data class AssetObjectDescriptor(
    val logicalPath: String,
    val hash: String,
    val sizeBytes: Long
) {
    val relativeObjectPath: String
        get() = "assets/objects/${hash.take(2)}/$hash"

    val downloadUrl: String
        get() = "${MinecraftManifestRepository.OFFICIAL_RESOURCES_BASE}/${hash.take(2)}/$hash"
}

/**
 * Parses Mojang asset index JSON files (e.g., assets/indexes/17.json) into
 * deduplicated SHA-1 verified asset download descriptors.
 */
object AssetIndexParser {
    fun parse(jsonText: String): List<AssetObjectDescriptor> {
        val root = JSONObject(jsonText)
        val objects = root.optJSONObject("objects") ?: return emptyList()
        val seenHashes = HashSet<String>()
        val result = ArrayList<AssetObjectDescriptor>(objects.length())

        val keys = objects.keys()
        while (keys.hasNext()) {
            val logicalPath = keys.next()
            val entry = objects.optJSONObject(logicalPath) ?: continue
            val hash = entry.optString("hash")
            if (hash.length < 4) continue
            if (!seenHashes.add(hash)) continue

            result.add(
                AssetObjectDescriptor(
                    logicalPath = logicalPath,
                    hash = hash,
                    sizeBytes = entry.optLong("size", 0L)
                )
            )
        }
        return result
    }
}
