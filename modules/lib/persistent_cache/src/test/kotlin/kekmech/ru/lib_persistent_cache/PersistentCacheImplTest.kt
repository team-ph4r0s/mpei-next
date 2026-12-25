package kekmech.ru.lib_persistent_cache

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.equals.shouldBeEqual
import io.kotest.matchers.types.shouldBeInstanceOf
import kekmech.ru.lib_coroutines.CoroutineDispatchers
import kekmech.ru.lib_persistent_cache.api.PersistentCacheKey
import kekmech.ru.lib_persistent_cache.api.of
import kekmech.ru.lib_persistent_cache.api.ofList
import kekmech.ru.lib_persistent_cache.impl.PersistentCacheImpl
import kekmech.ru.lib_persistent_cache.impl.data.PersistentCacheDir
import kekmech.ru.lib_persistent_cache.impl.data.PersistentCacheSource
import kekmech.ru.lib_persistent_cache.impl.data.PersistentCacheSourceImpl
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.InvalidClassException
import java.io.ObjectOutputStream
import java.io.OutputStream
import java.io.Serializable
import java.nio.file.Files

internal class PersistentCacheImplTest : StringSpec({

    class InMemoryPersistentCacheSource : PersistentCacheSource {
        private val entries = mutableMapOf<PersistentCacheKey, ByteArray>()

        fun putRaw(key: PersistentCacheKey, data: ByteArray) {
            entries[key] = data
        }

        fun contains(key: PersistentCacheKey): Boolean = entries.containsKey(key)

        override fun inputStream(key: PersistentCacheKey): InputStream {
            val data = entries[key] ?: throw FileNotFoundException(key.filename())
            return data.inputStream()
        }

        override fun outputStream(key: PersistentCacheKey): OutputStream =
            object : ByteArrayOutputStream() {
                override fun close() {
                    super.close()
                    entries[key] = toByteArray()
                }
            }

        override fun delete(key: PersistentCacheKey) {
            entries.remove(key)
        }
    }

    fun mockPersistentCacheSource(): PersistentCacheSource = InMemoryPersistentCacheSource()

    fun mockCoroutineDispatchers(): CoroutineDispatchers =
        object : CoroutineDispatchers {
            override fun default(): CoroutineDispatcher = throw NotImplementedError()

            override fun main(): CoroutineDispatcher = throw NotImplementedError()

            override fun unconfined(): CoroutineDispatcher = throw NotImplementedError()

            @OptIn(ExperimentalCoroutinesApi::class)
            override fun io(): CoroutineDispatcher = UnconfinedTestDispatcher()
        }

    data class Student(
        val name: String,
        val age: UInt,
        val university: String,
        val program: String,
    ) : Serializable

    "Test data is intact after serialization and deserialization" {
        val persistentCache = PersistentCacheImpl(
            dispatchers = mockCoroutineDispatchers(),
            source = mockPersistentCacheSource(),
        )
        val key = PersistentCacheKey.from(
            name = "12345!@#$%_hello_WORLD",
            valueClass = Student::class.java,
        )
        val sourceValue = Student(
            name = "Igor Emelyanov",
            age = 22u,
            university = "Skolkek",
            program = "MSc",
        )

        persistentCache.save(key, sourceValue).getOrThrow()
        val newValue = persistentCache.restore<Student>(key).getOrThrow()

        sourceValue shouldBeEqual newValue
    }

    "Test single value accessor" {
        val persistentCache = PersistentCacheImpl(
            dispatchers = mockCoroutineDispatchers(),
            source = mockPersistentCacheSource(),
        )
        val sourceValue = Student(
            name = "Igor Emelyanov",
            age = 22u,
            university = "Skolkek",
            program = "MSc",
        )

        val owner = object { val accessor by persistentCache.of<Student>() }
        owner.accessor.put(sourceValue).getOrThrow()
        val newValue = owner.accessor.get().getOrThrow()

        sourceValue shouldBeEqual newValue
    }

    "Test list of values accessor" {
        val persistentCache = PersistentCacheImpl(
            dispatchers = mockCoroutineDispatchers(),
            source = mockPersistentCacheSource(),
        )
        val sourceValue1 = Student(
            name = "Igor Emelyanov",
            age = 22u,
            university = "Skolkek",
            program = "MSc",
        )
        val sourceValue2 = Student(
            name = "Vladislav Lapin",
            age = 21u,
            university = "Bomonka",
            program = "BSc",
        )
        val valueList = listOf(sourceValue1, sourceValue2)

        val owner = object { val accessor by persistentCache.ofList<Student>() }
        owner.accessor.put(valueList).getOrThrow()
        val newList = owner.accessor.get().getOrThrow()

        valueList shouldContainExactly newList
    }

    "Corrupted cache entry is deleted during restore" {
        val source = InMemoryPersistentCacheSource()
        val persistentCache = PersistentCacheImpl(
            dispatchers = mockCoroutineDispatchers(),
            source = source,
        )
        val key = PersistentCacheKey.from(
            name = "corrupted_student",
            valueClass = Student::class.java,
        )
        source.putRaw(key, byteArrayOf(1, 2, 3, 4, 5))

        val result = persistentCache.restore<Student>(key)

        result.isFailure.shouldBeTrue()
        source.contains(key).shouldBeFalse()
    }

    "Disallowed serialized class is rejected and deleted" {
        val source = InMemoryPersistentCacheSource()
        val persistentCache = PersistentCacheImpl(
            dispatchers = mockCoroutineDispatchers(),
            source = source,
        )
        val key = PersistentCacheKey.from(
            name = "malicious_entry",
            valueClass = Student::class.java,
        )
        val maliciousBytes = ByteArrayOutputStream().use { baos ->
            ObjectOutputStream(baos).use { oos ->
                oos.writeObject(File("evil.txt"))
            }
            baos.toByteArray()
        }
        source.putRaw(key, maliciousBytes)

        val result = persistentCache.restore<Student>(key)

        result.isFailure.shouldBeTrue()
        result.exceptionOrNull().shouldBeInstanceOf<InvalidClassException>()
        source.contains(key).shouldBeFalse()
    }

    "Observe emits stored value and ignores updates for other keys" {
        @OptIn(ExperimentalCoroutinesApi::class)
        runTest {
            val testIoDispatcher = UnconfinedTestDispatcher(testScheduler)
            val testDispatchers = object : CoroutineDispatchers {
                override fun default(): CoroutineDispatcher = testIoDispatcher
                override fun main(): CoroutineDispatcher = testIoDispatcher
                override fun unconfined(): CoroutineDispatcher = testIoDispatcher
                override fun io(): CoroutineDispatcher = testIoDispatcher
            }
            val persistentCache = PersistentCacheImpl(
                dispatchers = testDispatchers,
                source = mockPersistentCacheSource(),
            )
            val keyA = PersistentCacheKey.from(
                name = "student_a",
                valueClass = Student::class.java,
            )
            val keyB = PersistentCacheKey.from(
                name = "student_b",
                valueClass = Student::class.java,
            )
            val studentA1 = Student(
                name = "Alice",
                age = 20u,
                university = "MPEI",
                program = "CS",
            )
            val studentA2 = studentA1.copy(age = 21u)
            val studentB = Student(
                name = "Bob",
                age = 22u,
                university = "MPEI",
                program = "EE",
            )
            persistentCache.save(keyA, studentA1).getOrThrow()

            val collected = mutableListOf<Student>()
            val collectorJob = launch(testIoDispatcher) {
                persistentCache.observe<Student>(keyA)
                    .take(2)
                    .toList()
                    .mapTo(collected) { it.value }
            }

            persistentCache.save(keyB, studentB).getOrThrow()
            persistentCache.save(keyA, studentA2).getOrThrow()
            collectorJob.join()

            collected shouldContainExactly listOf(studentA1, studentA2)
        }
    }

    "Atomic file write replaces existing content without leaving temp files" {
        val tempDir = Files.createTempDirectory("persistent_cache_test").toFile()
        try {
            val source = PersistentCacheSourceImpl(PersistentCacheDir(tempDir))
            val persistentCache = PersistentCacheImpl(
                dispatchers = mockCoroutineDispatchers(),
                source = source,
            )
            val key = PersistentCacheKey.from(
                name = "atomic_student",
                valueClass = Student::class.java,
            )
            val firstValue = Student(
                name = "First",
                age = 19u,
                university = "MPEI",
                program = "BSc",
            )
            val secondValue = Student(
                name = "Second",
                age = 23u,
                university = "MPEI",
                program = "MSc",
            )

            persistentCache.save(key, firstValue).getOrThrow()
            persistentCache.save(key, secondValue).getOrThrow()

            persistentCache.restore<Student>(key).getOrThrow() shouldBeEqual secondValue
            val leftoverTempFiles = tempDir.listFiles().orEmpty().filter { it.name.endsWith(".tmp") }
            leftoverTempFiles.isEmpty().shouldBeTrue()
        } finally {
            tempDir.deleteRecursively()
        }
    }
})
