package app.wallet.core.ui.format

object WalletFormatters {

    /**
     * Formats an address with middle ellipsis when [compact] is true,
     * preserving prefix and suffix characters for visual verification.
     */
    fun formatAddress(
        address: String,
        compact: Boolean,
        prefixChars: Int = 6,
        suffixChars: Int = 6,
    ): String {
        val trimmed = address.trim()
        if (!compact || trimmed.length <= prefixChars + suffixChars + 1) {
            return trimmed
        }
        return "${trimmed.take(prefixChars)}\u2026${trimmed.takeLast(suffixChars)}"
    }

    /**
     * Formats a pre-formatted decimal amount string with its asset symbol.
     */
    fun formatAmountWithSymbol(
        formattedAmount: String,
        symbol: String,
    ): String {
        val amt = formattedAmount.trim()
        val sym = symbol.trim()
        return if (sym.isEmpty()) amt else "$amt $sym"
    }
}
