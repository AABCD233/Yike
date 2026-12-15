package com.yike.focus

import com.yike.focus.data.AiSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSettingsTest {

    @Test
    fun `只写域名自动补 v1`() {
        assertEquals("https://api.deepseek.com/v1", AiSettings.normalizeBaseUrl("https://api.deepseek.com"))
        assertEquals("https://api.deepseek.com/v1", AiSettings.normalizeBaseUrl("https://api.deepseek.com/"))
    }

    @Test
    fun `没写协议头自动补 https`() {
        assertEquals("https://api.openai.com/v1", AiSettings.normalizeBaseUrl("api.openai.com"))
    }

    @Test
    fun `已经写了路径就原样保留`() {
        assertEquals("https://api.deepseek.com/v1", AiSettings.normalizeBaseUrl("https://api.deepseek.com/v1"))
        assertEquals("https://api.anthropic.com/v1", AiSettings.normalizeBaseUrl("https://api.anthropic.com/v1"))
        assertEquals(
            "https://dashscope.aliyuncs.com/compatible-mode/v1",
            AiSettings.normalizeBaseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1"),
        )
    }

    @Test
    fun `会去掉多余的空格和结尾斜杠`() {
        assertEquals("https://api.deepseek.com/v1", AiSettings.normalizeBaseUrl("  https://api.deepseek.com/v1/  "))
    }

    @Test
    fun `默认提示词不为空且包含 todo 语法说明`() {
        assertTrue(AiSettings.defaultSystemPrompt.contains("todo.txt"))
        assertTrue(AiSettings.defaultSystemPrompt.contains("mode:COUNTDOWN"))
    }
}
