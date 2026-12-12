# ZYMusic

Android 音乐播放器，Kotlin + Jetpack Compose。

## 功能

- 本地音乐：扫描手机里的音频文件，搜索、播放、上一首/下一首、进度拖动
- 网易云扫码登录：用网易云音乐 App 扫码登录后，获取自己的歌单并播放
- 网易云推荐歌单、热门搜索、歌曲/专辑/歌手/歌单搜索
- 专辑与歌手详情、收藏歌单、最近播放、我喜欢
- 全屏播放页与大字歌词页，支持收藏、播放队列、随机/顺序/单曲循环
- 设置页卡片选择播放音质与音效，图片内存与磁盘缓存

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
