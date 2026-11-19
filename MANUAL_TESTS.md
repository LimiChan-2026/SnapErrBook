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

## M-02 底部导航与返回栈（T-22）
准备：已安装 latest debug APK
1. 启动后默认在「拍照」
2. 依次点「错题」→「复习」→「设置」→「拍照」
3. 按一次返回键
4. 再按一次返回键
预期：4 页都能打开且标题正确；返回键不会闪退；第 3 步后仍停在应用内或按系统预期退出
失败时给我：截图 + `adb logcat -d -s CuotiBen:V AndroidRuntime:E | tail -80`

状态：待手测

## M-03 内置样题垂直切片（T-23）
准备：已安装 latest debug APK；首次启动
1. 打开 App → 停在「拍照」页
2. 点「用内置样题体验」
3. 等待识别（首次可能 2–5s）
4. 看是否自动跳到「错题」页
5. 看列表是否有 3 道题（1. 计算 2+3 的值 / 2. 计算 7×8 的值 / 3. 求 12÷4 的值）
预期：3 道题出现且题干含答案行；杀进程重开列表仍在
失败时给我：截图 + `adb logcat -d -s CuotiBen:V AndroidRuntime:E | tail -80`

状态：待手测
