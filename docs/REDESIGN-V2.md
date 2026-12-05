# Rombakan v2: "Ledger"

Cabang: `redesign/v2-ledger`. Dokumen ini mencatat arah dan alasan, bukan
aturan yang mengikat rilis lain.

## Arah

Jurnal keuangan yang tenang dan presisi. Satu titik fokus per layar: angka
saldo. Sisanya berupa tipografi, garis rambut, dan permukaan datar. Warna
bermakna tetap dipakai: limau untuk uang masuk dan aksi utama, koral untuk
pengeluaran, lavender untuk transfer dan langganan.

Dial: ENERGY 2 / RHYTHM 2 / MOTION 1. Angka besar dan tegas, komposisi
seragam dengan jeda, gerak hanya pada state tekan dan transisi layar.

## Keputusan dan alasannya

- **Saldo tanpa blok limau penuh.** Blok warna besar mendorong konten ke
  bawah layar dan bersaing dengan angka. Angka 36 sp tabular di atas kanvas
  membaca lebih cepat, dan limau dipakai di chip perubahan, ikon navigasi,
  serta tombol aksi (fokus tetap di satu titik).
- **Tipografi sebagai hierarki.** Skala baru: uang 36 sp, judul layar 22-28
  sp, judul bagian 16 sp, badan 15 sp, label 11-12 sp berjarak. Inter tetap
  dengan angka tabular supaya kolom nominal tidak bergoyang.
- **Navigasi rata.** Bar 64 dp dengan pembatas rambut, ikon 22 dp, label 11
  sp, indikator aktif berupa titik 3 dp dan ikon limau. Pil Material dinilai
  menambah kotak visual yang tidak membawa informasi.
- **Kartu dikurangi.** Ringkasan bulan ini menjadi baris berharis, dompet
  menjadi chip hantu. Permukaan kartu hanya untuk konten yang memang
  berkelompok (pencarian, empty state, grafik).
- **Grafik tanpa data tidak digambar.** Rentang nol menghasilkan label sumbu
  berulang ("Rp 1, Rp 0, Rp 0"); kini diganti kalimat kosong yang jujur.
- **Label tab dipendekkan** "Anggaran & Tagihan" menjadi "Anggaran" agar
  muat satu baris tanpa mengecilkan teks.

## Anggaran (revisi)

- Menu "Anggaran & Tagihan" menjadi daftar bergrup RENCANA/RUTIN tanpa banner limau dan tanpa tombol per baris; satu baris satu tujuan, seluruh baris dapat diketuk, ikon kecil dengan warna semantik.
- Layar Anggaran kategori: ringkasan total (terpakai dari batas, bar, sisa) lalu baris kategori yang menampilkan terpakai/batas, bar tipis, dan status sisa atau melebihi. Kategori tanpa batas menampilkan "Belum ada batas" dan dapat diketuk. Tombol "Tetapkan batas" per kartu dihapus.
- Dialog batas memakai judul "Batas anggaran · <kategori>" dan label rollover yang lebih jelas.

## Pengaturan (revisi)

- Judul layar menjadi "Pengaturan" (sebelumnya tagline). Grup tampilan sebagai daftar datar: label bagian, baris berikon kecil, ringkasan status, chevron, garis rambut; kartu pembungkus dihapus.
- Saklar tema memakai baris yang sama tanpa ikon, sehingga status terang/gelap terbaca langsung.
- Footer versi tetap bisa diketuk untuk memeriksa update.

## Deduplikasi menu

- Grup "Perencanaan" di Pengaturan dihapus karena menduplikasi tab Anggaran: anggaran bulanan kini hanya lewat Anggaran → Batas total, dan utang & piutang hanya lewat Anggaran → Rutin. Pengaturan fokus pada preferensi aplikasi: tampilan, keamanan, pengingat, mata uang, data.

## Satu alur pencatatan

- Tombol "+" di tengah navbar dan aksi cepat Masuk/Keluar/Transfer di Beranda kini membuka bottom sheet form cepat yang sama (keypad nominal, pindai struk/PDF, kategori, dompet, tanggal). Bedanya hanya: dari aksi cepat tipenya sudah terpilih dan terkunci; dari "+" tipe bisa dipilih di dalam sheet. Form layar penuh tetap dipakai untuk mengubah transaksi lama.

## Form cepat tanpa kalkulator

- Keypad kalkulator di bottom sheet dihapus; nominal memakai field Rp dengan keyboard angka sistem, sama seperti form penuh.
- Urutan form: judul, Nominal, pemilih tipe (bila tidak terkunci), lalu pindai struk/galeri/PDF. Nominal berada paling atas sehingga tetap terlihat saat keyboard terbuka.
- Hasil: sheet bersih, tanpa tombol-tombol besar, dan field aktif tidak tertutup keyboard.

## Target tabungan (revisi)

- Daftar target menjadi blok datar: nama dengan persentase dan chevron, nominal terkumpul dari target, bar limau, sisa, serta tanggal target dengan saran setoran bulanan. Seluruh blok dapat diketuk untuk mengubah.
- Aksi "Buat target" dipindah ke baris label bagian kanan; empty state memberi kalimat panduan.
- Editor menampilkan nominal terformat (10.000.000), jarak field lebih lega, dan hapus tetap dengan konfirmasi.

## Editor target (revisi)

- Dialog memakai judul "Ubah target"/"Target baru" dengan subjudul nama target.
- Nominal target dan terkumpul memakai field ber-mask (format ribuan, kursor aman).
- Pratinjau langsung di bawah field: "Rp X dari Rp Y", persentase, dan bar tipis.
- Tombol berjenjang: Hapus (koral) di kiri, Batal netral, Simpan limau terisi di kanan; hapus tetap memakai konfirmasi.

## Palet

Neutral dihangatkan ke arah hijau agar satu keluarga dengan limau, aksen
tetap: gelap `#0D0E0B` kanvas, `#B9F55A` limau, `#FF9A8F` koral, `#B2AAFF`
lavender; terang `#F3F4EE` kertas dengan varian aksen yang lolos kontras.

Batas kontrol memakai `LineStrong` (kontras non-teks minimal 3:1) seperti
sebelumnya; pemisah dekoratif memakai `Line`.
