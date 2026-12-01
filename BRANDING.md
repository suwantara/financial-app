# Branding — Kendali

Acuan identitas visual aplikasi: nama, warna, ikon, dan semua ukuran yang
diperlukan jika branding ingin diganti atau diperbarui.

## Identitas saat ini

| Elemen | Nilai |
|---|---|
| Nama aplikasi (launcher) | **Kendali** |
| Sumber nama | Tagline aplikasi: "Keuanganmu, tetap dalam kendalimu." |
| Konsep ikon | Lettermark "K" — batang & lengan atas limau (uang masuk), kaki bawah koral (pengeluaran) |
| Latar ikon | Canvas gelap aplikasi |

## Palet warna

Sumber kebenaran: `app/src/main/java/id/pribadi/keuanganv2/ui/theme/Color.kt`.
Aturan palet: warna selalu bermakna (limau = uang masuk & aksi utama,
koral = pengeluaran & bahaya, lavender = langganan), sisanya netral.

| Peran | Hex |
|---|---|
| Aksen utama (limau) | `#B9F55A` |
| Aksen tertekan | `#A2DE42` |
| Latar ikon / canvas | `#0B0C0E` |
| Ink (teks utama) | `#F6F7F2` |
| Koral (pengeluaran/bahaya) | `#FF9087` |
| Lavender (langganan) | `#AAA2FF` |

## Ukuran ikon

### 1. File master (bahan desain)

- **1024 × 1024 px** — kanvas sumber saat mendesain di Figma/Illustrator/vektor.
- Semua ukuran lain diturunkan dari file ini.

### 2. Ikon adaptif (dipakai semua HP modern, minSdk 29)

| Layer | Ukuran | File di project |
|---|---|---|
| Foreground | 108 × 108 dp (viewport vektor) | `app/src/main/res/drawable/ic_launcher_foreground.xml` |
| Background | 108 × 108 dp (viewport vektor) | `app/src/main/res/drawable/ic_launcher_background.xml` |
| Monochrome (ikon bertema Android 13+) | sama dengan foreground | dirujuk otomatis oleh `mipmap-anydpi/ic_launcher.xml` |

**Zona aman**: konten penting hanya boleh di dalam **lingkaran 66 dp** di
tengah kanvas 108 dp — sisanya terpotong bentuk mask launcher (bulat,
squircle, dst. tergantung HP).

Pembatasan praktis di kanvas master 1024 px: gambar konten utama hanya di
dalam **lingkaran tengah ±626 px** (≈61% lebar kanvas). Latar boleh penuh.

### 3. Fallback raster per densitas

Folder `app/src/main/res/mipmap-*dpi/`, format `.webp`:

| Folder | Ukuran (px) |
|---|---|
| `mipmap-mdpi` | 48 × 48 |
| `mipmap-hdpi` | 72 × 72 |
| `mipmap-xhdpi` | 96 × 96 |
| `mipmap-xxhdpi` | 144 × 144 |
| `mipmap-xxxhdpi` | 192 × 192 |

Dua file per folder: `ic_launcher.webp` (kotak membulat, radius ±18%) dan
`ic_launcher_round.webp` (lingkaran penuh).

### 4. Ikon listing Play Store (jika dipublikasi)

- **512 × 512 px**, PNG 32-bit.
- Tanpa sudut membulat buatan sendiri; Play Store yang memask-nya.
- Tanpa teks kecil dan tanpa transparansi.

## Lokasi nama aplikasi

| Lokasi | Isi |
|---|---|
| `app/src/main/res/values/strings.xml` | `app_name` → label launcher & activity |
| `ui/settings/SettingsScreen.kt` | Footer layar Lainnya: "KENDALI · VERSI KOTLIN" |

Package ID `id.pribadi.keuanganv2` sengaja tidak diubah (identitas internal;
menggantinya berisiko kehilangan data Room dan pemulihan backup).

## Cara mengganti branding

1. Siapkan desain baru: master 1024 × 1024 (atau cukup layer foreground baru
   jika latar tetap gelap `#0B0C0E`).
2. Perbarui `ic_launcher_foreground.xml` / `ic_launcher_background.xml`
   (vektor) — jaga konten di dalam zona aman 66 dp.
3. Render ulang fallback webp 48/72/96/144/192 px dari desain yang sama
   (geometri harus identik dengan vektornya).
4. Jika nama ikut berubah: ubah `app_name` di `strings.xml` dan footer di
   `SettingsScreen.kt`.
5. Build & install, lalu hapus aplikasi dari layar utama dan pasang lagi jika
   ikon lama masih muncul (cache launcher).

Catatan kecil yang belum diseragamkan (opsional): nama file hasil export di
folder Download masih berpola `keuangan-pribadi-*.kfb` dan
`transaksi-keuangan-*.csv`.
