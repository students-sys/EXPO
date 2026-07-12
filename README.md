# SIBUK - Sistem Pembukuan (Hazel Frozen Food)

Aplikasi desktop JavaFX untuk pengelolaan transaksi dan inventaris Toko
Frozen Food, dibangun ulang dari proyek `sibuk` (fondasi Maven/JavaFX)
dengan tampilan, struktur halaman, dan kelengkapan fitur mengikuti
gaya template yang ada di github

## Cara menjalankan aplikasi

Aplikasi ini bukan file APK Android, melainkan aplikasi desktop berbasis
JavaFX. Untuk menjalankannya di Windows, ikuti langkah berikut:

1. Pastikan komputer sudah terpasang Java Development Kit (JDK) dan Maven.
   - Disarankan menggunakan JDK 17 atau JDK terbaru.
2. Buka terminal atau command prompt, lalu masuk ke folder proyek ini.
3. Jalankan perintah berikut:

   ```bash
   mvn clean javafx:run
   ```

   Atau di bagian kiri bawah, di bawah Java Projects:
   buka Maven > pilih plugins > pilih javafx > pilih run

4. Jika ini pertama kali dijalankan, Maven akan mengunduh dependensi yang
   dibutuhkan terlebih dahulu. Proses ini bisa memakan waktu beberapa menit.
5. Setelah aplikasi terbuka, Anda bisa login menggunakan akun demo berikut:
   - Staff: `staf` / `staf123`
   - Owner: `owner` / `owner123`

Catatan:

- Akun pengguna (`data/users.json`) dibuat otomatis saat aplikasi pertama
  kali dijalankan jika filenya belum ada. Data produk, transaksi, dan
  barang rusak **sudah disertakan sebagai data contoh (dummy)** langsung
  di dalam folder `data/` (rentang Januari - Juli 2026), jadi begitu
  aplikasi dijalankan, datanya langsung terisi tanpa perlu input manual.
- Jika muncul error terkait versi Java, pastikan `JAVA_HOME` mengarah ke JDK
  yang kompatibel.

## Fondasi teknis (dipertahankan dari proyek `sibuk`)

- **Maven** (`pom.xml`) + **JavaFX 21** (`javafx-controls`, `javafx-fxml`) + **Java 17**.
- Struktur folder standar Maven: `src/main/java`, `src/main/resources`.
- `module-info.java` (Java Platform Module System).
- Jalankan dengan:
  ```
  mvn clean javafx:run
  ```
  (memerlukan koneksi internet pada build pertama agar Maven bisa mengunduh
  dependensi JavaFX bila belum ada di local repository `~/.m2`).

## Akun demo

| Role  | Username | Password   |
| ----- | -------- | ---------- |
| Staff | `staf`   | `staf123`  |
| Owner | `owner`  | `owner123` |

Akun beserta datanya otomatis dibuat pada `data/users.json` saat aplikasi
pertama kali dijalankan (lihat `UserService`).

## Struktur data

| Kebutuhan dokumen                             | Implementasi                                                                                       |
| --------------------------------------------- | -------------------------------------------------------------------------------------------------- |
| Katalog produk **wajib ArrayList**            | `ProductService` -> `ArrayList<Product>`                                                           |
| Antrian log transaksi **wajib Queue (FIFO)**  | `TransactionService` -> `Queue<Transaction>` (`LinkedList`, `offer()`/iterasi)                     |
| Penyimpanan berkas (bukan DB relasional luar) | JSON polos di folder `data/`, dibaca/ditulis lewat `JsonDataUtil`, dimuat ke memori saat start      |
| Lokasi berkas data lintas-platform            | `DataPaths` menentukan folder `data/` secara relatif terhadap root project, tidak hardcode path     |
| Try-Catch pencegah crash                      | `ProductsController`/`TransactionsController`/`DefectController` menangani `NumberFormatException` |

Berkas JSON yang dipakai: `products.json`, `transactions.json`, `users.json`,
`defects.json`, `categories.json`, `manufacturers.json`. Kecuali `users.json`
(dibuat otomatis saat run pertama jika belum ada), semua berkas lain sudah
disertakan sebagai data contoh di dalam repo ini.

## Struktur proyek

```
sibuk/
├── pom.xml
├── data/                     # JSON runtime (users.json auto-generate, sisanya data contoh)
├── reports/                  # Hasil export PDF laporan bulanan
└── src/main/
    ├── java/
    │   ├── module-info.java
    │   └── com/inventory/
    │       ├── App.java              # entry point JavaFX
    │       ├── model/                # Product, Transaction, DefectLog, User, Role
    │       ├── service/               # ProductService, TransactionService, DefectService,
    │       │                          # UserService, MasterDataService, ReportService (singleton)
    │       ├── util/                  # JsonDataUtil, DataPaths, PdfReportWriter, Formatters,
    │       │                          # Session, ConfirmDialog
    │       └── controller/            # 1 controller JavaFX per halaman FXML
    └── resources/com/inventory/
        ├── styles.css
        ├── img/                       # logo & ikon sidebar
        └── *.fxml                     # login, main (shell/sidebar), home, products,
                                        # transactions, defects, categories,
                                        # manufacturers, report
```

Pola navigasi: satu jendela (`main.fxml`) dengan sidebar tetap + area
konten (`StackPane`) yang berganti-ganti isinya - mengikuti fondasi
`MainController` dari proyek `sibuk`, sementara tema warna hangat (krem/
amber), ikon sidebar, kartu dashboard, dan logo Hazel Frozen Food.

## Pemetaan fitur ke SRS/SDD

| Use Case (SRS)                              | Halaman                                                                                                        | Catatan                                                                                       |
| ------------------------------------------- | -------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| UC01 Otentikasi Login                       | `login.fxml`                                                                                                   | R01.2: role Staff/Owner dibedakan, diarahkan ke dashboard yang sama namun dengan menu berbeda |
| UC02 Input Stok Barang                      | `products.fxml`                                                                                                | Form input barang + tanggal kadaluarsa                                                        |
| UC03 Validasi Try-Catch                     | `products.fxml`, `transactions.fxml`, `defects.fxml`                                                           | Pop-up peringatan saat input jumlah/harga bukan angka                                          |
| UC04 Cek Status Expired & Rusak             | `home.fxml` (tabel), `products.fxml` (kolom status)                                                            |                                                                                               |
| UC05 Iterasi Notifikasi Expired             | `home.fxml`                                                                                                    | Iterasi ArrayList, ambang <= 30 hari, highlight baris merah/kuning otomatis                   |
| UC06 Pencatatan Barang Rusak                | `defects.fxml`                                                                                                 | Log kerugian terpisah dari transaksi penjualan; pilih barang lewat pencarian nama/UPC          |
| UC07 Visualisasi Grafik                     | `home.fxml` (grafik stok & top 5 stok, shared), `report.fxml` (grafik keuangan, **Owner-only**)                |                                                                                               |
| UC08 Otomatisasi Laporan Finansial Bulanan  | `report.fxml`                                                                                                  | Rekapitulasi laba kotor/bersih otomatis + export PDF                                          |
| SR02 (akses laporan finansial khusus Owner) | `MainController` menyembunyikan menu "Laporan Keuangan" untuk Staff; `ReportController` juga memvalidasi ulang |                                                                                               |

## Catatan implementasi tambahan

- **Kategori & Pemasok** dikelola sebagai data master independen
  (`MasterDataService`) sehingga bisa didaftarkan lebih dulu sebelum
  dipakai di form Produk.
- **Pencarian produk saat transaksi/barang rusak**: pemilihan produk tidak
  lagi memakai dropdown, melainkan kolom pencarian yang menampilkan saran
  otomatis berdasarkan nama produk ATAU kode UPC yang diketik.
- **Laporan PDF** dihasilkan tanpa pustaka eksternal
  (`com.inventory.util.PdfReportWriter`), memakai struktur objek PDF
  minimal dengan tabel referensi silang (xref) yang dihitung presisi per
  byte agar berkas selalu valid dibuka oleh pembaca PDF standar.
- Semua nilai Rupiah diformat eksplisit dengan locale Indonesia
  (`Formatters`) supaya pemisah ribuan selalu titik, tidak tergantung
  locale sistem operasi.
