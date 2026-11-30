# MI band

安卓手机上的小米穿戴设备模拟器：把手环、手表的官方固件放进 QEMU 里跑，在手机上直接看到、摸到真实的表盘和系统。

- 原生安卓 App（Kotlin + Material Design 3），不是网页
- 模拟核心：[qemu-miwear](https://github.com/AstralSightStudios/qemu-miwear)（QEMU 11.1.2 的小米 Vela / BES 芯片分支），交叉编译为 Android 可执行文件随 APK 发布
- APK 内置 4 台设备的官方固件，装好即可开机
- 制作人：**bilibili 在下张昊**
- 基于 [MirageDroid](https://github.com/Sakurakilove/mirage-droid)（作者：朝歌，AGPL-3.0）修改

## 支持的设备

| 设备 | 代号 | 芯片 | 屏幕 | 内置固件 | 状态 |
|---|---|---|---|---|---|
| 小米手环 11 NFC | q66nfc | BES best1503 | 212×520 | 4.100.139 | 可用 |
| 小米手环 10 Pro | p67 | best1503 | 336×480 | 3.101.043 | 可用 |
| REDMI Watch 6 | p65 | best1502p | 432×514 | 3.100.043 | 0.4.0 新增，可触屏、带表冠和电源键 |
| 小米手环 10 | o66 | best1503 | 212×520 | 3.1.33 | 无法开机（手机上黑屏，桌面 QEMU 能开机，原因未查明） |

qemu-miwear 还支持小米手环 11、手环 9、手环 9 Pro、REDMI Watch 7、小米手表 S5，App 里已有这些机型的配置，导入对应官方 OTA 包即可尝试。

## 功能

- 设备列表：搜索、按已安装/未安装/运行中筛选，一键安装内置 ROM、启动、管理
- 设备页：实时画面，直接触摸操作；手环熄屏后轻点即唤醒，手表点亮按表冠
- 手表表身上的实体按键可直接按（按住多久就是多久），也可在「模拟按键」里单击/长按
- 手势：单击、长按、上下左右滑、返回
- 全屏：沉浸式，可选只显示屏幕或带表壳，双指下滑或点角落按钮退出
- 截图（保存到相册「Pictures/MI band」）、电量与充电模拟
- 控制台：运行日志、UART0/1/2、QEMU 日志，可向 NSH 输入命令；复制、导出 zip
- 设备设置：重新安装内置 ROM、恢复出厂设置、删除设备
- 开机诊断：每 15 秒记录一次 CPU 位置（PC/LR/异常），记录画面连接、复位与核心退出
- 运行时前台服务：切到后台或手机熄屏时模拟不被系统暂停或杀掉
- 支持手机（arm64-v8a）与电脑上的安卓模拟器（x86_64，如 Android Studio 自带模拟器）

## 工作原理

```
官方 OTA 包 ──导入──> 固件目录（vela_ap.bin、vela_resource.bin …）
                │
        devlib（C，JNI）按设备生成存储镜像：NOR、528 MB NAND（romfs / YAFFS2 / littlefs）、出厂数据
                │
   libqemu-system-arm.so（qemu-miwear，Android 可执行文件）  -M miwear,profile=<代号>
                │                │                  │
              VNC（画面/触摸）   QMP（按键/电量/截图/诊断）  串口 socket（控制台）
                └────────────── App（Kotlin）──────────────┘
```

## 构建

需要 x86_64 Linux（Debian/Ubuntu）和网络。

```bash
# 1. 准备环境：JDK 17、Android SDK/NDK、Gradle，并从公开固件仓库下载 4 个 ROM（校验 SHA-256）
bash tools/dev/setup-env.sh

# 2.（可选）放入签名密钥，生成的 APK 才能覆盖安装已发布的版本
cp /path/to/MI-band-signing.keystore keystore/debug.keystore

# 3. 构建 APK 并跑单元测试；结果在 /tmp/mi-upload/MI-band-<版本>.apk
bash tools/dev/build-apk.sh
```

也可以直接用 Gradle：`./gradlew :app:assembleDebug -PmiFirmwareDir=/tmp/mi-assets -PmiNativeLibDir=/tmp/mi-native`
（不传这两个参数时 APK 不含 ROM 和模拟核心，只能导入固件、不能启动）。

模拟核心已预编译在 `prebuilt/`（arm64 与 x86_64，Android 8 / API 26 起）。要从源码重编：

```bash
bash tools/dev/setup-env.sh --host-qemu       # 另外编译桌面版 QEMU 与 mkdevice，用于固件测试
bash tools/dev/build-core.sh arm64            # 或 x86_64；结果写回 prebuilt/
```

签名密钥不在仓库里（见 `.gitignore`），请自行妥善保存，泄露后别人能签出可覆盖安装的 APK。

## 目录

| 路径 | 内容 |
|---|---|
| `app/` | Android App：`ui/` 界面，`emu/` 会话与 QEMU 启动，`net/` VNC/QMP/控制台协议，`data/` 设备与固件数据 |
| `app/src/main/cpp/` | JNI 封装（libmiragedroid.so） |
| `core/devicelib/` | 固件导入与存储镜像生成（C，也编译成桌面 CLI `mkdevice`） |
| `core/ndk/` | qemu-miwear 的 Android NDK 交叉编译脚本与补丁 |
| `prebuilt/` | 预编译的 Android 模拟核心 |
| `tools/dev/` | 环境恢复、构建、上传与固件调试脚本（`repro-boot.py` 用桌面 QEMU 复现 App 的启动） |
| `docs/` | 设备参数、架构、合规说明 |

## 许可与致谢

- 本项目：AGPL-3.0（见 `LICENSE`），源自 [MirageDroid](https://github.com/Sakurakilove/mirage-droid)
- [qemu-miwear](https://github.com/AstralSightStudios/qemu-miwear) 与 QEMU：GPL-2.0
- 固件来源：[MiWearFirmwareArchives](https://github.com/AstralSightStudios/MiWearFirmwareArchives)、[Miband-qemu-simulator](https://github.com/DDlhy/Miband-qemu-simulator)
- GLib、GNU libiconv：LGPL-2.1+；pixman、miniz：MIT；littlefs：BSD-3-Clause
- Material Components for Android、AndroidX、Material Symbols 图标：Apache-2.0

本项目与小米公司无关，仅供学习与研究。固件版权归小米所有。
