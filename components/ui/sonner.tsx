"use client"

import {
  CircleCheckIcon,
  InfoIcon,
  Loader2Icon,
  OctagonXIcon,
  TriangleAlertIcon,
} from "lucide-react"
import { useTheme } from "next-themes"
import { Toaster as Sonner, type ToasterProps } from "sonner"

/**
 * Toast dalam bahasa reka bentuk aplikasi.
 *
 * Sebelum ini app/layout.tsx mengimport Toaster terus daripada "sonner",
 * memintas pembalut ini sepenuhnya, dan menambah `richColors` — yang memaksa
 * palet merah/hijau sonner sendiri. Hasilnya kad putih dengan teks merah
 * terang di atas aplikasi hijau-gelap yang minimalis.
 *
 * Tiada latar berwarna di sini: setiap toast menggunakan permukaan kaca beku
 * yang sama seperti dialog (kaca-pop), dan ikon sahaja yang membawa maksudnya. Itu
 * konsisten dengan seluruh aplikasi, di mana warna digunakan berhemat.
 */
const Toaster = ({ ...props }: ToasterProps) => {
  const { theme = "light" } = useTheme()

  return (
    <Sonner
      theme={theme as ToasterProps["theme"]}
      // Kanan atas bertindih dengan butang menu pada telefon.
      position="top-center"
      className="toaster group"
      icons={{
        success: <CircleCheckIcon className="size-4 text-primary" />,
        info: <InfoIcon className="size-4 text-muted-foreground" />,
        warning: <TriangleAlertIcon className="size-4 text-amaran" />,
        error: <OctagonXIcon className="size-4 text-destructive" />,
        loading: <Loader2Icon className="size-4 animate-spin text-muted-foreground" />,
      }}
      toastOptions={{
        classNames: {
          toast: "toast-kaca",
          title: "font-semibold",
          description: "text-muted-foreground",
          actionButton:
            "rounded-full bg-primary px-3 py-1 text-xs font-semibold text-primary-foreground",
          cancelButton:
            "rounded-full border border-border px-3 py-1 text-xs text-muted-foreground",
        },
      }}
      style={
        {
          "--normal-bg": "oklch(from var(--popover) l c h / var(--kaca-pop-legap))",
          "--normal-text": "var(--popover-foreground)",
          "--normal-border": "var(--kaca-pop-garis)",
          "--border-radius": "22px",
        } as React.CSSProperties
      }
      {...props}
    />
  )
}

export { Toaster }
