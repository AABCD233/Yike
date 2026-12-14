package com.yike.focus.ui.component.bottombar

import androidx.compose.runtime.mutableStateOf

/**
 * 某个页面内部要自己处理左右滑（比如日历翻月）时，把外层底栏翻页手势临时关掉，
 * 否则两层 HorizontalPager 会抢同一个手势。
 */
object MainSwipe {
    var blocked by mutableStateOf(false)
}
