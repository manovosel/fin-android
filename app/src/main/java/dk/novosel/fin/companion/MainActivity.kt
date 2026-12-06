package dk.novosel.fin.companion

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.text.DateFormat
import java.util.Date

/**
 * The only screen: not paired, or paired with the FIN host and the pairing
 * date. A failed or expired pairing shows a plain error.
 */
class MainActivity : Activity() {

    private lateinit var store: CredentialStore
    private lateinit var status: TextView
    private lateinit var detail: TextView
    private lateinit var scan: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = CredentialStore(this)
        status = findViewById(R.id.status)
        detail = findViewById(R.id.detail)
        scan = findViewById(R.id.scan)
        scan.setOnClickListener { startScan() }
        showPairing()
    }

    private fun showPairing() {
        val pairing = store.pairing()
        if (pairing == null) {
            status.text = getString(R.string.not_paired)
            detail.text = ""
            scan.isEnabled = true
            return
        }
        status.text = getString(R.string.paired_with, pairing.server)
        detail.text = getString(
            R.string.paired_on,
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(pairing.pairedAt)),
        )
        scan.isEnabled = false
    }

    private fun showError(message: String) {
        status.text = getString(R.string.not_paired)
        detail.text = message
        scan.isEnabled = true
    }

    private fun startScan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        GmsBarcodeScanning.getClient(this, options)
            .startScan()
            .addOnSuccessListener { barcode -> onScanned(barcode.rawValue.orEmpty()) }
            .addOnFailureListener { showError(getString(R.string.scan_failed)) }
    }

    private fun onScanned(text: String) {
        when (val scanned = PairingPayloadParser.parse(text)) {
            is PairingScan.Invalid -> showError(scanned.message)
            is PairingScan.Ok -> redeem(scanned.payload)
        }
    }

    private fun redeem(payload: PairingPayload) {
        status.text = getString(R.string.pairing)
        detail.text = ""
        scan.isEnabled = false
        Thread {
            val outcome = FinPairingClient().redeem(payload)
            runOnUiThread {
                when (outcome) {
                    is RedeemOutcome.Failed -> showError(outcome.message)
                    is RedeemOutcome.Paired -> {
                        store.save(payload.server, System.currentTimeMillis(), outcome.credential)
                        showPairing()
                    }
                }
            }
        }.start()
    }
}
