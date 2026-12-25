package kekmech.ru.lib_app_database.migrations

import androidx.sqlite.db.SupportSQLiteDatabase
import kekmech.ru.lib_app_database.api.MigrationV6V7
import kekmech.ru.lib_app_database.api.PartialMigration

internal class MigrationV6V7Impl(migrations: List<MigrationV6V7>) :
    BaseMigration<MigrationV6V7>(
        migrations = migrations,
        fromVersion = 6,
        toVersion = 7,
    )

internal class MigrationV7V8Impl :
    BaseMigration<PartialMigration>(
        migrations = listOf(
            object : PartialMigration {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(CreateNoteScheduleIndexSql)
                }
            },
        ),
        fromVersion = 7,
        toVersion = 8,
    ) {

    internal companion object {

        const val CreateNoteScheduleIndexSql: String =
            "CREATE INDEX IF NOT EXISTS `index_note_associatedScheduleName` " +
                "ON `note` (`associatedScheduleName`)"
    }
}
