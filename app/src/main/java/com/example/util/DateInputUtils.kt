package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Pure utility for automatic DD/MM/AAAA date formatting while typing numeric digits.
 */
object DateInputUtils {

    fun extractDateDigits(input: String): String {
        return input.filter { it.isDigit() }.take(8)
    }

    fun formatDigitsToDate(input: String): String {
        val digits = extractDateDigits(input)
        return buildString {
            for (i in digits.indices) {
                append(digits[i])
                if ((i == 1 || i == 3) && digits.length > i + 1) {
                    append('/')
                }
            }
        }
    }

    fun mapOriginalToTransformed(digitsLength: Int, offset: Int): Int {
        val len = digitsLength.coerceIn(0, 8)
        val clamped = offset.coerceIn(0, len)
        val transformedLen = when {
            len <= 2 -> len
            len <= 4 -> len + 1
            else -> len + 2
        }
        val mapped = when {
            clamped <= 1 -> clamped
            clamped == 2 -> if (len > 2) 3 else 2
            clamped == 3 -> 4
            clamped == 4 -> if (len > 4) 6 else 5
            else -> clamped + 2
        }
        return mapped.coerceIn(0, transformedLen)
    }

    fun mapTransformedToOriginal(digitsLength: Int, offset: Int): Int {
        val len = digitsLength.coerceIn(0, 8)
        val transformedLen = when {
            len <= 2 -> len
            len <= 4 -> len + 1
            else -> len + 2
        }
        val clamped = offset.coerceIn(0, transformedLen)
        val mapped = when {
            clamped <= 2 -> clamped
            clamped <= 5 -> clamped - 1
            else -> clamped - 2
        }
        return mapped.coerceIn(0, len)
    }
}

class DateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = DateInputUtils.extractDateDigits(text.text)
        val formatted = DateInputUtils.formatDigitsToDate(digits)
        val digitsLen = digits.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return DateInputUtils.mapOriginalToTransformed(digitsLen, offset)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return DateInputUtils.mapTransformedToOriginal(digitsLen, offset)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
