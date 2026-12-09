package com.yike.focus

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoStore
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 用真实 SQLite 走一遍 10 → 最新 的升级，再写入待办，确认不再出现「新装/升级后存不了」 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DbMigrationRealSqliteTest {

    private fun columns(db: SQLiteDatabase, table: String): Set<String> {
        val out = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            while (c.moveToNext()) out += c.getString(c.getColumnIndexOrThrow("name"))
        }
        return out
    }

    @Test
    fun upgradeFromV10AddsColumnsAndAllowsInsert() {
        val context: Context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("yike.db")

        // 造一个 v10 的旧库：缺 quadrant / repeat_* 等列
        val path = context.getDatabasePath("yike.db").absolutePath
        context.getDatabasePath("yike.db").parentFile?.mkdirs()
        val old = SQLiteDatabase.openOrCreateDatabase(path, null)
        old.execSQL(
            "CREATE TABLE todo(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL," +
                " kind TEXT NOT NULL DEFAULT 'NORMAL', timer_mode TEXT NOT NULL DEFAULT 'COUNTDOWN'," +
                " duration_min INTEGER NOT NULL DEFAULT 25, sort_order INTEGER NOT NULL DEFAULT 0," +
                " created_at INTEGER NOT NULL DEFAULT 0)"
        )
        old.execSQL(
            "CREATE TABLE session(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL DEFAULT ''," +
                " start_ts INTEGER NOT NULL, end_ts INTEGER NOT NULL, seconds INTEGER NOT NULL," +
                " kind TEXT NOT NULL DEFAULT 'focus', abandoned INTEGER NOT NULL DEFAULT 0," +
                " manual INTEGER NOT NULL DEFAULT 0)"
        )
        old.version = 10
        old.close()

        TodoStore.init(context)
        val db = TodoStore.dbForTest()
        val cols = columns(db, "todo")
        listOf("quadrant", "repeat_type", "repeat_days", "repeat_end_count", "bg_path").forEach {
            assertTrue("升级后应补出列 $it", it in cols)
        }

        val id = TodoStore.insertTodo(Todo(title = "升级测试", quadrant = 1))
        assertTrue("升级后写入待办应成功", id > 0)
        assertTrue(TodoStore.todos().any { it.title == "升级测试" && it.quadrant == 1 })
    }
}
