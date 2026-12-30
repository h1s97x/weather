package com.zenkit.weather.i18n

import com.zenkit.weather.R
import com.zenkit.weather.domain.text.WeatherTextKey
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 领域层文案键与字符串资源的对应关系校验：
 * 枚举名必须等于资源名、[WeatherTextKey.zh] 必须等于默认（简体中文）资源、
 * 每个语种都要提供全部键且占位符与默认值一致。
 */
class WeatherTextKeyTest {

    @Test
    fun `enum name matches string resource name`() {
        val fields = R.string::class.java.fields.associate { it.name to it.getInt(null) }
        WeatherTextKey.entries.forEach { key ->
            val name = key.name.lowercase()
            assertTrue(fields.containsKey(name), "missing string resource $name for ${key.name}")
            assertEquals(fields.getValue(name), key.resId, "resId mismatch for ${key.name}")
        }
    }

    @Test
    fun `default strings match the chinese fallback text`() {
        val strings = readStrings(defaultStringsFile())
        WeatherTextKey.entries.forEach { key ->
            assertEquals(strings[key.name.lowercase()], key.zh, "zh fallback mismatch for ${key.name}")
        }
    }

    @Test
    fun `every locale provides each key with matching placeholders`() {
        val default = readStrings(defaultStringsFile())
        val localizedFiles = localizedStringsFiles()
        assertTrue(localizedFiles.isNotEmpty(), "expected localized strings.xml files")
        localizedFiles.forEach { file ->
            val strings = readStrings(file)
            WeatherTextKey.entries.forEach { key ->
                val name = key.name.lowercase()
                val value = strings[name]
                assertTrue(!value.isNullOrBlank(), "missing or blank $name in ${localeOf(file)}")
                assertEquals(
                    placeholders(default.getValue(name)),
                    placeholders(value),
                    "placeholder mismatch for $name in ${localeOf(file)}",
                )
            }
        }
    }

    private fun resDir(): File {
        val start = File(System.getProperty("user.dir") ?: ".").absoluteFile
        generateSequence(start) { it.parentFile }.forEach { dir ->
            val moduleRes = File(dir, "src/main/res")
            if (File(moduleRes, "values/strings.xml").isFile) return moduleRes
            val projectRes = File(dir, "app/src/main/res")
            if (File(projectRes, "values/strings.xml").isFile) return projectRes
        }
        error("Unable to locate app/src/main/res")
    }

    private fun localeOf(file: File): String = file.parentFile?.name ?: file.path

    private fun defaultStringsFile(): File = File(resDir(), "values/strings.xml")

    private fun localizedStringsFiles(): List<File> =
        resDir()
            .listFiles { file -> file.isDirectory && file.name.startsWith("values-") }
            .orEmpty()
            .map { File(it, "strings.xml") }
            .filter { it.isFile }
            .sortedBy { localeOf(it) }

    private fun readStrings(file: File): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.documentElement.getElementsByTagName("string")
        val strings = LinkedHashMap<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            val name = element.getAttribute("name")
            assertTrue(strings.put(name, element.textContent) == null, "duplicate key $name in ${localeOf(file)}")
        }
        return strings
    }

    private fun placeholders(value: String): List<String> =
        FORMAT_PLACEHOLDER.findAll(value).map { it.value }.sorted().toList()

    private companion object {
        val FORMAT_PLACEHOLDER = Regex("""%[0-9]+\$[a-zA-Z]|%%""")
    }
}
