package app.wallet.domain.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Bip39WordlistTest {

    @Test
    fun wordlist_hasExactly2048UniqueWords_startingWithAbandon_endingWithZoo() {
        val words = Bip39Wordlist.words
        assertEquals(2048, words.size)
        assertEquals("abandon", words.first())
        assertEquals("zoo", words.last())
        assertEquals(2048, words.toSet().size)
    }

    @Test
    fun wordlist_validatesKnownAndUnknownWords() {
        assertTrue(Bip39Wordlist.isValidWord("abandon"))
        assertTrue(Bip39Wordlist.isValidWord("  ZOO  "))
        assertFalse(Bip39Wordlist.isValidWord("notabip39word"))
    }

    @Test
    fun wordlist_suggestsPrefixesInOrder() {
        val suggestions = Bip39Wordlist.suggestPrefix("ab", limit = 4)
        assertEquals(listOf("abandon", "ability", "able", "about"), suggestions)
    }

    @Test
    fun secretPhrase_wipesBuffersAndRedactsToString() {
        val phrase = SecretPhrase(listOf("abandon", "about"))
        assertEquals("[REDACTED_SECRET_PHRASE]", phrase.toString())
        assertTrue(phrase.matchesWord(0, "abandon"))
        assertFalse(phrase.matchesWord(0, "about"))
        phrase.wipe()
        assertEquals(0, phrase.wordCount)
        assertFalse(phrase.matchesWord(0, "abandon"))
    }
}
