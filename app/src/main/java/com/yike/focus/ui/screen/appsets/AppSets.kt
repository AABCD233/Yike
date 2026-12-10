package com.yike.focus.ui.screen.appsets

import com.yike.focus.data.AppSet

/** 页面间传递的编辑草稿（应用集编辑 → 选择应用） */
object AppSetDraft {
    var id: Long = 0L
    var name: String = ""
    var packages: Set<String> = emptySet()
    var isPauseDefault: Boolean = false

    fun load(set: AppSet, pauseDefault: Boolean) {
        id = set.id
        name = set.name
        packages = set.packages
        isPauseDefault = pauseDefault
    }

    fun reset() {
        id = 0L
        name = ""
        packages = emptySet()
        isPauseDefault = false
    }
}
