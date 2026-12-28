# 芝麻与小窝 🐱

一款温暖可爱的手账 / 日记 Android 应用：在可自定义的稿纸上写写画画、贴贴纸、写字，还能通过坚果云 WebDAV 自动在多台设备间同步。

当前版本：**v0.2.0**

## ✨ 功能

### 📖 手账编辑
- 多图层手账：笔迹、图形、贴纸、文字分层保存，橡皮可跨会话擦除
- 多种画笔与图形工具、分割橡皮、颜色与笔宽选择
- 画布缩放 / 平移，2×2 画布布局，缩放范围 0.5–6 倍
- 贴纸：内置多种表情贴纸；选中贴纸后可在画布任意位置双指缩放 / 旋转 / 移动，底部糖果圆钮操作条（完成 / 复制 / 旋转 / 放大 / 缩小 / 删除）
- 文字工具：支持手写风字体

### 🎨 稿纸
- 内置稿纸：横线、点阵、方格、空白
- **自定义配色稿纸**：自定义底色、线色、间距
- **图片稿纸**：相册选图，支持「整页一张」和「平铺纹理」两种铺法
- 素材页可设置默认稿纸，编辑时可随时更换（笔迹不丢失）

### 🧸 自定义表情
- 从相册选图收进表情库（PNG 透明背景保留）
- 写手账时贴纸面板顶部直接点选贴上，长按可删除

### ☁️ WebDAV 数据同步（坚果云）
- 自动双向同步：写完保存、打开 App 时自动同步；多设备同时修改同一篇时按更新时间**新者胜**
- 同步内容：手账全部图层、自定义表情、自定义稿纸、昵称 / 默认稿纸 / 头像
- 图片按内容 SHA-256 去重上传；删除记墓碑，避免删掉的内容被其他设备同步回来
- 仅 Wi-Fi 自动同步开关；手动「立即同步」随时可用
- 坚果云服务地址默认 `https://dav.jianguoyun.com/dav/`，需填写**应用密码**（非登录密码）

### 💾 本地备份
- 数据库导出为 zip（数据库 + 全部资产文件）
- 从 zip 导入恢复（会覆盖现有内容）

### 📱 界面
- 首页 / 手账列表 / 日历 / 我的 四个 Tab，底部悬浮 Dock
- 「我的」页：头像昵称、素材管理、备份与恢复、关于
- 设置类页面采用二级页导航：从右侧滑入、返回向右滑出，进入二级页自动隐藏底部 Dock
- 素材页顶部胶囊 Tab 切换「表情 / 稿纸」

## 🛠 技术栈

- **语言**：Kotlin
- **UI**：Jetpack Compose + Material 3
- **导航**：Navigation Compose
- **存储**：Room（数据库版本 4）
- **网络**：OkHttp（自实现轻量 WebDAV 客户端：PROPFIND / GET / PUT / MKCOL / DELETE）
- **序列化**：kotlinx-serialization-json
- **图片加载**：Coil
- **最低系统**：Android 8.0（API 26+），targetSdk 34

## 📂 项目结构

```
app/src/main/java/com/nestcat/app/
├── MainActivity.kt          # 入口 Activity
├── NestcatApp.kt            # Application：初始化设置/稿纸注册表/自动同步
├── data/
│   ├── AppDatabase.kt       # Room 数据库与迁移（v4）
│   ├── EntryEntity.kt       # 手账实体（含 syncId）
│   ├── EntryDao.kt          # 手账 DAO
│   ├── CustomEntities.kt    # 自定义表情 / 稿纸 / 同步墓碑实体
│   ├── CustomDaos.kt        # 对应 DAO
│   ├── AppSettings.kt       # SharedPreferences 设置存取
│   └── sync/
│       ├── WebDavClient.kt  # 轻量 WebDAV 客户端
│       ├── SyncEngine.kt    # 双向同步引擎
│       └── ExportImport.kt  # 本地数据库 zip 导出/导入
├── ui/
│   ├── NestcatRoot.kt       # 根导航与底部 Dock 显隐
│   ├── home/                # 首页
│   ├── journal/             # 手账列表
│   ├── calendar/            # 日历
│   ├── editor/              # 手账编辑器（图层引擎/画布/贴纸/稿纸/预览渲染）
│   ├── profile/             # 我的 / 素材 / 备份与恢复 / 关于
│   ├── components/          # 公共组件（Dock、胶囊 Tab、二级页脚手架）
│   ├── common/              # 手账卡片等
│   └── theme/               # 主题配色与字体
└── util/                    # 图片、日期、素材存储、字体等工具
```

## 🔨 构建与安装

需要 JDK 17 和 Android SDK（compileSdk 34）。

```bash
# 编译调试版 APK
./gradlew assembleDebug

# 安装到已连接的设备
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`

> 发布包使用测试签名（debug 构建产物重命名上传），安装时允许「未知来源」即可。

## ☁️ 配置云同步

1. 登录坚果云网页版 → 账户信息 → 安全选项 → 添加**应用密码**
2. 打开 App → 我的 → 备份与恢复
3. 填写 WebDAV 地址（默认已填坚果云地址）、账号、应用密码
4. 点「测试连接」，连通后打开「自动同步」即可

远端目录结构（位于你 WebDAV 根目录的 `Nestcat/` 下）：

```
Nestcat/
├── entries/          # 每篇手账一个 JSON（文件名 = syncId.json）
├── files/            # 图片等二进制资产（按内容 SHA-256 命名去重）
├── stickers.json     # 自定义表情清单
├── papers.json       # 自定义稿纸清单
├── tombstones.json   # 删除墓碑
└── settings.json     # 昵称 / 默认稿纸 / 头像引用
```

## 📝 更新日志

### v0.2.0
- 新增 WebDAV 自动双向同步（坚果云）
- 新增自定义表情（相册选图入表情库）
- 新增自定义稿纸（图片背景 / 自定义配色）
- 设置页重构为一级入口 + 二级页导航
- 新增本地数据库导出 / 导入
- 数据库无损升级至 v4

### v0.1.2
- 修复选中贴纸双指变换乱飘问题
- 选中贴纸操作条改为糖果色圆钮与统一圆头线条图标

### v0.1.1
- 默认稿纸改为空白纸
- 图形工具、分割橡皮、2×2 画布、缩放范围 0.5–6 倍

### v0.1.0
- 首个版本：手账编辑、贴纸、文字、稿纸、日历与列表
