# LibreLiquidTab

[![Android 构建](https://github.com/flpyuk/LibreLiquidTab/actions/workflows/build.yml/badge.svg)](https://github.com/flpyuk/LibreLiquidTab/actions/workflows/build.yml)
[维护看板](https://github.com/flpyuk/LibreLiquidTab/issues/1) · [报告问题](https://github.com/flpyuk/LibreLiquidTab/issues/new) · [上游 LiquidTab](https://github.com/big-dictator/LiquidTab)

LibreLiquidTab 是 flpyuk 维护的 LiquidTab 社区分支。它通过 LSPosed 为 Android 应用的导航栏等界面添加液态玻璃效果。需要 Android 15 或更高版本。请只启用所需作用域，修改适配设置后重启对应进程。

**当前源码基于 [LiquidTab v3.0.2](https://github.com/big-dictator/LiquidTab/releases/tag/v3.0.2)**。上游发布时的 main 仍为 2.0，因此我们校验并导入了发布附件中的源码。[导入记录](upstream.json)保存了版本、源码包 SHA-256 和已核对的上游 main 提交。

本分支沿用包名 `io.github.offlineglass`。不同签名的安装包不能直接覆盖安装，也不能用同一包名并存。卸载会清除本地设置。当前没有发布 flpyuk 签名的正式 APK。

## 开发与反馈

- [main](https://github.com/flpyuk/LibreLiquidTab/commits/main) 公开日常开发与修复。正式版应从 main 上已验证的提交打标签，发布页链接对应提交，APK 与源码使用同一标签。
- [upstream-source](https://github.com/flpyuk/LibreLiquidTab/tree/upstream-source) 记录经资源筛选的上游快照，供三方合并使用。请从 main 构建。
- [维护看板](https://github.com/flpyuk/LibreLiquidTab/issues/1) 每 3 小时检查上游 main、最新正式版附件及两个仓库的 Issues。发现新包时，Actions 校验摘要并试合并。维护者审核变更和资源授权后再合入 main。详见[维护说明](CONTRIBUTING.md)。
- 报告问题时请附模块版本或提交、设备与系统、LSPosed 版本、目标包名与版本、复现步骤及已脱敏的日志。已有上游报告时请附链接。

[作用域清单](app/xposed-scope.list)包含系统组件。可参考[上游测试版本记录](app/src/main/java/io/github/offlineglass/ui/AppVersions.kt)，具体兼容性取决于系统和目标应用版本。

## 在 Linux x86_64 上构建

准备 JDK 21、Python 3、curl、unzip 和 Android SDK 命令行工具。设置 JAVA_HOME、ANDROID_HOME，并将 sdkmanager 加入 PATH。

```bash
sdkmanager 'platforms;android-37.1' 'build-tools;37.0.0' 'ndk;28.1.13356709'
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/28.1.13356709"
export FLUTTER_SHADER_TOOLS="$HOME/.cache/libreliquidtab/impeller"
bash tools/shader-tools.sh "$FLUTTER_SHADER_TOOLS"
./gradlew :app:assembleDebug
```

着色器工具脚本下载并校验固定版本的 Flutter 引擎工具。构建结果在 `app/build/outputs/apk/debug/`。调试包使用本机调试密钥。

## 来源与许可

感谢 [big-dictator](https://github.com/big-dictator/LiquidTab) 和上游贡献者。液态玻璃实现参考并改编了 [Kyant0 的 AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)，部分效果使用 [NEORUAA 的 Glasmio](https://github.com/NEORUAA/Glasmio)。

项目代码沿用 [GNU GPL v3](LICENSE)。第三方组件与资源见 [NOTICE.md](NOTICE.md) 和 [THIRD_PARTY_ASSETS.md](THIRD_PARTY_ASSETS.md)。应用内原作者资料与赞助二维码指向上游作者。
