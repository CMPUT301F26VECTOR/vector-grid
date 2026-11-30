package com.example.project_halfway

/**
 * Checks the entrant's profile details before they are saved.
 *
 * What it checks:
 * - The name is not empty.
 * - The email looks like something@something.something with one @, if it is filled in.
 * - The phone number has 10 digits, if it is filled in.
 *
 * Email and phone are optional because a new device sign-in starts with them blank.
 * ProfileEditForm calls checkInfo when Save is pressed.
 *
 * Used for US 01.07.03 (update name, email and phone number).
 *
 * Outstanding issues: none known.
 *
 * **AI assistance (Parneet Kaur):** part of this code was written with Claude; Parneet tested it and checked that it works.
 *
 * Anthropic. (2026). *Claude* (Claude Opus 5.5) [Large language model]. https://claude.ai
 */

object ProfileValidator {

    /**
     * Checks the name, email and phone number, in that order.
     *
     * @param name the entrant's name
     * @param email the entrant's email, can be blank
     * @param phone the entrant's phone number, can be blank
     * @return null if everything is ok, or a message saying what's wrong
     */
    fun checkInfo(name: String, email: String, phone: String): String? {
        if (name.isBlank()) {
            return "Name can't be empty"
        }
        if (email.isNotBlank() && !isValidEmail(email.trim())) {
            return "Please enter a valid email"
        }
        if (phone.isNotBlank() && !isValidPhone(phone)) {
            return "Phone number should be 10 digits"
        }
        return null
    }

   /**
     * Checks that an email looks right.
     *
     * It needs exactly one @ with something before it, and a dot with something
     * on both sides after it, with no spaces. For example a@b.com works but a@b
     * and a@@b.ca don't. The parts between dots can't be empty, so a@b..ca and
     * a@.b.ca don't work either.
     *
     * @param email the email to check
     * @return true if it looks like an email
     */
    fun isValidEmail(email: String): Boolean {
        if (email.any { it.isWhitespace() }) {
            return false
        }
        val parts = email.split("@")
        if (parts.size != 2 || parts[0].isEmpty()) {
            return false
        }
        val domainParts = parts[1].split(".")
        return domainParts.size >= 2 && domainParts.none { it.isEmpty() }
    }

     /**
     * Checks that a phone number has exactly 10 digits.
     *
     * Spaces, dashes and brackets are allowed, so 780-555-1234 and
     * (780) 555 1234 both work. Any other character makes it invalid.
     *
     * @param phone the phone number to check
     * @return true if it is a 10 digit phone number
     */
    fun isValidPhone(phone: String): Boolean {
        var digits = ""
        for (c in phone) {
            if (c.isDigit()) {
                digits += c
            } else if (c != ' ' && c != '-' && c != '(' && c != ')') {
                return false
            }
        }
        return digits.length == 10
    }
}
