# 维护说明

## 提交约定

本分支的所有新提交遵循 Conventional Commits，标题采用 `type(scope): description`，作用域可省略。示例包括 `feat(ui): add maintainer donation code`、`fix(chatgpt): resolve reordered outline arguments` 和 `chore(release): prepare version 3.0.2-libre.2`。保留上游已有提交的原始标题。

## 同步上游

在干净的 main 工作区使用 Git、Python 3.10+ 和已登录的 GitHub CLI。

```bash
git fetch origin
git pull --ff-only origin main
python3 tools/import_release.py
```

脚本下载最新正式版的唯一 `*-source.zip`，校验 GitHub 提供的 SHA-256，筛除指定资源并与 origin/upstream-source 比较。文件树相同则退出。有变化时只创建本地 candidate/版本号 分支，保留 main 的内容和工作区。若同名分支已存在，请先检查旧候选和附件是否被替换。

1. 查看 `git diff origin/upstream-source candidate/版本号`。核对许可证、资源、二进制、构建脚本和依赖。不得运行未审查的代码。上游 main 有独立提交时，另行对照 upstream.json 中的基线，避免重复导入。
2. 从 main 建立同步分支，使用 `git merge --no-ff -m "chore(upstream): merge LiquidTab 版本号" candidate/版本号`，逐项处理冲突。保留本分支修复、模块名称、工作流和资源替换。更新 upstream.json、README 和模块版本，只有核对完上游 main 才更新其 SHA。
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

## 2027-01-01 上游问题跟进

以下测试使用 Android 16、LibreLiquidTab 3.0.2-libre.5-dev。

- 网易云音乐 9.6.50 首页推荐页的迷你播放器移出原生父容器后，点击歌名会打开下方歌单。修复后在同一位置点击进入歌曲页，切到我的再返回首页，点击封面也能进入歌曲页。播放、暂停和队列按钮分别生效。复测时还需确认心动全屏播放器和侧栏不受透明触摸层遮挡。
- [#39 QQ 首页](https://github.com/big-dictator/LiquidTab/issues/39) 仅识别原生 QQTabLayout 下的三格或四格标签。检查含频道的四格布局时，依次切换联系人、动态和消息，确认选中位置正确。进入会话和打开侧边栏时，玻璃底栏应让出触摸。在 QQ 9.5.5 上逐项点击四个标签，并从消息拖到联系人，高亮与原生选中项一致。上游报告的 9.3.95 及三格布局仍待验证。
- [#40 小红书使用时系统界面重启](https://github.com/big-dictator/LiquidTab/issues/40) 附件中 1 月 1 日 11:01:56 的崩溃发生在 vivo Android 16 的 SystemUI，窗口转场的 `modifyPosChangedAnimation` 读取空的 `Rect`。其他备份也有 `ActiveTransition.toString` 异常。日志中多份文件记录了同一次崩溃，且多个模块配置了 SystemUI 作用域，现有堆栈不足以归因。在一加手机上用小红书 9.61.0 与桌面往返五轮，SystemUI 进程未重启。
  - 复测时记录崩溃前的具体动作和时间，尤其是从小红书返回桌面、切换任务或进入小窗。
  - 保持系统和应用版本不变，先只给本模块勾选小红书，再单独对比启用 SystemUI 作用域的结果。每轮重启设备使作用域生效。记录其他影响系统界面的模块是否启用。
  - 反馈时只附脱敏后的进程名、异常和首段调用栈。避免公开含设备标识、应用清单或个人信息的完整日志包。

## 2026-12-26 上游问题跟进

在仓库根目录执行 `bash tools/tests/navigation.sh` 可运行五组独立测试，需安装 Kotlin/JVM 命令行工具。测试使用模拟回调、标签和布局尺寸。下列步骤用于对应应用的实机回归。

- [#36 新版 ChatGPT、X 和抖音精选](https://github.com/big-dictator/LiquidTab/issues/36) 缺少具体应用版本。ChatGPT 诊断文件新增 `appVersion` 和 `moduleVersion`，复测时按下文检查核心接口。X 和抖音精选待验证。
- [#37 番茄免费小说 7.4.9.32](https://github.com/big-dictator/LiquidTab/issues/37) 从书城直接点我的，再快速切换书架和我的。检查原生标题短暂多选、未选或保留旧状态时高亮能否跟随页面。若原生页面拒绝跳转，半秒后检查高亮是否回到实际选项。
- [#38 折叠屏和原生控件](https://github.com/big-dictator/LiquidTab/issues/38) 按报告中的外屏和内屏布局分别冷启动，再反复折叠和展开。
  - 哔哩哔哩 9.24.0 依次点击或拖到动态、会员购、我的，按返回键回首页。检查滑块与页面同步。切换单双行顶栏后点击搜索、头像和频道，竖屏视频打开评论时检查弹幕框隐藏，关闭后恢复。
  - 高德地图 17.06.0 在外屏检查胶囊右侧残影，在内屏确认底栏和底部模糊只覆盖左侧卡片，右下地图按钮可见可点。
  - 小红书首页等待搜索胶囊延迟出现，分别测试顶部和分离搜索。回到首页后应保留一个可用的搜索入口。
  - 网易云音乐 9.6.45 核对推荐、发现、漫游、笔记和我的，逐个检查标题、点击和高亮。切回旧版四格布局时验证隐藏设置没有被改写。

### Android 16 实测记录（3.0.2-libre.4-dev）

| 应用 | 验证结果 | 待覆盖场景 |
|---|---|---|
| ChatGPT 1.2026.356 | 核心接口通过。抽屉搜索和设置可用，收起后玻璃底栏恢复，聊天、dot、探索均能切换。 | 五项可选渐变接口未匹配。 |
| 哔哩哔哩 9.23.0 | 旧版 TabHost 点击、拖动和返回首页正常。竖屏评论打开时原生弹幕栏隐藏，关闭后恢复。 | 9.24.0 Compose 底栏和折叠切换。 |
| 高德地图 17.03.0.2008 | 在手机上创建独立虚拟屏。2248×2480、442 dpi 下左卡、底栏和底部模糊均从 x=33 开始，宽 978 px。1140×2616、520 dpi 下底栏居中，宽 1010 px。大屏任务移回手机后底栏重新居中。 | 17.06.0 和实体折叠屏。 |
| 小红书 9.59.0 | 首页仅一个搜索入口，点击后进入搜索页，返回后未重复。 | 本机为图片按钮，未复现延迟出现的文字胶囊。 |
| 网易云音乐 9.6.40 | 复现原生栏残留。加入首页、搜索、小宝、笔记、我的这组标题后，五项逐一点击，高亮与原生选中项一致。 | 9.6.45 的另一组五格标题。 |

## 生成正式包

使用 README 中的 Temurin 21、Android 和 Flutter 环境，在对应提交的干净工作区执行 `./gradlew :app:assembleRelease`。产物为 `app/build/outputs/apk/release/app-release-unsigned.apk`。使用 Android SDK Build Tools 37 的 apksigner 在仓库外签名并验证。示例中的环境变量仅指向本机密钥库文件及目标 APK 路径。

```bash
apksigner sign --ks "$RELEASE_KEYSTORE" --ks-key-alias libreliquidtab \
  --out "$SIGNED_APK" app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify --verbose --print-certs "$SIGNED_APK"
zipalign -c -P 16 4 "$SIGNED_APK"
```

签名证书必须与 README 中的指纹一致。不要将密钥、口令或调试签名用于公开分发。Release 附上签名 APK、SHA256SUMS 和使用原始上游附件生成的 source-audit.csv。

## ChatGPT 适配回归

在 Android 16、ChatGPT 1.2026.349 上验证了首次扫描、缓存冷启动、聊天与探索往返、输入框和搜索框的玻璃渲染。部分可选阴影与渐变接口未匹配。测试新版本时，用 JDK 21 对本地 ChatGPT 安装包进行以下检查，APK 和设备数据均留在仓库外。

```bash
classes=$(mktemp -d)
javac -d "$classes" app/src/main/java/io/github/offlineglass/hook/adapters/chatgpt/ChatGptNativeContract.java tools/tests/ChatGptContractTest.java
java -cp "$classes" io.github.offlineglass.hook.adapters.chatgpt.ChatGptContractTest /path/to/base.apk /path/to/split_orbit.apk
```

传入 base.apk 和实际包含代码的 split APK。核心接口缺失时测试失败，可选接口单独列出。实机还需检查 `Android/data/com.openai.chatgpt/files/liquidtab-chatgpt-status.txt` 中的 `contract`、`bottomBarRender` 和 `material.COMPOSER`，并确认底栏可切换。
