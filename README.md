<p align="center">
  <img src="docs/sampul.jpg" alt="Pijar Arena — Laser tag multiplayer untuk Android dari SANSGAME STATION" width="100%">
  <img src="docs/ringkasan.svg" alt="2–6 pemain, 28 mode, 32 skill, 8 kelas" width="100%">
</p>

<p align="center">
  <strong>Satu lapangan, satu HP per pemain.</strong> Bidik lewat kamera dan main tanpa senter di siang hari.<br>
  Android 8.0 ke atas · Wi-Fi lokal atau online · Satu HP tambahan bisa jadi wasit
</p>

<p align="center">
  <a href="https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/Pijar-Arena-13.0.apk"><img src="docs/unduh.png" width="282" alt="Unduh APK Android v13.0 (15,7 MB)"></a>
  <a href="https://wa.me/?text=Ayo%20main%20Pijar%20Arena%20di%20lapangan%21%20Bawa%20HP%20Android%20dan%20unduh%20APK%20di%20sini%20https%3A%2F%2Fgithub.com%2F3rizqmlna%2FPijar-Arena%2Freleases%2Flatest"><img src="docs/bagikan.svg" width="222" alt="Bagikan undangan bermain lewat WhatsApp"></a>
</p>

<p align="center">
  <a href="#ronde-pertama">Cara main</a> ·
  <a href="#pilih-mode">Pilih mode</a> ·
  <a href="#pratinjau-zona-ar">Pratinjau AR</a> ·
  <a href="https://github.com/3rizqmlna/Pijar-Arena/releases/tag/v13.0">Catatan rilis</a> ·
  <a href=".github/SUPPORT.md">Bantuan</a>
</p>

<details>
<summary><strong>Buka di komputer? Pindai QR untuk mengunduh di HP</strong></summary>

<p align="center">
  <a href="https://github.com/3rizqmlna/Pijar-Arena/releases/latest"><img src="docs/qr-rilis.png" width="180" alt="QR ke halaman rilis terbaru Pijar Arena"></a><br>
  <strong>github.com/3rizqmlna/Pijar-Arena/releases/latest</strong>
</p>

Pindai dengan kamera HP lalu pilih berkas **.apk** di halaman rilis. QR ini bisa dibagikan ke semua pemain. Untuk bergabung ke pertandingan, gunakan QR ruang yang dibuat admin di lobi.

</details>

## Ronde pertama

1. **Pasang APK yang sama.** [Unduh Pijar Arena 13.0](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/Pijar-Arena-13.0.apk) di setiap HP. Buka **Coba kamera** dan izinkan kamera belakang.
2. **Kumpulkan pemain.** Sambungkan semua HP ke satu hotspot pribadi dan pilih **Wi-Fi lokal**. Admin memilih **Buat ruang lokal → + Undang**, lalu teman memilih **Pindai QR teman**.
3. **Uji bidikan.** Untuk **Siang + GPS**, aktifkan lokasi presisi dan coba **Kalibrasi → Uji bidik** bergantian. Jika dua pemain segaris, beri jarak dan ulangi.
4. **Mulai ronde.** Coba **Solo → Free for All**, 3 menit, 3 nyawa, tanpa skill. Setelah semua mengetuk **Saya siap**, admin memilih **Mulai ronde**.

<p align="center">
  <img src="docs/beranda.png" alt="Simulasi lobi saat admin memilih Wi-Fi lokal" width="49%">
  <img src="docs/mode.png" alt="Simulasi pengaturan ronde Supply Run" width="49%">
</p>

Main di tempat yang disepakati semua peserta, jauh dari kendaraan dan rintangan. Berhenti bergerak saat melihat layar. [Privasi kamera dan GPS](PANDUAN.md#batas-deteksi-dan-privasi) · [Panduan offline](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/Pijar-Arena-13.0-Panduan.html)

## Pilih mode

| Kalau ingin… | Pilih | Tantangan |
| --- | --- | --- |
| Duel cepat | **Free for All** | Hadapi semua pemain lain dan kumpulkan KO. |
| Adu strategi tim | **Team Deathmatch** | Bagi dua tim dan kejar selisih KO sebelum waktu habis. |
| Bergerak keliling lapangan | **Moving Hill** | Rebut zona yang berpindah tiap 20 detik. Tim yang sendirian di zona mendapat satu poin per detik. |
| Main estafet berempat | **Estafet Pijar** | Bentuk dua tim. Setiap pembawa melangkah delapan kali, membidik rekan, lalu menekan **Oper**. |

Admin bisa mengatur waktu, nyawa, tim, dan penggunaan skill. Di Wi-Fi lokal, pilih **+ Undang → Aktifkan wasit** agar satu HP tambahan bisa memantau skor dan menjeda ronde.

[Aturan dan skor](PANDUAN.md#mode-dan-skor) · [Misi GPS](PANDUAN.md#delapan-mode-dengan-tujuan-gps) · [Skill dan item](PANDUAN.md#skill-dan-perlengkapan) · [Atur kontrol](PANDUAN.md#tampilan-dan-kontrol)

## Pratinjau zona AR

**Masih di cabang `main` · Belum tersedia di APK v13.0.** Lewat [kontribusi UHHU00 di PR #1](https://github.com/3rizqmlna/Pijar-Arena/pull/1), game kini punya animasi lempar dan batas zona bom di kamera. Dalam mode GPS, garis merah menandakan pemain masih di dalam zona lawan. Garis berubah hijau saat pemain keluar.

<p align="center">
  <a href="docs/pijar-ground-ar.md"><img src="docs/zona-ar.webp" width="680" alt="Simulasi enam detik saat pemain bergerak keluar dari batas zona GPS. Radar berubah dari DALAM menjadi LUAR."></a><br>
  <em>Simulasi antarmuka dengan lapangan buatan. Posisi garis di lapangan nyata bergantung pada GPS dan kompas.</em>
</p>

Di APK rilis, bom memakai sasaran terkunci dengan jeda **1,45 detik**. Di versi pengembangan dengan GPS, zona berpusat di posisi awal sasaran, beradius **5 meter** dan meledak setelah **5 detik**. Gunakan build yang sama di semua HP.

[Detail dan cara menguji AR](docs/pijar-ground-ar.md) · [Perubahan sejak rilis](https://github.com/3rizqmlna/Pijar-Arena/compare/v13.0...main)

## Ikut mengembangkan

[![Uji Pijar Arena di cabang main](https://github.com/3rizqmlna/Pijar-Arena/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/3rizqmlna/Pijar-Arena/actions/workflows/ci.yml)

- **Pemain** · [Bantuan](.github/SUPPORT.md) · [Laporkan bug](https://github.com/3rizqmlna/Pijar-Arena/issues/new?template=bug.md) · [Usulkan fitur](https://github.com/3rizqmlna/Pijar-Arena/issues/new?template=fitur.md)
- **Kontributor** · [Kirim perubahan](CONTRIBUTING.md) · [Pedoman komunitas](.github/CODE_OF_CONDUCT.md) · [Laporan keamanan](.github/SECURITY.md)

<details>
<summary><strong>Peta kode dan server multiplayer</strong></summary>

| Bagian | Titik awal |
| --- | --- |
| Kamera, bidikan dan GPS | [Vision](src/id/pijar/game/Vision.java) · [Focus](src/id/pijar/game/Focus.java) · [Daylight](src/id/pijar/game/Daylight.java) |
| Batas zona AR | [Panduan](docs/pijar-ground-ar.md) · [Tes proyeksi](tests/GroundTest.java) · [Tes zona](tests/ZoneTest.java) |
| Tim, aturan dan jaringan lokal | [Room](src/id/pijar/game/Room.java) · [FieldGame](src/id/pijar/game/FieldGame.java) |
| Menu dan kontrol | [MainActivity](src/id/pijar/game/MainActivity.java) · [Arena](src/id/pijar/game/Arena.java) |
| Server opsional | [WebSocket di Vercel](server/vercel/README.md) · [HTTPS](server/https/README.md) · [Relay Python](server/PANDUAN.md) |
| Pengujian dan rilis | [Tes](tests/) · [Hasil uji 13.0](tests/HASIL-130.txt) · [Persiapan rilis](PUBLIKASI.md) |

</details>

<details>
<summary><strong>Membuat APK lokal dan memeriksa berkas rilis</strong></summary>

Gunakan Linux atau WSL dengan Bash, JDK 21, Python 3.10+, OpenSSL, zip, unzip, Android SDK Platform 36 dan Build Tools 35.0.0. Sesuaikan lokasi SDK.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
bash test.sh
bash build.sh
```

Skrip menyimpan APK di `tmp/Pijar-Arena-13.0.apk`. Build pertama membuat kunci lokal di `local-keys/` yang berbeda dari kunci rilis. Gunakan perangkat uji atau emulator untuk menghindari konflik tanda tangan. Jangan unggah kunci, kredensial atau konfigurasi server pribadi.

Untuk mengecek APK dari GitHub Releases, simpan [SHA256SUMS.txt](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/SHA256SUMS.txt) di folder yang sama dengan APK. Jalankan `sha256sum --check --ignore-missing SHA256SUMS.txt` di Linux atau WSL dan pastikan hasil untuk berkas APK adalah `OK`.

[Petunjuk build dan AAB](PANDUAN.md#membangun-dari-kode-sumber) · [Isi proyek](PANDUAN.md#isi)

</details>

---

**SANSGAME STATION** · [Atribusi dan lisensi dependensi](assets/NOTICE.txt)

Proyek ini belum menetapkan lisensi umum untuk kode dan aset asli.
