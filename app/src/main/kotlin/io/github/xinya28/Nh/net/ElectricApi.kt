package io.github.xinya28.Nh.net

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.config.ResolvedConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** 一个电费缴费项目（对应缴费接口的一个 itemNum + appNum）。 */
data class ElectricProject(
    val itemNum: String,
    val appNum: String,
    val name: String,
    val shortName: String,
)

/** getLevel 返回的一级地址节点。 */
data class ElectricNode(
    val name: String,
    val id: String,
    val level: Int,
    val isEnd: Boolean,
)

class ElectricApiException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * 电费查询接口：所有地址/路径/项目/签名参数均来自「接口设置」。
 * 默认未配置时直接返回明确错误，不会请求任何内置学校地址。
 */
object ElectricApi {

    val NOT_CONFIGURED_MESSAGE: String
        get() = AppStrings.get(R.string.elec_api_not_configured)

    fun isConfigured(context: Context): Boolean =
        ApiConfigStore.isFeatureConfigured(context, ApiFeature.ELECTRICITY)

    /** 当前解析后的电费项目列表。 */
    fun projects(context: Context): List<ElectricProject> {
        val cfg = config(context)
        return cfg.electric.projects().map {
            ElectricProject(it.itemNum, it.appNum, it.name, it.shortName)
        }
    }

    fun findProject(context: Context, itemNum: String): ElectricProject? =
        projects(context).firstOrNull { it.itemNum == itemNum }

    private fun config(context: Context): ResolvedConfig =
        ApiConfigStore.resolve(context, ApiFeature.ELECTRICITY)

    private fun requireConfig(context: Context): ResolvedConfig {
        val cfg = config(context)
        if (!cfg.electric.isConfigured()) throw ElectricApiException(NOT_CONFIGURED_MESSAGE)
        return cfg
    }

    suspend fun getLevel(
        context: Context,
        project: ElectricProject,
        level: Int,
        parentNodeId: String?,
    ): List<ElectricNode> = withContext(Dispatchers.IO) {
        val cfg = requireConfig(context)
        val payload = NnuApiSigner.getLevelPayload(
            itemNum = project.itemNum,
            appNum = project.appNum,
            secret = cfg.electric.signSecret,
            signMode = cfg.electric.signMode,
            iLevel = level,
            nodeId = parentNodeId.orEmpty(),
        )
        val data = postJson(context, cfg, cfg.electric.levelPath, payload)
        val arr = data.optJSONObject("data")?.optJSONArray("address")
            ?: return@withContext emptyList()
        val out = ArrayList<ElectricNode>(arr.length())
        for (i in 0 until arr.length()) {
            val map = arr.optJSONObject(i)?.optJSONObject("addressMap") ?: continue
            val name = map.optString("addressName").trim()
            val id = map.optString("addressId").trim()
            if (name.isEmpty() || id.isEmpty()) continue
            out.add(
                ElectricNode(
                    name = name,
                    id = id,
                    level = map.optString("level").toIntOrNull() ?: level,
                    isEnd = map.optString("isEnd").equals("true", ignoreCase = true),
                )
            )
        }
        out
    }

    /** 返回剩余电量（度）。 */
    suspend fun getBalance(
        context: Context,
        itemNum: String,
        nodeId: String,
    ): Double = withContext(Dispatchers.IO) {
        val cfg = requireConfig(context)
        val payload = NnuApiSigner.signedPayload(
            fields = mapOf("itemNum" to itemNum, "nodeId" to nodeId),
            secret = cfg.electric.signSecret,
            signMode = cfg.electric.signMode,
        )
        val data = postJson(context, cfg, cfg.electric.balancePath, payload)
        val raw = data.optJSONObject("data")?.optString("usedAmp")?.trim().orEmpty()
        parseKwh(raw) ?: throw ElectricApiException(context.getString(R.string.elec_api_no_valid_kwh, raw))
    }

    fun parseKwh(raw: String): Double? = raw.trim().toDoubleOrNull()

    private fun joinUrl(baseUrl: String, path: String): String {
        val base = baseUrl.trim().trimEnd('/')
        val p = path.trim()
        if (p.startsWith("http://") || p.startsWith("https://")) return p
        return base + (if (p.startsWith("/")) p else "/$p")
    }

    private fun postJson(
        context: Context,
        cfg: ResolvedConfig,
        path: String,
        payload: String,
    ): JSONObject {
        val timeout = cfg.timeoutMs
        val client = try {
            DirectNetwork(context.applicationContext).createHttpClient(timeout)
        } catch (e: DirectNetworkException) {
            throw ElectricApiException(
                when (e.error) {
                    DirectNetworkError.NO_DIRECT_NETWORK -> context.getString(R.string.elec_net_no_direct)
                    DirectNetworkError.TIMEOUT -> context.getString(R.string.elec_net_timeout_short)
                    DirectNetworkError.IO -> context.getString(R.string.elec_net_connect_failed, e.message.orEmpty())
                }, e
            )
        }
        val resp = try {
            client.postJson(joinUrl(cfg.electric.baseUrl, path), payload)
        } catch (e: DirectNetworkException) {
            throw ElectricApiException(context.getString(R.string.elec_direct_campus_failed, e.message.orEmpty()), e)
        }
        if (resp.code !in 200..299) {
            throw ElectricApiException(context.getString(R.string.elec_http_error, resp.code))
        }
        val json = try {
            JSONObject(resp.body)
        } catch (e: Exception) {
            throw ElectricApiException(context.getString(R.string.elec_response_parse_failed), e)
        }
        val code = json.optString("code")
        if (code != "1") {
            throw ElectricApiException(
                json.optString("msg").takeIf { it.isNotBlank() && it != "null" }
                    ?: context.getString(R.string.elec_query_failed_code, code)
            )
        }
        return json
    }
}
