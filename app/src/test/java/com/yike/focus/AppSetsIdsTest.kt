package com.yike.focus

import com.yike.focus.data.AppSet
import com.yike.focus.data.dedupeAppSetIds
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSetsIdsTest {

    @Test
    fun `重复 id 被改成唯一值`() {
        val sets = listOf(
            AppSet(1, "专注屏蔽"),
            AppSet(1, "专注白名单"),
            AppSet(2, "第三个"),
        )
        val ids = dedupeAppSetIds(sets).map { it.id }
        assertEquals(3, ids.size)
        assertEquals(3, ids.toSet().size)
        assertEquals(listOf("专注屏蔽", "专注白名单", "第三个"), dedupeAppSetIds(sets).map { it.name })
    }

    @Test
    fun `id 为 0 的条目也会分到正数 id`() {
        val ids = dedupeAppSetIds(listOf(AppSet(0, "a"), AppSet(0, "b"))).map { it.id }
        assertEquals(2, ids.size)
        assertEquals(2, ids.toSet().size)
        assertEquals(true, ids.all { it > 0 })
    }

    @Test
    fun `本来就唯一时保持顺序和 id 不变`() {
        val sets = listOf(AppSet(3, "a"), AppSet(1, "b"))
        val out = dedupeAppSetIds(sets)
        assertEquals(listOf(3L, 1L), out.map { it.id })
    }
}
