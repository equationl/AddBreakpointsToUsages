package com.equationl.breakpoint

import com.equationl.breakpoint.util.PsiUtils
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Document
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import com.intellij.usages.Usage
import com.intellij.usages.UsageView
import com.intellij.usages.impl.UsageViewImpl
import com.intellij.xdebugger.XDebuggerManager
import com.intellij.xdebugger.breakpoints.XLineBreakpointType
import com.intellij.xdebugger.breakpoints.XBreakpointProperties
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.diagnostic.Logger
import com.intellij.usages.UsageInfo2UsageAdapter
import com.intellij.psi.PsiElement

class AddBreakpointsToUsagesAction : AnAction() {
    private val logger = Logger.getInstance(AddBreakpointsToUsagesAction::class.java)

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val dataContext = e.dataContext

        // 获取 Usage View 相关数据
        val usageView = dataContext.getData(UsageView.USAGE_VIEW_KEY) as? UsageViewImpl
        if (usageView == null) {
            logger.warn("Could not get usage view from context")
            return
        }

        // 获取当前选中的 usages，如果没有选中任何内容，则获取所有当前显示的 usages
        val selectedUsages = usageView.selectedUsages
        val usages = selectedUsages.ifEmpty {
            // 如果没有选中任何内容，使用所有可见的 usages
            usageView.usages
        }

        if (usages.isEmpty()) {
            showNotification(project, "No usages found to add breakpoints.")
            return
        }

        var successCount = 0

        ApplicationManager.getApplication().invokeLater {
            ApplicationManager.getApplication().runWriteAction {
                for (usage in usages) {
                    if (addBreakpointToUsage(project, usage)) {
                        successCount++
                    }
                }

                showNotification(project, "Added $successCount breakpoints.")
            }
        }
    }

    /**
     * 为单个 usage 添加断点
     */
    private fun addBreakpointToUsage(project: Project, usage: Usage): Boolean {
        try {
            // 尝试从 Usage 获取 PSI 元素
            val sourcePsiElement = if (usage is UsageInfo2UsageAdapter) {
                usage.element
            } else {
                null  // 对于其他类型的 Usage，我们可能无法直接获取 PSI 元素
            }

            if (sourcePsiElement == null || !sourcePsiElement.isValid) {
                return false
            }

            // 使用工具类找到最近的可执行父元素
            val executableElement = PsiUtils.findNearestExecutableParent(sourcePsiElement)
            val psiFile = executableElement.containingFile ?: return false
            val virtualFile = psiFile.virtualFile ?: return false

            // 检查是否是可编辑的源文件（跳过 jar/class 文件）
            if (virtualFile.isDirectory ||
                virtualFile.extension?.lowercase() in listOf("class", "jar", "zip")) {
                return false
            }

            // 获取文档和行号
            val document = FileDocumentManager.getInstance().getDocument(virtualFile) ?: return false
            val elementOffset = executableElement.textOffset
            val lineNumber = document.getLineNumber(elementOffset)

            // 验证行是否有效（非空行或纯注释行）
            if (isValidCodeLine(document, lineNumber)) {
                val breakpointManager = XDebuggerManager.getInstance(project).breakpointManager

                // 获取行断点类型
                val lineBreakpointType = com.intellij.xdebugger.XDebuggerUtil.getInstance()
                    .findBreakpointType(XLineBreakpointType::class.java)

                if (lineBreakpointType == null) {
                    logger.warn("Could not find line breakpoint type")
                    return false
                }

                // 创建默认的断点属性
                val breakpointProperties = lineBreakpointType.createBreakpointProperties(virtualFile, lineNumber)

                // 使用Java反射来调用方法，避免Kotlin泛型问题
                val method = breakpointManager.javaClass.getMethod(
                    "addLineBreakpoint",
                    XLineBreakpointType::class.java,
                    String::class.java,
                    Int::class.java,
                    com.intellij.xdebugger.breakpoints.XBreakpointProperties::class.java
                )

                val breakpoint = method.invoke(
                    breakpointManager,
                    lineBreakpointType,
                    virtualFile.url,
                    lineNumber,
                    breakpointProperties
                ) as com.intellij.xdebugger.breakpoints.XLineBreakpoint<*>

                return breakpoint != null
            }
        } catch (e: Exception) {
            logger.warn("Failed to add breakpoint for usage: ${e.message}", e)
        }

        return false
    }

    /**
     * 检查给定行是否是有效的代码行（非空行或注释行）
     */
    private fun isValidCodeLine(document: Document, lineNumber: Int): Boolean {
        if (lineNumber < 0 || lineNumber >= document.lineCount) {
            return false
        }

        val lineStartOffset = document.getLineStartOffset(lineNumber)
        val lineEndOffset = document.getLineEndOffset(lineNumber)

        if (lineStartOffset >= lineEndOffset) {
            return false // 空行
        }

        val lineText = document.getText(TextRange(lineStartOffset, lineEndOffset))
        val trimmedLine = lineText.trim()

        // 检查是否是注释行
        // 跳过单行注释
        if (trimmedLine.startsWith("//")) {
            return false
        }

        // 检查是否是多行注释的开始或中间部分
        if (trimmedLine.startsWith("/*") || trimmedLine.startsWith("*") || trimmedLine.endsWith("*/")) {
            return false
        }

        // 检查是否为空或只有空白字符
        return trimmedLine.isNotEmpty()
    }

    private fun showNotification(project: Project, message: String) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup("Breakpoint Plugin Notifications")
            .createNotification(message, NotificationType.INFORMATION)
            .notify(project)
    }

    override fun update(e: AnActionEvent) {
        val project = e.project
        val usageView = e.dataContext.getData(UsageView.USAGE_VIEW_KEY)

        // 设置操作可见性 - 在有项目和Usage View时可见
        e.presentation.isEnabledAndVisible = project != null && usageView != null
    }
}