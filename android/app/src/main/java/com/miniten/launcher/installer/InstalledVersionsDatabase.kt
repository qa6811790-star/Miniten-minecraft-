package com.miniten.launcher.installer

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

enum class InstallStatus {
    NOT_INSTALLED,
    DOWNLOADING,
    PAUSED,
    VERIFYING,
    INSTALLED_VERIFIED,
    MISSING_FILES,
    FAILED
}

enum class ModLoaderType(val label: String) {
    VANILLA("Vanilla"),
    FABRIC("Fabric"),
    FORGE("Forge"),
    NEOFORGE("NeoForge"),
    QUILT("Quilt")
}

data class InstalledVersionRecord(
    val instanceId: String,
    val versionId: String,
    val displayName: String,
    val channel: String,
    val loaderType: ModLoaderType,
    val loaderVersion: String?,
    val gameDirPath: String,
    val requiredJavaMajor: Int,
    val assetIndexId: String?,
    val status: InstallStatus,
    val verifiedBytes: Long,
    val totalExpectedBytes: Long,
    val lastVerifiedAtMs: Long,
    val createdAtMs: Long
)

/**
 * Persistent SQLite database tracking multiple isolated Minecraft installations.
 * Uses Android's built-in SQLiteOpenHelper to avoid kapt/ksp build fragility.
 */
class InstalledVersionsDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_INSTANCES (
                instance_id TEXT PRIMARY KEY NOT NULL,
                version_id TEXT NOT NULL,
                display_name TEXT NOT NULL,
                channel TEXT NOT NULL,
                loader_type TEXT NOT NULL,
                loader_version TEXT,
                game_dir_path TEXT NOT NULL,
                required_java_major INTEGER NOT NULL,
                asset_index_id TEXT,
                status TEXT NOT NULL,
                verified_bytes INTEGER NOT NULL,
                total_expected_bytes INTEGER NOT NULL,
                last_verified_at_ms INTEGER NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1; add explicit migrations here when schema evolves.
    }

    fun upsert(record: InstalledVersionRecord) {
        val values = ContentValues().apply {
            put("instance_id", record.instanceId)
            put("version_id", record.versionId)
            put("display_name", record.displayName)
            put("channel", record.channel)
            put("loader_type", record.loaderType.name)
            put("loader_version", record.loaderVersion)
            put("game_dir_path", record.gameDirPath)
            put("required_java_major", record.requiredJavaMajor)
            put("asset_index_id", record.assetIndexId)
            put("status", record.status.name)
            put("verified_bytes", record.verifiedBytes)
            put("total_expected_bytes", record.totalExpectedBytes)
            put("last_verified_at_ms", record.lastVerifiedAtMs)
            put("created_at_ms", record.createdAtMs)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_INSTANCES,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun getAll(): List<InstalledVersionRecord> {
        val results = mutableListOf<InstalledVersionRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_INSTANCES ORDER BY created_at_ms DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(cursorToRecord(cursor))
            }
        }
        return results
    }

    fun getById(instanceId: String): InstalledVersionRecord? {
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_INSTANCES WHERE instance_id = ?",
            arrayOf(instanceId)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursorToRecord(cursor) else null
        }
    }

    fun updateStatus(instanceId: String, status: InstallStatus, verifiedBytes: Long? = null) {
        val values = ContentValues().apply {
            put("status", status.name)
            if (verifiedBytes != null) {
                put("verified_bytes", verifiedBytes)
                put("last_verified_at_ms", System.currentTimeMillis())
            }
        }
        writableDatabase.update(
            TABLE_INSTANCES,
            values,
            "instance_id = ?",
            arrayOf(instanceId)
        )
    }

    fun delete(instanceId: String): Int {
        return writableDatabase.delete(
            TABLE_INSTANCES,
            "instance_id = ?",
            arrayOf(instanceId)
        )
    }

    private fun cursorToRecord(cursor: android.database.Cursor): InstalledVersionRecord {
        return InstalledVersionRecord(
            instanceId = cursor.getString(cursor.getColumnIndexOrThrow("instance_id")),
            versionId = cursor.getString(cursor.getColumnIndexOrThrow("version_id")),
            displayName = cursor.getString(cursor.getColumnIndexOrThrow("display_name")),
            channel = cursor.getString(cursor.getColumnIndexOrThrow("channel")),
            loaderType = runCatching {
                ModLoaderType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("loader_type")))
            }.getOrDefault(ModLoaderType.VANILLA),
            loaderVersion = cursor.getString(cursor.getColumnIndexOrThrow("loader_version")),
            gameDirPath = cursor.getString(cursor.getColumnIndexOrThrow("game_dir_path")),
            requiredJavaMajor = cursor.getInt(cursor.getColumnIndexOrThrow("required_java_major")),
            assetIndexId = cursor.getString(cursor.getColumnIndexOrThrow("asset_index_id")),
            status = runCatching {
                InstallStatus.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("status")))
            }.getOrDefault(InstallStatus.NOT_INSTALLED),
            verifiedBytes = cursor.getLong(cursor.getColumnIndexOrThrow("verified_bytes")),
            totalExpectedBytes = cursor.getLong(cursor.getColumnIndexOrThrow("total_expected_bytes")),
            lastVerifiedAtMs = cursor.getLong(cursor.getColumnIndexOrThrow("last_verified_at_ms")),
            createdAtMs = cursor.getLong(cursor.getColumnIndexOrThrow("created_at_ms"))
        )
    }

    companion object {
        private const val DB_NAME = "miniten_installations.db"
        private const val DB_VERSION = 1
        private const val TABLE_INSTANCES = "installed_instances"
    }
}
