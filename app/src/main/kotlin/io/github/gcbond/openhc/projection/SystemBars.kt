package io.github.gcbond.openhc.projection

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 投屏时的系统栏。
 *
 * 「全屏显示」开：两个栏都藏起来，内容铺满整屏（车机上只藏状态栏不够——导航栏还占着底部，实测）。从屏幕边缘
 * 划一下栏会临时出现，过一会儿自己收回。安卓 11 起用 WindowInsetsController，更早由 androidx 换成
 * systemUiVisibility 的标志。
 *
 * 「全屏显示」关：只把底部导航栏放出来，状态栏不动（车机显不显示由它自己定），内容按系统栏让位。
 */
internal object SystemBars {
    private val BARS = WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()

    /** [fullScreen] 为 false 时只放导航栏出来，不碰状态栏。 */
    fun hide(window: Window, view: View, fullScreen: Boolean = true) {
        if (!fullScreen) {
            WindowCompat.setDecorFitsSystemWindows(window, true)
            WindowCompat.getInsetsController(window, view).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                show(WindowInsetsCompat.Type.navigationBars())
            }
            return
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // 安卓 9 起：屏幕有挖孔时内容也铺到挖孔两侧的短边上（车机屏一般没有挖孔，这里只是不留黑边）。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attributes = window.attributes
            if (attributes.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                window.attributes = attributes
            }
        }
        WindowCompat.getInsetsController(window, view).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(BARS)
        }
    }

    fun show(window: Window, view: View) {
        WindowCompat.getInsetsController(window, view).show(BARS)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attributes = window.attributes
            if (attributes.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT) {
                attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                window.attributes = attributes
            }
        }
    }
}
