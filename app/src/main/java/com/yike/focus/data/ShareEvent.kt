package com.yike.focus.data

import androidx.compose.runtime.mutableStateOf

/** 打卡分享卡片的显示开关，任何页面都能触发 */
object ShareEvent {
    val show = mutableStateOf(false)
}
