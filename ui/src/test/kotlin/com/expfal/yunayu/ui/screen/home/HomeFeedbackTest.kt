package com.expfal.yunayu.ui.screen.home

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** 首页全局反馈条错误文案精确匹配测试。 */
class HomeFeedbackTest {

    @Test
    fun `known error messages are classified as error`() {
        assertTrue(isHomeErrorMessage("操作失败，请重试"))
        assertTrue(isHomeErrorMessage("刚才没记上，再试一次"))
    }

    @Test
    fun `success and unrelated messages are not classified as error`() {
        assertFalse(isHomeErrorMessage("已删除"))
        assertFalse(isHomeErrorMessage("已删除 3 笔记录"))
        assertFalse(isHomeErrorMessage("已更新 2 笔分类"))
        assertFalse(isHomeErrorMessage("已记下 · 本周还可花 ¥120.00"))
        assertFalse(isHomeErrorMessage(""))
        assertFalse(isHomeErrorMessage("操作失败"))
    }
}
