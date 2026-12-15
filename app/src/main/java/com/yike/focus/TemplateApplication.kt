package com.yike.focus

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.UserManager
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.yike.focus.data.FocusTimer
import com.yike.focus.data.TodoStore
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.OkHttpClient
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.io.File
import java.util.Locale

lateinit var templateApp: TemplateApplication

class TemplateApplication : Application(), ViewModelStoreOwner {

    companion object {
        fun setEnableOnBackInvokedCallback(appInfo: ApplicationInfo, enable: Boolean) {
            runCatching {
                val applicationInfoClass = ApplicationInfo::class.java
                val method = applicationInfoClass.getDeclaredMethod("setEnableOnBackInvokedCallback", Boolean::class.javaPrimitiveType)
                method.isAccessible = true
                method.invoke(appInfo, enable)
            }
        }
    }

    lateinit var okhttpClient: OkHttpClient
    private val appViewModelStore by lazy { ViewModelStore() }

    private fun isUserUnlocked(): Boolean =
        getSystemService(UserManager::class.java)?.isUserUnlocked == true

    override fun onCreate() {
        super.onCreate()
        templateApp = this
        TodoStore.init(this)
        FocusTimer.init(this)
        runCatching { com.yike.focus.data.Reminders.start(this) }
        runCatching { com.yike.focus.data.ScheduledLock.schedule(this) }
        runCatching { com.yike.focus.data.ScheduledLock.scheduleExact(this) }
        runCatching { com.yike.focus.data.CountdownReminders.reschedule(this) }
        runCatching { com.yike.focus.data.ReminderJob.schedule(this) }
        runCatching { com.yike.focus.data.StorageStats.cleanOrphanImages(this) }
        runCatching { com.yike.focus.data.AppSets.migrateIfNeeded() }
        // 底栏默认值：只对第一次装的新用户生效，老用户保持原样
        runCatching { com.yike.focus.ui.component.bottombar.TabPrefs.migrateDefaults() }
        // 自动备份：每天一次，后台线程跑，失败不影响启动
        runCatching {
            com.yike.focus.receiver.YikeWidgetProvider.refresh(this)
        }
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching { com.yike.focus.data.AutoBackup.runIfDue(this@TemplateApplication) }
        }
        if (true) {
            runCatching { com.yike.focus.service.ReminderService.start(this) }
        }

        // 这个客户端后面到处用（一言、Markdown、下载），必须无条件初始化；
        // 放在 isUserUnlocked 的 return 之后会导致 direct boot 下 lateinit 未初始化而崩
        okhttpClient =
            OkHttpClient.Builder().cache(Cache(File(cacheDir, "okhttp"), 10 * 1024 * 1024))
                .addInterceptor { block ->
                    block.proceed(
                        block.request().newBuilder()
                            .header("User-Agent", "Yike/${BuildConfig.VERSION_CODE}")
                            .header("Accept-Language", Locale.getDefault().toLanguageTag()).build()
                    )
                }.build()

        if (!isUserUnlocked()) {
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val prefs = this.getSharedPreferences("settings", MODE_PRIVATE)
            val enable = prefs.getBoolean("enable_predictive_back", true)
            HiddenApiBypass.addHiddenApiExemptions("Landroid/content/pm/ApplicationInfo;->setEnableOnBackInvokedCallback")
            setEnableOnBackInvokedCallback(applicationInfo, enable)
        }
    }

    override val viewModelStore: ViewModelStore
        get() = appViewModelStore
}
