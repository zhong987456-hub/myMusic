# 在 fork 里构建 APK

这个 fork 没有上游的正式签名密钥。构建脚本已做回退处理：
没有签名密钥时自动使用调试签名，GitHub Actions 可以完整跑完，
并把 APK 发布到本仓库的 Releases。

触发方式任选一种：

- 在 Actions 页手动运行 Build 工作流（Run workflow）；
- 向 main 分支推送提交；
- 合并一个 Pull Request 到 main。

注意：调试签名的 APK 可以直接安装试用，
但不能覆盖升级官方正式版。需要正式签名时，
在本仓库 Settings > Secrets and variables > Actions 里配置
SIGNING_PROPERTIES 和 SIGN_KEY 两个密钥即可。
