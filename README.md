# SceneNS Foreground Relay

SceneNS 私有挂载隔离 + LSPosed 前台信息转接。

这是一个面向 **KernelSU / SukiSU** 的模块，用于在不修改原始 system 分区、不新增 SELinux 策略的前提下，把当前前台包名转接给 Scene，使 Scene 在不接收无障碍前台事件时仍能识别游戏和检测软件。

模块同时保留 SceneNS 的 NoMount VFS 能力、Scene root shell、WebUI、桌面背景和开机自动拉起 Scene。

## 组成

```text
module/                     KernelSU 模块
├── module.prop
├── service.sh
├── post-fs-data.sh
├── rules.conf
├── bin/scene-ns             Scene root shell helper
├── bin/SceneForegroundRelay.apk
└── webroot/                 WebUI

relay/                      LSPosed helper 源码
├── src/com/scenens/relay/Relay.java
├── AndroidManifest.xml
├── META-INF/xposed/

scene-ns/                   scene-ns 源码
scripts/                    build helper
```

## 依赖

- KernelSU / SukiSU
- **NoMount v2.3.1+**：自 SceneNS v2.0.0 起依赖
- **LSPosed**：前台转接 helper 必需
- SUSFS：可选，用于增强路径隐藏

## 前置

1. 先安装 **NoMount v2.3.1+**。
2. 刷入本模块。
3. 模块会自动安装 `com.scenens.foreground`。
4. 打开 LSPosed，启用 **SceneNS 前台转接**，作用域勾选 **Scene**（`com.omarea.vtools`）。
5. 重启设备，或强制停止 Scene 后重新打开。

## 前台转接原理

```text
dumpsys activity activities
        ↓
service.sh 提取当前前台包名
        ↓
/data/user/0/com.omarea.vtools/files/foreground
        ↓
com.scenens.foreground（LSPosed helper）
        ↓
设置 a.au0.j / a.u41.c
        ↓
触发 a.ye0.a(a.ff0.l, ...)  APP_SWITCH
```

因此不依赖 `AccessibilitySceneMode` 是否收到 `TYPE_WINDOW_STATE_CHANGED`。

helper 使用 **libxposed API 101**，入口为：

```text
META-INF/xposed/java_init.list
META-INF/xposed/module.prop
META-INF/xposed/scope.list
```

不是旧的 `assets/xposed_init`。旧入口在新 LSPosed 上会出现 `AbstractMethodError`。

## 隐秘性

当前实现：

- 不修改原始 `/system` 分区；
- 不创建 overlay；
- 不创建 loop；
- 不创建 bind mount；
- 不新增 SELinux 策略；
- helper 无桌面图标；
- helper 只对 Scene 作用域启用；
- NoMount 只做 VFS 路径重定向。

限制：

- `com.scenens.foreground` 仍会出现在 PackageManager 包列表中；
- 严格“纯模块、无 APK”需要改成 Zygisk native 注入；
- helper 与 Scene N1 2026.11 的混淆类名绑定，Scene 大版本更新后需要重新核对 `a.au0`、`a.u41`、`a.ye0`、`a.ff0`。

## 构建

### 模块 zip

```sh
./build.sh
# 生成 SceneNS-v3.1.2.zip
```

### LSPosed helper

```sh
cd relay
./build.sh
```

需要：

- `javac`
- R8/D8
- Android SDK `android.jar`
- `aapt2`
- `zipalign`
- `apksigner`
- libxposed API 101 AAR

helper APK 会复制到：

```text
module/bin/SceneForegroundRelay.apk
```

## 验证

```sh
pm list packages | grep com.scenens.foreground
cat /data/user/0/com.omarea.vtools/files/foreground
logcat -s LSPosedFramework | grep SceneNS
```

应看到：

```text
relay ready
foreground=<当前前台包名>
```

WebUI 的“前台转接”卡片也会显示 helper 是否安装及当前前台包名。

## 回滚

```sh
pm uninstall com.scenens.foreground
ksud module uninstall scene_ns
rm -rf /data/adb/systemrw
rm -f /data/user/0/com.omarea.vtools/files/foreground
reboot
```

## 说明

本项目不修改 Scene APK，不重新分发 Scene APK，不修改原始 system 分区，不新增 SELinux 策略。  
前台转接 helper 只作用于 Scene 作用域。
