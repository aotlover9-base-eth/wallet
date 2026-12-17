package app.wallet.domain.onboarding

/**
 * Official BIP-39 English wordlist (2048 words) loaded from classpath resource `/bip39/english.txt`.
 */
object Bip39Wordlist {

    val words: List<String> by lazy {
        val stream = Bip39Wordlist::class.java.getResourceAsStream("/bip39/english.txt")
            ?: error("Missing /bip39/english.txt resource")
        stream.bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() }.toList()
        }
    }

    private val wordToIndex: Map<String, Int> by lazy {
        words.withIndex().associate { (index, word) -> word to index }
    }

    fun isValidWord(word: String): Boolean =
        wordToIndex.containsKey(word.trim().lowercase())

    fun indexOf(word: String): Int =
        wordToIndex[word.trim().lowercase()] ?: -1

    fun suggestPrefix(prefix: String, limit: Int = 6): List<String> {
        val clean = prefix.trim().lowercase()
        if (clean.isEmpty() || limit <= 0) return emptyList()
        return words.asSequence()
            .filter { it.startsWith(clean) }
            .take(limit)
            .toList()
    }
}
