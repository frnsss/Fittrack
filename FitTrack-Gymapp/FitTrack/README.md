# FitTrack

## Database (XAMPP / phpMyAdmin)
1. Jalankan Apache dan MySQL dari XAMPP.
2. Buka phpMyAdmin, buat database `fitrack_db` (jika belum ada).
3. Import file `fitrack_db.sql` ke database tersebut.
4. Periksa `src/main/resources/application.properties` dan sesuaikan username/password MySQL bila berbeda dari konfigurasi default XAMPP.
5. Jalankan aplikasi Spring Boot. Hibernate `ddl-auto=update` akan menyelaraskan tabel entity yang belum ada.

## Penyimpanan data
Data bisnis aplikasi disimpan melalui REST API Spring Boot ke MySQL: akun/profil, membership, riwayat latihan, rutinitas, pengukuran tubuh, dan latihan kustom. `localStorage` tidak digunakan. `sessionStorage` hanya digunakan oleh efek transisi navigasi sementara dan bukan untuk menyimpan data bisnis.

Endpoint aktivitas member berada di `/api/member/data/{type}` dan dibatasi pada akun yang sedang login. Jenis data: `sessions`, `routines`, `measurements`, `custom-exercises`, dan `memberships`.
