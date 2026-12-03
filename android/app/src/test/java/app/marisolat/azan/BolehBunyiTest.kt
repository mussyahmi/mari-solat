package app.marisolat.azan

import android.app.NotificationManager
import android.media.AudioManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BolehBunyiTest {
    private val biasa = AudioManager.RINGER_MODE_NORMAL
    private val semua = NotificationManager.INTERRUPTION_FILTER_ALL

    @Test
    fun biasa_tanpaPanggilan_berbunyi() {
        assertTrue(NotifAzan.bolehBunyi(biasa, semua, AudioManager.MODE_NORMAL))
    }

    @Test
    fun semasaPanggilan_atauBerdering_senyap() {
        assertFalse(NotifAzan.bolehBunyi(biasa, semua, AudioManager.MODE_IN_CALL))
        assertFalse(NotifAzan.bolehBunyi(biasa, semua, AudioManager.MODE_IN_COMMUNICATION))
        assertFalse(NotifAzan.bolehBunyi(biasa, semua, AudioManager.MODE_RINGTONE))
    }

    @Test
    fun senyap_atauJanganGanggu_senyap() {
        assertFalse(NotifAzan.bolehBunyi(AudioManager.RINGER_MODE_SILENT, semua, AudioManager.MODE_NORMAL))
        assertFalse(NotifAzan.bolehBunyi(AudioManager.RINGER_MODE_VIBRATE, semua, AudioManager.MODE_NORMAL))
        assertFalse(NotifAzan.bolehBunyi(biasa, NotificationManager.INTERRUPTION_FILTER_PRIORITY, AudioManager.MODE_NORMAL))
    }
}
