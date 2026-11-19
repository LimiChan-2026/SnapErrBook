# 手测队列

状态：`待手测` / `VERIFIED` / `FAILED`
失败时统一抓：`adb logcat -d -s CuotiBen:V AndroidRuntime:E | tail -80`

## M-01 安装并启动（T-01a / T-01b）
准备：`app/build/outputs/apk/debug/app-debug.apk`
1. 安装 APK：`adb install -r app-debug.apk`
2. 桌面点击「错题本」启动
3. 看底部是否有 4 个 Tab（拍照 / 错题 / 复习 / 设置）
4. 依次点 4 个 Tab，看内容区标题是否跟着变
5. 切到深色模式（系统设置）再启动一次
预期：启动无崩溃；4 个 Tab 均可见可点；深色模式文字可读
失败时给我：截图 + `adb logcat -d -s CuotiBen:V AndroidRuntime:E | tail -80`

状态：待手测
