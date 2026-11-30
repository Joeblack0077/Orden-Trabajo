package com.example.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.example.util.DateInputUtils
import com.example.util.DateVisualTransformation

@Composable
fun DateOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val rawDigits = remember(value) { DateInputUtils.extractDateDigits(value) }
    val visualTransformation = remember { DateVisualTransformation() }

    OutlinedTextField(
        value = rawDigits,
        onValueChange = { typed ->
            val formatted = DateInputUtils.formatDigitsToDate(typed)
            onValueChange(formatted)
        },
        label = { Text(label) },
        placeholder = { Text("DD/MM/AAAA") },
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
