package com.yike.focus.data

import android.content.Context
import com.yike.focus.ui.util.Notify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** 到点执行「AI 定时提醒」：把 prompt 发给 AI，用它写的字发通知 */
object AiReminderRunner {

    /** 到点就把提醒发出去；没配置 AI 服务就什么都不做 */
    suspend fun checkAndFire(context: Context): Int = withContext(Dispatchers.IO) {
        // 清理过期标记：以前只在有提醒要发时才清，没提醒时旧 key 会一直堆着
        runCatching { AiReminders.pruneFired() }
        if (!AiSettings.configured()) return@withContext 0
        val due = AiReminders.dueNow()
        if (due.isEmpty()) return@withContext 0
        val today = LocalDate.now()
        var sent = 0
        for (item in due) {
            var ok = false
            try {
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
                ok = true
                sent++
            } finally {
                // 逐条标记：中途被打断也不会把整批都算成已发
                runCatching { AiReminders.finishFire(item.id, ok, today) }
            }
        }
        sent
    }

    private const val SYSTEM =
        "你是一条手机提醒通知的文案助手。直接给出通知正文：一句到三句话，简洁、口语、有行动感；" +
            "不要用 Markdown、不要加引号、不要复述这条要求本身。"
}
