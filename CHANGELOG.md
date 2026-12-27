# Changelog

## v1.11.0

- 设置页按 HyperOS / MIUI 设置风重写：跟随系统深色/浅色、圆角卡片、状态卡片、0.2/0.5/1/2 秒预设芯片、自定义间隔弹窗、恢复默认、重启进度与结果反馈；
- 状态卡片显示依赖模块连接状态、当前前台、Scene 进程、无障碍伪装、采样间隔；未连接时给出橙色依赖警告；
- 前台/亮屏/间隔/伪装配置统一从 Scene 私有目录读取（`/data/user/0/com.omarea.vtools/files/scenens_*`），仅保留旧 `/data/local/tmp/scenens_*` 只读兜底；
- 新增“依赖与关于”卡片与必需依赖说明；`xposeddescription` 明确声明必须依赖 SceneNS NoMount 模块，否则无法工作；
- 新增“维护”卡片：重启模块守护进程（root）、诊断信息（应用内查看/复制，不写文件）；
- 需要配合 SceneNS NoMount v3.1.18+（原生 Binder 前台守护进程）；
- 设置保存仍使用应用内部 SharedPreferences，无需 root；重启 Scene 按钮需要 root。


## v1.10.5

- Hook Scene 的 `a.yq.e(...)`：当 Scene 试图切到 `standby` 时，如果模块已有有效前台包名，直接按该应用更新应用/模式，不再进入 standby；
- Hook Scene 的通知构建 `a.sm.g(...)`：通知标题中的 `standby` 直接替换为当前应用包名，避免通知栏短暂或长期出现 `standby/软件名`；
- 不修改模块，不需要重启设备；覆盖安装 APK 后 force-stop Scene 3 秒再拉起即可加载新 hook；
- 保留 v1.10.4 的亮屏悬浮窗恢复与 `addView/removeView` 保护。

## v1.10.4

- 修复 v1.10.3 在频繁前台切换时反复触发 Scene 监视器恢复、可能拖住主线程/导致进程退出的问题；
- 只在亮屏代次变化或进程首次启动时触发一次 `ACCESSIBILITY_SERVICE`，前台切换只分发 `APP_SWITCH`；
- 恢复受控的 `WindowManagerGlobal.addView` 保护：`TYPE_ACCESSIBILITY_OVERLAY` 遇到无效 token 时回退到 `TYPE_APPLICATION_OVERLAY`，回退失败也只跳过该窗口，不让整个 Scene 进程崩溃；
- 配合模块 v3.1.17：亮屏标记独立为 `scenens_screen_on`，唤醒服务改为后台执行，避免前台采样被 `start-service` 阻塞。

## v1.10.3

- 移除通知过滤：不再吞掉 Scene 进程的任何通知，通知栏保持原样；
- 移除 `WindowManagerGlobal.addView` 的异常吞没：悬浮窗添加失败会真实暴露，不再被静默隐藏；
- 复刻 Scene 自身的 `ACCESSIBILITY_SERVICE` 事件，在前台代次变化/亮屏后让 Scene 按设置恢复悬浮窗，修复 `oq` 恢复流程在首个未开启监视器处提前 `break` 导致后续悬浮窗不恢复的问题；
- `getEnabledAccessibilityServiceList` 改为在真实服务列表后追加 Scene 伪装项，不再丢弃系统中其它已启用的无障碍服务；
- 配合模块 v3.1.16：模块不再手工启动 `AccessibilitySceneMode`，从源头消除未绑定服务产生的“辅助服务已失效”Toast。

## v1.10.2

- hook Scene 的通知，过滤“辅助服务已失效/已关闭/请重新激活辅助服务”通知；
- 配合模块 v3.1.15 的 foreground_rev 解决亮屏同应用悬浮窗不刷新；
- 保留 SettingsStore、能力范围声明和软件自身 root 重启。

## v1.10.1

- 设置页新增完整能力范围声明；
- Relay 读取 `foreground_rev` 代次，同包名也重新分发前台事件；
- 配合模块 v3.1.15 修复熄屏亮屏后悬浮窗不刷新；
- 保留 SettingsStore、应用内部 SharedPreferences 和软件自身 root 重启。

## v1.10.0

- 新增 SettingsStore，统一管理开关、间隔和版本迁移；
- 默认间隔 0.5 秒，范围 0.1–3600 秒；
- 所有读写使用应用内部 SharedPreferences；
- 开关默认关闭，写入使用同步 commit；
- 不再读写模块文件或 /data/local/tmp 设置；
- 修复 SharedPreferences SELinux 标签错误时写入静默失败的问题。

## v1.9.4

- 无障碍开关只使用应用内部 SharedPreferences；
- 移除内部文件写入分支，避免文件目录不可写时开关状态回退；
- 关闭开关后重新打开软件保持关闭；
- 重启按钮继续检测软件自身 root，不经过模块。

## v1.9.1

- 重启按钮先执行 `su -c id` 检测软件自身 root 授权；
- 未授权时提示“软件未获得 root 授权，重启 Scene 未执行”；
- 已授权时直接 force-stop，等待 3 秒，再 start-service 后台拉起；
- 不通过模块执行重启，不单独清理通知；
- 模块回退到 v3.1.13。

## v1.9.0

- 重启按钮执行 `su -c id` 检测软件自身是否被授予 root；
- 无 root 时提示“软件未获得 root 授权，无法重启 Scene”；
- 有 root 时直接 force-stop Scene，等待 3 秒，再通过 start-service 后台拉起；
- 不通过模块执行重启，不单独清理通知；
- 模块回退到 v3.1.13。

## v1.8.3

- 重启按钮检测 `/data/local/tmp/scenens_module_alive`；
- 模块 root 不在线时提示“未检测到模块 root，无法重启 Scene”；
- 不执行 su，不请求软件 root 授权；
- 开关只读应用 SharedPreferences，关闭后不会被模块旧值覆盖。

## v1.8.1

- 去掉 su 兜底，不再从软件请求 root；
- fake 开关只读应用 SharedPreferences，关闭后不会被模块旧文件覆盖；
- 重启按钮移到页面顶部；
- 修复配置文件 owner 与当前应用 UID 不一致时写入无效的问题。

## v1.7.8

- 重启 Scene 改用 `start-service` 启动 `AccessibilitySceneMode`，不启动 Activity；
- 去掉 HOME 键和强制 pkill，避免界面绘制异常；
- fake 开关优先读取模块持久文件，应用被划掉后仍保持开启；
- 重启 ack 超时才使用 root 兜底。

## v1.7.5

- 重启 Scene 请求配合模块 v3.1.10：等待 Scene 确实结束，再延迟 3 秒拉起；
- 通知栏会出现明显消失间隔；
- 重启提示改为约 5 秒。

## v1.7.4

- 新增“重启 Scene”按钮；
- 通过模块强制结束 Scene 并重新拉起；
- 重启请求不需要 root 授权；
- 保留无障碍开关、0.5 秒默认值和桌面识别。

## v1.7.3

- 新增“伪装已有无障碍权限”开关，默认关闭；
- 切换后立即保存，模块 0.5 秒内同步；
- 弹窗提醒需要重启 Scene；
- 关闭时 hook 透传真实系统状态，开启时才返回伪造状态。

## v1.7.2

- 恢复桌面为合法前台，Scene 不再跳过桌面；
- 模块监听周期改为 0.5 秒；
- 重置旧测试值，默认延迟恢复 0.5 秒；
- 保留 watcher 的 `sh` 启动、PID 守卫、15 秒 watchdog。

## v1.7.1

- 修复 Scene 一直认为前台是桌面；
- 软件侧过滤 `launcher` / 桌面包名；
- 配合模块 v3.1.6 的 watcher watchdog 和桌面过滤；
- 保留 v1.7.0 无 root 设置保存。

## v1.7.0

- 设置改存应用自己的 SharedPreferences；
- 保存/恢复默认不再执行 `su`，不需要 root；
- 模块 v3.1.5 负责同步设置到 Scene；
- 界面提示保存结果。

## v1.6.2

- hook `AccessibilityServiceInfo.getId()`，空值返回 Scene 服务 ID；
- hook `getResolveInfo()`，空值返回伪造的 Scene ServiceInfo；
- 修复点击激活按钮后 `e00.W` 的 `serviceInfo.id must not be null` 崩溃；
- 声明能力范围：Scene 只获得前台信息，不获得其他无障碍功能。

## v1.6.1

- 修复伪装的 `AccessibilityServiceInfo` 缺少 `resolveInfo` 字段的问题；
- 按字段类型注入 `ResolveInfo`，保证 `getId()` 返回 Scene 服务 ID；
- 设置 eventTypes、feedbackType、FLAG_RETRIEVE_INTERACTIVE_WINDOWS；
- 其余 v1.6.0 的 Scene 内无障碍伪装不变。

## v1.6.0

- Scene 进程内伪装无障碍已启用；
- hook `AccessibilityManager.isEnabled`；
- hook `getEnabledAccessibilityServiceList`，补入 `AccessibilitySceneMode`；
- hook `Settings.Secure` 的无障碍服务列表和开关；
- 不修改系统全局设置，不影响其他应用检测；
- 保留 v1.5.0 的 BadToken 保护和日志收敛。

## v1.5.0

- hook `WindowManagerGlobal.addView`，捕获 Scene 的 `BadTokenException`；
- 避免 Scene 浮动进程窗口 token 无效时 FATAL；
- 移除 `SceneNS` 前台注入日志；
- 保留前台包名校验、root 保存反馈和间隔设置。

## v1.4.0

- 前台包名增加合法性校验；
- 拒绝中文、空格、路径等非包名字符串；
- 非法前台不注入 Scene，并写日志 `ignore invalid foreground=...`；
- 其余 root 检测、保存反馈、间隔设置不变。

## v1.3.0

- 保存前执行 `su -c id` 检测 root；
- 检测到 uid=0 后才写入间隔文件；
- 保存成功提示具体秒数；
- 恢复默认成功提示 0.5 秒；
- 无 root / 写入失败均有失败提示；
- 保存操作在后台线程执行，避免阻塞界面。

## v1.2.1

- README 增加对 SceneNS NoMount v3.1.3+ 的依赖说明；
- 说明保存设置为什么需要 root；
- 明确 root 只用于写入 `/data/local/tmp/scenens_interval`，不用于前台注入；
- 运行逻辑与 v1.2.0 相同。

## v1.2.0

- 修复发送间隔与实际不一致；
- 设置保存改为写入 `/data/local/tmp/scenens_interval`；
- helper 直接读取间隔文件；
- 默认仍为 0.5 秒；
- 恢复默认和保存按钮保留；
- 保存时请求 root 写入配置文件。

## v1.1.0

- 新增设置界面 `SceneNS 前台转接设置`；
- 输入框可修改发送间隔；
- 默认 0.5 秒；
- 恢复默认按钮；
- 保存按钮；
- 范围 0.1–3600 秒；
- 设置通过 `getRemotePreferences("scenens")` 读取；
- 其余注入逻辑与 v1.0.0 相同。

## v1.0.0

- 使用 libxposed API 101；
- 读取前台包名文件并注入 Scene；
- 设置 `a.au0.j` / `a.u41.c`；
- 触发 `a.ye0.a(a.ff0.l, ...)`；
- 延迟到 Scene 上下文初始化后执行；
- 主线程注入；
- LSPosed 作用域预选 Scene。
