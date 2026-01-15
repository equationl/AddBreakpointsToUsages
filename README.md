# Add Breakpoints to Usages

一个 IntelliJ Platform 插件，允许用户在 Find Usages 结果中右键菜单添加断点。

## 功能

- 在 Find Usages 结果窗口中右键菜单添加 "Add Line Breakpoints to All Usages" 选项
- 点击后自动在所有选中的 usage 所在的源代码行上添加标准的行断点
- 如果没有选中任何 usage，则对所有显示的 usage 添加断点
- 仅处理可编辑的源文件（跳过 jar/class/decompiled 文件）
- 跳过无效行（如空行、纯注释行），若无法设置断点则静默跳过
- 使用 IDEA 官方的 XBreakpointManager 添加断点（兼容新调试器架构）
- 操作完成后，在右下角显示通知："Added N breakpoints."（N 为实际成功数量）
- 仅为 Usage View 窗口中过滤后的结果添加断点

## 安装

1. 下载插件 ZIP 文件（从 Releases 页面）
2. 打开 IntelliJ IDEA
3. 进入 `File` → `Settings` → `Plugins`
4. 点击齿轮图标 → `Install Plugin from Disk...`
5. 选择下载的 ZIP 文件
6. 重启 IDE

## 使用方法

1. 在代码中选择一个符号（变量、方法等）
2. 执行 "Find Usages"（`Alt+F7`）
3. 在打开的 "Find" 工具窗口中：
   - **可选**：选择特定的用法（按住 Ctrl 或 Shift 选择多个）
   - **右键菜单**：在结果列表中右键点击，选择 "Add Line Breakpoints to All Usages"
4. 插件将在所有选中的用法位置（或如果没有选择任何内容，则在所有用法位置）添加断点，并显示成功添加的数量

## 技术细节

- 语言：Kotlin
- 构建工具：Gradle（使用最新 IntelliJ Platform Gradle Plugin）
- 最低兼容版本：IntelliJ IDEA 2025.1+
- 不依赖外部库（仅使用 IntelliJ 平台 API）

## 系统要求

- IntelliJ IDEA 2025.1 或更高版本
- Java 21 或更高版本

---

**声明：本项目的所有代码和文档均由 AI 生成。**