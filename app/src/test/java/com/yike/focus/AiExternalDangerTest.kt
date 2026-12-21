package com.yike.focus

import com.yike.focus.data.AiExternal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 本机工具桥的危险操作判断（纯字符串逻辑，不依赖 org.json）。 */
class AiExternalDangerTest {

    @Test
    fun `普通命令不触发确认`() {
        assertNull(AiExternal.bashDangerReason("ls -la"))
        assertNull(AiExternal.bashDangerReason("git status"))
        assertNull(AiExternal.bashDangerReason("python3 script.py"))
        assertNull(AiExternal.bashDangerReason("echo hello > /tmp/a.txt"))
        assertNull(AiExternal.bashDangerReason("pm list packages"))
        assertNull(AiExternal.bashDangerReason("settings get global adb_enabled"))
    }

    @Test
    fun `提权命令需要确认`() {
        assertNotNull(AiExternal.bashDangerReason("sudo apt update"))
        assertNotNull(AiExternal.bashDangerReason("su -c id"))
        assertNotNull(AiExternal.bashDangerReason("ls; sudo whoami"))
    }

    @Test
    fun `系统设置和安装卸载需要确认`() {
        assertNotNull(AiExternal.bashDangerReason("pm install foo.apk"))
        assertNotNull(AiExternal.bashDangerReason("pm uninstall com.example.app"))
        assertNotNull(AiExternal.bashDangerReason("cmd package uninstall com.example.app"))
        assertNotNull(AiExternal.bashDangerReason("settings put global adb_enabled 1"))
        assertNotNull(AiExternal.bashDangerReason("settings delete secure adb_enabled"))
    }

    @Test
    fun `系统级命令需要确认`() {
        assertNotNull(AiExternal.bashDangerReason("reboot"))
        assertNotNull(AiExternal.bashDangerReason("setprop service.adb.tcp.port 5555"))
        assertNotNull(AiExternal.bashDangerReason("mount -o remount /system"))
        assertNotNull(AiExternal.bashDangerReason("systemctl restart adbd"))
        assertNotNull(AiExternal.bashDangerReason("rm -rf /system/foo"))
    }

    @Test
    fun `手机操控命令需要确认`() {
        assertNotNull(AiExternal.bashDangerReason("input tap 100 200"))
        assertNotNull(AiExternal.bashDangerReason("am force-stop com.example.app"))
        assertNotNull(AiExternal.bashDangerReason("adb shell input text hello"))
        assertNotNull(AiExternal.bashDangerReason("adb install foo.apk"))
    }

    @Test
    fun `写系统路径需要确认`() {
        assertTrue(AiExternal.isSystemPath("/system/build.prop"))
        assertTrue(AiExternal.isSystemPath("/data/adb/modules/x"))
        assertTrue(AiExternal.isSystemPath("/vendor/etc/a"))
        assertFalse(AiExternal.isSystemPath("/root/workspace/TomatoPlan"))
        assertFalse(AiExternal.isSystemPath("/data/local/tmp/x"))
    }

    @Test
    fun `只有 ext 前缀是本机工具`() {
        assertTrue(AiExternal.isExternal("ext_bash"))
        assertTrue(AiExternal.isExternal("ext_read_file"))
        assertFalse(AiExternal.isExternal("list_todos"))
        assertFalse(AiExternal.isExternal("external_tool"))
    }

    @Test
    fun `默认桥地址是本机回环`() {
        assertEquals("http://127.0.0.1:18765", AiExternal.DEFAULT_URL)
    }

    @Test
    fun `默认每轮工具上限足够做多步任务`() {
        assertEquals(40, AiExternal.DEFAULT_MAX_ROUNDS)
    }
}
