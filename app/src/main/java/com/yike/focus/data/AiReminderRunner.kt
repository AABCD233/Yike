package com.yike.focus.data

import android.content.Context
import com.yike.focus.ui.util.Notify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 到点执行「AI 定时提醒」：把 prompt 发给 AI，用它写的字发通知 */
object AiReminderRunner {

    /** 到点就把提醒发出去；没配置 AI 服务就什么都不做 */
    suspend fun checkAndFire(context: Context): Int = withContext(Dispatchers.IO) {
        if (!AiSettings.configured()) return@withContext 0
        val due = AiReminders.dueNow()
        if (due.isEmpty()) return@withContext 0
        for (item in due) {
            val text = runCatching {
                AiClient.chat(
                    messages = listOf(AiClient.ChatMessage("user", item.prompt)),
                    systemPrompt = SYSTEM,
                )
            }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
            val body = text ?: "（这次没连上 AI，先按原提示提醒你：${item.prompt.take(60)}）"
            // 也记进对话历史（当前会话），在 AI 页能翻到
            runCatching {
                val sess = AiChat.activeOrNew()
                val msg = AiChat.Msg("assistant", "⏰ 提醒「${item.name}」\n$body")
                AiChat.saveMessages(sess.id, sess.messages + msg)
            }
            Notify.aiReminder(context, item.name, body)
        }
        AiReminders.pruneFired()
        due.size
    }

    private const val SYSTEM =
        "你是一条手机提醒通知的文案助手。直接给出通知正文：一句到三句话，简洁、口语、有行动感；" +
            "不要用 Markdown、不要加引号、不要复述这条要求本身。"
}
