# 地铁到站提醒（Android MVP）

## 功能
- 输入从当前时刻开始还需经过的站数（1–30）。
- 使用手机运动传感器检测“运行 → 停稳”，每次状态转换计为一站。
- 到达目标站后发送系统通知并震动。
- 使用前台服务，切到后台后仍持续监听。

## 仅用手机编译 APK（GitHub Actions）
1. 在手机浏览器打开 https://github.com/ 并登录/注册账号。
2. 创建一个新的 Repository，建议命名为 `MetroStopReminder`，选择 Private 或 Public 均可。
3. 将本项目全部文件上传到仓库根目录（包括隐藏目录 `.github`）。
4. 打开仓库的 **Actions** 页面，允许启用 Actions。
5. 在 `Build Android APK` 工作流中点击 **Run workflow**（如果 push 到 main，也会自动构建）。
6. 等待工作流显示绿色成功；打开本次运行页面，在 **Artifacts** 区域下载 `MetroStopReminder-debug-apk`。
7. 解压下载的 artifact，找到 `app-debug.apk`，点击安装。若系统提示，允许浏览器/文件管理器安装未知来源应用。

## 构建环境
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Gradle 8.9
- JDK 17
- compileSdk 35

## 当前算法限制
这是用于验证交互和传感器链路的 MVP，不是可靠的列车定位系统。当前以线性加速度 RMS 阈值识别运行/停稳，手机放置位置、设备传感器差异、列车平稳运行、区间临停和换乘步行都可能造成漏计或误计。请先在熟悉线路上测试，不要把它作为唯一的下车依据。

## 注意
- 首次启动时允许通知权限。
- Android 厂商的电池优化可能终止后台服务；测试时需允许应用后台运行/不受限制。
- 该版本是未签名的 debug APK，适合个人测试，不适合公开分发。
