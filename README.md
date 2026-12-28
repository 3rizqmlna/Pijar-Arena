<p align="center">
  <img src="docs/sampul.jpg" alt="Pijar Arena — Laser tag multiplayer untuk Android dari SANSGAME STATION" width="100%">
</p>

<p align="center">
  <strong>2–6 pemain</strong> · Android 8.0 ke atas · Wi-Fi lokal atau online
</p>

<p align="center">
  <a href="https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/Pijar-Arena-13.0.apk"><img src="docs/unduh.png" width="302" alt="Unduh APK Pijar Arena 13.0 untuk Android (15,7 MB)"></a>
</p>

<p align="center">
  <a href="PANDUAN.md#main-cepat">Cara bermain</a> ·
  <a href="https://github.com/3rizqmlna/Pijar-Arena/releases/tag/v13.0">Catatan rilis</a> ·
  <a href="https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/Pijar-Arena-13.0-Panduan.html">Panduan offline</a>
</p>

**Pijar Arena** mengubah lapangan di sekitarmu menjadi arena laser tag. Bidik teman lewat kamera HP, rebut bendera lawan, atau kejar zona yang berpindah setiap 20 detik. Satu HP tambahan bisa dipakai wasit untuk memantau skor dan menjeda ronde.

## Ronde pertama dalam satu hotspot

1. **Pasang game.** [Unduh Pijar-Arena-13.0.apk](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.0/Pijar-Arena-13.0.apk) di setiap HP. Buka **Coba kamera** dan izinkan akses kamera belakang.
2. **Buat ruang.** Sambungkan semua HP ke satu hotspot pribadi, lalu pilih **Wi-Fi lokal**. Admin mengetuk **Buat ruang lokal → + Undang**. Teman memilih **Pindai QR teman**.
3. **Cek bidikan.** Di lapangan, pilih **Siang + GPS**, aktifkan lokasi presisi dan coba **Kalibrasi → Uji bidik** bergantian. Mode ini bisa dipakai tanpa senter.
4. **Mulai main.** Untuk latihan, pilih **Solo → Free for All**, 3 menit, 3 nyawa dan matikan skill. Setelah semua menekan **Saya siap**, admin memilih **Mulai ronde**.

<p align="center">
  <img src="docs/beranda.png" alt="Simulasi beranda dengan Wi-Fi lokal dan tombol buat ruang" width="49%">
  <img src="docs/mode.png" alt="Simulasi menu Mode dan aturan dengan Supply Run terpilih" width="49%">
</p>

Pilih area aman yang disepakati semua pemain. GPS dan kompas bisa meleset, terutama saat dua pemain segaris. Jika sasaran tertukar, jeda ronde dan ulangi uji bidik. [Batas deteksi dan privasi](PANDUAN.md#batas-deteksi-dan-privasi) · [Bantuan koneksi](PANDUAN.md#jika-ada-kendala)

## Pilih tantangan

| Mode | Cara bermain |
| --- | --- |
| **Team Deathmatch** | Bagi dua tim dan kumpulkan KO terbanyak sebelum waktu habis. |
| **Supply Run** | Ambil paket di lapangan dan antar ke markas tim. Jika gugur, cari paket baru. |
| **Moving Hill** | Kuasai zona berpindah. Tim yang sendirian di zona mendapat satu poin per detik. |
| **Estafet Pijar** | Bentuk dua tim berisi minimal dua pemain. Melangkah delapan kali, bidik rekan, lalu tekan **Oper**. |

Admin bisa memilih dari **28 mode**, mengatur waktu dan nyawa, serta mengaktifkan atau mematikan skill. Pemain dapat memilih dari 32 skill dan 8 kelas sesuai aturan ronde.

[Mode dan skor](PANDUAN.md#mode-dan-skor) · [Skill dan perlengkapan](PANDUAN.md#skill-dan-perlengkapan) · [Pengaturan kontrol](PANDUAN.md#tampilan-dan-kontrol)

## Ikut mengembangkan

[Laporkan bug](https://github.com/3rizqmlna/Pijar-Arena/issues/new?template=bug.md) · [Usulkan fitur](https://github.com/3rizqmlna/Pijar-Arena/issues/new?template=fitur.md) · [Panduan kontribusi](CONTRIBUTING.md) · [Status pengujian](https://github.com/3rizqmlna/Pijar-Arena/actions/workflows/ci.yml)

Sertakan model HP, versi Android, mode, jenis koneksi dan langkah untuk mengulang masalah. Jaga kerahasiaan PIN, QR ruang, alamat IP, koordinat dan rekaman pemain.

<details>
<summary><strong>Peta kode dan server multiplayer</strong></summary>

| Bagian | Titik awal |
| --- | --- |
| Kamera, bidikan dan GPS | [Vision](src/id/pijar/game/Vision.java) · [Focus](src/id/pijar/game/Focus.java) · [Daylight](src/id/pijar/game/Daylight.java) |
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
