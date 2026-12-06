package dk.novosel.fin.companion

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Redeems a scanned pairing against the FIN server named in the pairing
 * address. The enrollment secret is sent once and never logged.
 */
class FinPairingClient {

    fun redeem(payload: PairingPayload): RedeemOutcome {
        val body = JSONObject()
            .put("action", "pairDevice")
            .put("secret", payload.secret)
            .toString()
        return try {
            val connection = URL(PairingPayloadParser.redeemUrl(payload)).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.useCaches = false
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Accept", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status >= 400) connection.errorStream else connection.inputStream
                val answer = stream?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
                RedeemResponse.handle(status, answer)
            } finally {
                connection.disconnect()
            }
        } catch (error: IOException) {
            RedeemOutcome.Failed("The FIN server could not be reached.")
        }
    }
}
