package com.yike.focus

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager

/**
 * 真实 SQLite 迁移测试：
 * 1. 从 TodoDb.kt 抽出 CREATE TABLE 与 ALTER 语句（保证测的就是线上用的 SQL）
 * 2. 用 sqlite-jdbc 真跑一遍「v10 旧库 → 升级」
 * 3. 用 insertTodo 实际写入的列做一次 INSERT，验证列都存在
 */
class DbMigrationRealSqliteTest {

    private fun source(): String {
        val candidates = listOf(
            File("src/main/java/com/yike/focus/data/TodoDb.kt"),
            File("app/src/main/java/com/yike/focus/data/TodoDb.kt"),
        )
        return (candidates.firstOrNull { it.exists() } ?: error("找不到 TodoDb.kt")).readText()
    }

    private fun createTodoSql(text: String): String {
        val start = text.indexOf("CREATE TABLE todo(")
        assertTrue("找不到建表语句", start >= 0)
        val end = text.indexOf("\"\"\".trimIndent()", start)
        return text.substring(start, end).replace("\"", "")
    }

    private fun alterTodoStatements(text: String): List<String> =
        Regex("""ALTER TABLE todo ADD COLUMN (.+?)\"\s*\)""")
            .findAll(text)
            .map { "ALTER TABLE todo ADD COLUMN " + it.groupValues[1].replace("\\\"", "\"") }
            .toList()

    private fun insertedColumns(text: String): List<String> {
        val start = text.indexOf("fun insertTodo(")
        val end = text.indexOf("return db.insert", start)
        return Regex("""put\("(\w+)"""")
            .findAll(text.substring(start, end))
            .map { it.groupValues[1] }
            .toList()
    }

    private fun insertSql(columns: List<String>): String {
        val placeholders = columns.joinToString(",") { "?" }
        return "INSERT INTO todo(${columns.joinToString(",")}) VALUES($placeholders)"
    }

    private fun bindValues(columns: List<String>): List<Any> = columns.map { col ->
        when (col) {
            "title" -> "迁移测试"
            "kind" -> "NORMAL"
            "timer_mode" -> "COUNTDOWN"
            "repeat_type" -> "NONE"
            "repeat_days" -> ""
            "repeat_end" -> "NEVER"
            "note" -> ""
            else -> 0
        }
    }

    private fun assertInsertWorks(conn: java.sql.Connection, text: String) {
        val cols = insertedColumns(text)
        conn.prepareStatement(insertSql(cols)).use { st ->
            bindValues(cols).forEachIndexed { i, v -> st.setObject(i + 1, v) }
            st.executeUpdate()
        }
        conn.createStatement().use { st ->
            st.executeQuery("SELECT COUNT(*) FROM todo").use { rs ->
                rs.next(); assertTrue(rs.getInt(1) >= 1)
            }
        }
    }

    @Test
    fun upgradeFromV10AddsAllColumnsThenInsertWorks() {
        val text = source()
        Class.forName("org.sqlite.JDBC")
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                // 旧版最小表结构（v10 之前没有 repeat_* / quadrant / bg_path 等）
                st.executeUpdate(
                    "CREATE TABLE todo(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL," +
                        " kind TEXT NOT NULL DEFAULT 'NORMAL', timer_mode TEXT NOT NULL DEFAULT 'COUNTDOWN'," +
                        " duration_min INTEGER NOT NULL DEFAULT 25, sort_order INTEGER NOT NULL DEFAULT 0," +
                        " created_at INTEGER NOT NULL DEFAULT 0)"
                )
                alterTodoStatements(text).forEach { sql ->
                    // 迁移代码里是 runCatching 逐条执行，重复列会失败；这里同样允许重复
                    runCatching { st.executeUpdate(sql) }
                }
            }
            assertInsertWorks(conn, text)
        }
    }

    @Test
    fun freshCreateTableThenInsertWorks() {
        val text = source()
        Class.forName("org.sqlite.JDBC")
        DriverManager.getConnection("jdbc:sqlite::memory:").use { conn ->
            conn.createStatement().use { st ->
                st.executeUpdate(createTodoSql(text))
                alterTodoStatements(text).forEach { sql -> runCatching { st.executeUpdate(sql) } }
            }
            assertInsertWorks(conn, text)
        }
    }
}
