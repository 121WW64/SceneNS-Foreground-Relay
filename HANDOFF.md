# SceneNS Foreground Relay v3.1.2 完整交接报告

- 新项目：https://github.com/121WW64/SceneNS-Foreground-Relay
- Release：https://github.com/121WW64/SceneNS-Foreground-Relay/releases/tag/v3.1.2
- 下载：https://github.com/121WW64/SceneNS-Foreground-Relay/releases/download/v3.1.2/SceneNS-v3.1.2.zip

> 本版本按用户要求**未上传 GitHub**。  
> 本报告对应本地构建 `SceneNS-v3.1.2.zip`。

## 1. 目标

Scene 通过无障碍服务读取前台应用。用户需要对游戏隐藏无障碍权限，隐藏后 Scene 无法获取前台包名，导致 Scene 调度/模式切换无法按前台应用工作。

v3.1.2 增加一条**前台信息转接链路**：

1. 模块服务轮询当前前台包名；
2. 写入 Scene 可读取的文件；
3. 随模块附带一个 LSPosed helper；
4. helper 在 Scene 进程内把包名注入 Scene 的前台状态，并触发 `APP_SWITCH` 事件；
5. Scene 不再依赖无障碍服务获取前台，但仍保留原有无障碍功能。

不修改原始 system 分区，不新增 SELinux 策略。

## 2. 产物位置

### 本地仓库

```text
/workspace/SceneNS-Foreground-Relay
```

当前本地提交：

```text
54f37e4  SceneNS v3.1.2: add LSPosed scope hint to relay APK
9dab999  SceneNS v3.1.2: add foreground relay helper and WebUI status
a0d1dd4  SceneNS v3.1.1: WebUI performance and transparent nav
```

### 模块包

```text
/workspace/SceneNS-Foreground-Relay/SceneNS-v3.1.2.zip
```

设备副本：

```text
/storage/emulated/0/Download/AI_ProjectB/SceneNS-v3.1.2.zip
```

模块 id：

```text
scene_ns
```

显示名：

```text
SceneNS 私有挂载隔离
```

### 当前设备活动模块

当前设备上用于本版本链路的活动模块目录：

```text
/data/adb/modules/systemrw
```

### LSPosed helper 已启用

当前设备 LSPosed 数据库已包含：

```text
modules:      com.scenens.foreground
modules_state: enabled=1, user_id=0
scope:         com.scenens.foreground -> com.omarea.vtools
```

并且日志已确认 helper 实际运行：

```text
LSPosedFramework: (com.omarea.vtools)[com.scenens.foreground,SceneNS,...] relay ready
LSPosedFramework: (com.omarea.vtools)[com.scenens.foreground,SceneNS,...] foreground=com.levelinfinite.sgameGlobal
```

它的 `module.prop` 已同步为：

```text
id=systemrw
name=SceneNS 私有挂载隔离
version=v3.1.2
versionCode=312
```

仓库包 id 是 `scene_ns`，当前设备目录 id 是 `systemrw`。两者功能相同；在同一台设备上二选一，避免重复规则。

### LSPosed helper APK

包名：

```text
com.scenens.foreground
```

APK：

```text
/workspace/SceneNS-Foreground-Relay/module/bin/SceneForegroundRelay.apk
```

源码目录：

```text
/workspace/relay-build
```

已安装到设备，LSPosed 作用域已启用。

## 3. 前台转接链路

### 3.1 模块服务轮询

`module/service.sh` 中增加：

```sh
FILES=/data/user/0/com.omarea.vtools/files
FG=$FILES/foreground
```

后台循环执行：

```sh
pkg=$(dumpsys activity activities 2>/dev/null \
  | sed -n 's/.*ResumedActivity: ActivityRecord{.* u[0-9]* \([^/ ]*\)\/.*/\1/p' \
  | head -1)
```

兜底再匹配 `Resumed:` 行。变化时原子写入：

```text
/data/user/0/com.omarea.vtools/files/foreground
```

权限：

```text
0644
owner 10343:10343
```

该文件 Scene 进程可读。

### 3.2 LSPosed helper

`com.scenens.foreground` 内：

```java
Field au0j.set(null, pkg);
Field au0k.set(null, null);
u41e.set(u41c, pkg);
u41d.set(u41c, "");
dispatch.invoke(null, ff0l, null);
```

对应 Scene N1 2026.11 的类：

```text
a.au0         前台包名静态字段 j/k
a.u41.c       当前场景对象，字段 e/d
a.ye0.a()     SceneEventBus 分发
a.ff0.l       APP_SWITCH 事件
```

helper 在 Scene 应用进程启动后创建守护线程，每 500ms 读取：

```text
/data/user/0/com.omarea.vtools/files/foreground
/data/local/tmp/scenens_foreground
```

若与 `a.au0.j` 不同，就注入并触发事件。`a.u41` 的访问延迟到 Scene 上下文初始化后（4 秒）；注入和事件分发切到主线程，避免 Scene 启动阶段类初始化崩溃。

### 3.3 为什么这样能绕过无障碍

无障碍服务只是 Scene 获取前台的一个来源。helper 直接把同样的前台信息写入 Scene 内部状态 `a.au0.j`，并触发 Scene 自己的 `APP_SWITCH` 事件，因此不依赖 `AccessibilitySceneMode` 是否收到窗口事件。

### 3.4 LSPosed 作用域

必须手动在 LSPosed 中：

1. 启用 `SceneNS 前台转接`；
2. 作用域勾选 `Scene` / `com.omarea.vtools`；
3. 重启设备或重启 Scene 进程。

APK 已带建议作用域：

```text
META-INF/xposed/scope.list
com.omarea.vtools
```

LSPosed 仍需用户在管理器中确认启用；当前设备已启用。

## 4. 构建信息

### 模块构建

```sh
cd /workspace/SceneNS-Foreground-Relay
./build.sh
```

生成：

```text
SceneNS-v3.1.2.zip
```

zip 包含：

```text
module.prop
post-fs-data.sh
service.sh
uninstall.sh
customize.sh
action.sh
rules.conf
bin/scene-ns
bin/SceneForegroundRelay.apk
webroot/index.html
webroot/style.css
webroot/app.js
```

### helper APK 构建

源码：

```text
/workspace/relay-build/src-new
```

关键文件：

```text
AndroidManifest.xml
META-INF/xposed/java_init.list
META-INF/xposed/module.prop
META-INF/xposed/scope.list
src-new/com/scenens/relay/Relay.java
```

构建工具：

```text
/workspace/relay-build/r8.jar
/workspace/relay-build/android.jar
/workspace/relay-build/debug.keystore
```

APK 已签名，安装包名 `com.scenens.foreground`。

## 5. 启用与验证

### 安装

1. 刷入 `SceneNS-v3.1.2.zip`；
2. 模块服务会尝试安装 helper：
   ```sh
   pm install -r /data/adb/modules/<模块>/bin/SceneForegroundRelay.apk
   ```
3. 打开 LSPosed，启用 `SceneNS 前台转接`，勾选 Scene；
4. 重启。

### 验证前台文件

```sh
cat /data/user/0/com.omarea.vtools/files/foreground
```

当前设备曾验证输出：

```text
dev.wawlink.apt
```

### 验证 helper 是否安装

```sh
pm list packages | grep com.scenens.foreground
```

### 验证注入

启用 LSPosed 作用域后：

```sh
logcat -s Xposed | grep SceneNS
```

应看到类似：

```text
SceneNS relay ready
SceneNS foreground=<包名>
```

同时在 Scene 中切换前台应用，观察 Scene 是否按包名切换模式。

### WebUI 显示

WebUI 主页新增“前台转接”卡片：

- `未安装`：helper 未安装；
- `已安装` 或当前包名：已安装并读取到前台。

注意：WebUI 只能判断 APK 是否安装，不能判断 LSPosed 作用域是否已勾选；作用域仍需在 LSPosed 中确认。

## 6. 当前验证状态

已完成并验证：

- 模块 v3.1.2 已构建；
- helper APK 已安装，LSPosed 作用域已启用；
- `foreground` 文件已按前台变化写入；
- LSPosed 日志确认 `relay ready`；
- 前台切换验证：
  - `com.levelinfinite.sgameGlobal`（游戏）
  - `com.maple.detect`（检测软件）
  - `org.frknkrc44.hma_oss`（检测/隐藏环境工具）
  - 退出后恢复 launcher；
- WebUI 前台转接状态代码已加入；
- 原始 system 仍为 EROFS，无 overlay、无 loop；
- SELinux 仍为 `Enforcing`，未新增策略。

已额外验证：

- `foreground` 文件随游戏前台切换为 `com.levelinfinite.sgameGlobal`；
- LSPosed 日志显示 `relay ready` 和 `foreground=com.levelinfinite.sgameGlobal`；
- 退出游戏后前台恢复为 `com.mi.android.globallauncher`；
- Scene 进程未因注入崩溃。

## 7. 已知限制

1. **依赖 LSPosed 作用域**
   - 未启用 `SceneNS 前台转接` 的 Scene 作用域时，helper 不会运行。

2. **Scene 版本耦合**
   - helper 使用 Scene N1 2026.11 的混淆类名：`a.au0`、`a.u41`、`a.ye0`、`a.ff0`。
   - Scene 更新后混淆映射可能变化，需要重新核对并修改。

3. **轮询开销**
   - `dumpsys activity activities` 每秒一次；可能带来少量 CPU 开销。
   - 可把循环中的 `sleep 1` 改为 2 秒，代价是前台切换延迟增加。

4. **多窗口/分屏**
   - 当前取第一条 `ResumedActivity`；分屏场景可能取到非目标窗口，需要在 Scene 场景下再调整解析。

5. **Scene 进程冻结**
   - helper 运行在 Scene 应用进程；如果系统把 Scene 进程完全冻结，注入线程不会运行。Scene 常驻服务/无障碍场景下通常不会冻结。

6. **LSPosed 可见性**
   - helper 是独立 APK；如果游戏检测 LSPosed/模块包名，需要在 LSPosed 中隐藏 helper 及作用域。

## 8. 依赖

- KernelSU / SukiSU；
- **NoMount v2.3.1+**，自 v2.0.0 起依赖；
- **LSPosed**，v3.1.2 前台转接需要；
- SUSFS 可选。

不依赖 KPM。

## 9. 回滚

```sh
# 移除 helper
pm uninstall com.scenens.foreground

# 移除模块（按实际 id）
ksud module uninstall scene_ns
# 当前设备目录 id 为 systemrw 时：
# ksud module uninstall systemrw

rm -rf /data/adb/systemrw
rm -f /data/user/0/com.omarea.vtools/files/foreground
rm -f /data/local/tmp/scenens_foreground
reboot
```

如果只想停用前台转接：

```sh
pm disable-user --user 0 com.scenens.foreground
```

或在 LSPosed 中关闭该模块作用域。

## 10. 关于“纯模块”和隐秘性

当前 v3.1.2 是单个 KernelSU 模块 zip，但 helper 是一个随模块自动安装的 LSPosed APK：

```text
com.scenens.foreground
```

它没有桌面图标，只对 Scene 作用域生效；但 `pm list packages` 仍能看到包名。

如果要做到**严格纯 KSU 模块、不安装 APK**，需要改为 Zygisk native 注入：

- 在模块里放 `zygisk/arm64-v8a.so`；
- 由 Zygisk 把 native 库加载进 Scene 进程；
- 通过 JNI/反射设置 `a.au0.j`；
- 不产生 APK 包名。

这条路的隐秘性更高，但对 Scene 版本、类加载器和 JNI 环境耦合更深，开发与调试成本也更高。当前设备上采用的 LSPosed helper 已经能工作；是否继续做 Zygisk 纯模块版，是下一步架构选择。

## 11. 文件清单

```text
/data/adb/modules/systemrw/
├── module.prop
├── service.sh
├── post-fs-data.sh
├── uninstall.sh
├── customize.sh
├── rules.conf
├── bin/
│   ├── scene-ns
│   └── SceneForegroundRelay.apk
└── webroot/
    ├── index.html
    ├── style.css
    └── app.js

/data/adb/systemrw/
├── rules.conf
├── scene-ns
├── webui.conf
├── systemrw.log
└── scene-ns（由 service 复制）

/data/user/0/com.omarea.vtools/files/
├── scene-su
└── foreground
```

## 12. 结论

v3.1.2 已经把“前台包名采集 → Scene 可读文件 → LSPosed helper → Scene 内部前台状态”这条链路做完。  
剩余唯一的运行前置条件是：**在 LSPosed 中启用 `SceneNS 前台转接` 并勾选 Scene 作用域**。启用后即可在不依赖无障碍事件的情况下让 Scene 识别前台。
