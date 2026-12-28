package com.rnfverse.rnfmusic.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Google's flow for installed apps: the person signs in in their own browser, which then calls back to a
 * port this app listens on for a few minutes. PKCE and a random state tie the answer to this request.
 */
internal object GoogleBrowserSignIn {
    private fun random(): String =
        ByteArray(32).also { SecureRandom().nextBytes(it) }.let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    /** The Google ID token, or null if the person did not finish. */
    suspend fun idToken(
        clientId: String,
        clientSecret: String,
    ): String? {
        val verifier = random()
        val state = random()
        val challenge =
            Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val (code, redirect) =
            withContext(Dispatchers.IO) {
                ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
                    server.soTimeout = 180_000
                    val redirect = "http://127.0.0.1:${server.localPort}"
                    Desktop.getDesktop().browse(
                        URI(
                            "https://accounts.google.com/o/oauth2/v2/auth?response_type=code&scope=openid%20email%20profile" +
                                "&client_id=${encode(clientId)}&redirect_uri=${encode(redirect)}&state=$state" +
                                "&code_challenge=$challenge&code_challenge_method=S256",
                        ),
                    )
                    var code: String? = null
                    try {
                        server.accept().use { socket ->
                            val line = socket.getInputStream().bufferedReader().readLine().orEmpty()
                            val query =
                                line.substringAfter('?', "").substringBefore(' ').split('&').associate {
                                    it.substringBefore('=') to URLDecoder.decode(it.substringAfter('=', ""), "UTF-8")
                                }
                            if (query["state"] == state) code = query["code"]
                            val page = "You can close this tab and return to RnfMusic."
                            socket.getOutputStream().write(
                                "HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nContent-Length: ${page.length}\r\nConnection: close\r\n\r\n$page"
                                    .toByteArray(),
                            )
                        }
                    } catch (e: SocketTimeoutException) {
                        code = null
                    }
                    code to redirect
                }
            }
        if (code == null) return null
        val result =
            http(
                "https://oauth2.googleapis.com/token",
                "grant_type=authorization_code&code=${encode(code)}&client_id=${encode(clientId)}" +
                    "&client_secret=${encode(clientSecret)}&redirect_uri=${encode(redirect)}&code_verifier=$verifier",
                type = "application/x-www-form-urlencoded",
            )
        return result.body?.string("id_token")
    }
}
