import { CHANGELOG } from '@/lib/changelog';

/**
 * Senarai Apa yang baru untuk aplikasi iOS dan Android: mereka memuatkan fail ini
 * apabila skrin dibuka dan dalam talian, jadi satu deploy laman web mengemas kini
 * apa yang aplikasi paparkan tanpa keluaran aplikasi baharu.
 */
export const dynamic = 'force-static';

export function GET() {
  return Response.json({ entri: CHANGELOG });
}
