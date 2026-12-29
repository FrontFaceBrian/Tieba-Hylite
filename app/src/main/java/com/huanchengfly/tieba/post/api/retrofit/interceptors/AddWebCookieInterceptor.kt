package com.huanchengfly.tieba.post.api.retrofit.interceptors

import com.huanchengfly.tieba.post.api.Header
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ClientUtils
import okhttp3.Interceptor
import okhttp3.Response

object AddWebCookieInterceptor : Interceptor {
    // Attributes that can ride along in a stored cookie
    // string (the getBdussCookie fallback carries Path /
    // Domain / Max-Age / Httponly); they are Set-Cookie
    // directives, not cookies, and must not go back out
    // in a Cookie header.
    private val cookieAttributes = setOf(
        "PATH", "DOMAIN", "MAX-AGE", "EXPIRES",
        "HTTPONLY", "SECURE", "SAMESITE",
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var headers = request.headers
        val httpUrl = request.url
        val body = request.body

        var addCookie = true
        val addCookieHeader = headers[Header.ADD_WEB_COOKIE]
        if (addCookieHeader != null) {
            if (addCookieHeader == Header.ADD_WEB_COOKIE_FALSE) addCookie = false
            headers = headers.newBuilder()
                .removeAll(Header.ADD_WEB_COOKIE)
                .build()
        }

        if (addCookie) {
            headers = headers.newBuilder()
                .removeAll(Header.COOKIE)
                .add(Header.COOKIE, buildWebCookie())
                .build()
        }

        return chain.proceed(
            request.newBuilder()
                .headers(headers)
                .url(httpUrl)
                .method(request.method, body)
                .build()
        )
    }

    // Phase 732: the stored account cookie is whatever the
    // login jar happened to hold. After a clear-data
    // re-login that can be BDUSS+STOKEN only (no BAIDUID),
    // and the getBdussCookie fallback is BDUSS alone; sent
    // verbatim, web endpoints that want the full set --
    // frsBottom_pc for the forum head image among them --
    // answer without the payload and the header silently
    // stays blank. Fill any missing piece from the live
    // account / client id instead of trusting the stored
    // string to be complete.
    private fun buildWebCookie(): String {
        val pieces = LinkedHashMap<String, String>()
        AccountUtil.getCookie()?.let { stored ->
            stored.split(";").forEach { part ->
                val trimmed = part.trim()
                val separator = trimmed.indexOf('=')
                if (separator <= 0) return@forEach
                val name = trimmed.substring(0, separator).trim()
                val value = trimmed.substring(separator + 1).trim()
                if (value.isEmpty()) return@forEach
                if (name.uppercase() in cookieAttributes) return@forEach
                pieces.putIfAbsent(name.uppercase(), "$name=$value")
            }
        }
        listOf(
            "BAIDUID" to ClientUtils.baiduId,
            "BDUSS" to AccountUtil.getBduss(),
            "STOKEN" to AccountUtil.getSToken(),
        ).forEach { (name, value) ->
            if (name !in pieces && !value.isNullOrBlank()) {
                pieces[name] = "$name=$value"
            }
        }
        return pieces.values.joinToString("; ")
    }
}
