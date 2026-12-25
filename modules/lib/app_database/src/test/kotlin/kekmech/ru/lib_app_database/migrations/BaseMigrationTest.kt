package kekmech.ru.lib_app_database.migrations

import androidx.sqlite.db.SupportSQLiteDatabase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kekmech.ru.lib_app_database.AppDatabase
import kekmech.ru.lib_app_database.api.PartialMigration
import java.lang.reflect.Proxy

class BaseMigrationTest : BehaviorSpec({

    Given("a BaseMigration with multiple succeeding partial migrations") {
        val db = FakeSupportSQLiteDatabase()
        val migration = BaseMigration(
            migrations = listOf(
                partialMigration { db.events.add("m1") },
                partialMigration { db.events.add("m2") },
            ),
            fromVersion = 6,
            toVersion = 7,
        )

        When("migrate is invoked") {
            migration.migrate(db.proxy)

            Then("all partial migrations run inside a committed transaction") {
                db.events shouldContainExactly listOf(
                    "beginTransaction",
                    "m1",
                    "m2",
                    "setTransactionSuccessful",
                    "endTransaction",
                )
            }
        }
    }

    Given("a BaseMigration whose partial migration throws") {
        val db = FakeSupportSQLiteDatabase()
        val expectedFailure = IllegalStateException("migration failed")
        val migration = BaseMigration(
            migrations = listOf(
                partialMigration { db.events.add("m1") },
                partialMigration {
                    db.events.add("m2")
                    throw expectedFailure
                },
                partialMigration { db.events.add("m3") },
            ),
            fromVersion = 6,
            toVersion = 7,
        )

        When("migrate is invoked") {
            val thrown = shouldThrow<IllegalStateException> {
                migration.migrate(db.proxy)
            }

            Then("the exception propagates without committing and always ends the transaction") {
                thrown shouldBe expectedFailure
                db.events shouldContainExactly listOf(
                    "beginTransaction",
                    "m1",
                    "m2",
                    "endTransaction",
                )
            }
        }
    }

    Given("a BaseMigration with no partial migrations") {
        val db = FakeSupportSQLiteDatabase()
        val migration = BaseMigration(
            migrations = emptyList(),
            fromVersion = 6,
            toVersion = 7,
        )

        When("migrate is invoked") {
            migration.migrate(db.proxy)

            Then("the empty transaction opens, commits, and closes cleanly") {
                db.events shouldContainExactly listOf(
                    "beginTransaction",
                    "setTransactionSuccessful",
                    "endTransaction",
                )
            }
        }
    }

    Given("MigrationV7V8Impl") {
        val migration = MigrationV7V8Impl()

        Then("it migrates from version 7 to AppDatabase version 8") {
            migration.startVersion shouldBe 7
            migration.endVersion shouldBe 8
            AppDatabase.Version shouldBe 8
        }

        When("migrate succeeds") {
            val db = FakeSupportSQLiteDatabase()
            migration.migrate(db.proxy)

            Then("it creates the associatedScheduleName index inside a committed transaction") {
                db.executedSql shouldContainExactly listOf(
                    "CREATE INDEX IF NOT EXISTS `index_note_associatedScheduleName` " +
                        "ON `note` (`associatedScheduleName`)",
                )
                db.events shouldContainExactly listOf(
                    "beginTransaction",
                    "execSQL",
                    "setTransactionSuccessful",
                    "endTransaction",
                )
            }
        }

        When("execSQL throws during index creation") {
            val expectedFailure = IllegalStateException("disk full")
            val db = FakeSupportSQLiteDatabase(
                onExecSql = { throw expectedFailure },
            )
            val thrown = shouldThrow<IllegalStateException> {
                migration.migrate(db.proxy)
            }

            Then("the transaction is not marked successful and is still ended") {
                thrown shouldBe expectedFailure
                db.events shouldContainExactly listOf(
                    "beginTransaction",
                    "execSQL",
                    "endTransaction",
                )
            }
        }
    }
})

private fun partialMigration(action: () -> Unit): PartialMigration = object : PartialMigration {
    override fun migrate(database: SupportSQLiteDatabase) {
        action()
    }
}

private class FakeSupportSQLiteDatabase(
    private val onExecSql: (String) -> Unit = {},
) {
    val events: MutableList<String> = mutableListOf()
    val executedSql: MutableList<String> = mutableListOf()

    val proxy: SupportSQLiteDatabase = Proxy.newProxyInstance(
        SupportSQLiteDatabase::class.java.classLoader,
        arrayOf(SupportSQLiteDatabase::class.java),
    ) { instance, method, args ->
        when (method.name) {
            "beginTransaction" -> {
                events.add("beginTransaction")
                null
            }
            "setTransactionSuccessful" -> {
                events.add("setTransactionSuccessful")
                null
            }
            "endTransaction" -> {
                events.add("endTransaction")
                null
            }
            "execSQL" -> {
                val sql = args?.firstOrNull() as? String
                    ?: throw IllegalArgumentException("execSQL called without SQL string")
                events.add("execSQL")
                executedSql.add(sql)
                onExecSql(sql)
                null
            }
            "toString" -> "FakeSupportSQLiteDatabase"
            "hashCode" -> System.identityHashCode(instance)
            "equals" -> instance === args?.firstOrNull()
            else -> throw UnsupportedOperationException("Unexpected call: ${method.name}")
        }
    } as SupportSQLiteDatabase
}
