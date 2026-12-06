package dk.novosel.fin.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The answers of the FIN `pairDevice` action. */
class RedeemResponseTest {

    private val credential = "kQ2wT6yU9iO3pA5sD8fG1hJ4kL7zX0cV6bN2mR8tY4w"

    private val success = """
        {"ok":true,"device_id":"1f4c9a2b7d3e5061","label":"Test device","credential":"$credential"}
    """.trimIndent()

    @Test
    fun readsASuccessfulPairing() {
        val outcome = RedeemResponse.handle(200, success)
        assertTrue(outcome is RedeemOutcome.Paired)
        val paired = outcome as RedeemOutcome.Paired
        assertEquals("1f4c9a2b7d3e5061", paired.deviceId)
        assertEquals("Test device", paired.label)
        assertEquals(credential, paired.credential)
    }

    @Test
    fun rejectsASuccessWithoutACredential() {
        val outcome = RedeemResponse.handle(
            200,
            """{"ok":true,"device_id":"1f4c9a2b7d3e5061","label":"Test device","credential":""}""",
        )
        assertTrue(outcome is RedeemOutcome.Failed)
    }

    @Test
    fun rejectsASuccessWithoutADeviceId() {
        val outcome = RedeemResponse.handle(200, """{"ok":true,"label":"Test device","credential":"$credential"}""")
        assertTrue(outcome is RedeemOutcome.Failed)
    }

    @Test
    fun rejectsAnUnconfirmedOrUnreadableAnswer() {
        assertTrue(RedeemResponse.handle(200, """{"ok":false,"credential":"$credential"}""") is RedeemOutcome.Failed)
        assertTrue(RedeemResponse.handle(200, "not json") is RedeemOutcome.Failed)
        assertTrue(RedeemResponse.handle(200, "") is RedeemOutcome.Failed)
    }

    @Test
    fun reportsAFailedPairingPlainly() {
        val unknown = RedeemResponse.handle(401, """{"error":"Pairing failed"}""")
        assertTrue(unknown is RedeemOutcome.Failed)
        assertTrue((unknown as RedeemOutcome.Failed).message.contains("expired"))

        val throttled = RedeemResponse.handle(429, """{"error":"Pairing failed"}""")
        assertTrue((throttled as RedeemOutcome.Failed).message.contains("Too many attempts"))

        val unconfigured = RedeemResponse.handle(503, """{"error":"Device pairing is not configured"}""")
        assertTrue((unconfigured as RedeemOutcome.Failed).message.contains("cannot pair devices"))

        val rejected = RedeemResponse.handle(400, """{"error":"Invalid JSON payload"}""")
        assertTrue(rejected is RedeemOutcome.Failed)

        val other = RedeemResponse.handle(500, "server error")
        assertEquals("Pairing failed (HTTP 500).", (other as RedeemOutcome.Failed).message)
    }

    @Test
    fun aFailureMessageNeverRepeatsTheAnswerBody() {
        for (status in listOf(400, 401, 429, 500, 503)) {
            val outcome = RedeemResponse.handle(status, """{"error":"$credential"}""")
            val message = (outcome as RedeemOutcome.Failed).message
            assertFalse(message.contains(credential))
        }
    }
}
