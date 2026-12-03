package com.yike.focus.data

/** 每张待办卡片实测的宽高比，裁剪页按这张卡自己的比例框选 */
object CardRatio {

    private val ratios = mutableMapOf<Long, Float>()

    @Synchronized
    fun remember(todoId: Long, ratio: Float) {
        if (ratio > 0.5f && ratio < 20f) ratios[todoId] = ratio
    }

    @Synchronized
    fun of(todoId: Long): Float? = ratios[todoId]
}
