# Changelog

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
