# FitTrack — migrasi penyimpanan ke MySQL

## Perubahan
- Menghapus seluruh pemanggilan `localStorage` dari kode aplikasi.
- Memindahkan riwayat workout, rutinitas, pengukuran tubuh, latihan kustom, dan data membership pendukung ke tabel MySQL `user_data_records` melalui REST API Spring Boot.
- Data aktivitas dipisahkan berdasarkan email akun yang sedang login; member tidak dapat membaca atau mengubah data milik akun lain.
- Profil dan foto profil dibaca/ditulis melalui `/api/member/profile` dan tabel `users`.
- Mengubah reset data agar menghapus data dari MySQL, bukan dari browser.
- Mempertahankan `sessionStorage` hanya untuk metadata animasi transisi halaman yang bersifat sementara; tidak ada data bisnis yang disimpan di sana.

## Tabel MySQL
- `users`: akun, role, kredensial, profil, dan foto profil.
- `membership_plans` dan `user_memberships`: paket serta transaksi membership.
- `user_data_records`: riwayat latihan, rutinitas, pengukuran, latihan kustom, dan data pendukung lain.

## Endpoint aktivitas member
- `GET /api/member/data/{type}` — membaca daftar data.
- `PUT /api/member/data/{type}` — mengganti daftar data.
- `POST /api/member/data/{type}` — menyimpan satu record.
- `DELETE /api/member/data/{type}/{key}` — menghapus satu record.
- `DELETE /api/member/data/{type}` — menghapus semua record dalam satu kategori.

Jenis data yang diizinkan: `sessions`, `routines`, `measurements`, `custom-exercises`, `memberships`.

## Menjalankan
1. Jalankan Apache dan MySQL melalui XAMPP.
2. Buat database `fitrack_db` di phpMyAdmin.
3. Import `fitrack_db.sql`.
4. Sesuaikan kredensial MySQL di `src/main/resources/application.properties` jika diperlukan.
5. Jalankan aplikasi dari folder `FitTrack` dengan `mvn spring-boot:run`.
6. Buka `http://localhost:8080`.

## Catatan verifikasi
Pemeriksaan sintaks JavaScript dengan Node berhasil. Build Java/Maven belum dapat dijalankan di lingkungan ini karena executable Maven tidak tersedia. Karena itu, jalankan `mvn spring-boot:run` di komputer pengembangan dan uji login serta simpan/baca data sebelum digunakan. Data lama yang sebelumnya hanya tersimpan di browser tidak otomatis dipindahkan ke MySQL.
