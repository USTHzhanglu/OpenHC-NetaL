package io.github.gcbond.openhc.vendor.neta

import android.content.Context
import androidx.annotation.Keep
import io.github.gcbond.openhc.vendor.VendorAdapter

/** 哪吒车机适配的入口，由 `vendor.properties` 按车型匹配后调用。 */
@Keep
class NetaVendorAdapter : VendorAdapter {
    override fun install(context: Context) {
        NetaSteeringKeys.install(context)
    }
}
