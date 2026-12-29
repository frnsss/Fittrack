@echo off
setlocal EnableExtensions
title FitTrack - Gym Management System Launcher

cd /d "%~dp0"

echo ============================================================
echo   FITRACK - GYM MANAGEMENT SYSTEM (AUTO RUN)
echo ============================================================
echo   Folder proyek: %CD%
echo.

if exist "pom.xml" goto :pom_ok
echo [ERROR] File pom.xml tidak ditemukan di folder ini.
echo         Pastikan "RUN FITTRACK.bat" berada di folder utama proyek FitTrack.
echo.
pause
exit /b 1

:pom_ok
echo [1/4] Memeriksa Java...
where java >nul 2>&1
if errorlevel 1 goto :no_java
for /f "tokens=*" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    echo       Ditemukan: %%v
    goto :java_ok
)
:no_java
echo [ERROR] Java tidak ditemukan di PATH.
echo         Silakan instal JDK 21 dan tambahkan ke Environment Variables (PATH).
echo.
pause
exit /b 1

:java_ok
echo [2/4] Memeriksa Maven...
set "MVN_CMD="
where mvn.cmd >nul 2>&1
if not errorlevel 1 set "MVN_CMD=mvn.cmd"
if not defined MVN_CMD where mvn >nul 2>&1 && set "MVN_CMD=mvn"
if not defined MVN_CMD if exist "mvnw.cmd" set "MVN_CMD=%CD%\mvnw.cmd"
if defined MVN_CMD goto :mvn_ok
echo [ERROR] Maven (mvn) tidak ditemukan di PATH.
echo         Silakan instal Apache Maven dan tambahkan folder "bin" ke PATH.
echo.
pause
exit /b 1

:mvn_ok
echo       Menggunakan: %MVN_CMD%

echo [3/4] Memeriksa MySQL (localhost:3306)...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$c = New-Object System.Net.Sockets.TcpClient; try { $ar = $c.BeginConnect('127.0.0.1', 3306, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(1500, $false) -and $c.Connected) { $c.EndConnect($ar); exit 0 } else { exit 1 } } catch { exit 1 } finally { $c.Close() }" >nul 2>&1
if not errorlevel 1 goto :mysql_ok
echo.
echo [ERROR] MySQL belum aktif di localhost:3306!
echo.
echo   Petunjuk:
echo   1. Buka XAMPP Control Panel.
echo   2. Klik tombol "Start" pada modul MySQL (dan Apache untuk membuka phpMyAdmin).
echo   3. Pastikan database "fitrack_db" sudah tersedia di phpMyAdmin.
echo   4. Jalankan kembali file "RUN FITTRACK.bat".
echo.
pause
exit /b 1

:mysql_ok
echo       MySQL aktif dan siap digunakan.

echo [4/4] Memeriksa port 8080...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$c = New-Object System.Net.Sockets.TcpClient; try { $ar = $c.BeginConnect('127.0.0.1', 8080, $null, $null); if ($ar.AsyncWaitHandle.WaitOne(1200, $false) -and $c.Connected) { $c.EndConnect($ar); exit 0 } else { exit 1 } } catch { exit 1 } finally { $c.Close() }" >nul 2>&1
if errorlevel 1 goto :start_server

echo       Port 8080 sedang aktif. Memeriksa apakah FitTrack sudah berjalan...
powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $r = Invoke-WebRequest -Uri 'http://localhost:8080/login' -UseBasicParsing -TimeoutSec 4; if ($r.StatusCode -eq 200 -and $r.Content -match 'FITrack|FitTrack') { exit 0 } else { exit 2 } } catch { exit 2 }" >nul 2>&1
if errorlevel 1 goto :port_conflict

echo.
echo [INFO] FitTrack sudah berjalan di http://localhost:8080
echo        Tidak menjalankan server kedua. Membuka browser...
start "" "http://localhost:8080"
echo.
timeout /t 3 >nul
exit /b 0

:port_conflict
echo.
echo [ERROR] Port 8080 sedang digunakan oleh aplikasi lain.
echo         Tutup aplikasi yang memakai port 8080 lalu jalankan ulang file ini.
echo.
pause
exit /b 1

:start_server
echo       Port 8080 tersedia.
echo.
echo ============================================================
echo   Menjalankan Spring Boot FitTrack...
echo   Browser akan terbuka otomatis setelah backend siap di:
echo   http://localhost:8080
echo   (Tekan Ctrl+C di jendela ini untuk menghentikan server)
echo ============================================================
echo.

start "" /min powershell -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$ready = $false; for ($i = 0; $i -lt 120; $i++) { Start-Sleep -Seconds 1; try { $r = Invoke-WebRequest -Uri 'http://localhost:8080/login' -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { $ready = $true; break } } catch {} }; if ($ready) { Start-Process 'http://localhost:8080' }"

call "%MVN_CMD%" spring-boot:run
set "EXIT_CODE=%ERRORLEVEL%"

echo.
if "%EXIT_CODE%"=="0" goto :stopped_ok
echo ============================================================
echo [ERROR] FitTrack berhenti dengan kode error: %EXIT_CODE%
echo         Periksa pesan error Maven/Spring Boot di atas.
echo         Pastikan database "fitrack_db" dan kredensial MySQL
echo         di src\main\resources\application.properties sudah benar.
echo ============================================================
echo.
pause
exit /b %EXIT_CODE%

:stopped_ok
echo [INFO] Server FitTrack telah dihentikan.
echo.
pause
exit /b 0
