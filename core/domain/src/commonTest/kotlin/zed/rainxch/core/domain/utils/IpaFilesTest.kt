package zed.rainxch.core.domain.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IpaFilesTest {
    @Test
    fun ipa_file_names_are_detected_case_insensitively() {
        assertTrue(isIpaFileName("App.ipa"))
        assertTrue(isIpaFileName("App.IPA"))
        assertTrue(isIpaFileName("App.ipa "))
        assertFalse(isIpaFileName("App.apk"))
        assertFalse(isIpaFileName("App.ipa.txt"))
        assertFalse(isIpaFileName("ipa"))
    }

    @Test
    fun file_name_is_decoded_from_url() {
        assertEquals("My App.ipa", ipaFileNameFromUrl("https://example.com/dl/My%20App.ipa"))
        assertEquals("Feather.ipa", ipaFileNameFromUrl("https://github.com/a/b/releases/download/v1/Feather.ipa?raw=1"))
        assertNull(ipaFileNameFromUrl("https://example.com/download"))
    }

    @Test
    fun relative_readme_links_resolve_to_repo_raw_urls() {
        assertEquals(
            "https://github.com/owner/repo/raw/main/dist/App.ipa",
            resolveIpaDownloadUrl("./dist/App.ipa", "owner", "repo", "main"),
        )
        assertEquals(
            "https://github.com/owner/repo/raw/main/App.ipa",
            resolveIpaDownloadUrl("/App.ipa", "owner", "repo", "main"),
        )
        assertEquals(
            "https://github.com/owner/repo/raw/dev/My%20App.ipa",
            resolveIpaDownloadUrl("My%20App.ipa", "owner", "repo", "dev"),
        )
        assertNull(resolveIpaDownloadUrl("../App.ipa", "owner", "repo", "main"))
        assertNull(resolveIpaDownloadUrl("docs/readme.md", "owner", "repo", "main"))
    }

    @Test
    fun absolute_links_must_point_at_ipa_files() {
        assertEquals(
            "https://example.com/dl/app.ipa?sig=1",
            resolveIpaDownloadUrl("https://example.com/dl/app.ipa?sig=1", "owner", "repo", "main"),
        )
        assertEquals(
            "https://github.com/owner/repo/raw/main/dist/app.ipa",
            resolveIpaDownloadUrl("https://github.com/owner/repo/blob/main/dist/app.ipa", "owner", "repo", "main"),
        )
        assertNull(resolveIpaDownloadUrl("https://example.com/landing", "owner", "repo", "main"))
        assertNull(resolveIpaDownloadUrl("#app.ipa", "owner", "repo", "main"))
        assertNull(resolveIpaDownloadUrl("mailto:dev@example.com", "owner", "repo", "main"))
    }

    @Test
    fun markdown_links_are_extracted_and_deduplicated() {
        val markdown =
            """
            # Demo
            [Download IPA](./dist/Demo.ipa)
            <a href="files/Demo-Lite.ipa">lite</a>
            ![icon](icon.png)
            Direct: https://example.com/demo.ipa.
            Mirror: https://example.com/dl/Mirror%20App.ipa
            Same again: [dup](./dist/Demo.ipa)
            [site](https://example.com)
            """.trimIndent()

        val links = extractIpaLinksFromMarkdown(markdown, "owner", "repo", "main")

        assertEquals(
            listOf(
                "https://github.com/owner/repo/raw/main/dist/Demo.ipa",
                "https://github.com/owner/repo/raw/main/files/Demo-Lite.ipa",
                "https://example.com/demo.ipa",
                "https://example.com/dl/Mirror%20App.ipa",
            ),
            links,
        )
    }
}