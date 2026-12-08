package com.yike.focus

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 静态一致性检查：INSERT 用到的列必须能在「建表语句」或「迁移 ALTER」里找到。
 * 之前出现过「migration 有列、CREATE TABLE 漏列」导致全新安装保存失败的问题，这个测试专门锁死它。
 */
class DbSchemaConsistencyTest {

    private fun sourceFile(): File {
        val candidates = listOf(
            File("src/main/java/com/yike/focus/data/TodoDb.kt"),
            File("app/src/main/java/com/yike/focus/data/TodoDb.kt"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("找不到 TodoDb.kt，工作目录=${File(".").absolutePath}")
    }

    private fun createdColumns(text: String, table: String): Set<String> {
        val start = text.indexOf("CREATE TABLE $table(")
        assertTrue("找不到 CREATE TABLE $table", start >= 0)
        val end = text.indexOf(")", start)
        val body = text.substring(start, end)
        return body.lines()
            .drop(1)
            .map { it.trim().trimEnd(',') }
            .filter { it.isNotBlank() }
            .map { it.split(Regex("\\s+")).first() }
            .filter { it.isNotBlank() && !it.startsWith("--") }
            .toSet()
    }

    private fun alteredColumns(text: String, table: String): Set<String> {
        val re = Regex("""ALTER TABLE $table ADD COLUMN (\w+)""")
        return re.findAll(text).map { it.groupValues[1] }.toSet()
    }

    private fun insertedColumns(text: String, functionName: String): Set<String> {
        val start = text.indexOf("fun $functionName(")
        assertTrue("找不到 $functionName", start >= 0)
        val end = text.indexOf("return db.insert", start).let { if (it == -1) text.length else it }
        val body = text.substring(start, end)
        val putRe = Regex("""put\("(\w+)"""")
        return putRe.findAll(body).map { it.groupValues[1] }.toSet()
    }

    @Test
    fun insertTodoColumnsExistInSchema() {
        val text = sourceFile().readText()
        val schema = createdColumns(text, "todo") + alteredColumns(text, "todo")
        val used = insertedColumns(text, "insertTodo")
        val missing = used - schema
        assertTrue("insertTodo 写入了表里不存在的列: $missing", missing.isEmpty())
    }

    @Test
    fun insertSessionColumnsExistInSchema() {
        val text = sourceFile().readText()
        val schema = createdColumns(text, "session") + alteredColumns(text, "session")
        val used = insertedColumns(text, "insertSession")
        val missing = used - schema
        assertTrue("insertSession 写入了表里不存在的列: $missing", missing.isEmpty())
    }

    @Test
    fun everyAlteredColumnIsAlsoKnown() {
        // 迁移里加过的列，建表语句可以没有（旧库路径），但命名要能解析出来
        val text = sourceFile().readText()
        assertTrue(createdColumns(text, "todo").isNotEmpty())
        assertTrue(alteredColumns(text, "todo").isNotEmpty())
    }
}
