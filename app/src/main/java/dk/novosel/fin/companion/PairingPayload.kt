package dk.novosel.fin.companion

import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URISyntaxException

/**
 * The pairing address the FIN server console prints as a QR code:
 * `fin://pair/?server=<address>&secret=<secret>`.
 */
data class PairingPayload(val server: String, val secret: String)

/** The outcome of reading one scanned QR code. */
sealed interface PairingScan {
    data class Ok(val payload: PairingPayload) : PairingScan
    data class Invalid(val message: String) : PairingScan
}

/**
 * Reads the pairing address. The address carries the FIN server address and
 * the one-time enrollment secret, and nothing else.
 */
object PairingPayloadParser {

    private const val NOT_A_PAIRING_CODE = "This is not a FIN pairing code."
    private val LOCAL_HOSTS = setOf("localhost", "127.0.0.1", "[::1]", "::1")

    fun parse(scanned: String): PairingScan {
        val text = scanned.trim()
        if (text.isEmpty()) return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        val uri = try {
            URI(text)
        } catch (error: URISyntaxException) {
            return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        }
        if (!"fin".equals(uri.scheme, ignoreCase = true)) return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        if (!"pair".equals(uri.host, ignoreCase = true)) return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        val path = uri.rawPath ?: ""
        if (path.isNotEmpty() && path != "/") return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        val query = uri.rawQuery ?: return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        val parameters = readQuery(query) ?: return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        if (parameters.keys != setOf("server", "secret")) return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        val server = parameters["server"] ?: return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        val secret = parameters["secret"] ?: return PairingScan.Invalid(NOT_A_PAIRING_CODE)
        if (secret.isBlank()) return PairingScan.Invalid("The pairing code carries no enrollment secret.")
        if (serverAddress(server) == null) {
            return PairingScan.Invalid("The pairing code names no usable FIN server address.")
        }
        return PairingScan.Ok(PairingPayload(server.trimEnd('/'), secret))
    }

    /** The redeem endpoint of a scanned pairing. */
    fun redeemUrl(payload: PairingPayload): String = payload.server.trimEnd('/') + "/api.php"

    /**
     * The server address is the installation's own origin: a scheme and a
     * host, and nothing else. Plain HTTP is accepted only for a local
     * development server, exactly as the FIN server itself requires.
     */
    private fun serverAddress(value: String): String? {
        if (value.isBlank()) return null
        val uri = try {
            URI(value)
        } catch (error: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host?.lowercase() ?: return null
        if (host.isEmpty()) return null
        if (scheme == "http" && host !in LOCAL_HOSTS) return null
        if (uri.userInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
        val path = uri.rawPath ?: ""
        if (path.isNotEmpty() && path != "/") return null
        return value
    }

    /** Reads `a=1&b=2` into decoded values; null when a part is malformed. */
    private fun readQuery(query: String): Map<String, String>? {
        val values = LinkedHashMap<String, String>()
        for (part in query.split('&')) {
            if (part.isEmpty()) return null
            val separator = part.indexOf('=')
            if (separator <= 0) return null
            val name = percentDecode(part.substring(0, separator)) ?: return null
            val value = percentDecode(part.substring(separator + 1)) ?: return null
            if (values.containsKey(name)) return null
            values[name] = value
        }
        return values
    }

    /**
     * Decodes `%XX` escapes. A `+` stays a `+`: the server percent-encodes
     * the address and the secret, so a plus sign is never a space.
     */
    private fun percentDecode(value: String): String? {
        val bytes = ByteArrayOutputStream(value.length)
        var index = 0
        while (index < value.length) {
            val character = value[index]
            if (character == '%') {
                if (index + 2 >= value.length) return null
                val hex = value.substring(index + 1, index + 3)
                val code = hex.toIntOrNull(16) ?: return null
                bytes.write(code)
                index += 3
            } else {
                bytes.write(value.substring(index, index + 1).toByteArray(Charsets.UTF_8))
                index += 1
            }
        }
        return String(bytes.toByteArray(), Charsets.UTF_8)
    }
}
