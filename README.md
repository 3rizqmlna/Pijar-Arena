<p align="center"><img src="server/vercel/public/pijar.svg" width="74" alt="Logo Pijar Arena"></p>
<h1 align="center">Pijar Arena</h1>
<p align="center"><strong>SANSGAME STATION</strong> · Versi 13.0 · Android 8+ · 2–6 pemain</p>

Pijar Arena mengubah kamera HP jadi alat bermain laser tag. Buat ruang di satu hotspot, ajak teman lewat QR, lalu main di lapangan. Satu HP tambahan bisa menjadi wasit.

[Mulai bermain](PANDUAN.md#main-cepat) · [Panduan kontribusi](CONTRIBUTING.md) · [Hasil uji 13.0](tests/HASIL-130.txt) · [Server Vercel](server/vercel/README.md)

| Buat ruang lokal | Pilih mode bersama |
| --- | --- |
| ![Simulasi beranda dengan Wi-Fi lokal](docs/beranda.png) | ![Simulasi pengaturan ronde Supply Run](docs/mode.png) |

## Coba satu ronde

1. Gunakan APK 13.0 pada semua HP. Sambungkan ke hotspot pribadi yang sama, lalu pilih **Wi-Fi lokal**.
2. Admin memilih **Buat ruang lokal → + Undang**. Pemain lain memindai QR di layar admin.
3. Mulai dengan **Free for All**, 3 menit, 3 nyawa. Coba **Kalibrasi → Uji bidik** secara bergantian sebelum menghitung skor.

**Siang + GPS** mencocokkan deteksi tubuh, arah HP dan perkiraan posisi. Warna baju bersifat opsional. Jika dua pemain segaris, bidikan bisa tertahan atau keliru. Main di area aman dengan persetujuan semua peserta dan hentikan permainan jika identitas tertukar. [Batas deteksi dan privasi](PANDUAN.md#batas-deteksi-dan-privasi)

## Ikut mengembangkan

Temukan masalah saat main? Buka **Issues** dan tulis cara mengulanginya. Untuk mengusulkan perbaikan, buat **fork**, kerjakan di cabang baru, lalu buka **pull request** ke `main`. Lihat [contoh langkah lengkap](CONTRIBUTING.md).

| Bagian | Titik awal |
| --- | --- |
| Kamera, bidikan dan GPS | [Vision](src/id/pijar/game/Vision.java) · [Focus](src/id/pijar/game/Focus.java) · [Daylight](src/id/pijar/game/Daylight.java) |
| Tim, aturan dan jaringan lokal | [Room](src/id/pijar/game/Room.java) · [FieldGame](src/id/pijar/game/FieldGame.java) |
| Menu dan kontrol | [MainActivity](src/id/pijar/game/MainActivity.java) · [Arena](src/id/pijar/game/Arena.java) |
| Server opsional | [WebSocket di Vercel](server/vercel/README.md) · [HTTPS](server/https/README.md) · [Relay Python](server/PANDUAN.md) |
| Tes dan dokumentasi | [Tes](tests/) · [Panduan lengkap](PANDUAN.md) · [Persiapan rilis](PUBLIKASI.md) |

## Build APK lokal

Gunakan Linux atau WSL dengan Bash, JDK 21, Python 3.10+, OpenSSL, zip, unzip, Android SDK Platform 36 dan Build Tools 35.0.0. Sesuaikan lokasi SDK.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
bash test.sh
bash build.sh
```

APK hasil build berada di `tmp/Pijar-Arena-13.0.apk`. Build pertama membuat kunci lokal di `local-keys/`. Kunci ini berbeda dari kunci rilis. Gunakan perangkat uji atau emulator untuk menghindari konflik tanda tangan dengan versi yang sudah terpasang. [Petunjuk build dan AAB](PANDUAN.md#membangun-dari-kode-sumber)

## Sebelum membagikan perubahan

Jangan unggah kunci penandatanganan, PIN, konfigurasi server, QR ruang, lokasi pemain, atau rekaman kamera. Periksa [atribusi dan lisensi dependensi](assets/NOTICE.txt) serta [daftar isi proyek](PANDUAN.md#isi). Proyek ini belum menetapkan lisensi umum untuk kode dan aset asli.
