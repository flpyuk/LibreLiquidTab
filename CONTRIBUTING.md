# 维护说明

## 同步上游

在干净的 main 工作区使用 Git、Python 3.10+ 和已登录的 GitHub CLI。

```bash
git fetch origin
git pull --ff-only origin main
python3 tools/import_release.py
```

脚本下载最新正式版的唯一 `*-source.zip`，校验 GitHub 提供的 SHA-256，筛除指定资源并与 origin/upstream-source 比较。文件树相同则退出。有变化时只创建本地 candidate/版本号 分支，保留 main 的内容和工作区。若同名分支已存在，请先检查旧候选和附件是否被替换。

1. 查看 `git diff origin/upstream-source candidate/版本号`。核对许可证、资源、二进制、构建脚本和依赖。不得运行未审查的代码。上游 main 有独立提交时，另行对照 upstream.json 中的基线，避免重复导入。
2. 从 main 建立同步分支，使用 `git merge --no-ff candidate/版本号`，逐项处理冲突。保留本分支修复、模块名称、工作流和资源替换。更新 upstream.json、README 和模块版本，只有核对完上游 main 才更新其 SHA。
3. 按 README 构建。针对变更复测目标应用；改动共享逻辑时覆盖多个应用、浅深色、折叠和进程重启。在 PR 记录关联 Issues、实测结果与未验证范围。
4. 审核通过后保留合并历史，将候选分支快进推送至 upstream-source，并将同步分支合入 main。禁止用发布包直接覆盖 main。

## 发布

从已合入 main 且通过验证的提交打带注释的版本标签。用该标签的干净检出构建，单独保管签名密钥。在发布页注明提交、变更、已知问题、APK SHA-256 与签名证书指纹，并链接该标签的完整源码与构建说明。不要只在 Release 附件中提供源码。

## 问题处理

先核对看板上的版本与原报告。复现后在本仓库用 Issue 或 PR 记录关联链接、原因和回归步骤。看板仅索引原帖，关闭本地报告不会改动上游状态。

## 首批上游问题核对（2026-12-20）

- [#27 开发源码](https://github.com/big-dictator/LiquidTab/issues/27) 已在本分支导入 3.0.2。
- [#29 Telegram 误长按](https://github.com/big-dictator/LiquidTab/issues/29) 已修正共享滑块接管手势后未取消计时器的路径。待真机回归。分别切换 Glasmio 和普通模式，短按后等待超过长按阈值、滑动并松手、触摸后取消，均不应再弹出菜单。原地长按应只出现一次菜单。另测其他应用滑动选项卡。
- [#34 APK 签名](https://github.com/big-dictator/LiquidTab/issues/34) 上游 3.0.1 和 3.0.2 的 APK 摘要均匹配各自 GitHub Release 记录。Android Build Tools 37.0.0 的 `apksigner verify --verbose --print-certs` 对两者均返回 v3 通过，证书主题为 Android Debug，证书 SHA-256 均为 `30243771a6f9f2e3574cfce8ef8eb4c72c10de45287b395c455548f292f3cf58`。此结果只描述所下载的两个文件，不证明密钥持有人身份或 APK 与源码一致。
