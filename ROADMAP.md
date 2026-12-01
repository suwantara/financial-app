# Roadmap & Saran — Kendali

Kumpulan saran fitur, kebutuhan teknis, dan library pihak ketiga yang
pernah dibahas dalam sesi pengembangan. Dipakai sebagai acuan
menentukan kerja berikutnya. Terakhir diperbarui: 1 Desember 2026
(app versi 0.13.0, code 15).

Keterangan status: ✅ selesai · ⬜ belum · ⏳ ditunda dengan alasan.

---

## 1. Peta fitur

### Selesai

| Fitur | Versi | Catatan |
|---|---|---|
| ✅ Heatmap "Ritme Setahun" (gaya grid kontribusi) | 0.9.0 | Analitik, grid 12×31, ketuk sel baca nominal |
| ✅ Editor anggaran bulanan (restorasi regresi) | 0.9.1 | Meter di kartu saldo Beranda |
| ✅ Widget layar utama + catat cepat | 0.10.0 | Saldo bulan + tombol "+ Masuk"/"− Keluar", Glance |
| ✅ Hutang & piutang dengan tenor + bunga | 0.11.0 | Tabel loans, cicilan, progres terbayar |
| ✅ Kartu kredit/debit (Mastercard/Visa) di Dompet | 0.11.0 | Nomor 16 digit, jaringan, masa berlaku; CVV tidak disimpan |
| ✅ Nominal ter-group otomatis ("12.000.000") | 0.11.1 | MaskedField di pokok/cicilan/anggaran |
| ✅ Bunga per bulan (pinjaman online) | 0.12.0 | Toggle per tahun / per bulan |
| ✅ Hapus pinjaman/piutang | 0.12.0 | Form Ubah + konfirmasi; cicilan lama tetap jadi riwayat |
| ✅ Batas list Beranda + tombol "Lihat semua transaksi" | 0.12.0 | 8 terbaru → layar Riwayat dengan navigasi bulan |
| ✅ Catat pencairan dana pinjaman sebagai arus kas | 0.13.0 | Hutang = uang masuk (kredit), piutang = uang keluar (debit) |
| ✅ Pilihan sumber dana saat catat pengeluaran | 0.13.0 | Saldo / dana pinjaman aktif; transaksi bertag `loan_id` |
| ✅ Saldo tunai terpisah dari hutang/piutang | 0.13.0 | Baris info di kartu saldo Beranda |

### Belum dikerjakan (urutkan sesuai prioritas)

| Ide | Mengapa penting | Efek |
|---|---|---|
| ⬜ Anggaran per kategori | Anggaran saat ini satu angka global; pengeluaran bisa "bocor" per kategori tanpa terlihat | Tabel anggaran per kategori + bar progres di Analitik |
| ⬜ Proyeksi saldo akhir bulan | Insight "per 31 Des diperkirakan sisa Rp X" dari saldo hari ini + langganan jatuh tempo + rata-rata pengeluaran harian | Data sudah tersedia; render di Beranda/Analitik |
| ⬜ Tagihan ber-mata uang asing (USD/EUR) | Langganan developer (domain, hosting, API, AI) ditagih dalam USD; perlu kurs + konversi Rupiah | Ubah skema langganan + sumber kurs (manual/otomatis) |
| ⬜ Lihat riwayat cicilan per pinjaman | Cicilan terekam sebagai transaksi biasa; tanpa filter khusus, sulit melihat riwayat cicilan satu pinjaman | Filter `loan_id` di layar Riwayat/detail pinjaman |
| ⬜ Prioritas pelunasan / saran alokasi dana | Bila punya beberapa pinjaman aktif, mana yang dilunasi dulu (bunga terbesar / nominal terkecil) | Murni kalkulasi tampilan |

---

## 2. Kebutuhan teknis (utang yang diakui)

| Item | Kondisi | Rencana |
|---|---|---|
| ⬜ Backup .kfb belum menyertakan tabel `loans` dan kolom kartu dompet | Backup hanya menyalin tabel lama; pinjaman/kartu tidak ikut dipulihkan | Perluas manifest backup + kompatibilitas mundur saat memulihkan |
| ⬜ Predictive back (transisi mengikuti jari saat swipe) | Dimatikan karena di HyperOS/Android 16 animasi sistem menimpa transisi aplikasi | Eksperimen kembali dengan `activity` versi terbaru + Navigation predictive support |
| ⬜ Seragamkan nama file hasil export | Backup masih `keuangan-pribadi-*.kfb`, CSV masih `transaksi-keuangan-*.csv` | Ganti pola ke `kendali-*` (opsional) |
| ⬜ Uji migrasi database | 6 migrasi sudah ada, 0 yang teruji; pernah terjadi regresi indeks | Tambah room-testing (lihat bagian Library) |

---

## 3. Library pihak ketiga

### Tingkat A — direkomendasi kuat (risiko & pengujian)

| Library | Untuk | Alasan |
|---|---|---|
| `androidx.room:room-testing` | Uji migrasi DB 1→2 … 5→6 | 6 migrasi, data nyata di perangkat; satu migrasi salah = data hilang. Contoh kasus nyata: regresi indeks wallet_accounts |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | Uji Flow/ViewModel deterministik | Semua ViewModel berbasis Flow; tanpa ini hanya teruji lewat sentuhan manual |
| `app.cash.turbine:turbine` | Assert emisi Flow jadi 3 baris | Pelengkap testFlow ViewModel & repository |
| `com.google.truth:truth` | Assertion lebih terbaca | Pelengkap JUnit yang sudah ada |

### Tingkat B — saat kebutuhannya muncul

| Library | Kapan dibutuhkan | Catatan |
|---|---|---|
| `androidx.datastore:datastore-preferences` | Bila pengaturan (kunci, pengingat) makin banyak dan SharedPreferences terasa kacau | Saat ini 4 file menulis prefs langsung; alternatif tanpa library: konsolidasi ke tabel AppSettings yang sudah ada |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | Saat memperkuat format backup .kfb | Backup memakai org.json mentah; @Serializable membuat manifest typed + versioned |
| `ch.acra:acra-http` | Bila aplikasi dipakai orang lain dan crash perlu terlacak | Laporan crash tanpa cloud Google; konsisten dengan prinsip data di perangkat |
| `com.patrykandpatrick.vico` (Vico) | Bila butuh jenis chart baru (line/area interaktif) | 3 grafik saat ini buatan sendiri dan cukup |
| Hilt / Koin | Bila jumlah ViewModel/factory mulai melelahkan | DI manual (Application + factory) masih sehat |

### Sengaja tidak dipakai

| Library | Alasan |
|---|---|
| Retrofit / Ktor | Aplikasi offline-first; tidak ada panggilan jaringan (kecuali nanti fitur kurs otomatis) |
| Firebase Crashlytics | Butuh akun Google/cloud; bertentangan dengan prinsip "data tersimpan di perangkat" (ACRA lebih pas) |
| Lottie, Accompanist, OpenCSV, RxJava | Tidak ada kebutuhan yang memakai |

---

## 4. Penataan versi androidx yang tertunda

| Library | Versi kini | Catatan |
|---|---|---|
| `androidx.core:core-ktx` | 1.10.1 | Tua dibanding compileSdk 37; naikkan ke versi terkini |
| `androidx.activity:activity-compose` | 1.8.0 | Tua; penting nanti bila mengaktifkan kembali predictive back |
| `androidx.biometric:biometric` | 1.1.0 | Stabil terbaru; aman dipertahankan |
| Navigation Compose / Room / Glance / Work | terbaru | Sudah sesuai |

---

## Catatan pemakaian dokumen ini

1. Pilih item, sebutkan namanya dalam sesi (misalnya "kerjakan anggaran per kategori").
2. Fitur besar tetap lewat diskusi singkat desain → implementasi → verifikasi di perangkat → commit.
3. Saat item selesai, pindahkan ke tabel "Selesai" beserta nomor versinya, dan tambahkan entri CHANGELOG.
