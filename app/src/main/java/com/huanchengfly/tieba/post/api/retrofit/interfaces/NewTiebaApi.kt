package com.huanchengfly.tieba.post.api.retrofit.interfaces

import com.huanchengfly.tieba.post.api.Header
import com.huanchengfly.tieba.post.api.Param
import com.huanchengfly.tieba.post.api.models.CheckReportBean
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.FansListBean
import com.huanchengfly.tieba.post.api.models.FollowBean
import com.huanchengfly.tieba.post.api.models.FollowListBean
import com.huanchengfly.tieba.post.api.models.ForumGuideBean
import com.huanchengfly.tieba.post.api.models.GetForumListBean
import com.huanchengfly.tieba.post.api.models.GetUserBlackInfoBean
import com.huanchengfly.tieba.post.api.models.InitNickNameBean
import com.huanchengfly.tieba.post.api.models.MSignBean
import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.api.models.MsgBean
import com.huanchengfly.tieba.post.api.models.SignResultBean
import com.huanchengfly.tieba.post.api.models.ThreadStoreBean
import com.huanchengfly.tieba.post.api.models.UploadPictureResultBean
import com.huanchengfly.tieba.post.api.models.UserLikeForumBean
import com.huanchengfly.tieba.post.api.retrofit.ApiResult
import com.huanchengfly.tieba.post.api.retrofit.body.MyMultipartBody
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ClientUtils
import kotlinx.coroutines.Deferred
import okhttp3.RequestBody
import kotlinx.coroutines.flow.Flow
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FieldMap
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

    // Phase 752: read-only calls moved from the V12
    // OFFICIAL_TIEBA_API stack (http://c.tieba.baidu.com,
    // 12.52.1.0) to this V22 FORM stack, batch 1 of the
    // old-stack migration (728 forumGuide was the pilot).
    // Business fields are verbatim from the old
    // OfficialTiebaApi declarations; the old declarations
    // stay for rollback, as in 728. Differences the stack
    // itself brings: https tiebac host, _client_version
    // 22.10.1.0, and stoken/z_id in the form common params
    // (deduped by name against explicit fields). The two
    // declarations that pinned _client_version/UA to V11
    // (getForumListFlow, initNickNameFlow) drop those
    // explicit fields so the V22 identity actually
    // applies; initNickNameFlow also excludes z_id from
    // the common params because it vets candidate
    // credentials before saving (736 lesson: a z_id from
    // the current account must not ride along).
    // aiotieba reaches followList/fans/forum-like/
    // initNickname on the same https tiebac host with the
    // same business fields (pn/uid, friend_uid/page_no/
    // page_size, none), albeit PC-signed; the app-signed
    // form stack is the 728-proven route here.
    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/follow/followList")
    @FormUrlEncoded
    fun followListFlow(
        @Field("pn") page: Int = 1,
        @Field("uid") uid: Long? = null,
    ): Flow<FollowListBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/fans/page")
    @FormUrlEncoded
    fun fansListFlow(
        @Field("pn") page: Int = 1,
        @Field("uid") uid: Long? = null,
    ): Flow<FansListBean>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.NO_COMMON_PARAMS}: BDUSS"
    )
    @POST("/c/f/forum/getforumlist")
    @FormUrlEncoded
    fun getForumListFlow(
        @Field("BDUSS") bduss: String = AccountUtil.getBduss().orEmpty(),
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty(),
        @Field("user_id") userId: String = AccountUtil.getUid().orEmpty(),
    ): Flow<GetForumListBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/f/forum/like")
    @FormUrlEncoded
    fun userLikeForumFlow(
        @Field("page_no") page: Int = 1,
        @Field("page_size") pageSize: Int = 50,
        @Field("uid") uid: String?,
        @Field("friend_uid") friendUid: String?,
        @Field("is_guest") is_guest: String?,
    ): Flow<UserLikeForumBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/u/user/getUserBlackInfo")
    @FormUrlEncoded
    fun getUserBlackFlow(
        @Field("black_uid") blackUid: Long = -1,
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty()
    ): Flow<GetUserBlackInfoBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/f/ueg/checkjubao")
    @FormUrlEncoded
    fun checkReport(
        @Field("category") category: String,
        @FieldMap reportParam: Map<String, String>,
        @Field("stoken") stoken: String? = AccountUtil.getLoginInfo()
            ?.sToken,
    ): Call<CheckReportBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/f/ueg/checkjubao")
    @FormUrlEncoded
    fun checkReportAsync(
        @Field("category") category: String,
        @FieldMap reportParam: Map<String, String>,
        @Field("stoken") stoken: String? = AccountUtil.getLoginInfo()
            ?.sToken,
    ): Deferred<ApiResult<CheckReportBean>>

    @Headers(
        "${Header.COOKIE}: ka=open",
        "${Header.DROP_HEADERS}: ${Header.CHARSET},${Header.CLIENT_TYPE}",
        "${Header.NO_COMMON_PARAMS}: BDUSS,z_id"
    )
    @POST("/c/s/initNickname")
    @FormUrlEncoded
    fun initNickNameFlow(
        @Field("BDUSS") bduss: String = AccountUtil.getBduss().orEmpty(),
        @Field("stoken") sToken: String = AccountUtil.getSToken().orEmpty(),
    ): Flow<InitNickNameBean>

    // Phase 753: write calls moved from the V12
    // OFFICIAL_TIEBA_API stack to this V22 FORM stack,
    // batch 2 of the old-stack migration (752 moved the
    // reads, user-verified). Business fields verbatim
    // from OfficialTiebaApi, old declarations kept for
    // rollback. Dropped on the way: the pinned V11/V12
    // _client_version fields and bdtb UA headers (the
    // stack supplies _client_version 22.10.1.0 and the
    // V22 UA), and the explicit client_user_token
    // headers on sign/unfavolike (the FORM stack header
    // interceptor already sets it from the uid).
    // tbs stays an explicit business field exactly as
    // before: callers pass the account tbs, delThread/
    // delPost default to the login info tbs.
    // Multipart (imgPortrait, uploadPicture): both
    // bodies are MyMultipartBody, so CommonParamInterceptor
    // injects the common params as extra parts (deduped
    // by name) just as it did on the old stack; the
    // imgPortrait body no longer carries its own pinned
    // V12 _client_version part (MixedTiebaApiImpl), the
    // interceptor fills the V22 one. aiotieba reaches
    // sign/unfavolike/follow/delthread on the same https
    // tiebac paths with a subset of these fields,
    // web-signed; profile/modify is app-signed there
    // too. setUserBlack is protobuf in aiotieba; the
    // form endpoint here is the one 752's read sibling
    // getUserBlackInfo already proved on this stack.
    // submitDislike Call variant has no live caller and
    // stays on the old stack (report only, not moved).
    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.COOKIE}: ka=open",
        "${Header.DROP_HEADERS}: ${Header.CHARSET},${Header.CLIENT_TYPE}",
        "${Header.NO_COMMON_PARAMS}: ${Param.OAID}",
    )
    @POST("/c/c/forum/sign")
    @FormUrlEncoded
    fun signFlow(
        @Field("fid") forumId: String,
        @Field("kw") forumName: String,
        @Field("tbs") tbs: String,
    ): Flow<SignResultBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/forum/msign")
    @FormUrlEncoded
    fun mSignFlow(
        @Field("forum_ids") forumIds: String,
        @Field("tbs") tbs: String,
        @Field("authsid") authsid: String = "null",
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty(),
        @Field("user_id") userId: String = AccountUtil.getUid().orEmpty()
    ): Flow<MSignBean>

    @POST("/c/c/forum/unfavolike")
    @FormUrlEncoded
    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.COOKIE}: ka=open",
        "${Header.DROP_HEADERS}: ${Header.CHARSET},${Header.CLIENT_TYPE}",
        "${Header.NO_COMMON_PARAMS}: ${Param.OAID}",
    )
    fun unfavolike(
        @Field("fid") forumId: String,
        @Field("kw") forumName: String,
        @Field("tbs") tbs: String,
        @Field("stoken") stoken: String? = AccountUtil.getSToken(),
    ): Flow<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/user/follow")
    @FormUrlEncoded
    fun followFlow(
        @Field("portrait") portrait: String,
        @Field("tbs") tbs: String,
        @Field("authsid") authsid: String = "null",
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty(),
        @Field("from_type") fromType: Int = 2,
        @Field("in_live") inLive: Int = 0
    ): Flow<FollowBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/user/unfollow")
    @FormUrlEncoded
    fun unfollowFlow(
        @Field("portrait") portrait: String,
        @Field("tbs") tbs: String,
        @Field("authsid") authsid: String = "null",
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty(),
        @Field("from_type") fromType: Int = 2,
        @Field("in_live") inLive: Int = 0,
        @Field("timestamp") timestamp: Long = System.currentTimeMillis()
    ): Flow<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/excellent/submitDislike")
    @FormUrlEncoded
    fun submitDislikeFlow(
        @Field("dislike") dislike: String,
        @Field("dislike_from") dislike_from: String = "homepage",
        @Field("stoken") stoken: String? = AccountUtil.getSToken()
    ): Flow<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/bawu/delthread")
    @FormUrlEncoded
    fun delThreadFlow(
        @Field("fid") forumId: Long,
        @Field("word") forumName: String,
        @Field("z") threadId: Long,
        @Field("tbs") tbs: String? = AccountUtil.getLoginInfo()?.tbs,
        @Field("src") src: Int = 1,
        @Field("is_vipdel") isVipDel: Int = 0,
        @Field("delete_my_thread") deleteMyThread: Int = 1,
        @Field("is_frs_mask") isFrsMask: Int = 0,
    ): Flow<CommonResponse>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/bawu/delpost")
    @FormUrlEncoded
    fun delPostFlow(
        @Field("fid") forumId: Long,
        @Field("word") forumName: String,
        @Field("z") threadId: Long,
        @Field("pid") postId: Long,
        @Field("isfloor") isFloor: Int,
        @Field("src") src: Int,
        @Field("is_vipdel") isVipDel: Int,
        @Field("delete_my_post") deleteMyPost: Int,
        @Field("tbs") tbs: String? = AccountUtil.getLoginInfo()?.tbs,
    ): Flow<CommonResponse>

    @Headers(
        "${Header.COOKIE}: ka=open",
        "${Header.DROP_HEADERS}: ${Header.CHARSET},${Header.CLIENT_TYPE}",
    )
    @POST("/c/c/profile/modify")
    @FormUrlEncoded
    fun profileModify(
        @Field("birthday_show_status") birthdayShowStatus: String,
        @Field("birthday_time") birthdayTime: String,
        @Field("intro") intro: String,
        @Field("sex") sex: String,
        @Field("nick_name") nickName: String,
        @Field("stoken") sToken: String = AccountUtil.getSToken().orEmpty(),
        @Field("cam") cam: String = "",
        @Field("need_cam_decrypt") needCamDecrypt: String = "1",
        @Field("need_keep_nickname_flag") needKeepNicknameFlag: String = "0",
    ): Flow<CommonResponse>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.COOKIE}: ka=open",
        "${Header.DROP_HEADERS}: ${Header.CHARSET},${Header.CLIENT_TYPE}",
        "${Header.NO_COMMON_PARAMS}: ${Param.OAID}"
    )
    @POST("/c/c/img/portrait")
    fun imgPortrait(
        @Body body: MyMultipartBody,
    ): Flow<CommonResponse>

    @Headers(
        "${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}",
        "${Header.DROP_HEADERS}: ${Header.CHARSET},${Header.CLIENT_TYPE}",
        "${Header.NO_COMMON_PARAMS}: ${Param.SWAN_GAME_VER},${Param.SDK_VER}",
    )
    @POST("/c/s/uploadPicture")
    fun uploadPicture(
        @Body body: RequestBody,
        @retrofit2.http.Header(Header.COOKIE) cookie: String = "ka=open;BAIDUID=${ClientUtils.baiduId}".takeIf { ClientUtils.baiduId != null }
            ?: "ka=open",
    ): Flow<UploadPictureResultBean>

    @Headers("${Header.FORCE_LOGIN}: ${Header.FORCE_LOGIN_TRUE}")
    @POST("/c/c/user/setUserBlack")
    @FormUrlEncoded
    fun setUserBlackFlow(
        @Field("black_uid") blackUid: Long = -1,
        @Field("tbs") tbs: String,
        @Field("perm_list") permList: String,
        @Field("stoken") stoken: String = AccountUtil.getSToken().orEmpty()
    ): Flow<CommonResponse>
}
