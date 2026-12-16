package com.yike.focus.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 待办轮数完成时，回到主界面弹的那条提示 */
object RoundEvent {
    var celebrateTitle by mutableStateOf<String?>(null)

    /** 定目标的总时长做满时弹的提示（值为待办标题） */
    var goalReached by mutableStateOf<String?>(null)

    /** 需要主界面切到第几个 tab，处理完清空 */
    var requestPage by mutableStateOf<Int?>(null)

    /**
     * 「完成一个番茄，继续还是休息」框。
     * 统一回到主界面之后再弹，避免专注页滑出动画还没结束就盖上去。
     */
    var finish by mutableStateOf<FinishInfo?>(null)

    data class FinishInfo(
        val title: String,
        val seconds: Int,
        val breakMinutes: Int,
        val isLongBreak: Boolean,
        val isRest: Boolean = false,
    )
}
