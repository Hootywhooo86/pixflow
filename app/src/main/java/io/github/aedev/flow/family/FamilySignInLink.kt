package io.github.aedev.flow.family

import android.net.Uri

/** What the browser hands back after a Google or Apple sign-in, at pixflow://auth-callback. */
internal sealed interface FamilySignInLink {
    data class Code(
        val code: String,
    ) : FamilySignInLink

    data class Refused(
        val message: String?,
    ) : FamilySignInLink

    companion object {
        /** Null for any other link. */
        fun of(uri: Uri?): FamilySignInLink? {
            if (uri?.scheme != "pixflow" || uri.host != "auth-callback") return null
            val code = uri.getQueryParameter("code")
            return if (code.isNullOrBlank()) Refused(uri.getQueryParameter("error_description")) else Code(code)
        }
    }
}
