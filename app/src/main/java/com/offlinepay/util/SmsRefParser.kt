package com.offlinepay.util

/**
 * Pure Kotlin utility for extracting official NPCI / Bank UPI reference IDs
 * from incoming bank debit SMS messages.
 */
object SmsRefParser {

    private val REF_PATTERNS = listOf(
        // Standard RefId / Ref Id / Ref No / UPI Ref / UTR / RRN formats
        Regex("""(?i)(?:RefId|Ref\s*Id|Ref\s*No|UPI\s*Ref(?:\s*no)?|UTR|RRN|Txn\s*ID)[:\s./-]+([0-9A-Za-z]{8,22})"""),
        // Common bank format: UPI/DR/185848014510/... or UPI*185848014510*...
        Regex("""(?i)UPI(?:/DR/|:|\*|\s+)([0-9]{10,18})"""),
        // Bank transfer remark format: Transfer to ... Ref: 185848014510
        Regex("""(?i)(?:Transfer\s+to|Debited\s+for).*?(?:Ref|UPI|UTR)[:\s./-]+([0-9A-Za-z]{8,22})""")
    )

    /**
     * Extracts the real UPI transaction reference ID from an SMS body string.
     * Returns null if no recognized reference pattern is found.
     */
    fun extractRefId(messageBody: String?): String? {
        if (messageBody.isNullOrBlank()) return null

        for (pattern in REF_PATTERNS) {
            val match = pattern.find(messageBody)
            if (match != null) {
                val candidate = match.groupValues[1].trim()
                if (candidate.isNotEmpty()) {
                    return candidate
                }
            }
        }
        return null
    }
}

