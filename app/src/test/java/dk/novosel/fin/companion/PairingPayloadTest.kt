package dk.novosel.fin.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pairing address the FIN console prints:
 * fin://pair/?server=<origin>&secret=<43-character base64url secret>.
 */
class PairingPayloadTest {

    private val secret = "sZ0mQ7d3lF8yB1wR5tN9vK2jH4gP6aXcYeU8iO0qLwM"

    private fun address(server: String, secretValue: String = secret): String =
        "fin://pair/?server=" + java.net.URLEncoder.encode(server, "UTF-8") +
            "&secret=" + java.net.URLEncoder.encode(secretValue, "UTF-8")

    @Test
    fun readsThePrintedPairingAddress() {
        val scanned = PairingPayloadParser.parse(address("https://fin.example.com"))
        assertTrue(scanned is PairingScan.Ok)
        val payload = (scanned as PairingScan.Ok).payload
        assertEquals("https://fin.example.com", payload.server)
        assertEquals(secret, payload.secret)
        assertEquals("https://fin.example.com/api.php", PairingPayloadParser.redeemUrl(payload))
    }

    @Test
    fun readsAnAddressWithAPort() {
        val scanned = PairingPayloadParser.parse(address("https://fin.example.com:8443"))
        assertTrue(scanned is PairingScan.Ok)
        assertEquals("https://fin.example.com:8443", (scanned as PairingScan.Ok).payload.server)
    }

    @Test
    fun acceptsPlainHttpOnlyForALocalServer() {
        assertTrue(PairingPayloadParser.parse(address("http://localhost:8080")) is PairingScan.Ok)
        assertTrue(PairingPayloadParser.parse(address("http://127.0.0.1:8080")) is PairingScan.Ok)
        val remote = PairingPayloadParser.parse(address("http://fin.example.com"))
        assertTrue(remote is PairingScan.Invalid)
    }

    @Test
    fun rejectsAnythingThatIsNotAPairingAddress() {
        for (text in listOf(
            "",
            "   ",
            "not a url",
            "https://fin.example.com/",
            "fin://other/?server=https%3A%2F%2Ffin.example.com&secret=$secret",
            "fin://pair/extra?server=https%3A%2F%2Ffin.example.com&secret=$secret",
            "fin://pair/",
            "fin://pair/?server=https%3A%2F%2Ffin.example.com",
            "fin://pair/?secret=$secret",
        )) {
            assertTrue("expected $text to be rejected", PairingPayloadParser.parse(text) is PairingScan.Invalid)
        }
    }

    @Test
    fun rejectsAnEmptySecret() {
        val scanned = PairingPayloadParser.parse(address("https://fin.example.com", ""))
        assertTrue(scanned is PairingScan.Invalid)
        val blank = PairingPayloadParser.parse(
            "fin://pair/?server=https%3A%2F%2Ffin.example.com&secret=%20",
        )
        assertTrue(blank is PairingScan.Invalid)
    }

    @Test
    fun rejectsAServerAddressThatIsNotAnOrigin() {
        for (server in listOf(
            "https://fin.example.com/fin",
            "https://fin.example.com/?x=1",
            "https://fin.example.com#top",
            "https://user:pass@fin.example.com",
            "ftp://fin.example.com",
            "fin.example.com",
            "",
        )) {
            val scanned = PairingPayloadParser.parse(address(server))
            assertTrue("expected $server to be rejected", scanned is PairingScan.Invalid)
        }
    }

    @Test
    fun rejectsUnknownOrRepeatedParameters() {
        val extra = "fin://pair/?server=https%3A%2F%2Ffin.example.com&secret=$secret&extra=1"
        assertTrue(PairingPayloadParser.parse(extra) is PairingScan.Invalid)
        val repeated = "fin://pair/?server=https%3A%2F%2Ffin.example.com&secret=$secret&secret=$secret"
        assertTrue(PairingPayloadParser.parse(repeated) is PairingScan.Invalid)
    }

    @Test
    fun rejectsAMalformedPercentEscape() {
        val broken = "fin://pair/?server=https%3A%2F%2Ffin.example.com&secret=%zz"
        assertTrue(PairingPayloadParser.parse(broken) is PairingScan.Invalid)
    }

    @Test
    fun keepsAPlusSignInTheSecretLiteral() {
        val text = "fin://pair/?server=https%3A%2F%2Ffin.example.com&secret=a+b"
        val scanned = PairingPayloadParser.parse(text)
        assertTrue(scanned is PairingScan.Ok)
        assertEquals("a+b", (scanned as PairingScan.Ok).payload.secret)
    }
}
