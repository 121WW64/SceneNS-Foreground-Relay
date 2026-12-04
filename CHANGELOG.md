# Changelog

## v3.1.2

- 新增前台信息转接：轮询 `dumpsys activity activities` 当前前台包名
- 附带 `com.scenens.foreground` LSPosed helper，注入 Scene 的前台识别
- 修复隐藏无障碍后 Scene 无法识别前台的问题
- WebUI 增加前台转接状态
- 其余功能与 v3.1.1 一致

## v3.1.1

- 优化 WebUI 卡顿：移除卡片级 `backdrop-filter` 与动态模糊光斑
- 修复使用桌面背景时周期性黑屏/闪烁：壁纸只加载一次
- 状态轮询从 4 秒改为 8 秒，页面隐藏时暂停
- 底部导航在桌面背景状态下改为透明玻璃，去掉深色块
- 模块版本号更新到 v3.1.1

## v3.1.0

- 新增玻璃拟态 WebUI（`webroot/`）
- 顶部大卡片显示模块启动状态
- 主页与设置双入口，底部圆角玻璃导航
- 主页显示当前调度参数
- 设置新增“使用桌面背景”开关
- 设置新增“开机自动拉起 Scene”，默认关闭
- 长按开机自启项可修改延迟秒数，默认 5 秒，带取消/确认
- 配置持久化到 `/data/adb/systemrw/webui.conf`
- 依赖不变：NoMount v2.3.1+（自 v2.0.0 起）

## v3.0.0

- 合并 SceneNS root shell 与 SystemRW NoMount 功能，模块名保留：`SceneNS 私有挂载隔离`
- 移除 `/dev/.scene_mirror`、`scene-mirror.sh`、SUSFS `open_redirect` 方案
- 使用 NoMount VFS 规则补齐 Scene 的 `sf`、`sched_assist`、`perfmgr_enable` 路径
- 保留 `scene-su` / `scene-ns` root shell，不创建 mount
- 不修改原始 system 分区，不新增 SELinux 策略
- **依赖：NoMount v2.3.1+（自 v2.0.0 起新增，v3.0.0 继续依赖）**

## v2.0.0

- systemrw 从 ext4 loop + overlay 改为 NoMount VFS 重定向
- 移除 `/system` overlay、loop 镜像与 upper/work
- 增加 `/dev/cpuset/top-app/sf`、`sched_assist`、`perfmgr_enable` 的兼容映射
- **新增依赖：NoMount v2.3.1+**

## v1.0.3

- `scene-mirror.sh` 用 `add_sus_path /proc/$$` 隐藏镜像进程
- App 视角：mountinfo 0、镜像目录隐藏、镜像进程隐藏
- 不引入 KPM
- 版本定位：理论上通用；刷入前确保救砖模块/管理器安全模式


## v1.0.2

- `scene-mirror.sh` 自动从 scene-daemon mountinfo 发现目标，不再依赖固定 8 条路径
- 目标写入 `/dev/.scene_mirror/targets`，已注册目标写入 `redirected`
- 每个目标动态注册 `open_redirect`，不同 ROM 路径可自动适配
- 模块说明改为“无挂载点”实现

## v1.0.1

- Scene 温控/GLK/MIGT 覆盖从 bind mount 改为 SUSFS open_redirect
- `/dev/.scene_mirror` 使用 `add_sus_path` 对 App 隐藏

## v1.0.0

- Scene 私有 mount namespace 隔离
