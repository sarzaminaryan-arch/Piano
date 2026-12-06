package com.mohamadrezalak.pianolaxpartem.core.util

private val FA_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

/** تبدیل رقم‌های لاتین داخل یک متن به رقم‌های فارسی. */
fun String.toFaDigits(): String {
    val sb = StringBuilder(length)
    for (c in this) {
        if (c in '0'..'9') sb.append(FA_DIGITS[c - '0']) else sb.append(c)
    }
    return sb.toString()
}

fun Int.toFaDigits(): String = this.toString().toFaDigits()

fun Long.toFaDigits(): String = this.toString().toFaDigits()
