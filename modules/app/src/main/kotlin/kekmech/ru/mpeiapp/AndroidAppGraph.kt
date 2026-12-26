@file:OptIn(ExperimentalTime::class)

package kekmech.ru.mpeiapp

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kekmech.ru.feature_map_shared.MapMarkersRepository
import kekmech.ru.feature_notes_api.domain.model.Note as LegacyNote
import kekmech.ru.feature_notes_impl.data.database.RoomNotesMigrationBridge
import kekmech.ru.feature_notes_shared.Note as SharedNote
import kekmech.ru.feature_notes_shared.NotesStore
import kekmech.ru.feature_schedule_shared.ClassReminder
import kekmech.ru.feature_schedule_shared.FavoriteSchedules
import kekmech.ru.feature_schedule_shared.ReminderScheduler
import kekmech.ru.feature_schedule_shared.ScheduleCache
import kekmech.ru.feature_schedule_shared.ScheduleChange
import kekmech.ru.feature_schedule_shared.ScheduleChangeNotifier
import kekmech.ru.feature_schedule_shared.ScheduleChangeText
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.lib_app_database.entity.NormalNote
import kekmech.ru.lib_bars_client.BarsClient
import kekmech.ru.lib_http.ClientIdentity
import kekmech.ru.lib_http.createHttpClient
import kekmech.ru.lib_mpei_api.MpeiScheduleApi
import kekmech.ru.lib_settings.KeyValueStore
import kekmech.ru.shared.AppDependencies
import kekmech.ru.shared.map.MapDependencies
import kekmech.ru.shared.platform.initAndroidShare
import kekmech.ru.ui_map.createDiskTileCache
import kekmech.ru.ui_map.tileFetcher
import kekmech.ru.ui_map.tileHttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import timber.log.Timber
import java.io.File
import java.util.Locale
import kekmech.ru.res_icons.R.drawable as ResIcons
import kekmech.ru.res_strings.R.string as Strings

/**
 * Singleton dependency graph for the Android Compose Multiplatform app shell.
 *
 * Mirrors `IosAppGraph` so both platforms share the same [AppDependencies] wiring.
 * Note: `MpeixApp.onCreate()` already initializes the map disk tile cache and location provider
 * via `initAndroidTileCache(cacheDir)` and `initAndroidLocationProvider(this)`.
 */
public object AndroidAppGraph {

    private const val APP_VERSION = "1.0.0"
    private const val PLATFORM_OS = "Android"
    private const val PREFS_NAME = "mpei_hub_cmp_prefs"
    private const val LEGACY_PREFS_NAME = "mpeix"
    private const val LEGACY_SELECTED_GROUP_KEY = "selected_group"
    private const val KEY_LEGACY_GROUP_MIGRATED = "legacy_group_migrated_v1"
    private const val KEY_NOTES_ROOM_MIGRATED = "notes_room_migrated_v1"
    private const val LEGACY_DB_NAME = "mpeix.db"
    private const val NOTE_TABLE_NAME = "note"
    private const val CHANGES_CHANNEL_ID = "schedule_changes"
    private const val CHANGES_NOTIFICATION_ID = 1001
    private const val REMINDERS_CHANNEL_ID = "class_reminders"
    private const val BUNDLED_MARKERS_ASSET = "markers.json"

    private val migrationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var instance: AppDependencies? = null

    /**
     * Returns the process-wide [AppDependencies] instance, initializing it once using
     * `context.applicationContext` to avoid leaking an Activity reference.
     */
    public fun dependencies(context: Context): AppDependencies {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: buildDependencies(context.applicationContext).also { instance = it }
        }
    }

    private fun buildDependencies(appContext: Context): AppDependencies {
        initAndroidShare(appContext)

        val store = AndroidKeyValueStore(
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        )
        val scheduleCache = ScheduleCache(store)
        val notesStore = NotesStore(store)

        migrateLegacySelectedGroup(appContext, store, scheduleCache)
        scheduleRoomNotesMigration(appContext, store, notesStore)

        val bars = BarsClient(sessionStore = AndroidBarsSessionStore(appContext))
        val client = createHttpClient(clientIdentity())
        val userAgent = userAgent()

        return AppDependencies(
            bars = bars,
            scheduleService = ScheduleService(MpeiScheduleApi(client)),
            scheduleCache = scheduleCache,
            favorites = FavoriteSchedules(store),
            notesStore = notesStore,
            map = MapDependencies(
                markers = MapMarkersRepository(
                    client = client,
                    store = store,
                    bundled = { loadBundledMarkersJson(appContext) },
                ),
                // Tile servers receive a dedicated client without app/device identity headers.
                tiles = tileHttpClient(userAgent).tileFetcher(),
                settings = store,
                diskCache = createDiskTileCache(),
            ),
            reminderScheduler = AndroidReminderScheduler(appContext),
            changeNotifier = AndroidScheduleChangeNotifier(appContext),
            settings = store,
        )
    }

    private fun clientIdentity(): ClientIdentity = ClientIdentity(
        userAgent = userAgent(),
        deviceOs = PLATFORM_OS,
        deviceLocale = Locale.getDefault().toLanguageTag().ifBlank { "ru" },
        appVersion = APP_VERSION,
    )

    private fun userAgent(): String = "MPEI-Hub/$APP_VERSION ($PLATFORM_OS)"

    private fun loadBundledMarkersJson(appContext: Context): String? = runCatching {
        appContext.assets.open(BUNDLED_MARKERS_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
    }.getOrNull()

    private fun migrateLegacySelectedGroup(
        appContext: Context,
        store: KeyValueStore,
        scheduleCache: ScheduleCache,
    ) {
        if (store.getBoolean(KEY_LEGACY_GROUP_MIGRATED) == true) return
        if (scheduleCache.selected() == null) {
            val legacyPrefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            val legacyGroup = legacyPrefs.getString(LEGACY_SELECTED_GROUP_KEY, null)?.trim()
            if (!legacyGroup.isNullOrEmpty()) {
                scheduleCache.saveSelected(SelectedSchedule(type = ScheduleType.GROUP, name = legacyGroup))
            }
        }
        store.putBoolean(KEY_LEGACY_GROUP_MIGRATED, true)
    }

    private fun scheduleRoomNotesMigration(
        appContext: Context,
        store: KeyValueStore,
        notesStore: NotesStore,
    ) {
        if (store.getBoolean(KEY_NOTES_ROOM_MIGRATED) == true) return
        migrationScope.launch {
            try {
                val dbFile = appContext.getDatabasePath(LEGACY_DB_NAME)
                if (dbFile.exists()) {
                    val legacyRows = readLegacyNotes(dbFile)
                    if (legacyRows.isNotEmpty()) {
                        val existingIdsBySchedule = collectExistingNoteIds(legacyRows, notesStore)
                        val migrated = RoomNotesMigrationBridge.migrateAll(legacyRows, existingIdsBySchedule)
                        for ((scheduleName, notes) in migrated) {
                            for (legacyNote in notes) {
                                notesStore.put(scheduleName, legacyNote.toSharedNote())
                            }
                        }
                    }
                }
                store.putBoolean(KEY_NOTES_ROOM_MIGRATED, true)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Timber.w("Legacy Room notes migration failed: %s", e::class.simpleName)
            }
        }
    }

    private fun readLegacyNotes(dbFile: File): List<NormalNote> =
        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            if (!hasTable(db, NOTE_TABLE_NAME)) return emptyList()
            db.query(
                NOTE_TABLE_NAME,
                arrayOf("id", "content", "timestamp", "classesName", "target", "associatedScheduleName"),
                null,
                null,
                null,
                null,
                null,
            ).use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow("id")
                val contentIdx = cursor.getColumnIndexOrThrow("content")
                val timestampIdx = cursor.getColumnIndexOrThrow("timestamp")
                val classesNameIdx = cursor.getColumnIndexOrThrow("classesName")
                val targetIdx = cursor.getColumnIndexOrThrow("target")
                val scheduleNameIdx = cursor.getColumnIndexOrThrow("associatedScheduleName")
                val rows = mutableListOf<NormalNote>()
                while (cursor.moveToNext()) {
                    rows += NormalNote(
                        id = cursor.getLong(idIdx),
                        content = cursor.getString(contentIdx).orEmpty(),
                        timestamp = cursor.getString(timestampIdx).orEmpty(),
                        classesName = cursor.getString(classesNameIdx).orEmpty(),
                        target = cursor.getInt(targetIdx),
                        associatedScheduleName = cursor.getString(scheduleNameIdx).orEmpty(),
                    )
                }
                rows
            }
        }

    private fun hasTable(db: SQLiteDatabase, tableName: String): Boolean =
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
            arrayOf(tableName),
        ).use { it.moveToFirst() }

    private fun collectExistingNoteIds(
        rows: List<NormalNote>,
        notesStore: NotesStore,
    ): Map<String, Set<Long>> {
        val schedules = rows.mapNotNull { it.associatedScheduleName.trim().takeIf(String::isNotEmpty) }.toSet()
        return schedules.associateWith { scheduleName ->
            notesStore.list(scheduleName).mapNotNull { it.id }.toSet()
        }
    }

    private fun LegacyNote.toSharedNote(): SharedNote = SharedNote(
        content = content,
        dateTime = LocalDateTime(
            dateTime.year,
            dateTime.monthValue,
            dateTime.dayOfMonth,
            dateTime.hour,
            dateTime.minute,
            dateTime.second,
            dateTime.nano,
        ),
        classesName = classesName,
        target = target,
        id = id,
    )

    private fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private class AndroidReminderScheduler(
        private val context: Context,
    ) : ReminderScheduler {

        private val notificationManager = NotificationManagerCompat.from(context)
        private val lock = Any()
        private var trackedIds: Set<Int> = emptySet()

        init {
            ensureChannel()
        }

        // Application context cannot launch a runtime permission dialog; UI hosts request POST_NOTIFICATIONS.
        override suspend fun requestPermission(): Boolean = isPermissionGranted()

        override suspend fun isPermissionGranted(): Boolean = hasNotificationPermission(context)

        override fun replaceAll(reminders: List<ClassReminder>) {
            ensureChannel()
            synchronized(lock) {
                trackedIds.forEach(notificationManager::cancel)
                trackedIds = reminders.mapTo(mutableSetOf()) { it.id }
            }
        }

        override fun cancelAll() {
            synchronized(lock) {
                trackedIds.forEach(notificationManager::cancel)
                trackedIds = emptySet()
            }
        }

        private fun ensureChannel() {
            val channel = NotificationChannel(
                REMINDERS_CHANNEL_ID,
                context.getString(Strings.class_reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(Strings.class_reminder_channel_description)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private class AndroidScheduleChangeNotifier(
        private val context: Context,
    ) : ScheduleChangeNotifier {

        private val notificationManager = NotificationManagerCompat.from(context)

        init {
            ensureChannel()
        }

        override fun notify(changes: List<ScheduleChange>, today: LocalDate) {
            if (changes.isEmpty() || !hasNotificationPermission(context)) return
            ensureChannel()
            val notification = NotificationCompat.Builder(context, CHANGES_CHANNEL_ID)
                .setSmallIcon(ResIcons.ic_notification_schedule_24)
                .setContentTitle(ScheduleChangeText.title(changes.size))
                .setContentText(ScheduleChangeText.preview(changes, today))
                .setStyle(NotificationCompat.BigTextStyle().bigText(ScheduleChangeText.details(changes, today)))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setAutoCancel(true)
                .setContentIntent(createLaunchIntent())
                .build()
            try {
                notificationManager.notify(CHANGES_NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                Timber.w("Schedule change notification skipped: permission denied")
            }
        }

        private fun ensureChannel() {
            val channel = NotificationChannel(
                CHANGES_CHANNEL_ID,
                context.getString(Strings.schedule_changes_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(Strings.schedule_changes_channel_description)
                enableVibration(true)
                enableLights(true)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        private fun createLaunchIntent(): PendingIntent {
            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
