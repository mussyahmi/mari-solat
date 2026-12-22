package app.marisolat.tetapan

/** Saiz teks pilihan pengguna (lib/saiz-teks.ts web): pekali yang didarab dengan skala fon sistem. */
object SaizTeks {
    const val LALAI = "normal"

    /** Susunan paparan dalam Tetapan: kecil ke besar. */
    val SEMUA: List<Pair<String, Float>> = listOf("kecil" to 0.875f, "sederhana" to 0.9375f, "normal" to 1f)

    /** Saiz "Aa" pada pilihan (sp): 14/16/18, sama seperti iOS; web kini mengikut nilai yang sama. */
    val CONTOH: Map<String, Float> = mapOf("kecil" to 14f, "sederhana" to 16f, "normal" to 18f)

    /** Pekali bagi id; id tidak dikenali jatuh ke Normal (1.0). */
    fun skala(id: String?): Float = SEMUA.firstOrNull { it.first == id }?.second ?: 1f

    /** Id sah, atau Normal. */
    fun sah(id: String?): String = if (SEMUA.any { it.first == id }) id!! else LALAI
}
