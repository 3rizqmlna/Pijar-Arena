# Perantara pribadi Pijar Arena 13.2

Paket ini opsional. Bagi pemain tanpa domain, gunakan **Online → Server → Otomatis**. Server ini belum dipasang ke internet. Kode hanya meneruskan paket terenkripsi antarklien Pijar Arena 13.2. HP admin tetap menjadi pengelola jam, skor, dan aturan ronde.

## Cara pakai untuk pengelola

1. Siapkan Python 3.10 atau lebih baru pada mesin yang dapat dijangkau para pemain. Gunakan nama domain dan sertifikat TLS tepercaya yang sesuai. Sediakan rantai sertifikat dan kunci privat di luar folder unduhan.
2. Jalankan sebagai pengguna biasa. Ganti kedua nama berkas sesuai lokasi sertifikat. Contoh ini mendengarkan semua antarmuka IPv4 di port 8883. Tanpa argumen host, program hanya mendengarkan komputer itu sendiri.

   ```sh
   python3 pijar.py --host 0.0.0.0 --port 8883 --cert /path/fullchain.pem --key /path/privkey.pem
   ```

3. Batasi akses masuk TCP 8883 pada jaringan pemain. Gunakan jaringan privat atau daftar alamat yang diizinkan bila memungkinkan. Layanan tidak menyediakan akun, kontrol akses per orang, panel administrasi, atau perlindungan terhadap serangan skala besar. Siapa pun yang dapat terhubung bisa memakai kapasitasnya. Hentikan layanan saat selesai bermain.
4. Di setiap HP, pilih **Online → Server → Pribadi** dan masukkan domain dan port yang sama, misalnya `arena.contoh.id:8883`. Jangan menambahkan awalan protokol. Ketuk **Uji online** lalu buat ruang dan bagikan QR baru.
5. Saat proses dimulai ulang, perangkat perlu menyambung kembali. Jika ruang hilang, buat undangan baru. Sertifikat yang diperbarui perlu dimuat ulang dengan memulai ulang proses.

Program memakai Python standar tanpa paket tambahan. Hanya sesi bersih dengan topik versi 12 yang didukung. Tidak ada penyimpanan pesan, kata sandi pengguna, atau rekaman kamera. Batas proses 128 koneksi aktif, 16 pelanggan per arah per ruang dan paket masuk 8 KiB. Ini server uji untuk kelompok kecil. Alamat IP dan waktu koneksi dapat terlihat oleh pengelola jaringan.

## Hasil uji pengembang

Program ini diuji dengan TLS pada loopback melalui klien Java game. Dua klien berhasil masuk, bertukar tembakan dan memulihkan skor setelah putus. Tiga klien juga menguji indikator ping, kalibrasi bersama serta alih lobi. Untuk mengulangi pengujian, buka arsip sumber lengkap dan jalankan `bash test.sh`. Sertifikat uji lokal hanya digunakan oleh proses pengujian.
