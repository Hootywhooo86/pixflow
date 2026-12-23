package io.github.aedev.flow.family

import io.github.aedev.flow.network.ProxyAwareClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import javax.inject.Inject

/** Google and Apple, as Supabase names them. Each shows only while the family project has it switched on. */
enum class FamilyProvider(
    val id: String,
) {
    GOOGLE("google"),
    APPLE("apple"),
}

data class FamilySession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long,
    val userId: String,
    val email: String,
)

/** [rejected]: the server answered and said no, so trying again unchanged cannot help. */
class FamilyException(
    message: String,
    val rejected: Boolean = false,
) : IOException(message)

/** One answer from the family project; a test stands in for the network with it. */
internal fun interface FamilyTransport {
    /** Status and body for a POST of [body], or a GET when it is null. */
    fun call(
        url: String,
        body: String?,
        token: String?,
    ): Pair<Int, String>
}

/**
 * The 128bit family's account service, which every 128bit app shares: Supabase's sign-in and the functions its
 * tables are reached through. The publishable key is meant to ship in apps; it opens nothing without a session.
 */
class FamilyClient internal constructor(
    private val transport: FamilyTransport,
) {
    @Inject
    constructor() : this(OkHttpFamilyTransport())

    suspend fun signIn(
        email: String,
        password: String,
    ): FamilySession = sessionOf(auth("token?grant_type=password", credentials(email, password))) ?: throw unexpected()

    /** Null when the new account has to be confirmed from its email first. */
    suspend fun signUp(
        email: String,
        password: String,
    ): FamilySession? = sessionOf(auth("signup", credentials(email, password)))

    suspend fun refresh(session: FamilySession): FamilySession =
        sessionOf(auth("token?grant_type=refresh_token", buildJsonObject { put("refresh_token", session.refreshToken) }))
            ?: throw unexpected()

    suspend fun exchangeCode(
        code: String,
        verifier: String,
    ): FamilySession {
        val body =
            buildJsonObject {
                put("auth_code", code)
                put("code_verifier", verifier)
            }
        return sessionOf(auth("token?grant_type=pkce", body)) ?: throw unexpected()
    }

    /** Ends this device's session only; the other 128bit apps stay signed in. */
    suspend fun signOut(session: FamilySession) {
        auth("logout?scope=local", JsonObject(emptyMap()), session.accessToken)
    }

    suspend fun providers(): Set<FamilyProvider> {
        val external = (request("$URL/auth/v1/settings", null, null) as? JsonObject)?.get("external") as? JsonObject
        return FamilyProvider.entries.filterTo(mutableSetOf()) { external?.get(it.id)?.jsonPrimitive?.booleanOrNull == true }
    }

    suspend fun rpc(
        function: String,
        arguments: JsonObject,
        accessToken: String,
    ): JsonElement = request("$URL/rest/v1/rpc/$function", arguments, accessToken)

    fun authorizeUrl(
        provider: FamilyProvider,
        challenge: String,
    ): String =
        "$URL/auth/v1/authorize?provider=${provider.id}&redirect_to=pixflow%3A%2F%2Fauth-callback" +
            "&code_challenge=$challenge&code_challenge_method=s256"

    private fun credentials(
        email: String,
        password: String,
    ) = buildJsonObject {
        put("email", email.trim())
        put("password", password)
    }

    private suspend fun auth(
        path: String,
        body: JsonObject,
        token: String? = null,
    ): JsonObject = request("$URL/auth/v1/$path", body, token) as? JsonObject ?: JsonObject(emptyMap())

    private suspend fun request(
        url: String,
        body: JsonObject?,
        token: String?,
    ): JsonElement =
        withContext(Dispatchers.IO) {
            val (status, text) =
                try {
                    transport.call(url, body?.toString(), token)
                } catch (_: IOException) {
                    throw FamilyException("Couldn't reach your 128bit account. Check your connection.")
                }
            val json = if (text.isBlank()) JsonNull else runCatching { Json.parseToJsonElement(text) }.getOrNull()
            if (status !in 200..299) throw refusal(status, json as? JsonObject)
            json ?: throw FamilyException("Your 128bit account sent back something Pixflow can't read.")
        }

    private fun refusal(
        status: Int,
        body: JsonObject?,
    ): FamilyException {
        val message =
            listOf("error_description", "msg", "message", "error")
                .firstNotNullOfOrNull { key -> runCatching { body?.get(key)?.jsonPrimitive?.contentOrNull }.getOrNull() }
                ?: "The 128bit account answered $status."
        // A busy or broken server is not a "no": the session is still good.
        return FamilyException(message, rejected = status in 400..499 && status != 408 && status != 429)
    }

    private fun sessionOf(answer: JsonObject): FamilySession? {
        fun text(key: String) = answer[key]?.jsonPrimitive?.contentOrNull
        val user = answer["user"] as? JsonObject ?: return null
        return FamilySession(
            accessToken = text("access_token") ?: return null,
            refreshToken = text("refresh_token") ?: return null,
            expiresAt =
                answer["expires_at"]?.jsonPrimitive?.longOrNull
                    ?: (System.currentTimeMillis() / 1000 + (answer["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600)),
            userId = user["id"]?.jsonPrimitive?.contentOrNull ?: return null,
            email = user["email"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
    }

    private fun unexpected() = FamilyException("Sign-in failed. Try again.")

    companion object {
        /** The same project and publishable key as 128bitPlay's FAMILY_PROJECT (app/src/lib/account.ts). */
        internal const val URL = "https://wvflpwtaszpstmjpkrhu.supabase.co"
        internal const val PUBLISHABLE_KEY = "sb_publishable_dO8uP74cTV1tbuqESgxysw_323C7lWh"
    }
}

private class OkHttpFamilyTransport : FamilyTransport {
    private val client = ProxyAwareClient()

    override fun call(
        url: String,
        body: String?,
        token: String?,
    ): Pair<Int, String> {
        val request = Request.Builder().url(url).header("apikey", FamilyClient.PUBLISHABLE_KEY)
        if (token != null) request.header("Authorization", "Bearer $token")
        if (body != null) request.post(body.toRequestBody("application/json".toMediaType()))
        return client
            .get()
            .newCall(request.build())
            .execute()
            .use { it.code to it.body.string() }
    }
}
