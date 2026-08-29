package com.opeolu.irremote

import android.content.Intent
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val irManager = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager
        val hasIr = irManager?.hasIrEmitter() == true

        val status = findViewById<TextView>(R.id.tvIrStatus)
        status.text = if (hasIr) {
            "IR blaster detected"
        } else {
            "No IR blaster found on this device. Sending will not work."
        }

        findViewById<Button>(R.id.btnTv).setOnClickListener { openSection("tv") }
        findViewById<Button>(R.id.btnAc).setOnClickListener { openSection("ac") }
        findViewById<Button>(R.id.btnOther).setOnClickListener { openSection("other") }
    }

    private fun openSection(section: String) {
        val intent = Intent(this, SectionActivity::class.java)
        intent.putExtra(SectionActivity.EXTRA_SECTION, section)
        startActivity(intent)
    }
}
