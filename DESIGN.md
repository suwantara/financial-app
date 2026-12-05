# Design system Kendali

## Palet

Tampilan terang memakai putih sebagai warna utama, teks hitam sebagai warna sekunder, dan hijau neon untuk penekanan serta tindakan utama. Tampilan gelap memakai kanvas hitam arang dan permukaan abu gelap; aksen neon tetap dipakai untuk menjaga identitas dan fokus. Teks di atas aksen neon memakai hitam agar tetap terbaca. Warna merah menandai arus keluar dan warna kuning menandai peringatan. Label, tanda nominal, dan legenda tetap menyampaikan makna tanpa bergantung pada warna.

Palet Compose terpusat di `app/src/main/java/id/pribadi/keuanganv2/ui/theme/Color.kt` dan dipetakan ke peran Material 3 di `Theme.kt`.

- Aksen terisi memakai `AccentFill`/`OnAccentFill` (limau dengan tinta gelap di kedua tema) lewat `primary`/`onPrimary`; `Accent` tetap untuk teks dan ikon aksen pada kanvas terang.
- Batas kontrol memakai `LineStrong` (kontras non-teks minimal 3:1); `Line` hanya untuk pemisah.
- `SpendingChart` tinggal di dalam palet agar segmen donat kontras di mode terang dan gelap.
- Kartu dompet memakai permukaan per jenis: bank limau, e-wallet lavender, kartu koral, tunai netral, investasi amber.

Pengguna dapat mengganti mode terang/gelap dari Pengaturan → Tampilan. Tanpa pilihan tersimpan, aplikasi mengikuti tema perangkat; pilihan pengguna disimpan lokal dan diterapkan ke seluruh layar serta ikon system bar.

## Kurs mata uang

Kurs referensi IDR untuk USD, SGD, dan EUR diperbarui saat aplikasi dibuka dan dijadwalkan harian ketika jaringan tersedia. WorkManager menunda pekerjaan tanpa koneksi; kurs terakhir dan snapshot harian tetap disimpan di database terenkripsi untuk penggunaan offline. Kurs yang dikoreksi pengguna menjadi kurs aktif sampai pengguna memilih kembali kurs otomatis. Sumber kurs adalah Frankfurter API v2; nilainya merupakan kurs referensi, bukan harga pasar real-time.

## Tipografi dan ukuran

Inter dipakai di seluruh aplikasi. Angka menggunakan tabular figures. Nominal saldo utama memakai 36 sp, judul layar 22-28 sp, judul bagian 16 sp, teks badan 15 sp, dan label 12 sp. Pertahankan area sentuh minimal 48 dp dan biarkan teks serta nominal membungkus bila ruang menyempit.

Komponen mengikuti Ledger v2: Beranda tanpa blok limau penuh (angka saldo sebagai fokus), daftar datar bergrup dengan chevron, ringkasan berharis, dan form yang menaruh Nominal paling atas agar terlihat saat keyboard terbuka.

Gunakan margin layar 20 dp, jarak antarbagian 16 dp dan jarak rapat 4–8 dp. Radius mengikuti skala Material 3 Kendali 8, 12, 16, 20, dan 24 dp. Gunakan permukaan atau pembatas tipis untuk menandai kelompok.

Kontras non-teks: batas kontrol, field, tombol garis, dan kartu yang dapat diketuk memakai token `LineStrong` (di gelap 4.0:1 di permukaan, 4.4:1 di kanvas; di terang 3.0:1 ke atas). `Line` hanya untuk pemisah dekoratif. Batas kontrol dipetakan lewat `MaterialTheme.colorScheme.outline` sehingga berlaku di semua layar.

## Layar utama

- Sambutan menampilkan ilustrasi produk dan satu aksi mulai. Tautan langsung dari widget atau berkas yang dibagikan membuka alur yang diminta.
- Beranda menempatkan kartu total saldo yang memuat saldo per dompet dan kontrol privasi di atas aksi Masuk, Keluar, Transfer, serta Dompet. Transaksi terbaru tampil sebelum ringkasan lanjutan.
- Anggaran & Tagihan memakai kartu fitur dengan deskripsi singkat dan tombol tindakan yang konsisten di sisi kanan.
- Analitik membuka pembagian pengeluaran dengan total di tengah grafik dan legenda nominal serta persentase. Laporan tren, arus kas, tag, dan merchant tetap dapat ditemukan di bawahnya.
- Navigasi bawah memberi akses ke empat tab. Tombol bulat tengah membuka pencatatan cepat.
