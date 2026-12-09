package com.yike.focus

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.yike.focus.data.Todo
import com.yike.focus.data.TodoDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 用真实 SQLite 验证：全新安装与旧版本升级后，写待办都能成功 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DbMigrationRealSqliteTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun columns(db: SQLiteDatabase, table: String): Set<String> {
        val out = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            while (c.moveToNext()) out += c.getString(c.getColumnIndexOrThrow("name"))
        }
        return out
    }

    @Test
    fun freshInstallCanInsertTodo() {
        context.deleteDatabase("yike.db")
        val db = TodoDb(context).writableDatabase
        val cols = columns(db, "todo")
        listOf("quadrant", "repeat_type", "repeat_days", "repeat_end_count", "bg_path").forEach {
            assertTrue("建表缺列 $it", it in cols)
        }
        val id = TodoDb(context).insertTodo(Todo(title = "测试", quadrant = 1))
        assertTrue("新装写入待办应成功", id > 0)
    }

    @Test
    fun upgradeFromV10AddsMissingColumns() {
        context.deleteDatabase("yike.db")
        // 造一个 v10 的旧库：没有 quadrant / repeat_* 列
        val path = context.getDatabasePath("yike.db").absolutePath
        val old = SQLiteDatabase.openOrCreateDatabase(path, null)
        old.execSQL("CREATE TABLE todo(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, sort_order INTEGER NOT NULL DEFAULT 0)")
        old.execSQL("CREATE TABLE session(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL DEFAULT '', start_ts INTEGER NOT NULL, end_ts INTEGER NOT NULL, seconds INTEGER NOT NULL, kind TEXT NOT NULL DEFAULT 'focus', abandoned INTEGER NOT NULL DEFAULT 0, manual INTEGER NOT NULL DEFAULT 0)")
        old.version = 10
        old.close()

        val db = TodoDb(context).writableDatabase
        val cols = columns(db, "todo")
        listOf("quadrant", "repeat_type", "repeat_end_count").forEach {
            assertTrue("升级后应补列 $it", it in cols)
        }
        val id = TodoDb(context).insertTodo(Todo(title = "升级测试"))
        assertTrue("升级后写入待办应成功", id > 0)
        assertEquals(1, TodoDb(context).todos().size)
    }
}
