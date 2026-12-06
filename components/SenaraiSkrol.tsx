/**
 * Senarai halaman ilmu. Item terus kelihatan: tiada animasi masuk semasa ditatal
 * (keputusan pemilik, 6 Dis 2026), sama seperti aplikasi Android dan iPhone.
 */
export function SenaraiSkrol({
  children,
  className = '',
}: {
  children: React.ReactNode;
  className?: string;
}) {
  return <div className={className}>{children}</div>;
}

export function ItemSkrol({
  children,
  className = '',
}: {
  children: React.ReactNode;
  className?: string;
}) {
  return <li className={className}>{children}</li>;
}
