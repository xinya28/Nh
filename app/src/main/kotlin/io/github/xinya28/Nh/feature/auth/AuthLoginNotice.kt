package io.github.xinya28.Nh.feature.auth

import android.content.Context

/**
 * 「已阅读统一认证登录说明」持久化状态。
 *
 * - 存于既有 campus_helper_prefs，键 auth_login_notice_read，默认 false；
 * - 清除应用数据 / 卸载后自动恢复 false；退出登录、取消或重放 OOBE 均不改动该键；
 * - 写入使用同步 commit，保证调用后立即读取（OOBE 点击登录前的门禁）已生效。
 */
object AuthLoginNoticeStore {
    private const val PREFS_NAME = "campus_helper_prefs"
    private const val KEY_READ = "auth_login_notice_read"
    private val lock = Any()

    fun isRead(context: Context): Boolean = synchronized(lock) {
        prefs(context).getBoolean(KEY_READ, false)
    }

    fun markRead(context: Context) {
        synchronized(lock) {
            prefs(context).edit().putBoolean(KEY_READ, true).commit()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

/**
 * 统一认证登录说明的唯一文案数据源，供 OOBE 引导页与应用内登录前置弹窗共用，避免两份分叉。
 */
object AuthLoginNotice {
    data class Section(val key: String, val title: String, val body: String)

    const val TITLE = "统一认证登录"
    const val SUBTITLE = "登录前请仔细阅读以下说明"
    const val AGREEMENT = "我已阅读并了解上述统一认证登录说明"

    val sections: List<Section> = listOf(
        Section(
            key = "auth_intro",
            title = "统一认证登录说明",
            body = "本应用使用学校统一身份认证为课表、校园卡等功能获取登录态。请仔细阅读以下说明，滚动到底部并勾选同意后方可登录；你也可以随时选择“跳过，暂不登录”，稍后在各功能页登录。",
        ),
        Section(
            key = "auth_how",
            title = "一、登录方式",
            body = "• 点击下方“登录”后，本应用会在内嵌 WebView 中加载学校官方统一身份认证页面，你需要在官方页面中自行输入账号与密码并完成可能出现的验证码、人机验证或多因子验证。\n" +
                "• 登录页面由学校官方服务提供，本应用不会自绘账号密码表单，也不会拦截或记录你输入的密码。\n" +
                "• 登录成功后，应用会从已登录的校园服务页面读取所需的登录凭证与会话信息用于后续查询。",
        ),
        Section(
            key = "auth_password",
            title = "二、关于密码与会话",
            body = "• 本应用不保存统一身份认证明文密码；登录会话、账号标识、票据与校园服务域 Cookie 仅在登录成功后保存于本机应用私有目录。\n" +
                "• 上述敏感数据使用 Android Keystore 的 AES/GCM 密钥加密存储，且应用已关闭系统备份（allowBackup=false）。\n" +
                "• 会话仅用于向学校官方服务发起与你操作相关的查询请求，不会上传到开发者自建服务器或用于其它用途。",
        ),
        Section(
            key = "auth_expiry",
            title = "三、会话过期与安全验证",
            body = "• 学校统一认证会话存在有效期，过期或失效后需要重新登录；部分页面会提示会话已过期。\n" +
                "• 登录过程中如遇到验证码、人机验证或多因子认证，请直接在官方页面中按提示完成；页面加载异常时可关闭后重试。\n" +
                "• 若学校服务调整认证流程或接口，登录可能暂时失败，请以学校官方渠道为准。",
        ),
        Section(
            key = "auth_logout",
            title = "四、跳过与退出登录",
            body = "• 你可以随时点击“跳过，暂不登录”跳过本步骤，不影响后续使用其它无需登录的功能。\n" +
                "• 登录后可在各功能页或账号相关页面退出登录，退出时会清除本机保存的会话并清理 WebView 登录数据。\n" +
                "• 你也可以通过清除应用数据或卸载应用删除全部本机登录信息。",
        ),
        Section(
            key = "auth_non_official",
            title = "五、非官方说明",
            body = "• 本应用为非官方个人工具，与学校官方无关；统一身份认证页面与账号体系由学校提供并适用学校相关规定。\n" +
                "• 请勿在公共设备保持登录状态，也不要将账号出借他人或用于任何违反法律法规与学校规定的用途。",
        ),
    )
}
