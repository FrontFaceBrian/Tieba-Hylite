package com.huanchengfly.tieba.post.models

import androidx.compose.runtime.Immutable

import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class ThreadHistoryInfoBean(
    val isSeeLz: Boolean = false,
    val pid: String? = null,
    val forumName: String? = null,
    val floor: String? = null,
) : BaseBean()