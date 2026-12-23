package com.huanchengfly.tieba.post.models

import androidx.compose.runtime.Immutable

@Immutable
data class SignDataBean(
    val forumName: String,
    val forumId: String,
    val userName: String,
    val tbs: String,
    val canUseMSign: Boolean = false
)