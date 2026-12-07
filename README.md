# SceneNS Foreground Relay

当前版本：**v1.10.5**

SceneNS Foreground Relay 是一个 **LSPosed 模块**，用于把外部写入的前台包名注入 Scene。

它不依赖具体 root 管理器：只要设备运行 **LSPosed**，在 Magisk、KernelSU、SukiSU、APatch 等环境下都可以使用。

## 依赖

- **SceneNS NoMount v3.1.3+**：负责生产当前前台包名文件；  
  https://github.com/121WW64/SceneNS-NoMount
- **LSPosed**：运行本 helper；
- **root**：仅用于把设置写入 `/data/local/tmp/scenens_interval`。

### 保存时的 root 检测

点击保存或恢复默认时，会先执行：

```sh
su -c id
```

确认输出包含：

```text
uid=0
```

然后才会写入 `/data/local/tmp/scenens_interval`。

- 成功：提示“保存成功：X 秒”或“已恢复默认 0.5 秒”；
- 无 root：提示“保存失败：未检测到 root 权限”；
- root 已授权但写入失败：提示“保存失败：root 已授权，但写入配置文件失败”。

### 保存为什么需要 root

设置文件位于：

```text
/data/local/tmp/scenens_interval
```

该目录属于 Android shell/tmp 区域，普通 App UID 不能直接写入。
因此“保存”会调用 `su -c` 写入文件并设置 `0644`，让 Scene 进程可以读取。

root 只用于保存这个间隔配置，不用于前台注入本身。
如果拒绝 root 授权，保存不会更新实际间隔，helper 继续使用默认 0.5 秒。

## 能力范围声明

安装本版本后，Scene 会认为自己已经获得无障碍权限。

但本软件只帮助 Scene 获取前台应用信息，不提供其他无障碍能力：

- 不提供真实窗口树；
- 不提供真实节点树；
- 不提供文本/viewId 读取；
- 不提供自动点击；
- 不提供广告跳过；
- 不提供自动授权；
- 不提供真实无障碍事件。

Scene 的调度/模式仍可通过前台包名工作，但依赖真实无障碍节点/事件的功能不会工作。

## 功能

- 在 Scene 应用进程内读取前台包名；
- 设置 Scene 内部前台状态 `a.au0.j`；
- 触发 `APP_SWITCH` 事件；
- 不修改 Scene APK；
- 不依赖无障碍窗口事件；
- 无桌面图标；
- 只对 Scene 作用域启用。

## 输入约定

模块读取以下文件中的当前前台包名：

```text
/data/user/0/com.omarea.vtools/files/foreground
/data/local/tmp/scenens_foreground
```

文件内容为一行包名，例如：

```text
com.levelinfinite.sgameGlobal
```

前台来源由外部生产者负责；本 LSPosed 模块只负责把包名注入 Scene。

## 设置界面

安装后打开 **SceneNS 前台转接设置**：

- 输入框：设置每隔多少秒把当前前台包名发送给 Scene；
- 默认：**0.5 秒**；
- **恢复默认**：恢复 0.5 秒并保存；
- **保存**：校验 0.1–3600 秒并保存。

设置会写入 `/data/local/tmp/scenens_interval`，helper 直接读取该文件；保存时需要 root 授权。

## 安装

1. 安装 LSPosed；
2. 安装 `SceneForegroundRelay.apk`；
3. 在 LSPosed 中启用 **SceneNS 前台转接**；
4. 作用域勾选 **Scene**（`com.omarea.vtools`）；
5. 重启设备，或强制停止 Scene 后重新打开。

## 前台校验

helper 只接受类似：

```text
com.example.app
```

的包名。包含中文、空格、路径分隔符或不符合 Android 包名规则的字符串会被忽略，不会注入 Scene。

## 无障碍状态伪装

helper 在 Scene 进程内 hook：

- `AccessibilityManager.isEnabled()` -> true；
- `getEnabledAccessibilityServiceList()` -> 补入 Scene 自己的 `AccessibilitySceneMode`；
- `Settings.Secure.getString("enabled_accessibility_services")` -> 补入 Scene 服务；
- `Settings.Secure.getInt("accessibility_enabled")` -> 1。

这些 hook 只在 Scene 进程生效，不修改系统全局设置，不影响游戏检测。

伪装的 `AccessibilityServiceInfo` 会填入真实字段类型 `ResolveInfo`，并设置：
- packageName: `com.omarea.vtools`
- name: `com.omarea.vtools.AccessibilitySceneMode`
- eventTypes: window state / windows changed / content changed
- feedbackType: generic
- FLAG_RETRIEVE_INTERACTIVE_WINDOWS

因此 Scene 通过 `getId()` 能看到 `com.omarea.vtools/...AccessibilitySceneMode`。

## 悬浮窗恢复

Scene 在熄屏时会移除监视器悬浮窗，并依赖自己的 `SCREEN_ON` 处理重新添加。该处理在第一个未开启的监视器处会提前结束，导致后续监视器不再恢复；进程被回收后也不会重放亮屏广播。

helper 只在亮屏标记 `scenens_screen_on` 变化或进程首次启动时，复刻一次 Scene 自己的 `ACCESSIBILITY_SERVICE` 事件：

```text
a.ff0.o -> a.ye0.a(...)
```

普通前台切换只分发 `APP_SWITCH`，不会每次切换都触发悬浮窗重建，避免主线程被反复的重建/异常拖住。

Scene 收到 `a.ff0.o` 后会按已保存的 `monitor_mini` / `monitor_fps` / `monitor_general` / `monitor_general2` 设置重新添加悬浮窗。

`WindowManagerGlobal.addView` / `removeView` 有受控保护：`TYPE_ACCESSIBILITY_OVERLAY` 遇到无效 token 时回退到 `TYPE_APPLICATION_OVERLAY`；回退仍失败只跳过该窗口，后续 `removeView` 也不会因“View 未附加”再次抛出。整个 Scene 进程不会因为一个监视器窗口异常而退出。

## standby 抑制

Scene 在熄屏后会通过 `a.yq` 的延迟任务进入 `standby`，通知可能先按 `standby/应用名` 构建出来；即使随后恢复前台，通知栏也会短暂或长期保留这个标题。

Relay 在 Scene 进程内做两层处理：

- hook `a.yq.e(String mode, String app, String source)`：当 Scene 要切到 `standby` 且已有有效前台包名时，改为调用 `a.yq.f(当前包名)`，按当前应用重新应用应用/调度状态；
- hook `a.sm.g(String, String, String, String)`：通知构建前，如果标题前缀仍是 `standby`，直接替换成当前前台应用包名。

覆盖安装 APK 后，只需 `am force-stop com.omarea.vtools`，等待 3 秒再拉起 Scene；不需要重启设备，也不需要动 LSPosed 的 `lspd`。

## 通知

helper 不 hook `NotificationManager.notify`，不增加、不移除、不过滤任何通知；Scene 的通知栏内容保持原样。

## 隐蔽性

- 不输出 `SceneNS` 前台注入日志；
- 只在包名变化时注入；
- helper 不执行 `dumpsys`，只读取本地前台文件；
- 间隔配置只在保存时调用一次 `su`；
- helper 包名仍会出现在 PackageManager 中，完全无 APK 需要后续 Zygisk native 方案；
- 无障碍伪装只在 Scene 进程内生效，系统设置仍然是真实的。

## 实现

- 使用 **libxposed API 101**；
- 入口：
  ```text
  META-INF/xposed/java_init.list
  META-INF/xposed/module.prop
  META-INF/xposed/scope.list
  ```
- 反射访问 Scene N1 2026.11 的：
  ```text
  a.au0
  a.u41
  a.ye0
  a.ff0
  ```
- 延迟到 Scene 上下文初始化后注入；
- 注入和事件分发切到主线程；
- 发送间隔从设置界面读取，默认 0.5 秒。

## 版本

- v1.10.5：亮屏后不再进入/显示 `standby/软件名`；`a.yq.e` 用当前前台应用替代 standby，`a.sm.g` 通知标题兜底替换 standby；覆盖安装后只 force-stop Scene 即可生效。
- v1.10.4：亮屏/进程首次启动才触发悬浮窗恢复；恢复受控 addView 回退，修复频繁前台切换时卡 standby/桌面与悬浮窗打不开。
- v1.10.3：移除通知过滤与 `addView` 异常吞没；通过 `a.ff0.o` 让 Scene 按设置恢复悬浮窗；保留真实无障碍服务列表。
- v1.10.2：增加辅助服务失效通知过滤；配合模块 v3.1.15 在亮屏/同包名时刷新前台代次。
- v1.10.1：新增能力范围声明。
- v1.10.0：完整重构 SettingsStore；开关和间隔统一通过应用内部 SharedPreferences 读写、迁移和校验。
- v1.9.4：无障碍开关只使用应用内部 SharedPreferences。
- v1.9.1：重启按钮检测软件自身 root 授权；有 root 时直接强制结束并后台拉起，无 root 时提示。
- v1.9.0：同上，提示文案调整。
- v1.8.3：开关仅使用应用自己的 SharedPreferences。
- v1.8.1：重启按钮移到页面顶部；去掉 su 兜底。
- v1.7.8：重启改用后台 service 拉起，不启动 Activity、不发送 HOME 键。
- v1.7.5：重启 Scene 会先等待进程结束，约 5 秒后后台拉起，通知栏会明显消失一段时间。
- v1.7.4：增加“重启 Scene”按钮；通过模块强制结束并后台拉起 Scene。
- v1.7.3：增加“伪装已有无障碍权限”开关，默认关闭；切换后实时写入，并提醒重启 Scene。
- v1.7.2：恢复桌面为合法前台，Scene 不再跳过桌面；监听周期 0.5 秒；修复延迟被旧测试值改成 2.0 秒的问题。
- v1.7.1：增加 watcher 可执行位修复、PID 守卫和 watchdog。
- v1.7.0：设置保存到应用自己的 SharedPreferences，不再执行 `su`；由模块同步给 Scene，无需 root。
- v1.6.2：修复伪装服务 `getId()` 仍为空导致 Scene 崩溃的问题；hook `getId()`/`getResolveInfo()` 返回完整 Scene 服务。
- v1.6.1：修复伪装的 `AccessibilityServiceInfo` 没有 `resolveInfo` 字段的问题。
- v1.6.0：让 Scene 在自身进程内认为无障碍已启用，同时保持实际无障碍服务隐藏。
- v1.5.0：为 Scene 的 `BadTokenException` 增加窗口添加保护；移除前台注入日志以降低可见性。
- v1.4.0：前台包名增加合法性校验，拒绝“软件逆向”等非包名字符串。
- v1.3.0：保存时检测 root，并增加成功/失败提示。
- v1.2.1：补充模块依赖说明与 root 保存说明。
- v1.2.0：修复发送间隔与设置保存；设置界面支持修改发送间隔，默认 0.5 秒。
- v1.1.0：新增设置界面。
- v1.0.0：基础前台注入。

## 构建

```sh
cd relay
./build.sh
```

需要：

- `javac`
- R8/D8
- Android SDK `android.jar`
- `aapt2`
- `python3`
- `apksigner`
- libxposed API 101 AAR

构建脚本使用 `pack_aligned.py` 打包：`resources.arsc` 保持 `ZIP_STORED` 并按 4 字节边界对齐，避免 Android 11+ 安装时报：

```text
Targeting R+ (version 30 and above) requires the resources.arsc ...
stored uncompressed and aligned on a 4-byte boundary
```

发布 APK 使用本地 `relay/debug.keystore`（`.gitignore` 忽略，不提交），本次构建证书 SHA-256：

```text
2256a6c5dc3d144f5799d750851206ab532dcd1a8d7e6a6d60019a4005081463
```

输出：

```text
relay/SceneForegroundRelay.apk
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

## 限制

- 依赖 LSPosed；
- Scene 版本更新后混淆类名可能变化；
- 需要外部生产者写入前台包名；
- `com.scenens.foreground` 会出现在 PackageManager 包列表中；
- 严格无 APK 的方案需要 Zygisk native 注入。

## 回滚

```sh
pm uninstall com.scenens.foreground
```

然后在 LSPosed 中关闭本模块作用域。
