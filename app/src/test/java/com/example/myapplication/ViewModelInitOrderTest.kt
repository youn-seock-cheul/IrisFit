package com.example.myapplication

import com.example.myapplication.data.RemoteAppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression guard preventing Kotlin class initialization-order NullPointerExceptions in ViewModels:
 * Kotlin executes property initializers and `init` blocks strictly in declaration order. Any backing
 * field or Compose `by mutableStateOf(...)` delegate declared AFTER an `init` block is still null
 * while that `init` block executes (even if accessed indirectly through a helper method/getter).
 */
class ViewModelInitOrderTest {

    private fun findProductionKotlinDir(): File {
        val candidates = listOf(
            File("src/production/kotlin"),
            File("app/src/production/kotlin")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate src/production/kotlin from working dir: ${File(".").absolutePath}")
    }

    @Test
    fun allViewModelsDeclareAllBackingPropertiesBeforeSingleInitBlock() {
        val root = findProductionKotlinDir()
        val viewModelFiles = root.walkTopDown()
            .filter { it.isFile && it.name.endsWith("ViewModel.kt") }
            .toList()

        assertTrue("Expected at least one *ViewModel.kt file", viewModelFiles.isNotEmpty())

        val classStartRegex = Regex("""^\s*(?:open\s+|abstract\s+)?class\s+(\w+ViewModel)\b""")
        val initBlockRegex = Regex("""^    init\s*\{""")
        // Matches class-body properties (4-space indent) with an initializer (`=`) or delegate (`by`)
        val backingPropRegex = Regex("""^    (?:(?:private|internal|protected|public)\s+)?(?:val|var)\s+\w+(?:\s*:\s*[^=]+)?\s*(?:=|by\s+)""")

        val violations = mutableListOf<String>()

        for (file in viewModelFiles) {
            val lines = file.readLines()
            var insideViewModelClass = false
            var viewModelName = ""
            var initCount = 0
            var firstInitLine = -1

            for ((idx, line) in lines.withIndex()) {
                val lineNo = idx + 1
                val classMatch = classStartRegex.find(line)
                if (classMatch != null) {
                    insideViewModelClass = true
                    viewModelName = classMatch.groupValues[1]
                    initCount = 0
                    firstInitLine = -1
                    continue
                }
                if (!insideViewModelClass) continue

                // Stop tracking if a top-level declaration starts after the ViewModel class closes
                if (line.startsWith("}")) {
                    insideViewModelClass = false
                    continue
                }

                if (initBlockRegex.containsMatchIn(line)) {
                    initCount++
                    if (firstInitLine < 0) firstInitLine = lineNo
                    if (initCount > 1) {
                        violations.add("${file.name}:$lineNo ($viewModelName) has multiple init blocks (first at line $firstInitLine)")
                    }
                    continue
                }

                if (firstInitLine > 0 && backingPropRegex.containsMatchIn(line)) {
                    // Exclude single-line computed getters like `val x: Int get() = ...`
                    if (!line.contains("get()")) {
                        violations.add(
                            "${file.name}:$lineNo ($viewModelName) declares a backing/delegated property AFTER init (line $firstInitLine): ${line.trim()}"
                        )
                    }
                }
            }
        }

        assertTrue(
            "ViewModel init-order safety violations found:\n${violations.joinToString("\n")}",
            violations.isEmpty()
        )
    }

    @Test
    fun remoteAppConfigDefaultsAreFailOpenAndPointToProductionPackage() {
        val defaults = RemoteAppConfig()
        assertFalse("Default maintenanceMode must be false (fail-open)", defaults.maintenanceMode)
        assertEquals(0, defaults.minVersionCode)
        assertEquals(0, defaults.recommendedVersionCode)
        assertTrue(defaults.enableLumiCloudChat)
        assertTrue(defaults.enableGlobalCheer)
        assertTrue(defaults.enableOutingMode)
        assertTrue(defaults.enableChurnSurvey)
        assertTrue(
            "Default Play Store URL must target com.irisfit.app",
            defaults.playStoreUrl.contains("id=com.irisfit.app")
        )
    }
}
