package io.github.perruzz.stacco

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Google Play forbids links to pages that lead to a payment outside of it, and wants the privacy policy inside the app. */
class LinksTest {

    private val policy = File("../docs/privacy.md").readText()

    @Test
    fun `only the GitHub build opens the front page of the project, which asks for a coffee`() {
        assertEquals(if (BuildConfig.DONATIONS) Links.GITHUB else "https://github.com/Perruzz/Stacco/tree/main/app", Links.SOURCE)
    }

    @Test
    fun `the privacy policy opens in the language of the app and asks for nothing`() {
        assertEquals("https://github.com/Perruzz/Stacco/blob/main/docs/privacy.md", Links.privacy("it"))
        for (language in listOf("en", "pt")) assertTrue(language, Links.privacy(language).endsWith("privacy.md#stacco--privacy-policy"))
        assertTrue("the heading the link jumps to", "\n# Stacco – Privacy policy\n" in policy)
        assertFalse(policy.contains("coffee", ignoreCase = true))
    }
}
