package com.yike.focus.ui.screen.appsets

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.yike.focus.data.AppSet

/** 页面间传递的编辑草稿（应用集编辑 → 选择应用），用 Compose 状态保证返回后刷新 */
object AppSetDraft {
    var id by mutableStateOf(0L)
    var name by mutableStateOf("")
    var packages by mutableStateOf<Set<String>>(emptySet())
    var purpose by mutableStateOf(0)

    fun load(set: AppSet) {
        id = set.id
        name = set.name
        packages = set.packages
        purpose = set.purpose
    }

    fun reset() {
        id = 0L
        name = ""
        packages = emptySet()
        purpose = 0
    }
}
