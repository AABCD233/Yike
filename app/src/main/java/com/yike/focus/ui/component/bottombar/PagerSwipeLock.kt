package com.yike.focus.ui.component.bottombar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 页面里有需要横向拖动的控件（比如四象限里拖卡片）时，临时把底栏翻页手势关掉，
 * 否则横着拖卡片会先被 pager 抢去当成翻页。
 */
object PagerSwipeLock {
    var blocked by mutableStateOf(false)
}
