// Zon pilihan sendiri kekal sehingga pengguna menukarnya; ia tidak tamat masa.
// Pengesanan lokasi senyap tidak boleh menggantikannya.
const KEY = 'msolat_zone_manual';
// Kunci lama (tamat selepas 24 jam). Masih dibaca sekali supaya pilihan sedia ada tidak hilang.
const KEY_LAMA = 'msolat_manual_zone_until';

export function setManualZone(v: boolean) {
  if (typeof window === 'undefined') return;
  localStorage.removeItem(KEY_LAMA);
  if (v) localStorage.setItem(KEY, '1');
  else localStorage.removeItem(KEY);
}

export function isManualZone() {
  if (typeof window === 'undefined') return false;
  if (localStorage.getItem(KEY) === '1') return true;
  if (localStorage.getItem(KEY_LAMA) !== null) {
    setManualZone(true);
    return true;
  }
  return false;
}
