# dPanel Android

> 在已 root 的安卓手机上，用**原生 App** 直接管理**本机** Docker —— 无 WebView、无网页面板、不额外起服务。

本项目是 [donknap/dpanel](https://github.com/donknap/dpanel) 的安卓原生化重写版本：沿用 dPanel 的视觉风格、品牌名与**原版海豚 logo**（从上游仓库 `asset/static/img/logo-small.png` 提取），但代码完全独立实现，不依赖 dpanel 的 Go 后端、React 前端或数据库。App 通过 `su` 调用手机上已有的 docker CLI，直接读写本机 dockerd 的 Unix socket。

![dPanel Android 界面](docs/screenshot.png)

## 功能

| 模块 | 操作 |
| --- | --- |
| 容器 | 列表、启动、停止、重启、查看日志、强制删除 |
| 镜像 | 列表、运行（可填容器名 / 端口映射 / 启动命令）、删除、拉取新镜像 |
| 数据卷 | 列表、删除 |
| 网络 | 列表、删除 |
| 其它 | 自定义 Docker 命令入口、本机 dockerd 连接状态指示 |

所有操作都在 App 内以原生 View 完成，结果通过 `docker --format '{{json .}}'` 解析后渲染，不加载任何网页。

## 运行环境

- Android 8.0 以上（API 26+）
- 已 root，且 root 方案（Magisk / KernelSU / APatch）允许本 App 使用 `su`
- 手机上已运行 dockerd，socket 位于 `/data/docker/run/docker.sock`
- docker CLI 位于 `/mi_ext/docker/bin/docker`（其它路径可修改 `MainActivity.java` 中的常量后重新构建）

本项目**只管理本机 dockerd**，不提供远程 Docker 主机管理功能。

## 安装

下载 [APK](output/dPanel-Android-v1.5.apk) 后安装：

```bash
adb install -r dPanel-Android-v1.5.apk
```

首次进入时如果有 root 授权弹窗（Magisk / KernelSU / APatch），选择允许。状态栏显示绿色「● 已连接本机 dockerd」即表示读取本机 Docker 成功。

APatch 用户如果不想弹窗，可在 root 授权名单中加入 `com.workbuddy.droiddocker`（修改前建议备份 `/data/adb/ap/package_config`）。

## 构建

依赖：JDK 8+、Android SDK Platform 34、Build-Tools 34.0.0。

```bash
export ANDROID_HOME=/path/to/android-sdk
./build.sh 1.5
```

脚本会依次执行 `aapt2 compile/link` → `javac` → `d8` → `zipalign` → `apksigner`，产物为 `output/dPanel-Android-v1.5.apk`。签名密钥不存在时会自动生成，仅用于本地安装，请勿用于正式发布。

## 项目结构

```
.
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/workbuddy/droiddocker/MainActivity.java   # 全部 UI 与命令逻辑
│   └── res/
│       ├── values/strings.xml
│       └── drawable/
│           ├── ic_launcher.png       # dPanel 原版 logo 启动图标
│           └── ic_dpanel_logo.png    # 标题栏内嵌 logo
├── build/
│   ├── fetch_dpanel_logo.py  # 从 GitHub 拉取 dPanel 原版 logo
│   ├── make_icon.py          # 原图生成启动图标 / 内嵌 logo
│   ├── github_push.py        # 通过 GitHub REST API 推送项目
│   └── verify_github.py      # 验证远端仓库内容
├── docs/
│   ├── dpanel-logo-original.png   # donknap/dpanel 原版 logo
│   └── screenshot.png
├── output/dPanel-Android-v1.5.apk
└── build.sh
```

## 权限与隐私

- 不声明网络权限，不上传任何数据
- 所有 Docker 操作在本机通过 root 执行
- 签名私钥、构建中间产物均未纳入版本库

本项目按「原样」提供，不附带任何担保。
