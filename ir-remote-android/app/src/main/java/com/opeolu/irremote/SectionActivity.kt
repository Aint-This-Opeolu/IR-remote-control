package com.opeolu.irremote

import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class SectionActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SECTION = "section"
    }

    private lateinit var section: String
    private lateinit var store: CodeStore
    private lateinit var listView: ListView
    private lateinit var codes: MutableList<IrCode>
    private lateinit var adapter: ArrayAdapter<String>
    private var irManager: ConsumerIrManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_section)

        section = intent.getStringExtra(EXTRA_SECTION) ?: "other"
        store = CodeStore(this)
        irManager = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager

        findViewById<TextView>(R.id.tvSectionTitle).text =
            section.replaceFirstChar { it.uppercase() } + " section"

        listView = findViewById(R.id.lvCodes)
        refreshList()

        listView.setOnItemClickListener { _, _, position, _ -> sendCode(codes[position]) }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            confirmDelete(codes[position])
            true
        }

        findViewById<Button>(R.id.btnAddCode).setOnClickListener { showAddDialog() }
    }

    private fun refreshList() {
        codes = store.loadSection(section)
        val labels = codes.map { "${it.name}  (${it.protocol.name})" }
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        listView.adapter = adapter
    }

    private fun sendCode(code: IrCode) {
        val mgr = irManager
        if (mgr == null || !mgr.hasIrEmitter()) {
            Toast.makeText(this, "No IR blaster on this device.", Toast.LENGTH_SHORT).show()
            return
        }

        val pattern = if (code.protocol == Protocol.NEC) {
            NecProtocol.encode(code.address, code.command)
        } else {
            code.rawPattern
        }

        if (pattern.isEmpty()) {
            Toast.makeText(this, "Empty pattern, nothing to send.", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            mgr.transmit(NecProtocol.CARRIER_HZ, pattern)
            Toast.makeText(this, "Sent '${code.name}'", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Send failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDelete(code: IrCode) {
        AlertDialog.Builder(this)
            .setTitle("Delete '${code.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                store.delete(section, code.name)
                refreshList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showAddDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_add_code, null)
        val etName = view.findViewById<EditText>(R.id.etName)
        val rgProtocol = view.findViewById<RadioGroup>(R.id.rgProtocol)
        val rbNec = view.findViewById<RadioButton>(R.id.rbNec)
        val layoutNec = view.findViewById<View>(R.id.layoutNec)
        val layoutRaw = view.findViewById<View>(R.id.layoutRaw)
        val etAddress = view.findViewById<EditText>(R.id.etAddress)
        val etCommand = view.findViewById<EditText>(R.id.etCommand)
        val etRawPattern = view.findViewById<EditText>(R.id.etRawPattern)

        rgProtocol.setOnCheckedChangeListener { _, _ ->
            val necSelected = rbNec.isChecked
            layoutNec.visibility = if (necSelected) View.VISIBLE else View.GONE
            layoutRaw.visibility = if (necSelected) View.GONE else View.VISIBLE
        }

        AlertDialog.Builder(this)
            .setTitle("Add code")
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, "Name is required.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val code = if (rbNec.isChecked) {
                    val addr = etAddress.text.toString().trim().toIntOrNull(16)
                    val cmd = etCommand.text.toString().trim().toIntOrNull(16)
                    if (addr == null || cmd == null) {
                        Toast.makeText(this, "Address/command must be valid hex.", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    IrCode(name, section, Protocol.NEC, address = addr, command = cmd)
                } else {
                    val raw = etRawPattern.text.toString().trim()
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .toIntArray()
                    if (raw.isEmpty()) {
                        Toast.makeText(this, "Raw pattern must have at least one value.", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    IrCode(name, section, Protocol.RAW, rawPattern = raw)
                }

                store.add(code)
                refreshList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
