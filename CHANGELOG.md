# Changelog — Keuangan Pribadi (versi Kotlin)

Format mengikuti [Keep a Changelog](https://keepachangelog.com/); nomor versi mengikuti SemVer (pra-1.0: fitur baru menaikkan minor). `versionName` APK selalu sama dengan tag terbaru; `versionCode` menaik per rilis.

## [Unreleased] - redesign/v2-ledger

### Changed
- Rombakan antarmuka "Ledger": saldo sebagai fokus tunggal tanpa blok warna penuh, navigasi rata dengan indikator titik, ringkasan bulanan tanpa kartu, tipografi jurnal (Inter tabular, uang 36 sp), chip dompet hantu, dan palet neutral hangat
- Grafik saldo dompet menampilkan state kosong saat semua nilai nol (menghilangkan label sumbu berulang)

## [0.16.0] - 2026-12-05

### Added
- Saldo awal, penyesuaian saldo, dompet IDR/USD/SGD/EUR, dan transfer dengan biaya admin. Riwayat lama dimigrasikan ke dompet Riwayat IDR.
- Split, tag, transaksi berulang, anggaran kategori dengan rollover, target tabungan, serta pelunasan langganan dengan lampiran.
- Pindai struk dan tiga halaman pertama PDF secara lokal, dengan konfirmasi sebelum menyimpan.
- Enkripsi database dengan SQLCipher dan Android Keystore, cadangan KFB dipertahankan, plus ekspor CSV, Excel, dan PDF.
- Kurs referensi USD, SGD, dan EUR otomatis saat online serta harian; riwayat lokal terenkripsi; koreksi manual bertahan sampai pengguna kembali ke kurs otomatis.
- Switch mode terang/gelap di Pengaturan; tema mengikuti sistem sampai pengguna memilih mode tersimpan.

### Changed
- Tema terang/gelap memakai palet Kendali saat ini (limau, koral, lavender) sebagai acuan; batas kontrol tetap memakai `LineStrong` (kontras non-teks lolos WCAG) dan skala spacing/radius design system 0.15.0 dipertahankan
- Font Inter dengan angka tabular untuk nominal uang
- Penyamaran saldo, empat tab utama, dan form transaksi cepat dengan kalkulator

## [0.15.0] - 2026-12-05

### Changed
- Kontras non-teks diperbaiki: batas field, tombol, dan kartu memakai `LineStrong` (4.0:1 di permukaan, 4.4:1 di kanvas), dipetakan lewat `outline` di tema
- Skala spacing diseragamkan ke 4/8/12/16/20/24 dp dan radius ke 4/8/12/16/20 dp
- Target sentuh chip penyedia dan tombol pil dinaikkan ke minimal 44 dp
- Microcopy: tombol cepat Beranda "Catat masuk"/"Catat keluar", subjudul daftar "Diurutkan per tanggal", em dash dihapus dari teks dan komentar
- `docs/DESIGN.md` baru: arah desain, dial, token kontras terukur, skala spacing/radius, aturan microcopy

## [0.14.1] - 2026-12-05

### Fixed
- Form dompet menolak penambahan Bank dan E-Wallet: ViewModel selalu mengirim jaringan kartu default sehingga validasi repository menolak tipe non-kartu
- Nomor kartu bisa berantakan saat diketik cepat: field nomor dan masa berlaku kini memakai `rememberMaskedField`
- Force close saat menekan Bayar di Langganan: nested scroll antara layar pembayaran dan form transaksi
- Validasi dompet diekstrak ke fungsi murni dan dikunci oleh `WalletAccountValidationTest`

## [0.14.0] - 2026-12-01

### Added
- Pemeriksa update otomatis: saat dibuka (maks. tiap 4 jam) aplikasi mengecek rilis terakhir di GitHub dan menawarkan dialog "Unduh & pasang"; cek manual lewat ketukan footer versi di Lainnya
- APK rilis diunggah ke GitHub Releases sehingga pemeriksa selalu menemukan paket terbaru; distribusi ke tester tidak lagi lewat kirim-file manual

### Changed
- Menambah permission `INTERNET` dan `REQUEST_INSTALL_PACKAGES`, dipakai hanya untuk memeriksa & memasang update; data keuangan tetap tidak dikirim ke mana pun

## [0.13.1] - 2026-12-01

### Fixed
- Double screen kambuh pada rute pinjaman: tiga rute (`loans`, `loan/new`, `loan/{id}/edit`) ditambahkan setelah sweeping OpaqueScreen dan luput dibungkus, sehingga layar belakang tembus saat transisi. Kini dibungkus + test penjaga struktur (`FinanceAppNavStructureTest`) yang gagal bila ada rute composable tanpa OpaqueScreen

## [0.13.0] - 2026-12-01

### Added
- Pencairan dana pinjaman kini bisa dicatat sebagai arus kas (hutang = uang masuk/kredit, piutang = uang keluar/debit) lewat saklar di form pinjaman baru
- Form pengeluaran punya pilihan **Sumber dana**: Saldo sendiri atau dana pinjaman aktif; transaksi bertag ke pinjaman tersebut dan kartu pinjaman menampilkan "Dana pinjaman terpakai"
- Beranda memisahkan **Saldo tunai** dari **Hutang sisa** dan **Piutang sisa** (ditampilkan sebagai info di bawah meter, tidak lagi mencampur perhitungan)

## [0.12.0] - 2026-12-01

### Added
- Pinjaman bisa memilih dasar hitung bunga **per tahun** atau **per bulan** (pinjaman online seperti cicilan Shopee memakai bunga bulanan)
- Hapus pinjaman/piutang dari form Ubah, dengan konfirmasi; transaksi cicilan lama tetap jadi riwayat
- Beranda menampilkan 8 transaksi terbaru dengan tombol "Lihat semua transaksi" ke layar Riwayat penuh (bisa pindah bulan)

## [0.11.1] - 2026-12-01

### Fixed
- Nominal pokok dan cicilan pinjaman serta anggaran kini ter-group otomatis saat mengetik ("12.000.000") dengan kursor aman, gaya identik form transaksi
- Rekam cicilan tidak bisa lagi melewati tenor (25/24 tidak mungkin terjadi); pinjaman lunas penuh hanya menawarkan "Lihat / ubah"

## [0.11.0] - 2026-12-01

### Added
- Hutang & piutang (menu Perencanaan): catat pinjaman dengan pihak, pokok, bunga flat per tahun, tenor, dan cicilan per bulan beserta saran hitung otomatis; rekam cicilan langsung membuat transaksi arus kas dan progres terbayar tampil per pinjaman; lunas otomatis saat semua cicilan terekam
- Kartu kredit/debit di Dompet: jenis "Kartu" dengan jaringan Visa/Mastercard, nomor 16 digit berkelompok, dan masa berlaku MM/YY; CVV tidak pernah diminta

### Changed
- Database naik ke versi 4: tabel loans dan kolom kartu pada wallet_accounts (rebuild tanpa CHECK jenis lama)

## [0.10.0] - 2026-12-01

### Added
- Widget layar utama: saldo bersih bulan berjalan plus tombol catat cepat "+ Masuk" dan "− Keluar" yang membuka form transaksi langsung; ikut terbarui setiap app dibuka atau transaksi tersimpan/dihapus (Glance 1.2.0)

## [0.9.1] - 2026-12-01

### Fixed
- Editor anggaran bulanan kembali. Kartu anggaran hilang saat restrukturisasi layar Lainnya (regresi yang membuat klaim 0.8.0 tidak terpenuhi); sekarang menjadi sub-layar di grup Perencanaan: isi batas, simpan/hapus, dan meter pemakaian tampil di kartu saldo Beranda

## [0.9.0] - 2026-12-01

### Added
- Heatmap "Ritme Setahun" di Analitik: grid 12 bulan x 31 hari gaya grid kontribusi, intensitas limau mengikuti nominal harian dibanding puncak tahun; ketuk sel untuk membaca nominal, hari ini bertanda lavender

## [0.8.0] - 2026-12-01

### Added
- Pengingat tagihan: notifikasi harian H-3 untuk langganan aktif; aktif/nonaktif dari Lainnya
- Kunci aplikasi biometrik: buka dengan sidik jari/PIN perangkat; app terkunci ulang saat ditutup
- Manajer kategori: tambah/ubah/hapus per jenis, proteksi duplikat dan kategori terpakai
- Anggaran bulanan: editor di Lainnya, meter pemakaian di kartu saldo Beranda
- Export CSV semua transaksi ke folder Download/KeuanganPribadi
- Lapisan motion: entri berjenjang, hitung-angka saldo, pull-to-refresh, tekan-umpan balik; menghormati pengaturan reduced-motion

### Fixed
- Crash migrasi wallet_accounts (indeks mengikuti konvensi penamaan Room) plus migrasi perbaikan 2→3 untuk perangkat yang terlanjur menjalankan versi lama

## [0.7.0] - 2026-12-01

### Added
- Backup/restore terenkripsi: kontainer .kfb (AES-256-GCM per chunk 64 KB, PBKDF2-HMAC-SHA256 600.000 iterasi), berisi database + foto
- Pemeriksaan isi cadangan tanpa mengubah data
- Kompatibel mundur: cadangan React Native (database v1/v2/v3) dapat dipulihkan

### Changed
- Foto struk: Photo Picker tanpa izin, penyimpanan privat, resize 1600 px JPEG
- Hapus transaksi kini turut membersihkan file fotonya

## [0.6.0] - 2026-12-01

### Added
- Dompet: rekening bank/e-wallet sebagai tumpukan kartu, salin nomor dan nama pemilik, nomor termasker dengan sakelar tampil
- 13 preset penyedia (BCA, GoPay, DANA, dll.)

## [0.5.0] - 2026-12-01

### Added
- Langganan: siklus bulanan/tahunan, total tagihan aktif setara bulanan, alur Bayar
- Penjaga pembayaran ganda (indeks unik + cek periode) dan maju otomatis tanggal tagihan

## [0.4.0] - 2026-12-01

### Added
- Analitik: grafik pengeluaran harian (ketuk untuk membaca nilai), breakdown per kategori, tren bulan lalu

## [0.3.0] - 2026-12-01

### Added
- Detail transaksi: edit dan hapus dengan konfirmasi

## [0.2.1] - 2026-12-01

### Fixed
- Crash saat digit ketiga tanggal diketik (mask substring)

## [0.2.0] - 2026-12-01

### Added
- Inti transaksi: form ber-mask, daftar terkelompok per tanggal dengan ikon kategori

## [0.1.0] - 2026-12-01

### Added
- Fondasi: tema gelap + design token, Room 5 tabel, navigasi bottom bar, kategori bawaan
