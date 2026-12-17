package app.wallet.domain.onboarding

/**
 * In-memory holder for a recovery phrase using mutable [CharArray] buffers.
 * Intentionally NOT a data class so generated `toString()` never leaks words.
 */
class SecretPhrase(words: List<String>) {

    private val buffers: Array<CharArray> = words.map { it.toCharArray() }.toTypedArray()

    @Volatile
    private var wiped: Boolean = false

    val wordCount: Int
        get() = if (wiped) 0 else buffers.size

    fun wordAt(index: Int): String {
        check(!wiped) { "SecretPhrase has been wiped." }
        return String(buffers[index])
    }

    fun matchesWord(index: Int, candidate: String): Boolean {
        if (wiped || index !in buffers.indices) return false
        val target = buffers[index]
        val normalized = candidate.trim().lowercase()
        if (target.size != normalized.length) return false
        var diff = 0
        for (i in target.indices) {
            diff = diff or (target[i].code xor normalized[i].code)
        }
        return diff == 0
    }

    fun wipe() {
        wiped = true
        for (buf in buffers) {
            buf.fill('\u0000')
        }
    }

    override fun toString(): String = "[REDACTED_SECRET_PHRASE]"
}
