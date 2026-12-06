# 哪吒（NETA / hozon）车机适配

车型：`HZEP32`（`Build.MODEL`）。入口 `NetaVendorAdapter`，装两样：方向盘媒体键（`NetaSteeringKeys`）、
窗口全屏（`NetaFullScreen`）。

## 方向盘媒体键

- 车机按键服务不派标准 `KeyEvent`，而是广播 `hozon.intent.action.SWC_MEDIA_KEY`，整数键码放在 `KeyEvent.keyCode`。
- 方向盘只有上一首（88）、下一首（87）；没有独立的播放/暂停，播放/暂停只能从手机或车机界面点。
- 只转这两个键。播放/暂停、停止不转：车机的蓝牙播放器、本地播放器界面也在这条广播上发 126/127，
  转发给 HiCar 会变成和车机抢焦点，最后两边都没声音。
- 这条广播第三方应用能收到：开源播放器[吒友爱听](https://github.com/neta-is-ok/neta-car-music)就是动态注册
  （导出接收器、无权限要求），可对照它的 `NetaMediaController`。
- 车机自己的收音机、本地媒体也会处理同一个键。所以转不转由 `MediaKeys.onExternalCommand` 判断：按键已就绪、
  且 OpenHC 替手机拿着媒体焦点；否则静默丢弃，车机照旧。
- 静音不是媒体键，是系统设置 `android.car.VOLUME_GROUP_MUTE/<区>/<组>`；车机在音频通路上静音，HiCar 的流照常走，
  媒体焦点不掉，切歌不受影响。

## 验证

连上投屏、放点声音，按方向盘切歌，诊断日志里应出现：

```
厂商适配：NetaVendorAdapter（HZEP32）
方控广播：键码 87
收到下一首(87)，来自方控广播：合成按下 + 抬起
发给手机（无线 #1）：按下 下一首(87) / 抬起 下一首(87)
```

没有「方控广播」这一行，说明广播没到应用（检查是不是主用户、或车机版本改了 action）。

## 窗口全屏（盖住车机侧边栏）

车机的 `WindowManager.LayoutParams` 多一个 `splitState` 字段（原生安卓没有）：`1` = 铺满整块面板、盖住
车机侧边栏；`0` = 分屏，应用只占面板上一块（实测 `1314x1074 @(600,6)`，整块是 `1920x1080`）。

`NetaFullScreen` 在 Activity 创建时（`setContentView` 之前）反射写这个值，再 `setAttributes` 重排；设置里
改了「全屏显示」也会立刻重写一次。取不到字段就跳过。

验证：界面上看就是侧边栏消失、铺满整块面板（`1314x1074@(600,6)` → `1920x1080@(0,0)`）；诊断日志里有
`splitState：→ 1（创建，全屏开）`，车机自己还有一行 `Activity: setSplitScreen: splitState:1`。
