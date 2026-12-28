package com.evenro.eventbooking.core.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** UI 文案抽象：资源文案（可测试、不依赖 Context）或服务端返回的原文。 */
sealed interface UiText {
    data class Res(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val value: String) : UiText
}

fun UiText.resolve(context: Context): String = when (this) {
    is UiText.Res -> if (args.isEmpty()) {
        context.getString(resId)
    } else {
        context.getString(resId, *args.toTypedArray())
    }
    is UiText.Raw -> value
}

@Composable
fun UiText.asString(): String {
    val context = LocalContext.current
    return remember(this, context) { resolve(context) }
}

fun uiTextRes(@StringRes resId: Int, vararg args: Any): UiText = UiText.Res(resId, args.toList())

/** 表单 / 操作提交的互斥状态。 */
sealed interface SubmitState {
    data object Idle : SubmitState
    data object Loading : SubmitState
    data class Error(val message: UiText) : SubmitState
}
