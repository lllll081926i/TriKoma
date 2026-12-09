package com.maxwai.nclientv3.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 全局认证状态变更广播源（单一真源）。
 * 任何凭据保存、刷新、失效、登出或用户信息拉取完成都会递增 authVersion，
 * 供设置页、收藏页、详情页、评论页、随机页等即时响应刷新。
 */
object AuthStateStore {
    private val _authVersion = MutableStateFlow(0)
    val authVersion: StateFlow<Int> = _authVersion.asStateFlow()

    @JvmStatic
    fun notifyChanged() {
        _authVersion.update { it + 1 }
    }
}
