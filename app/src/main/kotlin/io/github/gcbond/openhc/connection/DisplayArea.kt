package io.github.gcbond.openhc.connection

import android.content.Context
import io.github.gcbond.openhc.settings.AppSettings

/**
 * 投屏画面区域：「全屏显示」开时是整块窗口；关时是首页的内容区（系统栏已经让出去了）。声明给手机的尺寸必须和
 * 画面区域一致，手机才按它编码、不拉伸。
 *
 * 不去「窗口减状态栏、减导航栏」自己算：不全屏投屏页和首页内容区是同一块（都按系统栏让位），直接量最准；
 * 车机把屏幕的一部分留给系统（侧边栏等）时也自然对。首页把窗口和内容区记下来（[onWindowArea]、[onContentArea]），
 * 投屏视图布局好再记一次实测（[onProjectionArea]）纠正。最终取值见 [DisplayPlan.usableScreen]。
 */
internal object DisplayArea {
    /**
     * 这次连接开始时用的全屏设置。投屏页按它藏栏，保证画面区域和这次声明给手机的尺寸一致：
     * 连接中途改设置不影响本次（手机中途不理会尺寸变化）。
     */
    @Volatile
    var activeFullScreen: Boolean = true

    /** 这次连接声明给手机的画布（像素），只用来和实测的投屏区域对照、打日志。 */
    @Volatile
    var declaredWidth: Int = 0

    @Volatile
    var declaredHeight: Int = 0

    /**
     * 投屏页正在前台：全屏投屏时内容区已经是整块窗口，这时量到的「内容区」不能当不全屏时的区域用
     * （见 [io.github.gcbond.openhc.MainActivity]）。
     */
    @Volatile
    var projectionVisible: Boolean = false

    /** 声明用的屏幕参数：优先用实测的投屏区域，其次按全屏与否取窗口或内容区，见 [DisplayPlan.usableScreen]。 */
    fun screenFor(context: Context, fullScreen: Boolean): ScreenSpec {
        val settings = AppSettings(context)
        val measured = settings.projectionArea?.let { ProjectionArea.parse(it) }
        val window = settings.windowArea?.let { WindowArea.parse(it) }
        val content = settings.contentArea?.let { WindowArea.parse(it) }
        return DisplayPlan.usableScreen(
            screen = DeviceInfo.screen(context),
            fullScreen = fullScreen,
            window = window,
            content = content,
            measured = measured,
        )
    }

    /**
     * 记下 Activity 窗口大小（安卓 11 起是 `getCurrentWindowMetrics().bounds`，更老的系统按「内容区 + 系统栏」
     * 反推）。全屏投屏时投屏视图就是这块窗口。存进设置，重启后也用它。
     */
    fun onWindowArea(context: Context, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val screen = DeviceInfo.screen(context)
        val settings = AppSettings(context)
        val stored = settings.windowArea?.let { WindowArea.parse(it) }
        val same = stored != null && stored.width == width && stored.height == height &&
            stored.screenWidth == screen.width && stored.screenHeight == screen.height
        if (same) return
        settings.windowArea = WindowArea(width, height, screen.width, screen.height).encode()
    }

    /**
     * 投屏视图布局好以后报告它实际占的像素（[io.github.gcbond.openhc.projection.ProjectionView] 调，任意线程）。
     * 存进设置，重启后也按它声明；整屏尺寸变了旧值会自动作废（见 [ProjectionArea.isUsableFor]）。
     */
    fun onProjectionArea(context: Context, width: Int, height: Int, fullScreen: Boolean) {
        if (width <= 0 || height <= 0) return
        val screen = DeviceInfo.screen(context)
        val settings = AppSettings(context)
        val stored = settings.projectionArea?.let { ProjectionArea.parse(it) }
        val same = stored != null && stored.width == width && stored.height == height &&
            stored.fullScreen == fullScreen &&
            stored.screenWidth == screen.width && stored.screenHeight == screen.height
        if (same) return
        settings.projectionArea = ProjectionArea(width, height, fullScreen, screen.width, screen.height).encode()
    }

    /** 记下首页内容区大小（已经让出系统栏）：不全屏投屏时能用的就是这块。存进设置，重启后也用它。 */
    fun onContentArea(context: Context, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val screen = DeviceInfo.screen(context)
        val settings = AppSettings(context)
        val stored = settings.contentArea?.let { WindowArea.parse(it) }
        val same = stored != null && stored.width == width && stored.height == height &&
            stored.screenWidth == screen.width && stored.screenHeight == screen.height
        if (same) return
        settings.contentArea = WindowArea(width, height, screen.width, screen.height).encode()
    }
}
