package net.sigmabeta.sage.sample.server

import net.sigmabeta.sage.server.EnvReader
import net.sigmabeta.sage.server.isLoopbackHost

/**
 * Runtime configuration, sourced from environment variables.
 *
 * The defaults target a local demo: bind all interfaces on port 8080 so a phone on the same LAN can
 * open the app, and keep Users and Sessions in `sage-sample.db` in the working directory. The server
 * holds Users and Sessions (see `docs/adr/0001-server-held-users-and-sessions.md`), so besides the
 * listen address it needs the database file and whether its Session cookie is `Secure`.
 *
 * [secureCookie] defaults off because the local demo is plain HTTP; turn it on behind TLS. A server
 * that binds a non-loopback address with it off sends Session cookies in the clear, which
 * [warnsOfInsecureCookie] flags at startup.
 */
data class ServerConfig(
    val port: Int,
    val bindHost: String,
    val dbPath: String,
    val secureCookie: Boolean,
) {
    /** True when this config would send Session cookies without `Secure` to a non-loopback peer. */
    fun warnsOfInsecureCookie(): Boolean = !secureCookie && !isLoopbackHost(bindHost)

    companion object {
        const val DEFAULT_PORT = 8080
        const val DEFAULT_BIND_HOST = "0.0.0.0"
        const val DEFAULT_DB_PATH = "sage-sample.db"

        fun fromEnv(lookup: (String) -> String? = System::getenv): ServerConfig {
            val env = EnvReader(lookup)
            return ServerConfig(
                port = env.port("SAGE_SAMPLE_PORT", DEFAULT_PORT),
                bindHost = env.text("SAGE_SAMPLE_BIND_HOST", DEFAULT_BIND_HOST),
                dbPath = env.text("SAGE_SAMPLE_DB_PATH", DEFAULT_DB_PATH),
                secureCookie = env.flag("SAGE_SAMPLE_SECURE_COOKIE"),
            )
        }
    }
}
