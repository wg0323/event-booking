package com.evenro.eventbooking.core.common

/** 表单校验纯函数。 */
object Validators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val DIGIT_REGEX = Regex("\\d")
    private val LETTER_REGEX = Regex("[A-Za-z]")
    private const val MIN_PASSWORD_LENGTH = 8
    const val OTP_LENGTH = 6

    fun isEmailValid(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isPasswordStrong(password: String): Boolean =
        password.length >= MIN_PASSWORD_LENGTH &&
            DIGIT_REGEX.containsMatchIn(password) &&
            LETTER_REGEX.containsMatchIn(password)

    fun doPasswordsMatch(password: String, confirmPassword: String): Boolean =
        password.isNotEmpty() && password == confirmPassword

    fun isDisplayNameValid(name: String): Boolean = name.trim().isNotEmpty()

    fun isOtpValid(code: String): Boolean = code.length == OTP_LENGTH && code.all { it.isDigit() }

    fun digitsOnly(input: String, maxLength: Int = Int.MAX_VALUE): String =
        input.filter { it.isDigit() }.take(maxLength)
}
