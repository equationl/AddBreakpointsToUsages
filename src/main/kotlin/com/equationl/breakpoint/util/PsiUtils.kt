package com.equationl.breakpoint.util

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.psi.PsiNamedElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.openapi.diagnostic.Logger

/**
 * 工具类，用于处理不同语言的 PSI 元素
 */
object PsiUtils {
    private val logger = Logger.getInstance(PsiUtils::class.java)

    /**
     * 获取 PSI 元素的有效行号
     */
    fun getElementLineNumber(element: PsiElement): Int? {
        try {
            val psiFile = element.containingFile ?: return null
            val document = psiFile.viewProvider.document ?: return null
            val offset = element.textOffset
            return document.getLineNumber(offset)
        } catch (e: Exception) {
            logger.warn("Could not determine line number for element: ${element.text}", e)
            return null
        }
    }

    /**
     * 检查 PSI 元素是否代表可执行代码行
     */
    fun isExecutableCode(element: PsiElement): Boolean {
        // 检查元素是否是命名元素（如方法、变量等）
        if (element is PsiNamedElement) {
            return true
        }

        // 检查是否是语句或表达式
        val elementType = element.node.elementType.toString().lowercase()
        return when {
            elementType.contains("statement") -> true
            elementType.contains("expression") -> true
            elementType.contains("assignment") -> true
            elementType.contains("call") -> true
            else -> false
        }
    }

    /**
     * 获取最接近的父级可执行元素
     */
    fun findNearestExecutableParent(element: PsiElement): PsiElement {
        var current: PsiElement? = element
        while (current != null) {
            if (isExecutableCode(current)) {
                return current
            }
            current = current.parent
        }
        return element
    }
}