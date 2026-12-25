package kekmech.ru.lib_persistent_cache.impl

import java.io.InputStream
import java.io.InvalidClassException
import java.io.ObjectInputStream
import java.io.ObjectStreamClass

/**
 * Restricted [ObjectInputStream] that only deserializes classes from explicitly allowlisted
 * packages and forbids dynamic proxy classes (mitigates CWE-502).
 */
internal class SafeObjectInputStream(
    inputStream: InputStream,
) : ObjectInputStream(inputStream) {

    override fun resolveClass(desc: ObjectStreamClass): Class<*> {
        val rawName = desc.name
        if (!isAllowedClassName(rawName)) {
            throw InvalidClassException(rawName, "Unauthorized deserialization class")
        }
        return super.resolveClass(desc)
    }

    override fun resolveProxyClass(interfaces: Array<String>): Class<*> {
        throw InvalidClassException(
            interfaces.joinToString(),
            "Dynamic proxy deserialization is not allowed",
        )
    }

    private companion object {
        val ALLOWED_PACKAGE_PREFIXES = listOf(
            "kekmech.ru.",
            "java.util.",
            "java.time.",
            "java.lang.",
            "kotlin.",
        )

        val BLOCKED_CLASS_PREFIXES = listOf(
            "java.lang.Runtime",
            "java.lang.ProcessBuilder",
            "java.lang.invoke.",
            "java.lang.reflect.",
        )

        val PRIMITIVE_ARRAY_REGEX = Regex("""^\[+[BCDFIJSZ]$""")

        fun isAllowedClassName(rawName: String): Boolean {
            if (PRIMITIVE_ARRAY_REGEX.matches(rawName)) {
                return true
            }
            val className = unwrapArrayDescriptor(rawName)
            if (BLOCKED_CLASS_PREFIXES.any { className.startsWith(it) }) {
                return false
            }
            return ALLOWED_PACKAGE_PREFIXES.any { className.startsWith(it) }
        }

        fun unwrapArrayDescriptor(rawName: String): String {
            var name = rawName
            while (name.startsWith("[")) {
                name = name.substring(1)
            }
            if (name.startsWith("L") && name.endsWith(";")) {
                name = name.substring(1, name.length - 1)
            }
            return name
        }
    }
}
