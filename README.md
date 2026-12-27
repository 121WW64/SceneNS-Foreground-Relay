# SceneNS Foreground Relay

当前版本：**v1.11.0**

SceneNS Foreground Relay 是一个 **LSPosed 模块**，用于把 SceneNS NoMount 模块采集的前台包名注入 Scene。

> ## ⚠️ 必须依赖 SceneNS NoMount 模块
>
> **本软件必须与 [SceneNS NoMount](https://github.com/121WW64/SceneNS-NoMount) 模块（v3.1.18+）配合使用，单独安装本 APK 无法工作。**
>
> - 前台包名、代次、亮屏标记由模块侧的原生 Binder 守护进程 `scene-fg` 采集并写入 Scene 私有目录；
> - 本软件只负责在 Scene 进程内把已经采集到的前台信息注入 Scene；
> - 未安装 / 未启用 SceneNS NoMount 模块时，Scene 拿不到任何前台信息，前台转接不会工作；
> - 完整安装顺序见下方 [安装](#安装)，设置页也会实时显示模块依赖状态。

它不依赖具体 root 管理器：只要设备运行 **LSPosed**，在 Magisk、KernelSU、SukiSU、APatch 等环境下都可以使用。

## 依赖

| 组件 | 要求 | 说明 |
|---|---|---|
| **SceneNS NoMount** | **v3.1.18+（必需）** | 采集当前前台包名/代次/亮屏标记；未安装则本软件无法工作：[121WW64/SceneNS-NoMount](https://github.com/121WW64/SceneNS-NoMount) |
| **NoMount** | v2.3.1+ | SceneNS NoMount 模块的前置依赖 |
| **LSPosed** | libxposed API 101 | 运行本模块；作用域只勾选 Scene（`com.omarea.vtools`） |
| **root** | 可选 | 仅设置页“重启 Scene”按钮需要；保存设置不需要 root |

### 依赖声明位置

- 本 README 顶部声明（GitHub 主页面）；
- GitHub 仓库描述与 Release 说明；
- LSPosed 管理器中的模块描述（`AndroidManifest.xml` 的 `xposeddescription`）；
- 设置页“依赖与关于”卡片及顶部“依赖模块已连接 / 未检测到依赖模块”状态卡片。

## 能力范围声明

安装并开启“伪装已有无障碍权限”后，Scene 会认为自己已经获得无障碍权限。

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
- 设置 Scene 内部前台状态 `a.au0.j` / `a.u41.c.e`；
- 触发 `APP_SWITCH` 事件；
- 亮屏时复刻一次 `ACCESSIBILITY_SERVICE` 事件，让 Scene 按设置恢复悬浮窗；
- 抑制 Scene 熄屏后的 `standby` 显示；
- 不修改 Scene APK；
- 不依赖无障碍窗口事件；
- 无桌面图标；
- 只对 Scene 作用域启用。

## 输入约定

本软件读取 Scene 私有目录中的文件（由 SceneNS NoMount v3.1.18+ 的原生守护进程写入）：

```text
/data/user/0/com.omarea.vtools/files/foreground
/data/user/0/com.omarea.vtools/files/foreground_rev
/data/user/0/com.omarea.vtools/files/scenens_screen_on
/data/user/0/com.omarea.vtools/files/scenens_interval
/data/user/0/com.omarea.vtools/files/scenens_fake_accessibility
```

文件内容为一行包名或数值，例如：

```text
com.levelinfinite.sgameGlobal
```

控制/状态文件不再写入 `/data/local/tmp`。旧版 `/data/local/tmp/scenens_*` 仅作为升级兼容的只读兜底；模块 v3.1.18 启动时会清理这些旧文件。

前台来源由外部生产者（SceneNS NoMount 模块）负责；本 LSPosed 模块只负责把包名注入 Scene。

## 设置界面（v1.11.0，HyperOS / MIUI 设置风）

安装后打开 **SceneNS 前台转接**：

- 跟随系统深色/浅色模式，卡片列表风格；
- **状态卡片**：
  - 依赖模块连接状态（已连接 / 未检测到依赖模块）；
  - 当前前台包名、Scene 进程是否运行、无障碍伪装开关、当前采样间隔；
  - 未连接时显示橙色警告并提示安装 SceneNS NoMount v3.1.18+；
- **前台采样**：
  - 预设芯片：0.2 / 0.5 / 1 / 2 秒；
  - 自定义间隔弹窗（0.1–3600 秒）；
  - 恢复默认（0.5 秒）；
  - 选择后立即保存，由模块同步给 Scene；
- **无障碍**：伪装已有无障碍权限开关；切换后弹窗提示需要重启 Scene；
- **Scene 控制**：重启 Scene 按钮（需要 root；带进度与结果提示）；
- **能力范围声明**：明确列出提供/不提供的能力；
- **维护**：
  - 重启模块守护进程（需要 root，重启 scene-fg 前台采集）；
  - 诊断信息（查看并复制版本/依赖/前台/心跳信息，只在应用内显示，不写文件）；
- **依赖与关于**：模块仓库、本软件仓库链接与必需依赖声明；
- 设置写入本应用内部 SharedPreferences（同步 `commit()`），**不需要 root**。

## 安装

1. 安装 **NoMount v2.3.1+**；
2. 刷入 **SceneNS NoMount v3.1.18+** 模块（`SceneNS-v3.1.18.zip`）；
3. 安装 `SceneForegroundRelay.apk`（v1.11.0+）；
4. 在 LSPosed 中启用 **SceneNS 前台转接**；
5. 作用域勾选 **Scene**（`com.omarea.vtools`）；
6. 重启设备，或强制停止 Scene 后重新打开；
7. 打开设置页确认状态卡片显示“依赖模块已连接”。

## 前台校验

helper 只接受类似：

```text
com.example.app
```

的包名。包含中文、空格、路径分隔符或不符合 Android 包名规则的字符串会被忽略，不会注入 Scene。

## 无障碍状态伪装

helper 在 Scene 进程内 hook：

- `AccessibilityManager.isEnabled()` -> true；
- `getEnabledAccessibilityServiceList()` -> 在真实服务列表后追加 Scene 自己的 `AccessibilitySceneMode`；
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
- helper 不执行 `dumpsys`，只读取 Scene 私有文件；
- 模块侧前台采集已改为原生 Binder 守护进程（无 shell 脚本、无 dumpsys 子进程），详见 SceneNS NoMount v3.1.18；
- 控制/状态文件不再写入 `/data/local/tmp`；状态心跳保存在本应用私有目录 `files/relay_status`，Scene 侧状态保存在 Scene 私有目录；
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
  a.yq
  a.sm
  ```
- 延迟到 Scene 上下文初始化后注入；
- 注入和事件分发切到主线程；
- 发送间隔从设置界面读取，默认 0.5 秒。

## 版本

- v1.11.0：设置页按 HyperOS / MIUI 风格重写（状态卡、预设芯片、自定义弹窗、重启进度、能力声明、依赖链接）；状态卡显示模块依赖连接状态；前台/亮屏/间隔配置改为读取 Scene 私有目录文件（兼容旧版 `/data/local/tmp` 兜底）；Manifest 描述明确声明必须依赖 SceneNS NoMount 模块。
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
- libxposed API 101 AAR（`libxposed-api-101.0.0.aar`）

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
cat /data/user/0/com.scenens.foreground/files/relay_status
```

应看到：
- `relay_status` 的 `ts=` 为近 15 秒内时间戳、`scene=1`；
- `foreground` 为当前前台包名；
- 设置页状态卡片显示“依赖模块已连接”。

注意：本版本不再向 `/data/local/tmp` 写入运行时文件。

## 限制

- **必须依赖 SceneNS NoMount v3.1.18+ 模块，否则无法工作**；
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
