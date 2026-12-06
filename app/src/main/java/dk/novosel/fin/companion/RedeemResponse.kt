package dk.novosel.fin.companion

import org.json.JSONException
import org.json.JSONObject

/** The outcome of one redeem request. */
sealed interface RedeemOutcome {
    /** The pairing succeeded; [credential] is the device's capture credential. */
    data class Paired(val deviceId: String, val label: String, val credential: String) : RedeemOutcome

    /** The pairing did not happen; [message] is a plain, secret-free reason. */
    data class Failed(val message: String) : RedeemOutcome
}

/**
 * Reads the response of the FIN `pairDevice` action.
 *
 * The server answers 200 with `ok`, `device_id`, `label` and the capture
 * credential, or with an error object and a failing status. Only a complete
 * success is accepted; every other answer becomes a plain message that never
 * repeats anything from the request or the response body.
 */
object RedeemResponse {

    fun handle(status: Int, body: String): RedeemOutcome {
        if (status != 200) return RedeemOutcome.Failed(failureMessage(status))
        val json = try {
            JSONObject(body)
        } catch (error: JSONException) {
            return RedeemOutcome.Failed("The FIN server sent an unreadable answer.")
        }
        if (json.optBoolean("ok", false) != true) {
            return RedeemOutcome.Failed("The FIN server did not confirm the pairing.")
        }
        val credential = json.optString("credential", "")
        val deviceId = json.optString("device_id", "")
        if (credential.isBlank() || deviceId.isBlank()) {
            return RedeemOutcome.Failed("The FIN server returned no capture credential.")
        }
        return RedeemOutcome.Paired(deviceId, json.optString("label", ""), credential)
    }

    private fun failureMessage(status: Int): String = when (status) {
        401 -> "Pairing failed. The code is unknown, already used or expired."
        429 -> "Pairing failed. Too many attempts, try again later."
        503 -> "This FIN installation cannot pair devices."
        400 -> "The FIN server rejected the pairing request."
        else -> "Pairing failed (HTTP $status)."
    }
}
