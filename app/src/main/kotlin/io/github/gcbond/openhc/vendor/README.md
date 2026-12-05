# 厂商适配

OpenHC 本身不认识任何具体车机；针对车机的适配都放在这个目录下，按车型启用。

## 机制

- 每个适配实现 `VendorAdapter`（只有一个 `install(context)`），放在 `vendor/<车机>/`。
- `Vendor.install(context)` 在 `OpenHcApp.onCreate` 调一次：
  - 读 `app/src/main/resources/vendor.properties`（`Build.MODEL` → 适配类，不区分大小写）；
  - 查到就反射建实例、调 `install`；
  - 查不到就什么都不装，按通用逻辑跑。
- 适配类必须加 `@Keep`，否则混淆后按类名找不到。
- 适配还可以实现 `WindowModeAdapter`（可选）：设置里改了「全屏显示」会通过 `Vendor.onFullScreenChanged()`
  叫到它，让它立刻切车机窗口模式；不实现就什么都不做。

## 加一台车

1. `vendor/<名字>/` 下实现 `VendorAdapter`，无参构造，`@Keep`；
2. `vendor.properties` 加一行 `车型=完整类名`；
3. 如果适配需要核心提供通用入口，加在已有类里、只加方法、不改原逻辑，并在这里记一笔。

## 当前适配

| 车型 | 目录 | 用到的核心入口 |
|---|---|---|
| HZEP32 | [neta](neta/) | `MediaKeys.onExternalCommand`、`Vendor.onFullScreenChanged` |

## 对上游的改动

`OpenHcApp.onCreate` 一行 `Vendor.install(this)`、`vendor.properties` 一行、`MediaKeys.onExternalCommand`（通用入口）、
`Vendor.onFullScreenChanged`（通用入口，设置页「全屏显示」改动时调）。
其余都在各适配目录里。
