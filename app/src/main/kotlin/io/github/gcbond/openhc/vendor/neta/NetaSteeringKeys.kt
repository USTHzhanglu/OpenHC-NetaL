package io.github.gcbond.openhc.vendor.neta

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import io.github.gcbond.openhc.input.MediaKeys
import io.github.gcbond.openhc.platform.log.Log
import io.github.gcbond.openhc.platform.media.MediaKeyForwarder

/**
 * 哪吒（合众，包名 `hozon`）车机的方向盘媒体键适配。
 *
 * 车机按键服务不派标准 `KeyEvent`，而是广播 `hozon.intent.action.SWC_MEDIA_KEY`，整数键码放在
 * `KeyEvent.keyCode` 里；方向盘只有上一首（88）、下一首（87），没有独立的播放/暂停。开源播放器吒友爱听
 * 也是动态注册这条广播（导出接收器、无权限要求），这里照做。
 *
 * 车机自己的收音机、本地媒体也会处理同一个键，所以转不转由 [MediaKeys.onExternalCommand] 判断：
 * 按键已就绪、且 OpenHC 替手机拿着媒体焦点。没连接或没焦点时静默丢弃，车机照旧。
 */
object NetaSteeringKeys {
    private const val TAG = "OpenHC-Keys"
    private const val ACTION = "hozon.intent.action.SWC_MEDIA_KEY"
    private const val EXTRA_KEY_CODE = "KeyEvent.keyCode"

    @Volatile
    private var installed = false

    /** 进程内常驻，不需要注销。 */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext ?: context
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != ACTION) return
                @Suppress("DEPRECATION")
                val code = intent.extras?.get(EXTRA_KEY_CODE) as? Int ?: return
                Log.i(TAG, "方控广播：键码 $code")
                val command = commandOf(code) ?: return
                MediaKeys.onExternalCommand(command)
            }
        }
        try {
            ContextCompat.registerReceiver(app, receiver, IntentFilter(ACTION), ContextCompat.RECEIVER_EXPORTED)
        } catch (e: RuntimeException) {
            Log.w(TAG, "注册方控广播失败（${e.javaClass.simpleName}：${e.message}），方向盘键只能在投屏页前台时转")
        }
    }

    /** 车机广播的键码 → 播放控制命令；不认识的（音量、静音、导航键等）返回 null，留给车机。 */
    private fun commandOf(code: Int): MediaKeyForwarder.Command? = when (code) {
        KeyEvent.KEYCODE_MEDIA_NEXT -> MediaKeyForwarder.Command.NEXT
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> MediaKeyForwarder.Command.PREVIOUS
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> MediaKeyForwarder.Command.PLAY_PAUSE
        KeyEvent.KEYCODE_MEDIA_PLAY -> MediaKeyForwarder.Command.PLAY
        KeyEvent.KEYCODE_MEDIA_PAUSE -> MediaKeyForwarder.Command.PAUSE
        KeyEvent.KEYCODE_MEDIA_STOP -> MediaKeyForwarder.Command.STOP
        else -> null
    }
}
