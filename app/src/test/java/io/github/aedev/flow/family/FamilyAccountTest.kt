package io.github.aedev.flow.family

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.Test
import java.io.IOException
import java.util.Collections

class FamilyAccountTest {
    private class Memory(
        start: FamilySession? = null,
    ) : FamilySessionStore {
        override val session = MutableStateFlow(start)
        var savedVerifier: String? = null

        override suspend fun save(session: FamilySession?) {
            this.session.value = session
        }

        override suspend fun saveVerifier(verifier: String?) {
            savedVerifier = verifier
        }

        override suspend fun verifier() = savedVerifier
    }

    private data class Call(
        val url: String,
        val body: String?,
        val token: String?,
    )

    private val calls: MutableList<Call> = Collections.synchronizedList(mutableListOf())
    private val old = FamilySession("old-access", "old-refresh", expiresAt = 1_000, userId = "u1", email = "me@example.com")

    private fun answer(access: String = "access") =
        """{"access_token":"$access","refresh_token":"refresh","expires_at":9999,"user":{"id":"u1","email":"me@example.com"}}"""

    private fun account(
        store: Memory,
        now: Long = 0,
        respond: (String) -> Pair<Int, String>,
    ) = FamilyAccount(
        FamilyClient { url, body, token ->
            calls += Call(url, body, token)
            respond(url)
        },
        store,
    ) { now }

    private suspend fun failure(block: suspend () -> Unit): FamilyException? =
        try {
            block()
            null
        } catch (e: FamilyException) {
            e
        }

    @Test
    fun `signing in keeps the session`() =
        runBlocking<Unit> {
            val store = Memory()
            account(store) { 200 to answer() }.signIn(" me@example.com ", "pw")

            assertThat(store.session.value?.email).isEqualTo("me@example.com")
            assertThat(calls.single().url).endsWith("/auth/v1/token?grant_type=password")
            assertThat(calls.single().body).contains("\"me@example.com\"")
        }

    @Test
    fun `a wrong password says so and keeps nothing`() =
        runBlocking<Unit> {
            val store = Memory()
            val account = account(store) { 400 to """{"code":400,"msg":"Invalid login credentials"}""" }

            assertThat(failure { account.signIn("a@b.c", "no") }).hasMessageThat().isEqualTo("Invalid login credentials")
            assertThat(store.session.value).isNull()
        }

    @Test
    fun `a new account waits for its email`() =
        runBlocking<Unit> {
            val store = Memory()
            val account = account(store) { 200 to """{"id":"u1","email":"me@example.com","confirmation_sent_at":"now"}""" }

            assertThat(account.signUp("me@example.com", "pw")).isFalse()
            assertThat(store.session.value).isNull()
        }

    @Test
    fun `an old token is refreshed once for callers at the same time`() =
        runBlocking<Unit> {
            val store = Memory(old)
            val account = account(store, now = 2_000) { if ("refresh_token" in it) 200 to answer("new") else 200 to "null" }

            List(5) { async { account.rpc("log_events", JsonObject(emptyMap())) } }.awaitAll()

            assertThat(calls.count { "grant_type=refresh_token" in it.url }).isEqualTo(1)
            assertThat(calls.filter { "/rpc/" in it.url }.map { it.token }.toSet()).containsExactly("new")
        }

    @Test
    fun `being offline or the server being down does not sign out`() =
        runBlocking<Unit> {
            val store = Memory(old)
            assertThat(failure { account(store, now = 2_000) { throw IOException() }.rpc("x", JsonObject(emptyMap())) }).isNotNull()
            assertThat(failure { account(store, now = 2_000) { 503 to "<html>" }.rpc("x", JsonObject(emptyMap())) }).isNotNull()
            assertThat(store.session.value).isEqualTo(old)
        }

    @Test
    fun `a revoked session signs out`() =
        runBlocking<Unit> {
            val store = Memory(old)
            failure {
                account(store, now = 2_000) { 400 to """{"error_description":"Invalid Refresh Token"}""" }.rpc("x", JsonObject(emptyMap()))
            }
            assertThat(store.session.value).isNull()
        }

    @Test
    fun `a refused delete keeps the account signed in`() =
        runBlocking<Unit> {
            val store = Memory(old)
            assertThat(failure { account(store) { 500 to "{}" }.delete() }).isNotNull()
            assertThat(store.session.value).isEqualTo(old)

            account(store) { 204 to "" }.delete()
            assertThat(store.session.value).isNull()
        }

    @Test
    fun `signing out works offline`() =
        runBlocking<Unit> {
            val store = Memory(old)
            account(store) { throw IOException() }.signOut()
            assertThat(store.session.value).isNull()
        }

    @Test
    fun `the browser sees only the challenge and the code works once`() =
        runBlocking<Unit> {
            val store = Memory()
            val account = account(store) { 200 to answer() }
            val url = account.startProviderSignIn(FamilyProvider.GOOGLE)
            val verifier = store.savedVerifier!!

            assertThat(url).doesNotContain(verifier)
            assertThat(url).contains("code_challenge=${FamilyAccount.challengeOf(verifier)}&")

            account.finishProviderSignIn("code")
            assertThat(account.email.first()).isEqualTo("me@example.com")
            assertThat(failure { account.finishProviderSignIn("code") }).isNotNull()
        }

    @Test
    fun `the challenge matches the standard's example`() {
        assertThat(FamilyAccount.challengeOf("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
            .isEqualTo("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")
    }

    @Test
    fun `only providers the project has on are offered`() =
        runBlocking<Unit> {
            val account = account(Memory()) { 200 to """{"external":{"google":true,"apple":false,"email":true}}""" }
            assertThat(account.providers()).containsExactly(FamilyProvider.GOOGLE)
        }
}
