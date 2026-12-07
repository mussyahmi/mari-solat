package app.marisolat.peringatan

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StorPeringatanTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun ds() = PreferenceDataStoreFactory.create { tmp.newFile("p.preferences_pb").also { it.delete() } }

    @Test fun topikDanSimpanan() = runBlocking {
        val d = ds()
        val s = StorPeringatan(d)
        assertEquals(Topik.KEIBUBAPAAN, s.topik.first())
        assertEquals(emptyList<String>(), s.simpanan.first())
        s.pilihTopik(Topik.RAHMAT)
        assertEquals(Topik.RAHMAT, s.topik.first())
        s.togolSimpan("q2:45")
        s.togolSimpan("b528")
        assertEquals(listOf("b528", "q2:45"), s.simpanan.first())
        s.togolSimpan("q2:45")
        assertEquals(listOf("b528"), s.simpanan.first())
    }

    @Test fun nilaiRosak_diabaikan() = runBlocking {
        val d = ds()
        d.edit {
            it[stringPreferencesKey("msolat_peringatan_simpan")] = "bukan json"
            it[stringPreferencesKey("msolat_peringatan_topik")] = "entah"
        }
        val s = StorPeringatan(d)
        assertEquals(emptyList<String>(), s.simpanan.first())
        assertEquals(Topik.KEIBUBAPAAN, s.topik.first())
    }
}
