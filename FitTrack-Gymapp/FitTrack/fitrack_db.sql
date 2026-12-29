CREATE DATABASE IF NOT EXISTS fitrack_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE fitrack_db;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nama_lengkap VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    no_telepon VARCHAR(30) DEFAULT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('member', 'admin') NOT NULL DEFAULT 'member',
    tinggi_badan DECIMAL(5,2) DEFAULT 170.00,
    berat_badan DECIMAL(5,2) DEFAULT 70.00,
    usia INT DEFAULT 25,
    gender ENUM('male', 'female') DEFAULT 'male',
    tujuan_latihan VARCHAR(80) DEFAULT 'Build Muscle',
    satuan_beban ENUM('kg', 'lbs') DEFAULT 'kg',
    rest_timer_detik INT DEFAULT 90,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS membership_plans (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nama_paket VARCHAR(50) NOT NULL,
    harga INT NOT NULL,
    durasi_hari INT NOT NULL,
    warna_tema VARCHAR(30) NOT NULL,
    deskripsi_benefit TEXT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS user_memberships (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    plan_id INT NOT NULL,
    metode_pembayaran ENUM('QRIS', 'Transfer Bank', 'E-Wallet') NOT NULL,
    total_bayar INT NOT NULL,
    tanggal_mulai DATE NOT NULL,
    tanggal_berakhir DATE NOT NULL,
    status ENUM('Aktif', 'Expired', 'Pending') NOT NULL DEFAULT 'Aktif',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_um_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_um_plan FOREIGN KEY (plan_id) REFERENCES membership_plans(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS exercises (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nama_gerakan VARCHAR(100) NOT NULL,
    kategori_otot VARCHAR(50) NOT NULL,
    peralatan VARCHAR(50) NOT NULL,
    deskripsi TEXT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS workout_sessions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    judul_sesi VARCHAR(120) NOT NULL,
    tanggal_latihan DATE NOT NULL,
    durasi_menit INT DEFAULT 0,
    total_volume_kg DECIMAL(10,2) DEFAULT 0.00,
    catatan TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ws_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS workout_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    session_id INT NOT NULL,
    exercise_id INT NOT NULL,
    set_ke INT NOT NULL,
    beban_kg DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    repetisi INT NOT NULL DEFAULT 0,
    rpe DECIMAL(3,1) DEFAULT NULL,
    tipe_set ENUM('Normal', 'Warm-up', 'Failure', 'Drop Set') NOT NULL DEFAULT 'Normal',
    CONSTRAINT fk_wl_session FOREIGN KEY (session_id) REFERENCES workout_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_wl_exercise FOREIGN KEY (exercise_id) REFERENCES exercises(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS body_measurements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    tanggal DATE NOT NULL,
    berat_kg DECIMAL(5,2) DEFAULT NULL,
    lemak_persen DECIMAL(4,1) DEFAULT NULL,
    dada_cm DECIMAL(5,1) DEFAULT NULL,
    pinggang_cm DECIMAL(5,1) DEFAULT NULL,
    lengan_cm DECIMAL(5,1) DEFAULT NULL,
    paha_cm DECIMAL(5,1) DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

DROP TABLE IF EXISTS class_bookings;
DROP TABLE IF EXISTS gym_classes;

INSERT INTO membership_plans (id, nama_paket, harga, durasi_hari, warna_tema, deskripsi_benefit) VALUES
(1, 'Silver', 100000, 30, 'silver', 'Akses penuh area gym reguler|Gratis loker & ruang ganti|Akses alat kardio & free weights'),
(2, 'Premium', 500000, 180, 'gold', 'Akses gym 24/7 semua zona|Gratis loker premium & ruang ganti|Akses penuh zona kekuatan & fungsional'),
(3, 'Platinum', 1000000, 365, 'platinum', 'Akses VIP seluruh cabang 24/7|Akses sauna, handuk & loker eksklusif|Akses penuh seluruh fasilitas & alat VIP');

INSERT INTO exercises (id, nama_gerakan, kategori_otot, peralatan, deskripsi) VALUES
(1, 'Bench Press', 'Chest', 'Barbell', 'Gerakan compound utama untuk otot dada tengah.'),
(2, 'Incline Press', 'Chest', 'Barbell', 'Menargetkan otot dada bagian atas dan bahu depan.'),
(3, 'Cable Fly', 'Chest', 'Cable', 'Isolasi otot dada dengan ketegangan konstan.'),
(4, 'Push Up', 'Chest', 'Bodyweight', 'Latihan beban tubuh untuk dada, trisep, dan core.'),
(5, 'Deadlift', 'Back', 'Barbell', 'Compound posterior chain untuk punggung bawah, glutes, dan hamstring.'),
(6, 'Pull Up', 'Back', 'Bodyweight', 'Latihan vertikal untuk membentuk lebar punggung (lats).'),
(7, 'Barbell Row', 'Back', 'Barbell', 'Membangun ketebalan otot punggung tengah dan lats.'),
(8, 'Lat Pulldown', 'Back', 'Machine', 'Alternatif pull-up terkontrol untuk lats dan bisep.'),
(9, 'Overhead Press', 'Shoulders', 'Barbell', 'Menargetkan deltoid depan dan samping.'),
(10, 'Lateral Raise', 'Shoulders', 'Dumbbell', 'Isolasi bahu samping agar terlihat lebih lebar.'),
(11, 'Face Pull', 'Shoulders', 'Cable', 'Memperkuat bahu belakang dan postur.'),
(12, 'Barbell Curl', 'Biceps', 'Barbell', 'Gerakan dasar untuk massa otot bisep.'),
(13, 'Tricep Pushdown', 'Triceps', 'Cable', 'Isolasi trisep dengan kabel.'),
(14, 'Squat', 'Legs', 'Barbell', 'Raja latihan kaki untuk quadriceps, glutes, dan core.'),
(15, 'Leg Press', 'Legs', 'Machine', 'Latihan beban kaki dengan stabilitas tinggi.'),
(16, 'Romanian Deadlift', 'Legs', 'Barbell', 'Menargetkan hamstring dan glutes.'),
(17, 'Calf Raise', 'Legs', 'Machine', 'Melatih otot betis.'),
(18, 'Plank', 'Core', 'Bodyweight', 'Stabilitas inti tubuh (core).');

CREATE TABLE IF NOT EXISTS user_data_records (
  id BIGINT NOT NULL AUTO_INCREMENT,
  owner_email VARCHAR(120) NOT NULL,
  data_type VARCHAR(40) NOT NULL,
  record_key VARCHAR(80) NOT NULL,
  payload LONGTEXT NOT NULL,
  updated_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_data_owner_type_key (owner_email, data_type, record_key),
  KEY idx_user_data_owner_type (owner_email, data_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
