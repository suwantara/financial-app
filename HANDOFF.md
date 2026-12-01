# Project Handoff — Keuangan Pribadi

> Ringkasan lengkap untuk session berikutnya. Baca ini sebelum mengerjakan
> apa pun agar tidak mengulang keputusan yang sudah dibuat.

## Dua proyek, satu tujuan

| | **React Native (v1)** | **Kotlin (v2)** |
|---|---|---|
| Lokasi | `~/orca/financial-app` | `~/AndroidStudioProjects/KeuanganPribadi` |
| Stack | Expo 58 + Expo Router + Room (via expo-sqlite) | Kotlin 2.2.10 + Jetpack Compose + Room 2.8.5 |
| Status | **Feature-complete, stabil, daily driver** | **Semua fitur paritas tercapai, aktif dikembangkan** |
| GitHub | `suwantara/financial-app` (branch main = kode RN) | `suwantara/financial-app` (branch main = kode Kotlin, di-push setelah RN dihapus dari main) |
| Build | `npx expo start` + EAS cloud | Android Studio + Gradle |
| APK | EAS `preview` profile (99 MB universal) | Gradle `assembleDebug` (60 MB debug) |

**Keputusan arsitektur**: versi Kotlin adalah pengganti jangka panjang.
Versi RN tetap dipertahankan sebagai referensi dan daily driver sampai
versi Kotlin mencapai paritas penuh (termasuk backup/restore).

## Arsitektur versi Kotlin

### Struktur file

```
app/src/main/java/id/pribadi/keuanganv2/
├── MainActivity.kt              # Entry point, FragmentActivity (untuk BiometricPrompt)
├── KeuanganApplication.kt       # Manual DI (database + repositories)
├── backup/
│   ├── BackupRepository.kt      # Export/inspect/restore .kfb
│   └── (backup-crypto port ada di KfbCrypto)
├── data/
│   ├── database.ts → database (Room)
│   ├── migrations/002-budget.ts, 003-wallet.ts → Room Migration
│   ├── FinanceRepository.kt     # CRUD transaksi + kategori + anggaran + CSV
│   ├── SubscriptionRepository.kt # CRUD langganan + alur Bayar
│   ├── WalletRepository.kt      # CRUD rekening dompet
│   ├── AttachmentRepository.kt  # Foto struk (simpan/hapus)
│   ├── BackupRepository.kt      # Export/import .kfb
│   └── local/
│       ├── FinanceDatabase.kt   # Room database v3
│       ├── dao/Daos.kt          # Semua DAO
│       └── entity/Entities.kt   # Semua entity
├── ui/
│   ├── home/HomeScreen.kt       # Beranda
│   ├── analytics/AnalyticsScreen.kt # Analitik
│   ├── subscription/            # Langganan (list + form)
│   ├── wallet/                  # Dompet (menu + form + list)
│   ├── settings/                # Lainnya (menu + sub-layar)
│   ├── transaction/             # Form transaksi (create + edit)
│   ├── backup/BackupScreen.kt   # Backup/restore
│   └── components/              # Shared composables
├── util/Formatters.kt           # Format rupiah, tanggal, mask input
└── theme/Color.kt, Theme.kt, Type.kt
```

### Database schema (Room v3)

5 tabel dengan nama kolom identik ke React Native (memudahkan migrasi data):

| Tabel | Fungsi |
|---|---|
| `categories` | Kategori bawaan + buatan, type: income/expense |
| `transactions` | Transaksi, FK → categories (RESTRICT), unique index (subscription_id, due_date) |
| `subscriptions` | Langganan, FK → categories (RESTRICT) |
| `attachments` | Foto struk, FK → transactions (CASCADE) |
| `app_settings` | Key-value (budget bulanan) |
| `wallet_accounts` | Rekening bank/e-wallet (v3) |

### Migration history

| Version | Perubahan |
|---|---|
| 1 | Skema awal (categories, subscriptions, transactions, attachments) |
| 2 | + app_settings (anggaran bulanan) |
| 3 | + wallet_accounts (rekening dompet) |

**PENTING**: indeks harus memakai nama konvensi Room (`index_<table>_<column>`)
— bukan nama kustom. Room memvalidasi indeks setelah migrasi dan akan
crash bila nama tidak cocok. Sudah diperbaiki dengan MIGRATION_2_3.

### Design system

Dokumentasi lengkap: `docs/DESIGN.md` (di proyek RN). Token utama:

| Token | Nilai | Makna |
|---|---|---|
| Canvas | `#0B0C0E` | Latar |
| Surface | `#17181B` | Kartu |
| Accent | `#B9F55A` | Uang masuk, CTA utama |
| Negative | `#FF9087` | Uang keluar, bahaya |
| Lavender | `#AAA2FF` | Langganan, bank |

Prinsip: warna selalu bermakna, tidak dekoratif. Radius 4 skala
(4/8/12/16/20). Ikon per kategori bawaan, huruf awal untuk kategori buatan.

### Pola yang harus diikuti

- **Kontrol biner**: Switch (bukan tombol Aktifkan/Nonaktifkan)
- **Ripple**: selalu terkurung dalam tombol (`borderless` tidak dipakai)
- **Nomor rekening**: disimpan digit murni, tampil dikelompokkan per 4
- **Backup**: kontainer .kfb sama dengan RN, import menerima v1/v2/v3
- **Wallet & budget**: tidak ikut tergantikan saat restore

### Library

| Library | Versi | Fungsi |
|---|---|---|
| Room | 2.8.5 | Database (KSP) |
| Navigation Compose | 2.10.2 | Navigasi |
| Coil | 2.7.0 | Gambar |
| Glance | 1.2.0 | Widget (belum implement) |
| Biometric | 1.1.0 | Kunci app |
| WorkManager | 2.12.0 | Pengingat harian |

### Fitur lengkap

- [x] Transaksi CRUD + foto struk (Photo Picker, resize 1600px JPEG)
- [x] Kategori CRUD (13 bawaan, proteksi duplikat + terpakai)
- [x] Langganan CRUD + alur Bayar anti-duplikat (transaksi eksklusif)
- [x] Dompet: CRUD rekening bank/e-wallet, salin nomor/pemilik
- [x] Backup .kfb terenkripsi (AES-256-GCM, PBKDF2 600k) — import menerima RN v1/v2/v3
- [x] Analitik: grafik harian, breakdown kategori, tren bulan lalu
- [x] Anggaran bulanan + meter
- [x] Export CSV
- [x] Kunci biometrik
- [x] Widget saldo (belum — Glance API masih berkembang)
- [ ] Export PDF (belum)
- [ ] Chart line trend antar bulan (belum)

### navigasi

Bottom bar 5 tab: Beranda, Analitik, [+] Langganan, Dompet, Lainnya.
Sub-layar: transaction/new, transaction/{id}, subscription/new, etc.
Semua rute terdaftar di `FinanceAppNav.kt` — jangan lupa tambah rute baru
di sana, karena route yang tidak terdaftar menyebabkan force close.

### Gotchas yang sudah diatasi (jangan ulangi)

1. `graphicsLayer` block overload tidak ada di Compose 1.10 — pakai parameter version
2. `animateLongAsState` tidak ada di Compose 1.10 — pakai `Animatable` + converter custom
3. KSP + AGP 9 built-in Kotlin: perlu `android.disallowKotlinSourceSets=false` di gradle.properties
4. Indeks Room harus pakai nama konvensi Room (`index_<table>_<column>`)
5. `SettingsSubHeader` dan composables private tidak bisa diakses lintas file — pastikan visibility
6. Rute navigasi harus terdaftar di NavHost — route yang tidak terdaftar = crash
7. `LocalDate.plusMonths()` di java.time otomatis menjepit (31 Jan + 1 = 28/29 Feb) — tidak perlu logika manual
