# Berkontribusi ke Pijar Arena

## Melaporkan masalah

Pilih **Issues → New issue**. Untuk masalah bidikan atau koneksi, sebutkan model HP, Android, versi game, jumlah pemain, mode, jenis jaringan, serta urutan langkah. Beri tahu apa yang terjadi dan apa yang seharusnya terjadi.

Jangan lampirkan QR undangan, PIN, alamat IP, koordinat, identitas pemain, kunci atau foto orang lain. Untuk celah keamanan atau kebocoran data, hubungi pengelola secara pribadi dan hindari memuat rinciannya di issue publik.

## Mengirim pembaruan pertama

1. Tekan **Fork** di GitHub. Salin alamat HTTPS dari tombol **Code** di fork milikmu.
2. Buka terminal. Ganti `NAMA_AKUN` dengan nama pengguna GitHub milikmu.

   ```bash
   git clone https://github.com/NAMA_AKUN/pijar-arena.git
   cd pijar-arena
   git remote add upstream https://github.com/3rizqmlna/pijar-arena.git
   git switch -c perbaikan/bidik-siang
   ```

3. Kerjakan satu perubahan. Untuk perubahan perilaku, tambahkan kasus uji yang menunjukkan masalahnya. Jalankan tes yang sesuai di bawah.
4. Periksa berkas satu per satu sebelum mengirim. Contoh berikut mengubah bagian deteksi siang.

   ```bash
   git status --short
   git add src/id/pijar/game/Daylight.java tests/DayTest.java
   git diff --cached
   git commit -m "Tahan bidikan saat pemain segaris"
   git push -u origin perbaikan/bidik-siang
   ```

5. Pada fork, klik **Compare & pull request**. Pilih tujuan **3rizqmlna/pijar-arena** di cabang **main**. Jelaskan hasil pengujian, tunggu tinjauan, lalu kirim perbaikan lanjutan ke cabang yang sama.

Jika punya akses tulis langsung, kamu bisa membuat cabang di repo utama dan membuka pull request dari sana. Untuk perubahan berikutnya lewat fork, pilih **Sync fork → Update branch** di GitHub, lalu jalankan `git switch main` dan `git pull --ff-only origin main` sebelum membuat cabang baru.

## Memeriksa perubahan

Gunakan Linux atau WSL, Bash, JDK 21 lengkap dengan keytool dan java.desktop, font sistem, Python 3.10+, OpenSSL, serta Node.js 24. Tes berikut berjalan di komputer dan memakai koneksi lokal. Android SDK hanya diperlukan untuk membuat aplikasi.

```bash
bash test.sh
bash test-hud.sh
python3 tests/panduan.py
python3 tests/checkguide.py
```

Untuk perubahan server Vercel, pasang Redis lokal agar perintah `redis-server` tersedia. Setelah `bash test.sh`, jalankan dari akar proyek.

```bash
npm ci --ignore-scripts --prefix server/vercel
bash test-vercel.sh
```

Skrip tes menjalankan Redis sendiri di loopback. Konfigurasi produksi tidak diperlukan. Jika mengubah protokol, periksa jalur lokal dan online serta jelaskan apakah semua pemain perlu memperbarui APK bersamaan. Untuk perubahan kamera atau GPS, pisahkan hasil simulasi dari uji HP di lapangan. [Daftar uji lapangan](PANDUAN.md#uji-kesiapan-130)

## Meninjau pull request

Periksa berkas yang berubah dan hasil tes sebelum menggabungkan. Tinjau perubahan izin aplikasi, kode server, dependensi dan alur GitHub Actions secara khusus. Hindari menjalankan kontribusi yang belum ditinjau di lingkungan berisi kunci rilis atau data produksi. Hanya sertakan kode dan aset yang boleh dibagikan.
