package io.github.xinya28.Nh.feature.config

import android.content.Context
import android.content.SharedPreferences
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.security.getSecretString
import io.github.xinya28.Nh.security.migrateSecrets
import io.github.xinya28.Nh.security.putSecretString
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

const val SIGN_MODE_MD5_SUFFIX = "md5_suffix"
const val SIGN_MODE_NONE = "none"

enum class ApiFeature(val key: String) {
    ELECTRICITY("electricity"),
    CARD("card"),
    SCHEDULE("schedule"),
    WATER("water");

    val label: String
        get() = when (this) {
            ELECTRICITY -> AppStrings.get(R.string.api_feature_electricity)
            CARD -> AppStrings.get(R.string.api_feature_card)
            SCHEDULE -> AppStrings.get(R.string.api_feature_schedule)
            WATER -> AppStrings.get(R.string.api_feature_water)
        }

    companion object {
        fun fromKey(key: String?): ApiFeature? = entries.firstOrNull { it.key == key }
    }
}

enum class ConfigMode(val key: String) {
    FOLLOW_GLOBAL("follow_global"),
    CUSTOM("custom");

    val label: String
        get() = when (this) {
            FOLLOW_GLOBAL -> AppStrings.get(R.string.api_mode_follow_global)
            CUSTOM -> AppStrings.get(R.string.api_mode_custom)
        }

    companion object {
        fun fromKey(key: String?): ConfigMode =
            if (key == CUSTOM.key) CUSTOM else FOLLOW_GLOBAL
    }
}

/** 电费查询接口配置。默认全空 = 未配置。 */
data class ElectricEndpoint(
    val baseUrl: String = "",
    val levelPath: String = "",
    val balancePath: String = "",
    val itemNum: String = "",
    val appNum: String = "",
    val signSecret: String = "",
    val signMode: String = SIGN_MODE_MD5_SUFFIX,
    val projectsJson: String = "",
) {
    fun isConfigured(): Boolean =
        baseUrl.isNotBlank() && levelPath.isNotBlank() && balancePath.isNotBlank() &&
            (signMode == SIGN_MODE_NONE || signSecret.isNotBlank()) &&
            (projectsJson.isNotBlank() || (itemNum.isNotBlank() && appNum.isNotBlank()))

    private val cachedProjects: List<ElectricProjectSpec> by lazy { parseProjects() }

    /** 解析多项目 JSON；若为空但填了 itemNum/appNum，则回退为单项目。结果惰性缓存一次。 */
    fun projects(): List<ElectricProjectSpec> = cachedProjects

    private fun parseProjects(): List<ElectricProjectSpec> {
        val out = ArrayList<ElectricProjectSpec>()
        val raw = projectsJson.trim()
        if (raw.isNotEmpty()) {
            runCatching {
                val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONArray("[$raw]")
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val item = firstNonBlank(o, "itemNum", "item")
                    val app = firstNonBlank(o, "appNum", "app")
                    if (item.isBlank() || app.isBlank()) continue
                    val name = firstNonBlank(o, "name")
                    val shortName = firstNonBlank(o, "shortName", "short").ifBlank { name.ifBlank { item } }
                    out.add(ElectricProjectSpec(item, app, name.ifBlank { shortName }, shortName))
                }
            }
        }
        if (out.isEmpty() && itemNum.isNotBlank() && appNum.isNotBlank()) {
            out.add(ElectricProjectSpec(itemNum.trim(), appNum.trim(), itemNum.trim(), itemNum.trim()))
        }
        return out
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("baseUrl", baseUrl)
        put("levelPath", levelPath)
        put("balancePath", balancePath)
        put("itemNum", itemNum)
        put("appNum", appNum)
        put("signSecret", signSecret)
        put("signMode", signMode)
        put("projectsJson", projectsJson)
    }

    companion object {
        fun fromJson(o: JSONObject?): ElectricEndpoint {
            if (o == null) return ElectricEndpoint()
            return ElectricEndpoint(
                baseUrl = o.optString("baseUrl", ""),
                levelPath = o.optString("levelPath", ""),
                balancePath = o.optString("balancePath", ""),
                itemNum = o.optString("itemNum", ""),
                appNum = o.optString("appNum", ""),
                signSecret = o.optString("signSecret", ""),
                signMode = o.optString("signMode", SIGN_MODE_MD5_SUFFIX).ifBlank { SIGN_MODE_MD5_SUFFIX },
                projectsJson = o.optString("projectsJson", ""),
            )
        }
    }
}

data class ElectricProjectSpec(
    val itemNum: String,
    val appNum: String,
    val name: String,
    val shortName: String,
)

/** 校园卡（H5）接口配置。默认全空 = 未配置。 */
data class CardEndpoint(
    val baseUrl: String = "",
    val sysParamsPath: String = "",
    val randomPath: String = "",
    val loginPath: String = "",
    val accInfoPath: String = "",
    val walletPath: String = "",
    val cardInfoPath: String = "",
    val dealPath: String = "",
    /** 统一认证 service 回调地址（用于拼 authLoginUrl 的 {service}）。 */
    val serviceUrl: String = "",
) {
    fun isConfigured(): Boolean =
        baseUrl.isNotBlank() && sysParamsPath.isNotBlank() && randomPath.isNotBlank() &&
            loginPath.isNotBlank() && walletPath.isNotBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("baseUrl", baseUrl)
        put("sysParamsPath", sysParamsPath)
        put("randomPath", randomPath)
        put("loginPath", loginPath)
        put("accInfoPath", accInfoPath)
        put("walletPath", walletPath)
        put("cardInfoPath", cardInfoPath)
        put("dealPath", dealPath)
        put("serviceUrl", serviceUrl)
    }

    companion object {
        fun fromJson(o: JSONObject?): CardEndpoint {
            if (o == null) return CardEndpoint()
            return CardEndpoint(
                baseUrl = o.optString("baseUrl", ""),
                sysParamsPath = o.optString("sysParamsPath", ""),
                randomPath = o.optString("randomPath", ""),
                loginPath = o.optString("loginPath", ""),
                accInfoPath = o.optString("accInfoPath", ""),
                walletPath = o.optString("walletPath", ""),
                cardInfoPath = o.optString("cardInfoPath", ""),
                dealPath = o.optString("dealPath", ""),
                serviceUrl = o.optString("serviceUrl", ""),
            )
        }
    }
}

/** 课表接口配置。默认全空 = 未配置。 */
data class ScheduleEndpoint(
    val baseUrl: String = "",
    val timetablePath: String = "",
    val extraHeadersJson: String = "",
    val extraParamsJson: String = "",
    /** 统一认证 service 回调地址（用于拼 authLoginUrl 的 {service}）。 */
    val serviceUrl: String = "",
    /** 当前学年学期查询路径（可选，默认空 = 仅用缓存/时间推断）。 */
    val currentTermPath: String = "",
    /** 节次时间查询路径（可选）。 */
    val periodsPath: String = "",
    /** 按日期查询周次星期路径（可选）。 */
    val weekByDatePath: String = "",
    /** 我的调课 / 换课查询路径（可选，xsdkkc.do）。 */
    val changePath: String = "",
    /** 未排节次课程查询路径（可选，xswpkc.do）。 */
    val unscheduledPath: String = "",
) {
    fun isConfigured(): Boolean = baseUrl.isNotBlank() && timetablePath.isNotBlank()

    fun toJson(): JSONObject = JSONObject().apply {
        put("baseUrl", baseUrl)
        put("timetablePath", timetablePath)
        put("extraHeadersJson", extraHeadersJson)
        put("extraParamsJson", extraParamsJson)
        put("serviceUrl", serviceUrl)
        put("currentTermPath", currentTermPath)
        put("periodsPath", periodsPath)
        put("weekByDatePath", weekByDatePath)
        put("changePath", changePath)
        put("unscheduledPath", unscheduledPath)
    }

    companion object {
        fun fromJson(o: JSONObject?): ScheduleEndpoint {
            if (o == null) return ScheduleEndpoint()
            return ScheduleEndpoint(
                baseUrl = o.optString("baseUrl", ""),
                timetablePath = o.optString("timetablePath", ""),
                extraHeadersJson = o.optString("extraHeadersJson", ""),
                extraParamsJson = o.optString("extraParamsJson", ""),
                serviceUrl = o.optString("serviceUrl", ""),
                currentTermPath = o.optString("currentTermPath", ""),
                periodsPath = o.optString("periodsPath", ""),
                weekByDatePath = o.optString("weekByDatePath", ""),
                changePath = o.optString("changePath", ""),
                unscheduledPath = o.optString("unscheduledPath", ""),
            )
        }
    }
}

/**
 * 用水码接口配置。默认全空 = 未配置。
 * baseUrl 为空时可跟随校园卡 baseUrl（resolve 时会自动回退）。
 * paramsJson / headersJson 为可选 JSON 对象模板，支持 {AccNum} {EPID} {Token} 占位符。
 */
data class WaterEndpoint(
    val baseUrl: String = "",
    val path: String = "",
    val method: String = "POST",
    val paramsJson: String = "",
    val headersJson: String = "",
    /** 响应中取码的字段路径，如 data.qrcode；为空时自动探测常见字段。 */
    val codeField: String = "",
    /** 响应中过期时间字段路径；为空时用 ttlSeconds 计算。 */
    val expireField: String = "",
    /** 定期刷新间隔（分钟），最小 1。 */
    val refreshIntervalMinutes: Int = 5,
    /** 码有效期（秒），用于无过期字段时计算 expireAt。 */
    val ttlSeconds: Int = 60,
    /** 是否携带校园卡 etToken 会话。 */
    val useCardSession: Boolean = true,
) {
    fun isConfigured(): Boolean = baseUrl.isNotBlank() && path.isNotBlank()

    fun refreshIntervalMinutesSafe(): Int = refreshIntervalMinutes.coerceAtLeast(1)

    fun ttlSecondsSafe(): Int = ttlSeconds.coerceIn(5, 3600)

    fun toJson(): JSONObject = JSONObject().apply {
        put("baseUrl", baseUrl)
        put("path", path)
        put("method", method)
        put("paramsJson", paramsJson)
        put("headersJson", headersJson)
        put("codeField", codeField)
        put("expireField", expireField)
        put("refreshIntervalMinutes", refreshIntervalMinutes)
        put("ttlSeconds", ttlSeconds)
        put("useCardSession", useCardSession)
    }

    companion object {
        fun fromJson(o: JSONObject?): WaterEndpoint {
            if (o == null) return WaterEndpoint()
            return WaterEndpoint(
                baseUrl = o.optString("baseUrl", ""),
                path = o.optString("path", ""),
                method = o.optString("method", "POST").ifBlank { "POST" },
                paramsJson = o.optString("paramsJson", ""),
                headersJson = o.optString("headersJson", ""),
                codeField = o.optString("codeField", ""),
                expireField = o.optString("expireField", ""),
                refreshIntervalMinutes = o.optInt("refreshIntervalMinutes", 5),
                ttlSeconds = o.optInt("ttlSeconds", 60),
                useCardSession = o.optBoolean("useCardSession", true),
            )
        }
    }
}

/** 全局配置：统一认证 + 各功能默认接口。 */
data class GlobalConfig(
    /** 统一认证登录页，可含 {service} 占位符；不含占位符时自动追加 ?service= 或 &service=。 */
    val authLoginUrl: String = "",
    val userAgent: String = "",
    val timeoutMs: Int = 10000,
    val electricity: ElectricEndpoint = ElectricEndpoint(),
    val card: CardEndpoint = CardEndpoint(),
    val schedule: ScheduleEndpoint = ScheduleEndpoint(),
    val water: WaterEndpoint = WaterEndpoint(),
)

data class ApiConfig(
    val global: GlobalConfig = GlobalConfig(),
    val electricityMode: ConfigMode = ConfigMode.FOLLOW_GLOBAL,
    val electricity: ElectricEndpoint = ElectricEndpoint(),
    val cardMode: ConfigMode = ConfigMode.FOLLOW_GLOBAL,
    val card: CardEndpoint = CardEndpoint(),
    val scheduleMode: ConfigMode = ConfigMode.FOLLOW_GLOBAL,
    val schedule: ScheduleEndpoint = ScheduleEndpoint(),
    val waterMode: ConfigMode = ConfigMode.FOLLOW_GLOBAL,
    val water: WaterEndpoint = WaterEndpoint(),
)

/** 某功能解析后的有效配置（全局认证参数 + 该功能实际端点）。 */
data class ResolvedConfig(
    val feature: ApiFeature,
    val authLoginUrl: String,
    val userAgent: String,
    val timeoutMs: Int,
    val electric: ElectricEndpoint,
    val card: CardEndpoint,
    val schedule: ScheduleEndpoint,
    val water: WaterEndpoint,
) {
    fun endpointConfigured(): Boolean = when (feature) {
        ApiFeature.ELECTRICITY -> electric.isConfigured()
        ApiFeature.CARD -> card.isConfigured()
        ApiFeature.SCHEDULE -> schedule.isConfigured()
        ApiFeature.WATER -> water.isConfigured()
    }

    /** 用 {service} 模板生成统一认证登录地址。 */
    fun authUrl(fallbackService: String): String {
        val svc = fallbackService.trim()
        val tpl = authLoginUrl.trim()
        if (tpl.isEmpty()) return ""
        if (tpl.contains("{service}")) {
            return tpl.replace("{service}", android.net.Uri.encode(svc))
        }
        val sep = if (tpl.contains('?')) "&" else "?"
        return tpl + sep + "service=" + android.net.Uri.encode(svc)
    }
}

private fun firstNonBlank(o: JSONObject, vararg keys: String): String {
    for (k in keys) {
        if (o.has(k) && !o.isNull(k)) {
            val v = o.optString(k, "").trim()
            if (v.isNotEmpty()) return v
        }
    }
    return ""
}

object ApiConfigStore {
    private const val PREFS_NAME = "api_config_prefs"
    private const val KEY_JSON = "config_json_v1"
    private const val KEY_NNU_AUTO_APPLIED = "nnu_auto_applied"
    private const val KEY_NNU_WATER_UWC_MIGRATED = "nnu_water_uwc_migrated"
    private const val KEY_NNU_CARD_SSO_MIGRATED = "nnu_card_sso_migrated"
    private const val KEY_NNU_SCHEDULE_CHANGE_MIGRATED = "nnu_schedule_change_migrated"

    private val _state = MutableStateFlow(ApiConfig())
    val state: StateFlow<ApiConfig> = _state.asStateFlow()

    @Volatile
    private var prefs: SharedPreferences? = null

    private val configLock = Any()

    private val loadExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "NNUHelper-ConfigLoad").apply { isDaemon = true }
    }

    /**
     * 绑定 Context 并异步加载配置：同步阶段只取 SharedPreferences 句柄并提交后台加载任务，
     * migrateSecrets / Keystore 解密 / JSON 解析与迁移都在后台线程完成，完成后更新 StateFlow 驱动 UI。
     * 重复调用幂等。加载与 [mutate] 共用 [configLock] 串行化，保证加载完成不会覆盖加载期间用户已做的修改。
     */
    @Synchronized
    fun bind(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        loadExecutor.execute {
            synchronized(configLock) {
                runCatching { loadBlocking(p) }
            }
        }
    }

    private fun loadBlocking(p: SharedPreferences) {
        p.migrateSecrets(KEY_JSON)
        val raw = p.getSecretString(KEY_JSON, null)
        if (!raw.isNullOrBlank()) {
            var loaded = runCatching { fromJson(JSONObject(raw)) }.getOrDefault(ApiConfig())
            // 迁移：旧版课表占位预设（campusphere 且 timetablePath 为空）升级为真实 ehallapp 课表接口。
            val legacySchedule = loaded.global.schedule
            if (legacySchedule.timetablePath.isBlank() &&
                (legacySchedule.baseUrl.contains("campusphere.net") ||
                    legacySchedule.serviceUrl.contains("campusphere.net"))
            ) {
                loaded = loaded.copy(
                    global = loaded.global.copy(schedule = NNU_SCHEDULE),
                    schedule = if (loaded.schedule.baseUrl.isBlank() && loaded.schedule.timetablePath.isBlank()) {
                        NNU_SCHEDULE
                    } else loaded.schedule,
                )
                p.edit().putSecretString(KEY_JSON, toJson(loaded).toString()).apply()
            }
            // 迁移（一次性）：校园卡 CAS service 从 easytong_webapp 升级为统一认证 SSO2H5 入口。
            if (!p.getBoolean(KEY_NNU_CARD_SSO_MIGRATED, false)) {
                val migrateCard: (CardEndpoint) -> CardEndpoint? = { c ->
                    var out = c
                    var hit = false
                    if (out.serviceUrl.contains("easytong_webapp", ignoreCase = true) ||
                        (out.serviceUrl.isBlank() && out.baseUrl.contains("easytong_app", ignoreCase = true))
                    ) {
                        out = out.copy(serviceUrl = NNU_CARD_SSO_SERVICE_URL)
                        hit = true
                    }
                    // SSO 签发的 etToken 只在 202.119.107.126 域有效（apppay:81 返回 40004 无效 access_token）。
                    if (out.baseUrl.contains("apppay.njnu.edu.cn:81/easytong_app", ignoreCase = true)) {
                        out = out.copy(baseUrl = NNU_CARD_BASE)
                        hit = true
                    }
                    if (hit) out else null
                }
                var changed = false
                var next = loaded
                migrateCard(next.global.card)?.let {
                    next = next.copy(global = next.global.copy(card = it))
                    changed = true
                }
                migrateCard(next.card)?.let {
                    next = next.copy(card = it)
                    changed = true
                }
                loaded = next
                val editor = p.edit().putBoolean(KEY_NNU_CARD_SSO_MIGRATED, true)
                if (changed) editor.putSecretString(KEY_JSON, toJson(loaded).toString())
                editor.apply()
            }
            // 迁移（一次性）：旧用水码预设 `/getH5QRCode`（easytong）升级为真实生活用水 UWC 查询接口。
            if (!p.getBoolean(KEY_NNU_WATER_UWC_MIGRATED, false)) {
                val legacyGlobal = loaded.global.water
                val legacyCustom = loaded.water
                val isLegacyWater: (WaterEndpoint) -> Boolean = { w ->
                    w.path.contains("getH5QRCode", ignoreCase = true) ||
                        (w.baseUrl.isNotBlank() && w.baseUrl.contains("easytong_app") && w.method.equals("POST", true) && w.codeField.isBlank())
                }
                var changed = false
                var next = loaded
                if (isLegacyWater(legacyGlobal)) {
                    next = next.copy(global = next.global.copy(water = NNU_WATER))
                    changed = true
                }
                if (isLegacyWater(legacyCustom)) {
                    next = next.copy(water = NNU_WATER)
                    changed = true
                }
                loaded = next
                p.edit()
                    .putSecretString(KEY_JSON, toJson(loaded).toString())
                    .putBoolean(KEY_NNU_WATER_UWC_MIGRATED, true)
                    .apply()
            }
            // 迁移（一次性）：老课表预设补上换课 / 未排节次接口路径（无需用户重新套预设）。
            if (!p.getBoolean(KEY_NNU_SCHEDULE_CHANGE_MIGRATED, false)) {
                val migrateSchedule: (ScheduleEndpoint) -> ScheduleEndpoint? = { s ->
                    val isNnuSchedule = s.timetablePath.contains("wdkb", ignoreCase = true) ||
                        s.baseUrl.contains("ehallapp.nnu.edu.cn", ignoreCase = true)
                    if (isNnuSchedule && (s.changePath.isBlank() || s.unscheduledPath.isBlank())) {
                        s.copy(
                            changePath = s.changePath.ifBlank { NNU_SCHEDULE.changePath },
                            unscheduledPath = s.unscheduledPath.ifBlank { NNU_SCHEDULE.unscheduledPath },
                        )
                    } else null
                }
                var changed = false
                var next = loaded
                migrateSchedule(next.global.schedule)?.let {
                    next = next.copy(global = next.global.copy(schedule = it))
                    changed = true
                }
                migrateSchedule(next.schedule)?.let {
                    next = next.copy(schedule = it)
                    changed = true
                }
                loaded = next
                val editor = p.edit().putBoolean(KEY_NNU_SCHEDULE_CHANGE_MIGRATED, true)
                if (changed) editor.putSecretString(KEY_JSON, toJson(loaded).toString())
                editor.apply()
            }
            _state.value = loaded
        } else if (!p.getBoolean(KEY_NNU_AUTO_APPLIED, false)) {
            // 首次安装（或从未写入配置）直接套用南师大 (NNU) 预设；只自动执行一次，
            // 之后用户手动清空配置也不会被再次覆盖。
            val preset = ApiPreset.NNU.applyTo(ApiConfig())
            _state.value = preset
            p.edit()
                .putSecretString(KEY_JSON, toJson(preset).toString())
                .putBoolean(KEY_NNU_AUTO_APPLIED, true)
                .apply()
        }
    }

    fun current(): ApiConfig = _state.value

    private fun mutate(next: ApiConfig) {
        synchronized(configLock) {
            _state.value = next
            prefs?.edit()?.putSecretString(KEY_JSON, toJson(next).toString())?.apply()
        }
    }

    fun update(transform: (ApiConfig) -> ApiConfig) = mutate(transform(current()))

    fun replace(config: ApiConfig) = mutate(config)

    // ---- 全局 ----
    fun setGlobal(transform: (GlobalConfig) -> GlobalConfig) =
        update { it.copy(global = transform(it.global)) }

    // ---- 功能模式与自定义 ----
    fun setMode(feature: ApiFeature, mode: ConfigMode) = update {
        when (feature) {
            ApiFeature.ELECTRICITY -> it.copy(electricityMode = mode)
            ApiFeature.CARD -> it.copy(cardMode = mode)
            ApiFeature.SCHEDULE -> it.copy(scheduleMode = mode)
            ApiFeature.WATER -> it.copy(waterMode = mode)
        }
    }

    fun setElectricity(transform: (ElectricEndpoint) -> ElectricEndpoint) =
        update { it.copy(electricity = transform(it.electricity)) }

    fun setCard(transform: (CardEndpoint) -> CardEndpoint) =
        update { it.copy(card = transform(it.card)) }

    fun setSchedule(transform: (ScheduleEndpoint) -> ScheduleEndpoint) =
        update { it.copy(schedule = transform(it.schedule)) }

    fun setWater(transform: (WaterEndpoint) -> WaterEndpoint) =
        update { it.copy(water = transform(it.water)) }

    /** 某功能当前编辑目标（跟随全局时就是全局区块）。 */
    fun editTarget(config: ApiConfig, feature: ApiFeature): ConfigMode = when (feature) {
        ApiFeature.ELECTRICITY -> config.electricityMode
        ApiFeature.CARD -> config.cardMode
        ApiFeature.SCHEDULE -> config.scheduleMode
        ApiFeature.WATER -> config.waterMode
    }

    fun resolvedElectric(config: ApiConfig): ElectricEndpoint =
        if (config.electricityMode == ConfigMode.CUSTOM) config.electricity else config.global.electricity

    fun resolvedCard(config: ApiConfig): CardEndpoint =
        if (config.cardMode == ConfigMode.CUSTOM) config.card else config.global.card

    fun resolvedSchedule(config: ApiConfig): ScheduleEndpoint =
        if (config.scheduleMode == ConfigMode.CUSTOM) config.schedule else config.global.schedule

    fun resolvedWater(config: ApiConfig): WaterEndpoint {
        val w = if (config.waterMode == ConfigMode.CUSTOM) config.water else config.global.water
        // baseUrl 为空时回退到校园卡 baseUrl（同一 easytong 后端）。
        return if (w.baseUrl.isBlank()) w.copy(baseUrl = resolvedCard(config).baseUrl) else w
    }

    fun resolve(feature: ApiFeature): ResolvedConfig {
        val c = current()
        return ResolvedConfig(
            feature = feature,
            authLoginUrl = c.global.authLoginUrl,
            userAgent = c.global.userAgent,
            timeoutMs = c.global.timeoutMs.coerceIn(1000, 120000),
            electric = resolvedElectric(c),
            card = resolvedCard(c),
            schedule = resolvedSchedule(c),
            water = resolvedWater(c),
        )
    }

    fun resolve(context: Context, feature: ApiFeature): ResolvedConfig {
        bind(context)
        return resolve(feature)
    }

    fun isFeatureConfigured(feature: ApiFeature): Boolean = resolve(feature).endpointConfigured()

    fun isFeatureConfigured(context: Context, feature: ApiFeature): Boolean {
        bind(context)
        return isFeatureConfigured(feature)
    }

    // ---- 预设 / 导入导出 ----
    fun applyPreset(preset: ApiPreset = ApiPreset.NNU) {
        mutate(preset.applyTo(current()))
    }

    fun exportJson(): String = toJson(current()).toString(2)

    fun importJson(text: String): Result<ApiConfig> = runCatching {
        val obj = JSONObject(text.trim())
        val cfg = fromJson(obj)
        mutate(cfg)
        cfg
    }

    fun resetAll() {
        synchronized(configLock) {
            prefs?.edit()?.putBoolean(KEY_NNU_AUTO_APPLIED, true)?.apply()
            mutate(ApiConfig())
        }
    }

    // ---- JSON 编解码 ----
    fun toJson(c: ApiConfig): JSONObject = JSONObject().apply {
        put("version", 1)
        put("global", JSONObject().apply {
            put("authLoginUrl", c.global.authLoginUrl)
            put("userAgent", c.global.userAgent)
            put("timeoutMs", c.global.timeoutMs)
            put("electricity", c.global.electricity.toJson())
            put("card", c.global.card.toJson())
            put("schedule", c.global.schedule.toJson())
            put("water", c.global.water.toJson())
        })
        put("electricity", featureJson(c.electricityMode, c.electricity.toJson()))
        put("card", featureJson(c.cardMode, c.card.toJson()))
        put("schedule", featureJson(c.scheduleMode, c.schedule.toJson()))
        put("water", featureJson(c.waterMode, c.water.toJson()))
    }

    private fun featureJson(mode: ConfigMode, config: JSONObject) = JSONObject().apply {
        put("mode", mode.key)
        put("config", config)
    }

    fun fromJson(o: JSONObject): ApiConfig {
        val g = o.optJSONObject("global")
        val electricNode = o.optJSONObject("electricity")
        val cardNode = o.optJSONObject("card")
        val scheduleNode = o.optJSONObject("schedule")
        val waterNode = o.optJSONObject("water")
        val global = GlobalConfig(
            authLoginUrl = g?.optString("authLoginUrl", "") ?: "",
            userAgent = g?.optString("userAgent", "") ?: "",
            timeoutMs = g?.optInt("timeoutMs", 10000) ?: 10000,
            electricity = ElectricEndpoint.fromJson(g?.optJSONObject("electricity")),
            card = CardEndpoint.fromJson(g?.optJSONObject("card")),
            schedule = ScheduleEndpoint.fromJson(g?.optJSONObject("schedule")),
            water = WaterEndpoint.fromJson(g?.optJSONObject("water")),
        )
        return ApiConfig(
            global = global,
            electricityMode = ConfigMode.fromKey(electricNode?.optString("mode")),
            electricity = ElectricEndpoint.fromJson(featureConfigNode(electricNode)),
            cardMode = ConfigMode.fromKey(cardNode?.optString("mode")),
            card = CardEndpoint.fromJson(featureConfigNode(cardNode)),
            scheduleMode = ConfigMode.fromKey(scheduleNode?.optString("mode")),
            schedule = ScheduleEndpoint.fromJson(featureConfigNode(scheduleNode)),
            waterMode = ConfigMode.fromKey(waterNode?.optString("mode")),
            water = WaterEndpoint.fromJson(featureConfigNode(waterNode)),
        )
    }

    private fun featureConfigNode(node: JSONObject?): JSONObject? =
        node?.optJSONObject("config") ?: node?.takeIf { it.has("baseUrl") }


}
