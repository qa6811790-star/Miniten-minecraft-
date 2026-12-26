package com.miniten.launcher.accounts

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.AccountType
import com.miniten.launcher.models.LocalPlayerProfile
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MinecraftUsernameValidator {
    private val pattern = Regex("^[A-Za-z0-9_]{3,16}$")

    fun validate(rawInput: String): String? {
        val trimmed = rawInput.trim()
        return when {
            trimmed.isEmpty() -> "Enter a player name."
            trimmed.length < 3 -> "Player name must be at least 3 characters."
            trimmed.length > 16 -> "Player name must be 16 characters or fewer."
            !pattern.matches(trimmed) -> "Use only letters, numbers, and underscores (_)."
            else -> null
        }
    }
}

/**
 * Generates Minecraft's standard deterministic offline-mode UUID (RFC 4122 v3 from "OfflinePlayer:<name>").
 * Never represents a Microsoft account ID or ownership claim.
 */
object OfflineUuidGenerator {
    fun fromUsername(username: String): String {
        val input = "OfflinePlayer:$username".toByteArray(StandardCharsets.UTF_8)
        val md5 = MessageDigest.getInstance("MD5").digest(input)
        md5[6] = ((md5[6].toInt() and 0x0F) or 0x30).toByte() // version 3
        md5[8] = ((md5[8].toInt() and 0x3F) or 0x80).toByte() // RFC 4122 variant

        var msb = 0L
        var lsb = 0L
        for (i in 0 until 8) msb = (msb shl 8) or (md5[i].toLong() and 0xFFL)
        for (i in 8 until 16) lsb = (lsb shl 8) or (md5[i].toLong() and 0xFFL)
        return UUID(msb, lsb).toString()
    }
}

class LocalProfileDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PROFILES (
                profile_id TEXT PRIMARY KEY NOT NULL,
                username TEXT NOT NULL,
                offline_uuid TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL,
                last_used_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun insert(profile: LocalPlayerProfile) {
        val values = ContentValues().apply {
            put("profile_id", profile.profileId)
            put("username", profile.username)
            put("offline_uuid", profile.offlineUuid)
            put("created_at_ms", profile.createdAtMs)
            put("last_used_at_ms", profile.lastUsedAtMs)
        }
        writableDatabase.insertOrThrow(TABLE_PROFILES, null, values)
    }

    fun updateUsername(profileId: String, newUsername: String, newUuid: String) {
        val values = ContentValues().apply {
            put("username", newUsername)
            put("offline_uuid", newUuid)
            put("last_used_at_ms", System.currentTimeMillis())
        }
        writableDatabase.update(TABLE_PROFILES, values, "profile_id = ?", arrayOf(profileId))
    }

    fun touch(profileId: String) {
        val values = ContentValues().apply {
            put("last_used_at_ms", System.currentTimeMillis())
        }
        writableDatabase.update(TABLE_PROFILES, values, "profile_id = ?", arrayOf(profileId))
    }

    fun delete(profileId: String): Int =
        writableDatabase.delete(TABLE_PROFILES, "profile_id = ?", arrayOf(profileId))

    fun getAll(): List<LocalPlayerProfile> {
        val list = mutableListOf<LocalPlayerProfile>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_PROFILES ORDER BY last_used_at_ms DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    LocalPlayerProfile(
                        profileId = cursor.getString(cursor.getColumnIndexOrThrow("profile_id")),
                        username = cursor.getString(cursor.getColumnIndexOrThrow("username")),
                        offlineUuid = cursor.getString(cursor.getColumnIndexOrThrow("offline_uuid")),
                        createdAtMs = cursor.getLong(cursor.getColumnIndexOrThrow("created_at_ms")),
                        lastUsedAtMs = cursor.getLong(cursor.getColumnIndexOrThrow("last_used_at_ms"))
                    )
                )
            }
        }
        return list
    }

    companion object {
        private const val DB_NAME = "miniten_profiles.db"
        private const val DB_VERSION = 1
        private const val TABLE_PROFILES = "local_profiles"
    }
}

/**
 * Offline-first manager for LOCAL player profiles stored completely on Android.
 * Strictly separated from Microsoft OAuth accounts — never creates fake Microsoft tokens.
 */
class LocalProfileManager(context: Context) {
    private val db = LocalProfileDatabase(context)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profiles = MutableStateFlow<List<LocalPlayerProfile>>(db.getAll())
    val profiles: StateFlow<List<LocalPlayerProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow<AccountProfile>(loadInitialActiveAccount())
    val activeAccount: StateFlow<AccountProfile> = _activeProfile.asStateFlow()

    fun createProfile(rawUsername: String): Result<LocalPlayerProfile> {
        val error = MinecraftUsernameValidator.validate(rawUsername)
        if (error != null) return Result.failure(IllegalArgumentException(error))

        val trimmed = rawUsername.trim()
        if (_profiles.value.any { it.username.equals(trimmed, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("A local profile named \"$trimmed\" already exists."))
        }

        val now = System.currentTimeMillis()
        val profile = LocalPlayerProfile(
            profileId = "local_${UUID.randomUUID()}",
            username = trimmed,
            offlineUuid = OfflineUuidGenerator.fromUsername(trimmed),
            createdAtMs = now,
            lastUsedAtMs = now
        )
        db.insert(profile)
        refreshAndSelect(profile)
        return Result.success(profile)
    }

    fun renameProfile(profileId: String, rawNewName: String): Result<Unit> {
        val error = MinecraftUsernameValidator.validate(rawNewName)
        if (error != null) return Result.failure(IllegalArgumentException(error))

        val trimmed = rawNewName.trim()
        if (_profiles.value.any { it.profileId != profileId && it.username.equals(trimmed, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Another local profile already uses \"$trimmed\"."))
        }

        val newUuid = OfflineUuidGenerator.fromUsername(trimmed)
        db.updateUsername(profileId, trimmed, newUuid)
        val refreshed = db.getAll()
        _profiles.value = refreshed
        if (prefs.getString(KEY_ACTIVE_LOCAL_ID, null) == profileId) {
            refreshed.firstOrNull { it.profileId == profileId }?.let { setLocalActive(it) }
        }
        return Result.success(Unit)
    }

    fun deleteProfile(profileId: String) {
        db.delete(profileId)
        val refreshed = db.getAll()
        _profiles.value = refreshed
        if (prefs.getString(KEY_ACTIVE_LOCAL_ID, null) == profileId) {
            prefs.edit().remove(KEY_ACTIVE_LOCAL_ID).remove(KEY_ACTIVE_MODE).apply()
            _activeProfile.value = AccountProfile()
        }
    }

    fun selectLocalProfile(profileId: String) {
        val target = _profiles.value.firstOrNull { it.profileId == profileId } ?: return
        db.touch(profileId)
        refreshAndSelect(target)
    }

    fun signOutActiveProfile() {
        prefs.edit().remove(KEY_ACTIVE_LOCAL_ID).remove(KEY_ACTIVE_MODE).apply()
        _activeProfile.value = AccountProfile()
    }

    private fun refreshAndSelect(profile: LocalPlayerProfile) {
        _profiles.value = db.getAll()
        setLocalActive(profile)
    }

    private fun setLocalActive(profile: LocalPlayerProfile) {
        prefs.edit()
            .putString(KEY_ACTIVE_MODE, MODE_LOCAL)
            .putString(KEY_ACTIVE_LOCAL_ID, profile.profileId)
            .apply()
        _activeProfile.value = toAccountProfile(profile)
    }

    private fun loadInitialActiveAccount(): AccountProfile {
        val mode = prefs.getString(KEY_ACTIVE_MODE, null)
        val id = prefs.getString(KEY_ACTIVE_LOCAL_ID, null)
        if (mode == MODE_LOCAL && id != null) {
            val found = _profiles.value.firstOrNull { it.profileId == id }
            if (found != null) return toAccountProfile(found)
        }
        return AccountProfile()
    }

    private fun toAccountProfile(profile: LocalPlayerProfile): AccountProfile = AccountProfile(
        type = AccountType.LOCAL,
        isAuthenticated = false, // Local offline profiles are NEVER marked Microsoft-authenticated
        displayName = profile.username,
        accountType = "LOCAL (Offline Single-Player)",
        uuidPreview = profile.offlineUuid,
        localProfileId = profile.profileId
    )

    companion object {
        private const val PREFS_NAME = "miniten_account_prefs"
        private const val KEY_ACTIVE_MODE = "active_mode"
        private const val KEY_ACTIVE_LOCAL_ID = "active_local_id"
        private const val MODE_LOCAL = "LOCAL"
    }
}
