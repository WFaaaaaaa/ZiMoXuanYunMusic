# ZYMusic

Android 音乐播放器，Kotlin + Jetpack Compose。

## 功能

- 本地音乐：扫描手机里的音频文件，搜索、播放、上一首/下一首、进度拖动
- 网易云扫码登录：用网易云音乐 App 扫码登录后，获取自己的歌单并播放
- 暖纸底 + 黑胶橙界面

## 构建

推送到 main 分支后，GitHub Actions 自动云编译，APK 在 Actions 的 Artifacts 和 Releases（latest）里下载。

本地构建需要 JDK 17 与 Gradle 8.7：

```bash
gradle :app:assembleDebug
```

## 说明

- 网易云登录走官方 EAPI 二维码登录流程（unikey + client/login），账号凭证只保存在本机。
- 播放使用你本人账号的权益，VIP 歌曲需要账号本身有相应权益。
- 本项目仅供学习交流，不是网易云音乐官方客户端。
