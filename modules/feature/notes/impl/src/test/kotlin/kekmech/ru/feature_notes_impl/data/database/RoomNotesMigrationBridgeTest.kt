package kekmech.ru.feature_notes_impl.data.database

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kekmech.ru.ext_kotlin.toBase64
import kekmech.ru.feature_notes_api.domain.model.Note
import kekmech.ru.lib_app_database.api.DefaultId
import kekmech.ru.lib_app_database.entity.NormalNote
import java.time.LocalDateTime

internal class RoomNotesMigrationBridgeTest : BehaviorSpec({

    Given("A valid legacy Room note row") {
        When("Timestamp is ISO local datetime and content is Base64 encoded") {
            val row = NormalNote(
                id = 42L,
                content = "Bring lab report".toBase64(),
                timestamp = "2026-10-27T09:20:00",
                classesName = "Physics",
                target = 1,
                associatedScheduleName = " A-01-22 ",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Schedule name is trimmed and note fields are preserved with decoded content") {
                result.shouldNotBeNull()
                result.first.shouldBe("A-01-22")
                result.second.shouldBe(
                    Note(
                        content = "Bring lab report",
                        dateTime = LocalDateTime.of(2026, 10, 27, 9, 20, 0),
                        classesName = "Physics",
                        target = 1,
                        id = 42L,
                    ),
                )
            }
        }

        When("Timestamp is an Instant string with trailing Z") {
            val row = NormalNote(
                id = 7L,
                content = "Midterm prep".toBase64(),
                timestamp = "2026-11-03T11:10:00Z",
                classesName = "Math",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Instant timestamp is parsed cleanly to LocalDateTime") {
                result.shouldNotBeNull()
                result.second.dateTime.shouldBe(LocalDateTime.of(2026, 11, 3, 11, 10, 0))
            }
        }

        When("Timestamp has an explicit timezone offset") {
            val row = NormalNote(
                id = 8L,
                content = "Seminar".toBase64(),
                timestamp = "2026-11-04T14:00:00+03:00",
                classesName = "Economics",
                target = 2,
                associatedScheduleName = "A-01-22",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Wall-clock LocalDateTime is preserved without crashing") {
                result.shouldNotBeNull()
                result.second.dateTime.shouldBe(LocalDateTime.of(2026, 11, 4, 14, 0, 0))
            }
        }

        When("Timestamp is a zoned datetime with zone id") {
            val row = NormalNote(
                id = 9L,
                content = "Lab check".toBase64(),
                timestamp = "2026-11-05T16:30:00+03:00[Europe/Moscow]",
                classesName = "Chemistry",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Zoned datetime is parsed cleanly") {
                result.shouldNotBeNull()
                result.second.dateTime.shouldBe(LocalDateTime.of(2026, 11, 5, 16, 30, 0))
            }
        }

        When("Content uses legacy wrapped Base64 without padding") {
            val original = "Long note line ".repeat(10).trim()
            val wrappedNoPadding = original
                .toBase64()
                .trimEnd('=')
                .chunked(76)
                .joinToString(separator = "\n", postfix = "\n")
            val row = NormalNote(
                id = 10L,
                content = wrappedNoPadding,
                timestamp = "2026-11-06T09:20",
                classesName = "Informatics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Content decodes back to the exact original text") {
                result.shouldNotBeNull()
                result.second.content.shouldBe(original)
            }
        }

        When("Content is unencoded plain text") {
            val row = NormalNote(
                id = 11L,
                content = "Lab 3 plain text",
                timestamp = "2026-11-07T09:20:00",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Plain text content is kept intact instead of corrupted") {
                result.shouldNotBeNull()
                result.second.content.shouldBe("Lab 3 plain text")
            }
        }

        When("Row id equals DefaultId") {
            val row = NormalNote(
                id = DefaultId,
                content = "Unsaved row".toBase64(),
                timestamp = "2026-11-08T09:20:00",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            val result = RoomNotesMigrationBridge.convertLegacyNote(row)

            Then("Converted note id is null so the target store assigns a new id") {
                result.shouldNotBeNull()
                result.second.id.shouldBeNull()
            }
        }
    }

    Given("Invalid legacy Room note rows") {
        When("Timestamp is malformed") {
            val row = NormalNote(
                id = 1L,
                content = "Valid content".toBase64(),
                timestamp = "not-a-timestamp",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            Then("Row is skipped without throwing") {
                RoomNotesMigrationBridge.convertLegacyNote(row).shouldBeNull()
            }
        }

        When("Timestamp is blank") {
            val row = NormalNote(
                id = 2L,
                content = "Valid content".toBase64(),
                timestamp = "   ",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            Then("Row is skipped") {
                RoomNotesMigrationBridge.convertLegacyNote(row).shouldBeNull()
            }
        }

        When("Schedule name is blank") {
            val row = NormalNote(
                id = 3L,
                content = "Valid content".toBase64(),
                timestamp = "2026-10-27T09:20:00",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "  \t ",
            )
            Then("Row is skipped") {
                RoomNotesMigrationBridge.convertLegacyNote(row).shouldBeNull()
            }
        }

        When("Raw content is blank") {
            val row = NormalNote(
                id = 4L,
                content = "   ",
                timestamp = "2026-10-27T09:20:00",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            Then("Row is skipped") {
                RoomNotesMigrationBridge.convertLegacyNote(row).shouldBeNull()
            }
        }

        When("Base64-decoded content is blank") {
            val row = NormalNote(
                id = 5L,
                content = "   \n ".toBase64(),
                timestamp = "2026-10-27T09:20:00",
                classesName = "Physics",
                target = 0,
                associatedScheduleName = "A-01-22",
            )
            Then("Row is skipped") {
                RoomNotesMigrationBridge.convertLegacyNote(row).shouldBeNull()
            }
        }
    }

    Given("A batch of Room note rows across multiple schedules") {
        val rowA1 = NormalNote(
            id = 1L,
            content = "Note A1".toBase64(),
            timestamp = "2026-10-27T09:20:00",
            classesName = "Physics",
            target = 0,
            associatedScheduleName = "A-01-22",
        )
        val rowA1Duplicate = rowA1.copy(
            content = "Duplicate A1".toBase64(),
            associatedScheduleName = " a-01-22 ",
        )
        val rowA2 = NormalNote(
            id = 2L,
            content = "Note A2".toBase64(),
            timestamp = "2026-10-28T11:10:00",
            classesName = "Math",
            target = 1,
            associatedScheduleName = "a-01-22",
        )
        val rowB1 = NormalNote(
            id = 1L,
            content = "Note B1".toBase64(),
            timestamp = "2026-10-29T13:00:00",
            classesName = "History",
            target = 0,
            associatedScheduleName = "A-02-22",
        )
        val invalidRow = NormalNote(
            id = 99L,
            content = "Bad date".toBase64(),
            timestamp = "2026-99-99T00:00:00",
            classesName = "Physics",
            target = 0,
            associatedScheduleName = "A-01-22",
        )
        val rows = listOf(rowA1, rowA1Duplicate, rowA2, rowB1, invalidRow)

        When("migrateAll runs with no existing ids") {
            val migrated = RoomNotesMigrationBridge.migrateAll(rows)

            Then("Rows are grouped case-insensitively, invalid rows dropped, and batch duplicates removed") {
                migrated.keys.toList().shouldContainExactly("A-01-22", "A-02-22")
                migrated.getValue("A-01-22").map { it.id }.shouldContainExactly(1L, 2L)
                migrated.getValue("A-01-22").first().content.shouldBe("Note A1")
                migrated.getValue("A-02-22").map { it.id }.shouldContainExactly(1L)
                migrated.getValue("A-02-22").first().content.shouldBe("Note B1")
            }
        }

        When("migrateAll runs again with already-migrated ids") {
            val firstPass = RoomNotesMigrationBridge.migrateAll(rows)
            val existingIds = firstPass.mapValues { (_, notes) -> notes.mapNotNull { it.id }.toSet() }
            val secondPass = RoomNotesMigrationBridge.migrateAll(rows, existingIds)

            Then("Second pass produces no duplicates") {
                secondPass.shouldBeEmpty()
            }
        }

        When("migrateAll runs with partially existing ids using different casing") {
            val migrated = RoomNotesMigrationBridge.migrateAll(
                rows = rows,
                existingIdsBySchedule = mapOf(" a-01-22 " to setOf(1L)),
            )

            Then("Only unmigrated notes are returned and identical ids in other schedules remain") {
                migrated.shouldBe(
                    mapOf(
                        "A-01-22" to listOf(
                            Note(
                                content = "Note A2",
                                dateTime = LocalDateTime.of(2026, 10, 28, 11, 10, 0),
                                classesName = "Math",
                                target = 1,
                                id = 2L,
                            ),
                        ),
                        "A-02-22" to listOf(
                            Note(
                                content = "Note B1",
                                dateTime = LocalDateTime.of(2026, 10, 29, 13, 0, 0),
                                classesName = "History",
                                target = 0,
                                id = 1L,
                            ),
                        ),
                    ),
                )
            }
        }
    }

    Given("Migrated notes exported for shared NotesStore") {
        When("exportToSharedJson serializes notes with special characters and nullable id") {
            val notes = listOf(
                Note(
                    content = "Line 1\n\"quoted\"\\path",
                    dateTime = LocalDateTime.of(2026, 10, 27, 9, 20, 0),
                    classesName = "Physics",
                    target = 1,
                    id = 5L,
                ),
                Note(
                    content = "Unsaved",
                    dateTime = LocalDateTime.of(2026, 10, 28, 11, 10, 0),
                    classesName = "Math",
                    target = 0,
                    id = null,
                ),
            )
            val json = RoomNotesMigrationBridge.exportToSharedJson(notes)

            Then("JSON matches feature_notes_shared.Note schema with proper escaping") {
                json.shouldBe(
                    "[" +
                        "{\"content\":\"Line 1\\n\\\"quoted\\\"\\\\path\"," +
                        "\"dateTime\":\"2026-10-27T09:20:00\"," +
                        "\"classesName\":\"Physics\",\"target\":1,\"id\":5}," +
                        "{\"content\":\"Unsaved\"," +
                        "\"dateTime\":\"2026-10-28T11:10:00\"," +
                        "\"classesName\":\"Math\",\"target\":0,\"id\":null}" +
                        "]",
                )
            }
        }

        When("sharedStoreKey is requested") {
            Then("It trims and lowercases the schedule name with the NotesStore prefix") {
                RoomNotesMigrationBridge.sharedStoreKey("  A-01-22 ").shouldBe("mpeix_notes:a-01-22")
            }
        }
    }
})
