package com.huanchengfly.tieba.post.api.retrofit.interfaces

import android.text.TextUtils
import com.huanchengfly.tieba.post.api.Header
import com.huanchengfly.tieba.post.api.models.*
import com.huanchengfly.tieba.post.api.models.web.*
import com.huanchengfly.tieba.post.api.retrofit.ApiResult
import com.huanchengfly.tieba.post.models.MyInfoBean
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow
import retrofit2.Call
import retrofit2.http.*


interface WebTiebaApi {
    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}"
    )
    @GET
    fun follow(
        @Url url: String
    ): Call<CommonResponse>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}"
    )
    @GET
    fun unfollow(
        @Url url: String
    ): Call<CommonResponse>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.REFERER}: https://tieba.baidu.com/index/tbwise/forum?source=index",
        "sec-ch-ua: \".Not/A)Brand\";v=\"8\", \"Microsoft Edge\";v=\"135\", \"Chromium\";v=\"135\"",
        "sec-ch-ua-mobile: ?1",
        "sec-ch-ua-platform: Android"
    )
    @GET("/mg/o/getForumHome")
    fun getForumHomeAsync(
        @Query("st") sortType: Int,
        @Query("pn") page: Int,
        @Query("rn") pageSize: Int,
        @Query("eqid") eqid: String,
        @Query("refer") refer: String
    ): Deferred<ApiResult<ForumHome>>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.REFERER}: https://tieba.baidu.com/index/tbwise/mine?source=index",
        "sec-ch-ua: \".Not/A)Brand\";v=\"8\", \"Microsoft Edge\";v=\"135\", \"Chromium\";v=\"135\"",
        "sec-ch-ua-mobile: ?1",
        "sec-ch-ua-platform: Android"
    )
    @GET("/mg/o/profile")
    fun myProfileAsync(
        @Query("format") format: String,
        @Query("eqid") eqid: String,
        @Query("refer") refer: String
    ): Deferred<ApiResult<com.huanchengfly.tieba.post.api.models.web.Profile>>

    @GET("/mo/q/hotMessage/main")
    fun hotTopicMain(
        @Query("topic_id") topicId: String,
        @Query("yuren_rand") yurenRand: String,
        @Query("topic_name") topicName: String,
        @Query("pmy_topic_ext") pmyTopicExt: String
    ): Call<HotTopicMainBean>

    @GET("/mo/q/hotMessage/forum")
    fun hotTopicForum(
        @Query("topic_id") topicId: String,
        @Query("yuren_rand") yurenRand: String,
        @Query("topic_name") topicName: String,
        @Query("pmy_topic_ext") pmyTopicExt: String
    ): Call<HotTopicForumBean>

    @GET("/mo/q/hotMessage/thread")
    fun hotTopicThread(
        @Query("topic_id") topicId: String,
        @Query("yuren_rand") yurenRand: String,
        @Query("topic_name") topicName: String,
        @Query("pmy_topic_ext") pmyTopicExt: String,
        @Query("page") page: Int,
        @Query("num") num: Int = 30,
        @Query("forum_id") forum_id: String = ""
    ): Call<HotTopicThreadBean>

    @GET("/mo/q/hotMessage")
    fun hotTopic(
        @Query("topic_id") topicId: String,
        @Query("topic_name") topicName: String,
        @Query("fr") fr: String = "newwise"
    ): Call<HotTopicBean>

    @GET("/mo/q/hotMessage/list?fr=newwise")
    fun hotMessageList(): Call<HotMessageListBean>

    // Phase 645: forum ranking of the official informative
    // (有料) page. Signed query built by the caller (common
    // params + tbs + subapp_type=tieba + sign), headers as
    // the in-app page sends them (Oolong HotLists.kt).
    @Headers(
        "Accept: application/json, text/plain, */*",
        "X-Requested-With: XMLHttpRequest",
        "${Header.REFERER}: https://tieba.baidu.com/mo/q/hybrid-usergrow-base/informativeTab"
    )
    @GET("c/f/material/forumbang")
    fun forumRankingFlow(
        @QueryMap params: Map<String, String>
    ): Flow<ForumRankingBean>

    // Phase 658: thread ranking of the same page,
    // same signed query and headers as forumbang.
    @Headers(
        "Accept: application/json, text/plain, */*",
        "X-Requested-With: XMLHttpRequest",
        "${Header.REFERER}: https://tieba.baidu.com/mo/q/hybrid-usergrow-base/informativeTab"
    )
    @GET("c/f/material/threadbang")
    fun threadRankingFlow(
        @QueryMap params: Map<String, String>
    ): Flow<ThreadRankingBean>

    @GET("/f")
    fun frs(
        @Query("kw") forumName: String,
        @Query("pn") pn: Int,
        @Query("sort_type") sort_type: Int,
        @Query("cid") cid: String?,
        @Query("lm") lm: String? = if (!TextUtils.isEmpty(cid)) "4" else null,
        @Query("fr") fr: String = "newwise"
    ): Call<ForumBean>

    @GET("/f")
    fun frsAsync(
        @Query("kw") forumName: String,
        @Query("pn") pn: Int,
        @Query("sort_type") sort_type: Int,
        @Query("cid") cid: String?,
        @Query("lm") lm: String? = if (!TextUtils.isEmpty(cid)) "4" else null,
        @Query("fr") fr: String = "newwise"
    ): Deferred<ApiResult<ForumBean>>

    // Phase 411: forum head image. Captured from the PC web frs
    // page: POST /c/f/frs/frsBottom_pc returns top-level
    // activityhead.head_imgs[0]; the protobuf FrsPage response
    // and the wise endpoint never carry it. kw is sent as the
    // UTF-8 percent-encoded forum name (as captured), sign is
    // the PC-web MD5 over the sorted form params.
    // Login cookie is injected by AddWebCookieInterceptor.
    @POST("/c/f/frs/frsBottom_pc")
    @FormUrlEncoded
    fun frsBottomPcFlow(
        @Field("kw") forumNameEncoded: String,
        @Field("tbs") tbs: String,
        @Field("subapp_type") subappType: String = "pc",
        @Field("_client_type") clientType: String = "20",
        @Field("sign") sign: String,
        @retrofit2.http.Header(Header.REFERER) referer: String,
    ): Flow<FrsBottomBean>

    @Headers(
        "${Header.ADD_WEB_COOKIE}: ${Header.ADD_WEB_COOKIE_FALSE}"
    )
    @GET("/mo/q/newmoindex?need_user=1")
    fun myInfo(
        @retrofit2.http.Header("cookie") cookie: String
    ): Call<MyInfoBean>

    @Headers(
        "${Header.ADD_WEB_COOKIE}: ${Header.ADD_WEB_COOKIE_FALSE}"
    )
    @GET("/mo/q/newmoindex?need_user=1")
    fun myInfoAsync(
        @retrofit2.http.Header("cookie") cookie: String
    ): Deferred<ApiResult<MyInfoBean>>

    @Headers(
        "${Header.ADD_WEB_COOKIE}: ${Header.ADD_WEB_COOKIE_FALSE}"
    )
    @GET("/mo/q/newmoindex?need_user=1")
    fun myInfoFlow(
        @retrofit2.http.Header("cookie") cookie: String
    ): Flow<MyInfoBean>

    @GET("/mo/q/search/forum")
    fun searchForum(
        @Query("word") keyword: String
    ): Call<SearchForumBean>

    @GET("/mo/q/search/thread")
    fun searchThread(
        @Query("word") keyword: String,
        @Query("pn") page: Int,
        @Query("st") order: String,
        @Query("tt") filter: String,
        @Query("ct") ct: String = "2"
    ): Call<SearchThreadBean>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}"
    )
    @POST("/mo/q/cooluploadpic")
    @FormUrlEncoded
    fun webUploadPic(
        @Field("pic") base64: String?,
        @Query("type") type: String = "ajax",
        @Query("r") r: String = Math.random().toString()
    ): Call<WebUploadPicBean>

    @Headers(
        "${Header.HOST}: tieba.baidu.com",
        "${Header.ORIGIN}: https://tieba.baidu.com",
        "X-Requested-With: XMLHttpRequest"
    )
    @POST("/mo/q/apubpost")
    @FormUrlEncoded
    fun webReply(
        @Query("_t") _t_url: Long = System.currentTimeMillis(),
        @Field("co") content: String,
        @Field("_t") _t_form: Long = System.currentTimeMillis(),
        @Field("tag") tag: String = "11",
        @Field("upload_img_info") imgInfo: String,
        @Field("fid") forumId: String,
        @Field("src") src: String = "1",
        @Field("word") forumName: String,
        @Field("tbs") tbs: String,
        @Field("z") threadId: String,
        @Field("lp") lp: String = "6026",
        @Field("nick_name") nickName: String,
        @Field("pid") postId: String? = null,
        @Field("lzl_id") replyPostId: String? = null,
        @Field("floor") floor: String? = null,
        @Field("_BSK") bsk: String,
        @retrofit2.http.Header(Header.REFERER) referer: String
    ): Call<WebReplyResultBean>

    @Headers(
        "${Header.HOST}: tieba.baidu.com",
        "${Header.ORIGIN}: https://tieba.baidu.com",
        "X-Requested-With: XMLHttpRequest"
    )
    @POST("/mo/q/apubpost")
    @FormUrlEncoded
    fun webReplyAsync(
        @Query("_t") _t_url: Long = System.currentTimeMillis(),
        @Field("co") content: String,
        @Field("_t") _t_form: Long = System.currentTimeMillis(),
        @Field("tag") tag: String = "11",
        @Field("upload_img_info") imgInfo: String,
        @Field("fid") forumId: String,
        @Field("src") src: String = "1",
        @Field("word") forumName: String,
        @Field("tbs") tbs: String,
        @Field("z") threadId: String,
        @Field("lp") lp: String = "6026",
        @Field("nick_name") nickName: String,
        @Field("pid") postId: String? = null,
        @Field("lzl_id") replyPostId: String? = null,
        @Field("floor") floor: String? = null,
        @Field("_BSK") bsk: String,
        @retrofit2.http.Header(Header.REFERER) referer: String
    ): Deferred<ApiResult<WebReplyResultBean>>
}