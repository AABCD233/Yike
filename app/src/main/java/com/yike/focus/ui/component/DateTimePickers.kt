package com.yike.focus.ui.component

import android.content.Context
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 调起系统时钟选择，选中后回调 HH:mm */
fun showSystemTimePicker(
    context: Context,
    hour: Int,
    minute: Int,
    onPick: (hour: Int, minute: Int) -> Unit,
) {
    android.app.TimePickerDialog(context, { _, h, m -> onPick(h, m) }, hour, minute, true).show()
}

/** 统一的日期选择弹窗：选完回调 yyyy-MM-dd */
@Composable
fun YikeDatePickerDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val state = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,   // 没选日期就别让点确定（以前点了会直接关掉，像没生效）
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onPick(
                            Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault()).toLocalDate().toString()
                        )
                    }
                    onDismiss()
                },
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    ) {
        DatePicker(state = state)
    }
}

/** 给 DatePicker 用的毫秒，默认今天 */
fun todayMillis(): Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
