package com.campusquest.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class QrScannerActivity : AppCompatActivity() {

    private val scannerLauncher =
        registerForActivityResult(ScanContract()) { result ->

            if (result.contents != null) {
                val data = Intent().apply {
                    putExtra("QR_CONTENT", result.contents)
                }

                setResult(RESULT_OK, data)
            } else {
                setResult(RESULT_CANCELED)
            }

            finish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            val options = ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Göreve ait QR kodu okut")
                setBeepEnabled(true)
                setOrientationLocked(true)
                setBarcodeImageEnabled(false)
            }

            scannerLauncher.launch(options)
        }
    }
}
