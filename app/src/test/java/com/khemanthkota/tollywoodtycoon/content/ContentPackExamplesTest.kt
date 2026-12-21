package com.khemanthkota.tollywoodtycoon.content

import java.io.File
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

class ContentPackExamplesTest {
    @Test fun repositoryExamplesUseLiveIdentityAllowlistAndSeparateFolders() {
        val directory = requireNotNull(generateSequence(File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) { it.parentFile }
            .map { File(it, "content-packs") }.firstOrNull { File(it, "README.md").isFile }) {
            "Run repository tests with the content-packs authoring directory present."
        }
        val packs = directory.walkTopDown().filter { it.isFile && it.extension == "json" }.toList()
        assertTrue(packs.isNotEmpty())
        val ids = mutableSetOf<String>()
        val categories = mutableSetOf<String>()
        for (file in packs) {
            val category = file.relativeTo(directory).invariantSeparatorsPath.substringBefore('/')
            val parsed = ContentPackFormat.parse(file.readBytes(), ContentPackTargets.rosterIds, ContentPackTargets.artworkIds) { data, _ ->
                Base64.getDecoder().decode(data)
            }
            assertTrue("Duplicate example ID: ${parsed.id}", ids.add(parsed.id))
            categories.add(category)
            when (category) {
                "themes" -> { assertNotNull(file.name, parsed.theme); assertTrue(parsed.profiles.isEmpty()); assertTrue(parsed.artwork.isEmpty()) }
                "profiles" -> { assertNull(parsed.theme); assertTrue(parsed.profiles.isNotEmpty()); assertTrue(parsed.artwork.isEmpty()) }
                "artwork" -> { assertNull(parsed.theme); assertTrue(parsed.profiles.isEmpty()); assertTrue(parsed.artwork.isNotEmpty()) }
                else -> fail("Unexpected JSON pack folder: $category")
            }
        }
        assertTrue(categories.containsAll(listOf("themes", "profiles")))
        for (festival in listOf("christmas", "diwali", "sankranti")) {
            assertTrue("Missing festival example: $festival", File(directory, "themes/$festival").walkTopDown().any { it.isFile && it.extension == "json" })
        }
    }
}
