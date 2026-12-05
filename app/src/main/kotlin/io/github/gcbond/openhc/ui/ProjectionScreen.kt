package io.github.gcbond.openhc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.gcbond.openhc.R
import io.github.gcbond.openhc.connection.ConnectionUiState
import io.github.gcbond.openhc.connection.DisplayArea
import io.github.gcbond.openhc.core.hisight.HiSightInput
import io.github.gcbond.openhc.platform.media.VideoDecoder
import io.github.gcbond.openhc.projection.ProjectionSurface

/**
 * 投屏页：手机画面铺满能用的区域，触摸交给 [onInput]。返回键回首页、连接保持（由调用方处理），首页可以再点
 * 「回到投屏画面」。
 *
 * 「全屏显示」开：整块屏幕都给画面（系统栏已经藏起来了）；关：画面让出状态栏和导航栏，正好落在状态栏
 * 下面。插入量和连接时声明的画布（[DisplayArea.screenFor]）一样按「忽略可见性」算，车机把栏临时收起来时
 * 画面也不跳。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProjectionScreen(
    state: ConnectionUiState,
    decoder: VideoDecoder?,
    touchResets: Int,
    onInput: (HiSightInput) -> Unit,
) {
    val fullScreen = DisplayArea.activeFullScreen
    // 不全屏时把状态栏、导航栏的位置让出来；全屏时栏已经藏起来，整块屏幕都给画面。
    val area = if (fullScreen) {
        Modifier
    } else {
        Modifier.windowInsetsPadding(WindowInsets.systemBarsIgnoringVisibility)
    }
    Box(modifier = Modifier.fillMaxSize().then(area).background(Color.Black)) {
        ProjectionSurface(
            decoder = decoder,
            videoWidth = state.videoWidth,
            videoHeight = state.videoHeight,
            onInput = onInput,
            modifier = Modifier.fillMaxSize(),
            fullScreen = fullScreen,
            touchResetKey = touchResets,
        )
        if (!state.firstFrame) {
            Text(stringResource(R.string.projection_waiting_frame), color = Color.White, modifier = Modifier.align(Alignment.Center))
        }
        state.decoderProblem?.let {
            Text(
                stringResource(R.string.projection_decoder_problem, it),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .background(Color(0xAA000000))
                    .padding(8.dp),
            )
        }
    }
}
