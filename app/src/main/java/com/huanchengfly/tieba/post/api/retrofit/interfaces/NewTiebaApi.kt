package com.huanchengfly.tieba.post.api.retrofit.interfaces

import com.huanchengfly.tieba.post.api.Header
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.ForumGuideBean
import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.api.models.MsgBean
import com.huanchengfly.tieba.post.api.models.ThreadStoreBean
import com.huanchengfly.tieba.post.api.retrofit.ApiResult
import com.huanchengfly.tieba.post.utils.AccountUtil
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import retrofit2.Call
import retrofit2.http.Field
import retrofit2.http.Header as HeaderParam
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Headers
import retrofit2.http.POST


interface NewTiebaApi {
    // Phase 621: msg/atMe on the V22 message stack like replyMe
    // (620); store calls on the V22 classic form stack
    // (RetrofitTiebaApi.FORM_TIEBA_API); agreeMe moved to the
    // protobuf stack (OfficialProtobufTiebaApi), as in Oolong.
    // Oolong's reminder sends no business fields of its own; the
    // common-param interceptor fills the form body.
    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/s/msg")
    fun msg(): Call<MsgBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/s/msg")
    fun msgFlow(): Flow<MsgBean>

    // Phase 730: pre-save probe for a candidate login. The
    // regular calls read credentials from the current
    // account via interceptors, so they cannot vet a login
    // that has not been saved yet; explicit fields win over
    // the common-param interceptor (it skips names already
    // in the form body) and an explicit client_user_token
    // header wins over the common-header interceptor. No
    // FORCE_LOGIN: the candidate is not the current account
    // yet, and being rejected is exactly the signal the
    // caller wants.
    // Phase 734: probe with replyme, the exact request the
    // messages page makes, not /c/s/msg. In an app clone
    // the captcha page still jumped back as "logged in"
    // after 730 -- the msg probe is more lenient than
    // replyme, so prematurely captured credentials passed
    // it while the messages page rejected them. Same
    // business fields as replyMeFlow below.
    // Phase 736: explicit candidate z_id too. Without it
    // the common-param interceptor filled z_id from the
    // CURRENT account -- empty in a fresh app clone, or
    // the previous account's -- so the probe sent a
    // credential set that never exists after saving and
    // could fail a finished login, stranding the user
    // on the captcha page.
    @POST("/c/u/feed/replyme")
    @FormUrlEncoded
    fun replyMeProbeFlow(
        @HeaderParam(Header.CLIENT_USER_TOKEN) uid: String,
        @Field("BDUSS") bduss: String,
        @Field("stoken") sToken: String,
        @Field("z_id") zId: String?,
        @Field("pn") page: Int = 1,
        @Field("uid") uidField: String = uid,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Flow<MessageListBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/f/post/threadstore")
    @FormUrlEncoded
    fun threadStore(
        @Field("rn") pageSize: Int,
        @Field("offset") offset: Int,
        @Field("user_id") user_id: String?
    ): Call<ThreadStoreBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/f/post/threadstore")
    @FormUrlEncoded
    fun threadStoreFlow(
        @Field("rn") pageSize: Int,
        @Field("offset") offset: Int,
        @Field("user_id") user_id: String?
    ): Flow<ThreadStoreBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/post/rmstore")
    @FormUrlEncoded
    fun removeStore(
        @Field("tid") threadId: String,
        @Field("fid") forumId: String = "null",
        @Field("user_id") user_id: String?,
        @Field("tbs") tbs: String
    ): Call<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/post/rmstore")
    @FormUrlEncoded
    fun removeStoreFlow(
        @Field("tid") threadId: String,
        @Field("fid") forumId: String = "null",
        @Field("user_id") user_id: String?,
        @Field("tbs") tbs: String
    ): Flow<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/post/addstore")
    @FormUrlEncoded
    fun addStore(
        @Field("data") data: String,
        @Field("tbs") tbs: String
    ): Call<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/post/addstore")
    @FormUrlEncoded
    fun addStoreAsync(
        @Field("data") data: String
    ): Deferred<ApiResult<CommonResponse>>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/post/addstore")
    @FormUrlEncoded
    fun addStoreFlow(
        @Field("data") data: String
    ): Flow<CommonResponse>

    // Phase 728: forumGuide (the home followed-forums list)
    // moved from the V12 OFFICIAL_TIEBA_API stack
    // (http://c.tieba.baidu.com) to the V22 FORM_TIEBA_API
    // stack (https://tiebac.baidu.com), the same host and
    // client version as the message stack, as in Oolong.
    // Half-expired credentials used to pass the lenient old
    // stack while the strict message stack rejected them, so
    // only the messages page reported "not logged in". Same
    // business fields as the old declaration; stoken/z_id
    // also arrive via the form common params (deduped by
    // name in CommonParamInterceptor).
    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/f/forum/forumGuide")
    @FormUrlEncoded
    fun forumGuideFlow(
        @Field("sort_type") sortType: Int? = 3,
        @Field("call_from") callFrom: Int? = 4,
        @Field("page_no") pageNo: Int = 0,
        @Field("res_num") resNum: Int = 50,
        @Field("top_forum_num") topForumNum: Int? = 0,
        @Field("tbs") tbs: String? = AccountUtil.getLoginInfo()?.tbs,
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty()
    ): Flow<ForumGuideBean>

    // Phase 620: reply-me carries the same business fields Oolong
    // sends (uid/time/tid/is_first/call_from/screen), on the V22
    // message stack (RetrofitTiebaApi.MESSAGE_TIEBA_API) instead of
    // the 8.2.2 NEW_TIEBA_API stack, whose replyer name_show comes
    // back stale versus the profile nickname.
    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/feed/replyme")
    @FormUrlEncoded
    fun replyMe(
        @Field("pn") page: Int,
        @Field("uid") uid: String,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Call<MessageListBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/feed/replyme")
    @FormUrlEncoded
    fun replyMeAsync(
        @Field("pn") page: Int,
        @Field("uid") uid: String,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Deferred<ApiResult<MessageListBean>>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/feed/replyme")
    @FormUrlEncoded
    fun replyMeFlow(
        @Field("pn") page: Int,
        @Field("uid") uid: String,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Flow<MessageListBean>

    // Phase 621: at-me carries the same feed fields as reply-me
    // (Oolong shares one feedBody for both) on the message stack.
    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/feed/atme")
    @FormUrlEncoded
    fun atMe(
        @Field("pn") page: Int,
        @Field("uid") uid: String,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Call<MessageListBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/feed/atme")
    @FormUrlEncoded
    fun atMeAsync(
        @Field("pn") page: Int,
        @Field("uid") uid: String,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Deferred<ApiResult<MessageListBean>>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/feed/atme")
    @FormUrlEncoded
    fun atMeFlow(
        @Field("pn") page: Int,
        @Field("uid") uid: String,
        @Field("time") time: String = "0",
        @Field("tid") tid: String = "0",
        @Field("is_first") isFirst: String = "0",
        @Field("call_from") callFrom: String = "",
        @Field("scr_dip") scrDip: String,
        @Field("scr_h") scrH: String,
        @Field("scr_w") scrW: String
    ): Flow<MessageListBean>
}