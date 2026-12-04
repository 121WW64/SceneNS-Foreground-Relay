# Third-Party Notices

本项目不包含以下项目的源代码，仅通过运行时接口/命令行调用：

## KernelSU / SukiSU

- License: GPL-3.0
- https://github.com/tiann/KernelSU
- https://github.com/SukiSU-Ultra/SukiSU-Ultra

## NoMount

- https://github.com/maxsteeel/nomount
- 自 v2.0.0 起为运行时依赖；本项目不打包其 LKM 或二进制，只调用
  `/data/adb/modules/nomount/bin/nm`。
- 请以 NoMount 上游仓库的许可证和说明为准。

## LSPosed / libxposed

- https://github.com/LSPosed/LSPosed
- helper 使用 libxposed API 101；helper APK 由本项目源码构建。
- 请以 LSPosed 上游许可证为准。

## SUSFS

- License: GPL-2.0
- https://gitlab.com/simonpunk/susfs4ksu

## Scene

- Proprietary
- 本项目不修改、不重新分发 Scene APK，只通过其运行时接口和 root shell
  完成 Scene 相关路径整合。

## 说明

原创 shell、WebUI、LSPosed helper 源码：
Copyright (c) 2026 121WW64，MIT License。
如果修改并重新分发，需要声明修改并简要说明修改内容。
