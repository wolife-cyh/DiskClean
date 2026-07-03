# 🧹 DiskCleanHelper — 磁盘清理助手

一个跨盘符的 Windows 磁盘垃圾清理工具，采用现代化的 FlatLaf 界面，支持多盘选择、智能扫描、安全清理。

---

## ✨ 功能特性

| 特性 | 说明 |
|------|------|
| 🔀 **多盘符支持** | 下拉切换 C/D/E/F 等任意盘符，系统类目始终清理系统盘，回收站/大文件跟随所选盘 |
| 🔍 **10 类垃圾扫描** | 回收站、Windows 临时文件、用户临时文件、浏览器缓存、Windows 更新缓存、预读取文件、系统日志、缩略图缓存、DirectX 着色器缓存、大文件 |
| ⚡ **并行扫描** | 4 线程池并行扫描所有类目，大幅提升扫描速度 |
| 🛡️ **安全清理** | 大文件默认不勾选，清理前二次确认，不可撤销警告 |
| 🎨 **现代化 UI** | 基于 FlatLaf 的 IntelliJ IDEA 风格界面，自动适配系统深色/浅色模式 |
| 📊 **实时反馈** | 扫描进度、磁盘用量仪表、清理结果摘要 |

---

## 🖥️ 截图

```
┌──────────────────────────────────────────────────┐
│  🧹 磁盘清理助手                    C盘: 已用 180 GB / 总计 256 GB  │
│  💿 [C:\ ▼]                                      ████████████░░░ 70.3%  │
│  C盘 (系统盘) · 智能扫描 · 安全清理                                │
├──────────────────────────────────────────────────┤
│  🗑️ 回收站           □ 已勾选          0 个文件    │
│  清空各盘回收站中的文件                                   │
│  ──────────────────────────────────────────────  │
│  📁 Windows 临时文件  □ 已勾选        128 个文件    │
│  系统盘 Windows\Temp 目录下的临时文件                       │
│  ──────────────────────────────────────────────  │
│  ... (更多类目卡片) ...                              │
├──────────────────────────────────────────────────┤
│  [全 选]  可清理: 2.5 GB    [████████░░]  [🔍 扫描] [🧹 一键清理] │
└──────────────────────────────────────────────────┘
```

---

## 🚀 快速开始

### 环境要求

- **JDK 17** 及以上
- **Maven 3.6** 及以上
- **Windows 10 / 11**（功能依赖 Windows 特定路径和环境变量）

### 构建 & 运行

```bash
# 克隆项目
git clone <repo-url>
cd DiskCleanHelper

# 编译打包（生成 fat JAR）
mvn clean package

# 运行
java -jar target/DiskCleanHelper-1.0.0.jar
```

### 在 IntelliJ IDEA 中打开

1. `File → Open` → 选择 `DiskCleanHelper` 目录
2. 等待 Maven 依赖下载完成
3. 运行 `Main.java` 的 `main()` 方法

---

## 📁 项目结构

```
src/main/java/com/diskcleaner/
├── Main.java                     # 入口：FlatLaf 主题初始化 + 启动窗口
├── core/
│   ├── DiskScanner.java          # 目录递归扫描器（NIO.2 WalkFileTree）
│   ├── LargeFileFinder.java      # 大文件查找器（≥100MB）
│   └── CleanupManager.java       # 清理引擎（文件/目录删除）
├── model/
│   ├── CleanCategory.java        # 10 种清理类目定义 + 动态路径解析
│   └── ScanItem.java             # 单个文件/目录的数据模型
└── ui/
    ├── MainWindow.java           # 主窗口：盘符选择、扫描/清理、状态栏
    ├── CategoryCard.java         # 类目卡片组件（图标+进度+勾选）
    ├── LargeFilePanel.java       # 大文件表格面板（按大小排序）
    └── ResultDialog.java         # 清理结果弹窗
```

---

## 🔧 盘符切换逻辑

| 类目 | 选择 C:（系统盘） | 选择 D:（非系统盘） |
|------|:--:|:--:|
| Windows 临时文件 / 更新缓存 / 预读取 / 日志 | `C:\Windows\...` | `C:\Windows\...`（始终系统盘） |
| 用户临时文件 | `%TEMP%` | `%TEMP%` + `D:\Temp` |
| 浏览器缓存 / 缩略图缓存 / D3D 缓存 | `%LOCALAPPDATA%\...` | `%LOCALAPPDATA%\...`（环境变量） |
| 回收站 | `C:\$Recycle.Bin` | `D:\$Recycle.Bin`（跟随选择） |
| 大文件扫描 | 扫描 `C:\` | 扫描 `D:\`（跟随选择） |

> 系统类目（Windows 相关）始终清理系统盘，因为它们只存在于 Windows 安装盘。回收站和大文件扫描是盘符相关的，会跟随用户选择。

---

## 🛠️ 技术栈

| 层级 | 技术 |
|------|------|
| 语言 | Java 17 |
| 构建 | Maven + maven-shade-plugin（Fat JAR） |
| UI | Swing + [FlatLaf 3.5.4](https://github.com/JFormDesigner/FlatLaf) |
| 文件操作 | `java.nio.file`（NIO.2） |
| 并发 | `ExecutorService` 固定 4 线程池 |

---

## ⚠️ 注意事项

- **删除操作不可撤销**，清理前会弹出确认对话框
- **大文件默认不勾选**，需要手动勾选后才会被清理
- 扫描会跳过无权限访问的目录（静默跳过）
- 大文件扫描会跳过 `Windows`、`Program Files`、`ProgramData`、`node_modules`、`.git` 等系统/工程目录
- 非系统盘的大部分系统类目（如 Windows Temp）不会产生任何结果，这是正常行为

---

## 📄 许可证

Apache License 2.0

---

## 👤 作者
CYH-WOLIFE
DiskCleanHelper — 让 Windows 磁盘清理更简单、更安全。
