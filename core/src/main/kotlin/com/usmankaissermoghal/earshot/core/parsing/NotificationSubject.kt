package com.usmankaissermoghal.earshot.core.parsing

/**
 * The text a notification rule is matched against (spec 4.4).
 *
 * The result is not normalised; the engine runs [InputNormaliser] over it before matching.
 */
object NotificationSubject {
    private const val SENTENCE_TAIL = ". "

    /**
     * `body` is [bigText] when both [bigText] and [text] are present and [text], minus one trailing
     * ". ", is contained in [bigText]; otherwise it is [text]. The subject is [title], the body and
     * [subText], each trimmed, with empties and exact repeats dropped, joined by a line feed.
     *
     * The containment test is what stops an unrelated expanded text from replacing the collapsed
     * one. Patterns for notifications therefore never anchor with `^`: the subject starts with the
     * title, which not every notification has.
     *
     * "Present" means not null and not blank. A blank [text] selects itself, so an expanded
     * [bigText] with no collapsed text is dropped, as the spec's rule reads.
     */
    fun compose(title: String?, text: String?, bigText: String?, subText: String?): String {
        val body = chooseBody(text, bigText)
        val parts = LinkedHashSet<String>()
        for (part in listOf(title, body, subText)) {
            val trimmed = part?.trim()
            if (!trimmed.isNullOrEmpty()) parts += trimmed
        }
        return parts.joinToString("\n")
    }

    private fun chooseBody(text: String?, bigText: String?): String? {
        if (text.isNullOrBlank() || bigText.isNullOrBlank()) return text
        val collapsed = text.removeSuffix(SENTENCE_TAIL)
        // An empty remainder is contained in everything, so a text of just ". " must not pick bigText.
        return if (collapsed.isNotBlank() && bigText.contains(collapsed)) bigText else text
    }
}
