'use client';

/**
 * Rangka halaman kanonik.
 *
 * Sebelum ini lapan halaman menggunakan `min-h-screen lg:flex` dan tiga lagi
 * menggunakan `h-full flex … overflow-hidden`, masing-masing dengan pembalut
 * lebar yang berbeza. Semua halaman dalaman kini menggunakan rangka ini.
 *
 * Tiada animasi masuk: kandungan terus kelihatan, sama seperti aplikasi Android dan iPhone.
 */
export default function PageShell({
  tajuk,
  lede,
  aksi,
  children,
}: {
  tajuk: string;
  lede?: string;
  /** Kawalan pilihan yang duduk sebaris dengan tajuk. */
  aksi?: React.ReactNode;
  children: React.ReactNode;
}) {
  return (
    <main className="mx-auto w-full max-w-7xl px-5 pb-16 pt-4 lg:px-10">
      <header className="mb-12 flex items-start justify-between gap-6">
        <div>
          <h1 className="paparan text-4xl lg:text-5xl">{tajuk}</h1>
          {lede && <p className="mt-3 max-w-[62ch] text-pretty text-lg leading-relaxed text-muted-foreground">{lede}</p>}
        </div>
        {aksi}
      </header>

      <div>{children}</div>
    </main>
  );
}
