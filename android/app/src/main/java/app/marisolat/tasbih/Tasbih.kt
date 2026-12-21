package app.marisolat.tasbih

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Satu zikir (lib/tasbih.ts web, dijana ke tasbih.json). [target] 0 = bebas. */
@Serializable
class PresetTasbih(val id: String, val name: String, val arabic: String? = null, val target: Int)

@Serializable
private class SenaraiPreset(val presets: List<PresetTasbih>)

fun muatPreset(json: String): List<PresetTasbih> =
    Json { ignoreUnknownKeys = true }.decodeFromString<SenaraiPreset>(json).presets

/**
 * Kiraan tasbih (app/tasbih/page.tsx web): zikir aktif, kiraan dan pusingan bagi setiap zikir.
 * Tidak berubah; setiap operasi memulangkan keadaan baharu.
 */
data class KeadaanTasbih(
    val aktif: String = "selawat",
    val kiraan: Map<String, Int> = emptyMap(),
    val pusingan: Map<String, Int> = emptyMap(),
) {
    /** +1. Pada sasaran: kiraan kembali 0, pusingan +1 dan pasangan kedua benar. Bebas tidak pernah siap. */
    fun tambah(presets: List<PresetTasbih>): Pair<KeadaanTasbih, Boolean> {
        val sekarang = kiraan[aktif] ?: 0
        val sasaran = presets.firstOrNull { it.id == aktif }?.target ?: 0
        val seterusnya = sekarang + 1
        return if (sasaran > 0 && seterusnya >= sasaran) {
            copy(kiraan = kiraan + (aktif to 0), pusingan = pusingan + (aktif to (pusingan[aktif] ?: 0) + 1)) to true
        } else {
            copy(kiraan = kiraan + (aktif to seterusnya)) to false
        }
    }

    /** -1, tidak kurang daripada 0. */
    fun tolak(): KeadaanTasbih {
        val sekarang = kiraan[aktif] ?: 0
        return if (sekarang <= 0) this else copy(kiraan = kiraan + (aktif to sekarang - 1))
    }

    /** Kosongkan kiraan dan pusingan zikir aktif sahaja. */
    fun kosongkan() = copy(kiraan = kiraan + (aktif to 0), pusingan = pusingan + (aktif to 0))

    fun tukar(id: String) = copy(aktif = id)

    /** Id aktif yang tiada dalam senarai kembali ke zikir pertama (Selawat), supaya ketikan tidak hilang. */
    fun sahkan(presets: List<PresetTasbih>): KeadaanTasbih =
        if (presets.any { it.id == aktif }) this else copy(aktif = presets.first().id)

    /** Bentuk simpanan sama seperti web: `active`, `counts`, `cycles`. */
    fun keJson(): String = buildJsonObject {
        put("active", aktif)
        put("counts", buildJsonObject { kiraan.forEach { (k, v) -> put(k, v) } })
        put("cycles", buildJsonObject { pusingan.forEach { (k, v) -> put(k, v) } })
    }.toString()

    companion object {
        /** Pulih daripada simpanan; kosong atau rosak kembali ke Selawat dengan sifar. */
        fun pulih(json: String?): KeadaanTasbih {
            if (json.isNullOrBlank()) return KeadaanTasbih()
            return try {
                val o = Json.parseToJsonElement(json).jsonObject
                KeadaanTasbih(
                    aktif = (o["active"] as? JsonPrimitive)?.contentOrNull ?: "selawat",
                    kiraan = nombor(o["counts"]),
                    pusingan = nombor(o["cycles"]),
                )
            } catch (e: Exception) {
                KeadaanTasbih()
            }
        }

        private fun nombor(e: kotlinx.serialization.json.JsonElement?): Map<String, Int> =
            (e as? JsonObject)?.mapNotNull { (k, v) ->
                (v as? JsonPrimitive)?.intOrNull?.takeIf { it >= 0 }?.let { k to it }
            }?.toMap().orEmpty()
    }
}
