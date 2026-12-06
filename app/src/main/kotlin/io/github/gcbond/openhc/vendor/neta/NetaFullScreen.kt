package io.github.gcbond.openhc.vendor.neta

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import io.github.gcbond.openhc.platform.log.Log
import io.github.gcbond.openhc.settings.AppSettings

/**
 * 哪吒（HZEP32）的窗口全屏：车机给 `WindowManager.LayoutParams` 加了 `splitState` 字段（原生安卓没有），
 * 1 = 铺满整块面板（盖住车机侧边栏），0 = 分屏（应用只占面板上一块）。要在 `setContentView` 之前写进去，
 * 车机第一次布局才会读；拿不到字段就跳过。
 */
object NetaFullScreen {
    private const val TAG = "OpenHC-Neta"
    private const val FIELD = "splitState"

    @Volatile
    private var installed = false

    /** 当前前台界面：设置改了要立刻在它上面切。 */
    @Volatile
    private var current: Activity? = null

    /** 进程内常驻，不需要注销。 */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext as? Application ?: return
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                current = activity
                apply(activity, "创建")
            }

            override fun onActivityResumed(activity: Activity) {
                current = activity
                apply(activity, "回到前台")
            }

            override fun onActivityPaused(activity: Activity) {
                if (current === activity) current = null
            }

            override fun onActivityStarted(activity: Activity) {}

            override fun onActivityStopped(activity: Activity) {}

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    /** 设置里改了「全屏显示」：立刻在当前的界面上切，不用重开。 */
    fun onFullScreenChanged() {
        val activity = current ?: return
        apply(activity, "改了设置")
    }

    /** 把「全屏显示」写进窗口的 `splitState`；值没变就不碰，免得白白重排一次窗口。 */
    private fun apply(activity: Activity, reason: String) {
        val fullScreen = AppSettings(activity).fullScreen
        val target = if (fullScreen) 1 else 0
        try {
            val attributes = activity.window.attributes
            val field = attributes.javaClass.getDeclaredField(FIELD)
            field.isAccessible = true
            if (field.get(attributes) == target) return
            field.set(attributes, target)
            activity.window.setAttributes(attributes)
            Log.i(TAG, "$FIELD：→ $target（$reason，全屏${if (fullScreen) "开" else "关"}）")
        } catch (e: NoSuchFieldException) {
            Log.i(TAG, "这台车机没有 $FIELD 字段，不做窗口全屏")
        } catch (e: ReflectiveOperationException) {
            Log.w(TAG, "设置 $FIELD 失败：${e.message}")
        } catch (e: RuntimeException) {
            Log.w(TAG, "设置 $FIELD 失败：${e.message}")
        }
    }
}
