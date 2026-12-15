# RideTime · 骑时

骑行有时，还车有数。Android 8.0 起，简体中文。

## 本地开发

使用 JDK 17、Android SDK Platform 35、Build Tools 35.0.0 和 Platform Tools。
设置 JAVA_HOME 与 ANDROID_HOME，或在 Android Studio Meerkat 中指定 Gradle JDK 与 SDK。
工程固定 AGP 8.9.2、Gradle 8.11.1（Wrapper 校验 SHA-256）、Kotlin 与 Compose 插件 2.1.21。

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb devices
./gradlew :app:installDebug :app:connectedDebugAndroidTest
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`，包名后缀为 .debug，可与正式版共存。
