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
        // 函数体到下一个同级 fun 为止（以前靠 "return db.insert" 定位，todoValues 抽出来后要按函数边界切）
        val end = text.indexOf("\n    fun ", start + 10).let { if (it == -1) text.length else it }
        val body = text.substring(start, end)
        val putRe = Regex("""put\("(\w+)"""")
        return putRe.findAll(body).map { it.groupValues[1] }.toSet()
    }

    @Test
    fun freshSchemaCoversEveryInsertedColumn() {
        // 全新安装只跑 CREATE TABLE，所以 INSERT 的列必须在建表语句里
        val text = sourceFile().readText()
        val created = createdColumns(text, "todo")
        val missing = insertedColumns(text, "todoValues") - created
        assertTrue("全新安装缺列（insertTodo 用到但 CREATE TABLE 没有）: $missing", missing.isEmpty())
    }

    @Test
    fun freshSchemaCoversEveryMigratedColumn() {
        // 迁移里 ALTER 出来的列，建表语句也必须包含，否则新装用户缺列
        val text = sourceFile().readText()
        val missing = alteredColumns(text, "todo") - createdColumns(text, "todo")
        assertTrue("迁移有、建表没有的列: $missing", missing.isEmpty())
    }

    @Test
    fun sessionSchemaCoversEveryInsertedColumn() {
        val text = sourceFile().readText()
        val created = createdColumns(text, "session")
        val missing = insertedColumns(text, "insertSession") - created
        assertTrue("session 建表缺列: $missing", missing.isEmpty())
        val alteredMissing = alteredColumns(text, "session") - created
        assertTrue("session 迁移有、建表没有的列: $alteredMissing", alteredMissing.isEmpty())
    }


}
