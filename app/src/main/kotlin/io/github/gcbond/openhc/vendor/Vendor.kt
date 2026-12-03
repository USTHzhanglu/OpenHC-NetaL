package io.github.gcbond.openhc.vendor

import android.content.Context
import android.os.Build
import io.github.gcbond.openhc.platform.log.Log
import java.util.Properties

/** 厂商适配：只负责装自己的东西，车型匹配由 [Vendor] 查表。 */
fun interface VendorAdapter {
    fun install(context: Context)
}

/**
 * 厂商适配的注册表。OpenHC 不认识具体车机：启动时读 `vendor.properties` 这张表（[Build.MODEL] → 适配类），
 * 查到哪个就装哪个；查不到就什么都不装，按通用逻辑跑。
 */
object Vendor {
    private const val TAG = "OpenHC-Vendor"
    private const val TABLE = "vendor.properties"

    fun install(context: Context) {
        val app = context.applicationContext ?: context
        val model = Build.MODEL.orEmpty()
        val className = table()[model.uppercase()] ?: run {
            Log.d(TAG, "没有匹配 $model 的厂商适配，按通用逻辑")
            return
        }
        try {
            val adapter = Class.forName(className).getDeclaredConstructor().newInstance() as VendorAdapter
            Log.i(TAG, "厂商适配：${adapter.javaClass.simpleName}（$model）")
            adapter.install(app)
        } catch (e: Exception) {
            Log.w(TAG, "厂商适配 $className 启动失败（${e.javaClass.simpleName}：${e.message}）")
        }
    }

    private fun table(): Map<String, String> {
        val properties = Properties()
        try {
            Vendor::class.java.classLoader?.getResourceAsStream(TABLE)?.use { properties.load(it) }
        } catch (e: Exception) {
            Log.w(TAG, "读取 $TABLE 失败（${e.javaClass.simpleName}：${e.message}）")
            return emptyMap()
        }
        return properties.stringPropertyNames().associate { it.uppercase() to properties.getProperty(it) }
    }
}
