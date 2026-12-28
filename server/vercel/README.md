# Server pribadi Pijar Arena 13.1

Gunakan paket ini sebagai proyek **terpisah** dari website unduhan. APK 12.5 menambahkan jalur WebSocket di **Online → Server → Vercel**. APK 12.4 belum punya menu ini. HP admin tetap mengelola aturan, waktu, HP dan skor. Server ini meneruskan paket antarpemain.

## Mulai dari GitHub dan Vercel

1. Gunakan repositori Pijar Arena yang memuat folder `server/vercel`. Buka folder itu dan periksa bahwa `api/`, `public/`, `lib/`, `package.json`, `package-lock.json` dan `vercel.json` ada di sana. Pastikan kode yang akan dijalankan sudah ditinjau.
2. Di [Vercel](https://vercel.com/new), impor repositori sebagai proyek baru. Pilih **Other**, Root Directory **`server/vercel`**, Node.js 24.x. Biarkan pengaturan build dan output di nilai bawaan. Gunakan Fluid compute. Deploy pertama boleh dilakukan sebelum konfigurasi Redis. Beranda akan mengingatkan bila konfigurasi belum lengkap.
3. Siapkan satu Redis yang mendukung **Pub/Sub melalui TCP dengan TLS**, misalnya Upstash Redis lewat Marketplace Vercel atau [konsol Upstash](https://console.upstash.com/). Pilih wilayah utama Singapura jika tersedia. Pastikan akses TCP dan Pub/Sub tersedia untuk paket yang dipilih. Gunakan database khusus game. Tinjau batas pemakaian dan biaya penyedia.
4. Di proyek **server** Vercel, buka **Settings → Environment Variables**. Isi dua variabel di bawah untuk **Production**. Tandai sebagai sensitif jika tersedia. Jika integrasi sudah menyediakan REDIS_URL yang sesuai, gunakan nilai itu. Jangan memasukkan nilai asli ke GitHub, ke kode atau ke URL situs.
5. Lakukan **Redeploy** untuk menerapkan perubahan. Buka alamat HTTPS produksi yang dapat diakses pemain tanpa login Vercel. Gunakan URL utama yang tidak mengalihkan ke domain lain. Salin hanya domain dari halaman uji, misalnya `pijar-mabar.vercel.app`. Di beranda, keterangan konfigurasi hanya memeriksa format variabel. Jalankan uji lengkap untuk memastikan Redis berfungsi.

| Variabel | Isi | Dibagikan ke teman |
|---|---|---|
| `REDIS_URL` | URI koneksi Redis TCP/TLS dari penyedia, format `rediss://default:PASSWORD@HOST:PORT`. Gunakan URI yang sudah di-encode, tanpa parameter kueri. URL REST HTTPS dan token REST tidak cocok. | Tidak. Hanya disimpan pada server. |
| `PIJAR_KEY` | Kunci grup khusus game sepanjang 12–64 karakter. Karakter yang diterima adalah huruf Latin, angka, tanda hubung dan garis bawah. Gunakan nilai acak yang panjang. | Hanya ke teman bermain yang dipercaya, secara pribadi. |

Untuk membuat kunci acak di komputer yang memiliki Node.js, jalankan secara lokal.

```sh
node -e "console.log(require('node:crypto').randomBytes(18).toString('hex'))"
```

Kunci grup, kode undangan ruang dan kata sandi Redis punya fungsi yang berbeda. Kunci grup membatasi akses server. Kode ruang 16 karakter dibagikan admin untuk satu sesi permainan. Kredensial Redis hanya dipakai fungsi server. Firebase dan Supabase tidak diperlukan.

## Di semua HP

1. Pasang APK 13.1. Pilih **Online → Server → Vercel · WebSocket pribadi**. Opsi **Pribadi · MQTT TLS** dipakai untuk protokol lainnya.
2. Masukkan domain produksi server dan nilai `PIJAR_KEY` yang sama, lalu **Simpan**. Alamat dan kunci tersimpan di preferensi lokal aplikasi. Tombol **Lupakan** menghapus keduanya dari aplikasi. Jangan mengetik kredensial Redis ke halaman web atau APK.
3. Di layar utama, tekan **Uji online**. Uji membuat dua koneksi, mengukur 12 balasan, memeriksa uji bidik, skor dan pemulihan koneksi pada satu HP. Uji memakai data sintetis.
4. Admin buat ruang baru. Teman bisa memindai QR atau memilih **Masukkan kode ruang**. Saat ingin membandingkan Vercel dengan jalur lokal, pakai kode 16 karakter saja. QR dengan alamat lokal bisa memilih jalur Wi-Fi cepat. Periksa nama jalur di game.
5. Di HP tamu, buka **Kalibrasi** dan tunggu minimal enam sampel baru. Tulisan seperti “42 ms • 11/12 <60” berarti 11 dari 12 sampel terakhir di bawah 60 ms. Jendela bergulir menampung 18 sampel. Saat bermain, aktifkan **Grafik ping** dari ikon matahari. HP admin menampilkan angka yang dilaporkan pemain lain.

## Menilai target 60 ms

- Uji di beranda server menggunakan dua koneksi WebSocket di satu peramban dan 12 pertukaran data acak. Tes ini mengukur rute bolak-balik melalui perantara dan belum mewakili dua HP di lapangan.
- Coba beberapa kali di jaringan yang sama dengan yang akan dipakai. Catat median, puncak, jumlah sampel di bawah 60 dan ada atau tidaknya putus sambung. Sampel tepat 60 ms tidak dihitung sebagai di bawah 60.
- Untuk bukti di lapangan, jalankan ronde dengan paling sedikit dua HP. Bandingkan Vercel memakai kode biasa dan **Wi-Fi lokal** lewat hotspot pribadi di tempat dan waktu serupa. Cek hasil di tiap HP tamu. Untuk main di satu lapangan, koneksi lokal layak dicoba pertama karena tidak melalui server internet.
- Jalur WebSocket berakhir saat batas durasi fungsi tercapai. Konfigurasi ini memakai 300 detik. Aplikasi mencoba menyambung ulang. Perpindahan bisa terasa sebentar dan aksi selama putus dapat hilang. Coba satu sesi lebih dari lima menit sebelum bermain serius. Batas dihitung sejak koneksi dibuka, termasuk waktu di lobi.
- Penempatan server bawaan `sin1` adalah Singapura. Rute operator, beban HP, jarak, lokasi Redis dan kepadatan jaringan memengaruhi hasil. Tidak ada jaminan di bawah 60 ms.

## Jika gagal

| Gejala | Periksa |
|---|---|
| Beranda mengatakan konfigurasi belum lengkap | Periksa kedua nama variabel, format, target Production dan deploy ulang. |
| Kunci ditolak | Ketik ulang PIJAR_KEY dengan huruf besar dan kecil yang sama. Pastikan semua HP memakai domain yang sama. |
| Redis belum siap | Periksa alamat TCP rediss, dukungan Pub/Sub, kuota, sandi dan sertifikat. Jangan kirim URI ke teman. |
| Beranda muncul tetapi tes tidak tersambung | Pastikan alamat produksi dapat diakses tanpa login, Fluid compute aktif, dan /api/ws mendukung upgrade. Jangan memakai alamat website APK. Periksa log Vercel tanpa membagikan rahasia. |
| Gagal masuk ruang | Ulangi uji di HP teman. Pastikan semua memakai 13.1, server sama dan undangan baru. Jaga HP admin tetap aktif. |

## Operasi dan privasi

Admin menjalankan simulasi pertandingan. Jalur WSS mengangkut pesan permainan yang sudah dienkripsi aplikasi. Akses grup diperiksa oleh server ketika koneksi dibuka. Server mengirim langsung kepada penerima pada proses yang sama serta meneruskan paket melalui Redis Pub/Sub ke proses lain. Tidak ada tabel skor, akun atau penyimpanan riwayat pertandingan di proyek server ini. Paket hilang tidak diputar ulang. Penyedia layanan dapat memproses metadata koneksi, IP dan penggunaan. Kunci grup dapat digunakan oleh siapa pun yang mengetahuinya. Ganti bila tersebar, deploy ulang dan perbarui semua HP. Batasi akses sebelum menyebarkan server, pantau pemakaian Vercel dan Redis, serta tetapkan aturan pembatasan permintaan sesuai kebutuhan kelompok.

## Uji lokal dan rujukan

Jalankan `npm ci`, lalu `npm test`. Uji yang memerlukan Redis hanya berjalan jika REDIS_URL mengarah ke instans uji lokal di 127.0.0.1. Untuk uji lengkap game, gunakan skrip `test-vercel.sh` dalam arsip sumber Android. Jangan mengarahkan uji otomatis ke database produksi. Paket ini tidak memuat kunci server atau keystore APK.

[WebSocket Vercel](https://vercel.com/docs/functions/websockets) · [Batas durasi](https://vercel.com/docs/functions/configuring-functions/duration) · [Wilayah fungsi](https://vercel.com/docs/regions) · [Redis di Vercel](https://vercel.com/docs/redis)
