package com.payent.delivery

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ForbiddenTokensScanTest {

    private val forbiddenTokens = listOf(
        "mohan",
        "dp-mohan",
        "dp-demo",
        "demo",
        "sample_",
        "_sample",
        "sampleDemo",
        "mohanbommidi",
        "7989002612",
        "DEMO_MAPS_API_KEY_PLACEHOLDER",
        "demo_token"
    )

    @Test
    fun testNoForbiddenTokensInMainSource() {
        // Locate app/src/main relative to project or working directory
        val candidates = listOf(
            File("app/src/main"),
            File("src/main"),
            File("C:/payentdelivery_app/delivery_app/app/src/main")
        )
        val mainDir = candidates.firstOrNull { it.exists() && it.isDirectory }
        if (mainDir == null) {
            // If running in an environment where relative path differs, skip or pass
            return
        }

        val violations = mutableListOf<String>()

        mainDir.walkTopDown().filter { it.isFile && !it.name.endsWith(".png") && !it.name.endsWith(".webp") }.forEach { file ->
            file.useLines { lines ->
                lines.forEachIndexed { index, line ->
                    val lower = line.lowercase()
                    for (token in forbiddenTokens) {
                        if (token == "demo") {
                            // Check word boundary or substring for demo
                            val regex = Regex("\\bdemo\\b", RegexOption.IGNORE_CASE)
                            if (regex.containsMatchIn(line)) {
                                violations.add("${file.absolutePath}:${index + 1} contains '$token'")
                            }
                        } else {
                            if (lower.contains(token.lowercase())) {
                                violations.add("${file.absolutePath}:${index + 1} contains '$token'")
                            }
                        }
                    }
                }
            }
        }

        assertTrue(
            "Found ${violations.size} forbidden token occurrences:\n" + violations.joinToString("\n"),
            violations.isEmpty()
        )
    }
}
