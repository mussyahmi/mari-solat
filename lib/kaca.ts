/*
 * Kaca cair untuk bar bawah dan kepala: peta kanta tepi (Chromium) dan pengesan sokongannya.
 */

/** Anjakan maksimum kanta di tepi kaca, dalam piksel. */
export const KANTA_PX = 9;
/** Lebar jalur tepi yang membiaskan, dalam piksel. */
const JALUR_PX = 16;

/**
 * Peta anjakan untuk feDisplacementMap: di dalam jalur tepi kapsul, setiap
 * piksel menunjuk ke dalam (merah = x, hijau = y, 128 = tiada anjakan), jadi
 * kandungan di tepi kelihatan dibesarkan dan dibengkokkan seperti kanta.
 */
export function petaKanta(w: number, h: number): string | null {
  const kanvas = document.createElement('canvas');
  kanvas.width = w;
  kanvas.height = h;
  const ktx = kanvas.getContext('2d');
  if (!ktx) return null;
  const img = ktx.createImageData(w, h);
  const r = h / 2;
  for (let y = 0; y < h; y++) {
    for (let x = 0; x < w; x++) {
      const pusatX = Math.min(Math.max(x + 0.5, r), w - r);
      const vx = x + 0.5 - pusatX;
      const vy = y + 0.5 - r;
      const jarak = Math.hypot(vx, vy) || 1;
      const dalam = r - jarak; // jarak ke tepi, positif di dalam
      let dx = 0;
      let dy = 0;
      if (dalam > 0 && dalam < JALUR_PX) {
        const k = (1 - dalam / JALUR_PX) ** 2;
        dx = (-vx / jarak) * k;
        dy = (-vy / jarak) * k;
      }
      const i = (y * w + x) * 4;
      img.data[i] = Math.round(128 + 127 * dx);
      img.data[i + 1] = Math.round(128 + 127 * dy);
      img.data[i + 2] = 128;
      img.data[i + 3] = 255;
    }
  }
  ktx.putImageData(img, 0, 0);
  return kanvas.toDataURL();
}

/**
 * Hanya Chromium melaksanakan url(#penapis-svg) dalam backdrop-filter.
 * Safari menerima sintaksnya tetapi tidak melukisnya, jadi CSS.supports tidak
 * boleh dipercayai; userAgentData hanya wujud dalam Chromium (termasuk
 * Chrome Android), bukan dalam WebKit (termasuk Chrome di iOS).
 */
export function bolehKanta(): boolean {
  const uad = (navigator as Navigator & { userAgentData?: { brands?: { brand: string }[] } }).userAgentData;
  return !!uad?.brands?.some(b => b.brand === 'Chromium');
}
