package com.zenkit.weather.i18n

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringResourcesLocalizationTest {

    @Test
    fun `all locales define the same keys as default strings`() {
        val default = readStrings(defaultStringsFile())
        val localizedFiles = localizedStringsFiles()
        assertTrue(localizedFiles.isNotEmpty(), "expected localized strings.xml files")
        localizedFiles.forEach { file ->
            val strings = readStrings(file)
            assertEquals(default.keys, strings.keys, "key mismatch in ${localeOf(file)}")
            strings.forEach { (key, value) ->
                assertTrue(value.isNotBlank(), "blank value for $key in ${localeOf(file)}")
            }
        }
    }

    @Test
    fun `all locales preserve format placeholders from default strings`() {
        val default = readStrings(defaultStringsFile())
        localizedStringsFiles().forEach { file ->
            val strings = readStrings(file)
            strings.forEach { (key, value) ->
                assertEquals(
                    placeholders(default.getValue(key)),
                    placeholders(value),
                    "placeholder mismatch for $key in ${localeOf(file)}",
                )
            }
        }
    }

    @Test
    fun `app name is translated for every locale and listed in locale config`() {
        val defaultName = readStrings(defaultStringsFile()).getValue("app_name")
        val localizedFiles = localizedStringsFiles()
        localizedFiles.forEach { file ->
            val strings = readStrings(file)
            assertTrue(
                strings.getValue("app_name") != defaultName,
                "app_name is not translated in ${localeOf(file)}",
            )
        }
        val configuredLocales = readLocalesConfig()
        localizedFiles.forEach { file ->
            val qualifier = localeOf(file).removePrefix("values-")
            val tag = qualifier.replace("-r", "-")
            assertTrue(tag in configuredLocales, "locale $tag missing from locales_config.xml")
        }
        assertTrue("zh-CN" in configuredLocales, "default locale zh-CN missing from locales_config.xml")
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

    private fun readLocalesConfig(): Set<String> {
        val file = File(resDir(), "xml/locales_config.xml")
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.documentElement.getElementsByTagName("locale")
        val locales = LinkedHashSet<String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            locales += element.getAttribute("android:name")
        }
        return locales
    }

    private fun placeholders(value: String): List<String> =
        FORMAT_PLACEHOLDER.findAll(value).map { it.value }.sorted().toList()

    private companion object {
        val FORMAT_PLACEHOLDER = Regex("""%[0-9]+\$[a-zA-Z]|%%""")
    }
}
