package com.opeolu.irremote

import android.content.Context
import org.json.JSONArray
import java.io.File

class CodeStore(private val context: Context) {

    private val file: File
        get() = File(context.filesDir, "codes.json")

    fun loadAll(): MutableList<IrCode> {
        if (!file.exists()) return mutableListOf()
        val text = file.readText()
        if (text.isBlank()) return mutableListOf()
        val arr = JSONArray(text)
        val list = mutableListOf<IrCode>()
        for (i in 0 until arr.length()) {
            list.add(IrCode.fromJson(arr.getJSONObject(i)))
        }
        return list
    }

    fun saveAll(codes: List<IrCode>) {
        val arr = JSONArray()
        codes.forEach { arr.put(it.toJson()) }
        file.writeText(arr.toString())
    }

    fun loadSection(section: String): MutableList<IrCode> =
        loadAll().filter { it.section == section }.toMutableList()

    fun add(code: IrCode) {
        val all = loadAll()
        val idx = all.indexOfFirst { it.section == code.section && it.name == code.name }
        if (idx >= 0) all[idx] = code else all.add(code)
        saveAll(all)
    }

    fun delete(section: String, name: String) {
        val all = loadAll()
        all.removeAll { it.section == section && it.name == name }
        saveAll(all)
    }
}
