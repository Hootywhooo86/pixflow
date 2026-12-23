package io.github.aedev.flow.family

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.local.KeystoreSecretBox
import io.github.aedev.flow.data.local.safePreferencesDataStore
import io.github.aedev.flow.data.profile.StoreScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

private val Context.familyDataStore by safePreferencesDataStore(name = "family_account", scope = StoreScope.PROFILE_PRIVATE)

/** Where the signed-in session is kept between launches. */
internal interface FamilySessionStore {
    val session: Flow<FamilySession?>

    suspend fun save(session: FamilySession?)

    suspend fun saveVerifier(verifier: String?)

    suspend fun verifier(): String?
}

/** Sealed with the Keystore, private to the profile, and in no backup. */
@Singleton
internal class SealedFamilySessionStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : FamilySessionStore {
        private val sessionKey = stringPreferencesKey("session")
        private val verifierKey = stringPreferencesKey("pkce_verifier")

        override val session: Flow<FamilySession?> =
            context.familyDataStore.data
                .map { it[sessionKey] }
                .distinctUntilChanged()
                .map { decode(KeystoreSecretBox.open(it)) }
                .flowOn(Dispatchers.IO)

        override suspend fun save(session: FamilySession?) = put(sessionKey, session?.let(::encode))

        override suspend fun saveVerifier(verifier: String?) = put(verifierKey, verifier)

        override suspend fun verifier(): String? =
            context.familyDataStore.data
                .first()[verifierKey]
                ?.let { withContext(Dispatchers.IO) { KeystoreSecretBox.open(it) } }
                ?.takeIf(String::isNotEmpty)

        private suspend fun put(
            key: androidx.datastore.preferences.core.Preferences.Key<String>,
            value: String?,
        ) {
            val sealed = value?.let { withContext(Dispatchers.IO) { KeystoreSecretBox.seal(it) } }
            context.familyDataStore.edit { if (sealed == null) it.remove(key) else it[key] = sealed }
        }

        private fun encode(session: FamilySession): String =
            buildJsonObject {
                put("access", session.accessToken)
                put("refresh", session.refreshToken)
                put("expires", session.expiresAt)
                put("user", session.userId)
                put("email", session.email)
            }.toString()

        private fun decode(text: String): FamilySession? =
            runCatching {
                val json = Json.parseToJsonElement(text).jsonObject

                fun field(name: String) = json.getValue(name).jsonPrimitive
                FamilySession(
                    accessToken = field("access").content,
                    refreshToken = field("refresh").content,
                    expiresAt = field("expires").long,
                    userId = field("user").content,
                    email = field("email").content,
                )
            }.getOrNull()
    }

/** The viewer's 128bit family account: the same one as 128bitPlay, 128bitfit and 128bit Tracker. Optional everywhere. */
@Singleton
class FamilyAccount internal constructor(
    private val client: FamilyClient,
    private val store: FamilySessionStore,
    private val nowSeconds: () -> Long,
) {
    @Inject
    internal constructor(client: FamilyClient, store: SealedFamilySessionStore) :
        this(client, store, { System.currentTimeMillis() / 1000 })

    private val refreshing = Mutex()

    /** The signed-in account's email, or null while signed out. */
    val email: Flow<String?> = store.session.map { it?.email }.distinctUntilChanged()

    suspend fun currentUserId(): String? = store.session.first()?.userId

    suspend fun signIn(
        email: String,
        password: String,
    ) = store.save(client.signIn(email, password))

    /** False when the account waits for its confirmation email. */
    suspend fun signUp(
        email: String,
        password: String,
    ): Boolean {
        val session = client.signUp(email, password) ?: return false
        store.save(session)
        return true
    }

    suspend fun providers(): Set<FamilyProvider> = client.providers()

    /**
     * The browser page for [provider]. It only ever sees a challenge: the code it sends back is worthless without
     * the verifier kept here, so another app that catches the link gets nothing.
     */
    suspend fun startProviderSignIn(provider: FamilyProvider): String {
        val verifier = base64Url(ByteArray(VERIFIER_BYTES).also(SecureRandom()::nextBytes))
        store.saveVerifier(verifier)
        return client.authorizeUrl(provider, challengeOf(verifier))
    }

    suspend fun finishProviderSignIn(code: String) {
        val verifier = store.verifier() ?: throw FamilyException("That sign-in link is old. Start again from Settings.")
        store.saveVerifier(null)
        store.save(client.exchangeCode(code, verifier))
    }

    /** Signed out here even when the server can't be told. */
    suspend fun signOut() {
        val session = store.session.first()
        store.save(null)
        if (session != null) runCatching { client.signOut(session) }
    }

    /** Deletes the account and what every 128bit app keeps in it. Stays signed in when the server refuses. */
    suspend fun delete() {
        rpc("delete_my_account", JsonObject(emptyMap()))
        store.save(null)
    }

    suspend fun rpc(
        function: String,
        arguments: JsonObject,
    ): JsonElement = client.rpc(function, arguments, accessToken() ?: throw FamilyException("Sign in to your 128bit account first."))

    /** A token good for at least a minute, or null while signed out. Refresh tokens work once, so one caller refreshes. */
    private suspend fun accessToken(): String? =
        refreshing.withLock {
            val session = store.session.first() ?: return null
            if (session.expiresAt - EXPIRY_MARGIN_SECONDS > nowSeconds()) return session.accessToken
            try {
                val fresh = client.refresh(session)
                // Signed out while the refresh was on its way: stay signed out.
                if (store.session.first() == null) return null
                store.save(fresh.copy(email = fresh.email.ifEmpty { session.email }))
                fresh.accessToken
            } catch (e: FamilyException) {
                if (e.rejected) store.save(null)
                throw e
            }
        }

    companion object {
        private const val VERIFIER_BYTES = 48
        private const val EXPIRY_MARGIN_SECONDS = 60

        internal fun challengeOf(verifier: String): String =
            base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))

        private fun base64Url(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
