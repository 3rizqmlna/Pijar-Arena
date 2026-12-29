# Pijar HTTPS · SANSGAME STATION

Jalur bawaan Pijar Arena 13.2 sudah tersedia di [halaman uji](https://pijar-lintas-4c55.workspace-tt-5801.chatgpt.site). Tidak perlu memasang server untuk bermain.

## Menjalankan salinan sendiri

1. Gunakan lingkungan Worker ES module dengan basis data D1 yang mendukung batch transaksi. Buat basis data khusus, jalankan skema `drizzle/0000_packets.sql`, lalu pasangkan sebagai `DB`.
2. Gunakan `worker/index.js` sebagai entry point. Halaman utama menyediakan tombol Uji dua arah. Jalur POST /v1 harus melewati HTTPS tanpa cache, pengalihan, atau perubahan isi. Atur kuota dan pembatasan permintaan pada layanan hosting sebelum membukanya ke publik.
3. Ganti konstanta DOMAIN di WebRelay.java dengan nama domain salinan tanpa skema atau path, lalu bangun APK untuk semua pemain. Menu Pribadi di APK tetap memakai protokol MQTT TLS yang dijelaskan di ../PANDUAN.md.
4. Jalankan `node scripts/check.mjs` dari direktori ini dengan Node yang mendukung node:sqlite untuk memeriksa format, pemisahan kanal, dan kedaluwarsa.

## Data dan batas layanan

Server menerima ID kanal acak yang diturunkan dari undangan, arah, kursor dan paket permainan terenkripsi. Kode undangan tidak dikirim sebagai teks terbuka. Pesan bisa diambil hingga delapan detik sejak diterima. Baris kedaluwarsa dibersihkan bertahap saat ada kiriman baru, sehingga salinan fisik bisa bertahan lebih lama. Penyedia hosting dapat memproses metadata koneksi. Jangan mengirim kode atau posisi sungguhan ke formulir pengujian. Uji web memakai data acak.

Layanan ini dirancang untuk permainan singkat sekelompok teman. Tidak ada jaminan ketersediaan atau latensi. Pantau kuota permintaan, lalu lintas dan kapasitas basis data. Kunci penandatangan APK, akses deployment dan data pertandingan tidak disertakan.
