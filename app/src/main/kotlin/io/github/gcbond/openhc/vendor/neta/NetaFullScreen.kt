package io.github.gcbond.openhc.vendor.neta

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.view.Display
import android.view.View
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.gcbond.openhc.platform.log.Log
import io.github.gcbond.openhc.settings.AppSettings

/**
 * 哪吒（HZEP32）的窗口全屏：车机给 [WindowManager.LayoutParams] 加了 `splitState` 字段（原生安卓没有），
 * 1 = 铺满整块面板（盖住车机侧边栏），0 = 分屏（应用只占面板上一块）。要在 `setContentView` 之前写进去，
 * 车机第一次布局才会读；拿不到字段就跳过。
 */
object NetaFullScreen {
    private const val TAG = "OpenHC-Neta"
    private const val FIELD = "splitState"

    /** 测试期诊断：窗口每次布局打一行，合入主线前连同相关方法一起删。 */
    private const val DIAGNOSTICS = true

    @Volatile
    private var installed = false

    /** 当前前台界面：设置改了要立刻在它上面切。 */
    @Volatile
    private var current: Activity? = null

    /** 诊断用：上一次打过的窗口信息，没变就不重复打。 */
    private var lastLine: String? = null

    /** 进程内常驻，不需要注销。 */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext as? Application ?: return
        Log.i(
            TAG,
            "窗口全屏：车型 ${Build.MODEL}/${Build.DEVICE}，安卓 ${Build.VERSION.SDK_INT}，用户 ${Process.myUid() / 100000}，" +
                "$FIELD 字段${if (hasField()) "有" else "没有"}",
        )
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)?.displays?.forEach { display ->
            val size = Point().also { display.getRealSize(it) }
            Log.i(TAG, "显示 ${display.displayId}：${display.name}，${size.x}x${size.y}，旋转 ${display.rotation}")
        }
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                current = activity
                apply(activity, "创建")
                if (DIAGNOSTICS) watchLayout(activity)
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
        val activity = current
        if (activity == null) {
            Log.i(TAG, "改了「全屏显示」，但没有前台界面，等下次回到前台再切")
            return
        }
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
            val before = field.get(attributes) as? Int
            if (before == target) {
                if (DIAGNOSTICS) Log.d(TAG, "$FIELD 已经是 $target（$reason，全屏${if (fullScreen) "开" else "关"}），不动")
                return
            }
            field.set(attributes, target)
            activity.window.setAttributes(attributes)
            Log.i(TAG, "$FIELD：$before → $target（$reason，全屏${if (fullScreen) "开" else "关"}）")
        } catch (e: NoSuchFieldException) {
            Log.i(TAG, "这台车机没有 $FIELD 字段，不做窗口全屏")
        } catch (e: ReflectiveOperationException) {
            Log.w(TAG, "设置 $FIELD 失败：${e.message}")
        } catch (e: RuntimeException) {
            Log.w(TAG, "设置 $FIELD 失败：${e.message}")
        }
    }

    private fun hasField(): Boolean =
        try {
            WindowManager.LayoutParams::class.java.getDeclaredField(FIELD)
            true
        } catch (e: NoSuchFieldException) {
            false
        }

    // ===== 以下都是测试期诊断，合入主线前删掉 =====

    private fun watchLayout(activity: Activity) {
        activity.window.decorView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            logWindow(activity, "布局")
        }
    }

    /** 窗口几何、系统栏插入量、车机认的 `splitState`，一次打全。 */
    private fun logWindow(activity: Activity, reason: String) {
        val decor = activity.window.decorView
        if (decor.width <= 0 || decor.height <= 0) return
        val content = decor.findViewById<View>(android.R.id.content)
        val insets = ViewCompat.getRootWindowInsets(decor)
        val location = IntArray(2).also { decor.getLocationOnScreen(it) }
        val display = (activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)
            ?.getDisplay(Display.DEFAULT_DISPLAY)
        @Suppress("DEPRECATION")
        val real = Point().also { display?.getRealSize(it) }
        val metrics = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.windowManager.currentWindowMetrics.bounds.let { "${it.width()}x${it.height()}" }
        } else {
            "?"
        }
        val attributes = activity.window.attributes
        val multiWindow = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) activity.isInMultiWindowMode else false
        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) attributes.layoutInDisplayCutoutMode else -1
        val line = "窗口[$reason] ${decor.width}x${decor.height}@(${location[0]},${location[1]})，" +
            "内容 ${content?.width}x${content?.height}，多窗口=$multiWindow，" +
            "$FIELD=${readSplitState(activity)}，显示=${display?.displayId}，窗口参数=$metrics，" +
            "屏幕 ${real.x}x${real.y}，旋转=${display?.rotation}，" +
            "dpi=${activity.resources.displayMetrics.densityDpi}，flags=0x${Integer.toHexString(attributes.flags)}，" +
            "cutout=$cutout，" +
            (insets?.let {
                "状态栏插入 可见=${it.getInsets(WindowInsetsCompat.Type.statusBars()).top}" +
                    "/忽略可见=${it.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars()).top}，" +
                    "导航栏插入 可见=${it.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom}" +
                    "/忽略可见=${it.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars()).bottom}"
            } ?: "插入量拿不到")
        if (line != lastLine) {
            lastLine = line
            Log.i(TAG, line)
        }
    }

    private fun readSplitState(activity: Activity): String =
        try {
            val attributes = activity.window.attributes
            val field = attributes.javaClass.getDeclaredField(FIELD)
            field.isAccessible = true
            (field.get(attributes) as? Int)?.toString() ?: "?"
        } catch (e: ReflectiveOperationException) {
            "无"
        } catch (e: RuntimeException) {
            "无"
        }
}
