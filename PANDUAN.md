# Panduan Pijar Arena 13.2

[Beranda](README.md) · [Unduh APK Android](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.2/Pijar-Arena-13.2.apk) · [Panduan offline](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.2/Pijar-Arena-13.2-Panduan.html)

Laser tag kamera untuk 2–6 teman yang bertemu di satu lapangan. Semua HP perlu memakai versi 13.2 dan undangan baru. Tidak perlu kartu, seragam, pemilihan nomor sasaran atau pendaftaran wajah. Preset kontrol PA10 dan PA11 masih dapat digunakan.

> **Pasang berdampingan.** Buka ikon **Pijar Arena 13.2**. Izin, profil, dan progres mulai dari awal. Biarkan 13.1 terpasang jika ingin menyimpan data lamanya.

## Mulai dari sini

- **Pemain baru** · [Main cepat](#main-cepat) · [Kalibrasi](#kalibrasi-sebelum-mulai) · [Bantuan](#jika-ada-kendala)
- **Admin ruang** · [Mengatur permainan](#mengatur-permainan) · [Mode dan skor](#mode-dan-skor) · [Skill dan perlengkapan](#skill-dan-perlengkapan)
- **Di lapangan** · [Uji kesiapan](#uji-kesiapan-131) · [Bidikan otomatis](#bidikan-otomatis) · [Batas deteksi dan privasi](#batas-deteksi-dan-privasi)
- **Pengembang** · [Kontribusi](CONTRIBUTING.md) · [Membangun dari kode sumber](#membangun-dari-kode-sumber) · [Hasil uji](tests/HASIL-132.txt)

## Perubahan 13.2

### Sebelum mulai

Ketuk **Fitur** di lobi. Pilih **Cek jaringan & GPS** untuk melihat balasan terbaru tiap HP. Admin mendapat peringatan jika respons lambat atau GPS lemah. Aktifkan **Preset siang** untuk kontras otomatis, bentuk bidik, kecerahan HUD 100%, panel 20% dan grafik ping. Efek grafis berkurang sementara saat laju gambar turun.

Di **Kalibrasi**, bidik satu teman dan ketuk **Uji bidik**. Teman di HP yang dituju menjawab **Ya, benar** atau **Bukan saya**. Ketuk **Tanpa kunci** bila gagal. Lihat rekap dan reset di **Fitur → Hasil uji bidik**. Persentase benar hanya memakai jawaban pemain. Penolakan dari rekan setim dihitung tersendiri. Waktu penguncian diukur sejak tubuh masuk tengah kamera saat kalibrasi. Statistik ini terpisah dari tembakan kena.

Bidikan siang tetap memerlukan lokasi segar untuk pembidik dan sasaran. Bila GPS orang ketiga terlambat 3,4–5,5 detik, aplikasi memperhitungkan galat dan kemungkinan gerak. Jika ia cukup jauh di luar arah bidik, pemain lain masih bisa terkunci. Posisi hilang, terlalu lama, bertumpuk, atau meragukan tetap menghalangi identifikasi.

Aktifkan **Bentuk** di pengaturan tampilan. Belah ketupat berarti siap, lingkaran terputus berarti tunggu, dua tanda panah berarti kawan, dan perisai berarti target terlindungi. **Info kena** opsional menampilkan penembak dan senjata sekitar 1,8 detik. Traitor dan Assassin menyembunyikan penembak selama ronde.

### Turnamen dan preset admin

Di **Fitur → Preset pertandingan**, simpan aturan saat ini ke satu dari empat slot atau bagikan kode PA132. Admin penerima bisa memeriksa dan menerapkannya di menu yang sama. Kode tidak memuat PIN ruang.

**Turnamen bergilir** memakai TDM untuk empat atau enam orang. Ada tiga ronde penyisihan untuk 2v2 atau sepuluh untuk 3v3. Menang memberi tiga poin dan seri memberi satu. Selisih KO lalu nomor pemain menentukan urutan jika poin sama. Buka **Laporan → Klasemen turnamen** di HP admin untuk melihat bagan. Tekan **Main lagi** untuk rotasi tim otomatis. Klasemen menentukan tim final. Jika final seri, ulangi ronde. Pergantian peserta atau keluar dari ruang mengakhiri turnamen.

### Setelah ronde

Buka **Laporan** untuk melihat performa atau membagikan kartu skor. P95 menunjukkan batas 95% ping tercepat. Jitter dihitung dari rata-rata perubahan antarbalasan. Sampel admin berasal dari tamu paling lambat pada tiap pengukuran. Cek juga persentase ping di bawah 60 ms di HP tamu.

Untuk **Replay 2D**, setiap pemain harus menyetujui **Fitur → Replay 2D** di lobi Siang + GPS setelah peserta dan aturan ditentukan. Izin berlaku satu ronde dan dapat dicabut di lobi. Setelah pertandingan, ketuk **Laporan → Replay 2D**. Ketuk peta untuk jeda atau lanjut, geser untuk mencari. Utara ada di atas. Peta memakai perkiraan posisi relatif, tanpa video kamera. Data peta hanya ada di memori sampai keluar dari hasil atau memilih Hapus. Kartu skor dan catatan uji tidak menyertakan lintasan.

Di beranda, ketuk **Karier +**. Misi berganti setiap tanggal lokal dan memberi 40 XP sekali sehari. Pencapaian baru memberi 15 XP. Battle Pass gratis membuka warna senjata sampai level 10 tanpa mengubah kekuatan. Statistik mencatat kemenangan, KO, gugur, senjata awal favorit dan perkiraan jarak dari langkah yang tercatat.

**Catatan uji** mati secara bawaan. Bila diaktifkan, maksimal 20 ringkasan disimpan lokal termasuk ronde terputus. Isinya antara lain versi, jalur, jumlah pemain, tembakan, ping, galat GPS, baterai, dan suhu. Laporan yang dibagikan menambahkan model HP dan versi Android. Tidak ada koordinat atau PIN. Matikan pencatatan atau hapus riwayat dari menu tersebut.

### Bom dan radar

- [Kontribusi UHHU00](https://github.com/3rizqmlna/Pijar-Arena/pull/1) menambahkan animasi lempar, zona GPS, radar hitung mundur dan garis batas AR di kamera.
- Saat berdiri diam, arahkan kamera sedikit ke bawah. Merah berarti berada di dalam zona lawan, hijau berarti di luar, dan kuning menandai batas yang belum pasti. Zona sendiri bergaris biru muda putus-putus. Gunakan radar bila garis keluar dari bidang pandang.
- [Aturan dan keterbatasan AR](docs/pijar-ground-ar.md) · [Hasil uji 13.2](tests/HASIL-132.txt)

## Perubahan 13.0

- Pilih Wi-Fi lokal, sambungkan semua HP ke hotspot pribadi, lalu buat ruang. Pengiriman LAN menggabungkan status ronde, menjaga urutan perintah, mengantrekan penulisan per pemain dan membatasi ledakan pesan. Tidak membutuhkan server internet pribadi.
- Di luar ruangan pilih Siang + GPS, termasuk saat berdua. Ketika beberapa tubuh berdekatan atau arah kompas atau GPS meragukan, bidikan bisa tertahan. Warna baju opsional diambil dari beberapa gambar saat Uji bidik disetujui. Warna hanya berfungsi sebagai pemeriksaan tambahan. Tidak ada identifikasi wajah.
- Admin membuka Mode & aturan → Baru untuk Supply Run, Moving Hill, Juggernaut Relay, Blackout dan One in the Chamber. Bounty Hunter dan Gun Game tetap di Solo. Total 28 mode, 32 skill dan 8 class.
- Recon mendapat pemindaian singkat di mode GPS. Support mengisi magazen rekan setelah KO di mode dua tim. Ranjau di mode Lapangan dan dua mode GPS baru dipasang di lokasi sendiri dan hanya melukai lawan. Tandai mengirim lokasi pemasang ke rekan selama enam detik, dengan jeda delapan detik.
- Wi-Fi lokal mendukung satu HP wasit tambahan. Admin memilih + Undang → Aktifkan wasit. PIN akses enam digit berbeda dari PIN pemain. Wasit memakai Masuk sebagai wasit di beranda, memasukkan IP dan PIN wasit. Ketuk PIN wasit di halaman undangan untuk mencabut akses. Wasit dapat menjeda. Hanya admin yang melanjutkan ronde.
- Skor dan KO terakhir dapat dilihat wasit ketika terhubung. Untuk berbagi posisi relatif di delapan mode GPS, setiap pemain termasuk admin harus setuju lewat Cara main → Peta wasit. Saat ada yang menolak, data posisi tidak dikirim ke wasit. Izin berlaku dalam ruang tersebut. Izin peta wasit terpisah dari pertukaran petak posisi antarpemain yang diperlukan untuk Siang + GPS. Hanya gunakan jaringan pribadi yang tepercaya.
- Pilih senjata → Putar 3D. Geser untuk memutar model. Di Grafis & suara, pilih resolusi kamera dan kecepatan deteksi secara terpisah. Resolusi terdekat berlaku saat kamera dibuka lagi. Suhu Bat adalah suhu baterai jika tersedia. Saat perangkat panas, game membatasi beban secara otomatis.
- Lihat tests/HASIL-130.txt untuk hasil pengujian dan keterbatasan versi ini.

## Perubahan 12.5

- Pilih **Online → Server → Vercel** di setiap HP. Server WSS dan petunjuk pemasangan ada di [server/vercel/README.md](server/vercel/README.md). Semua pemain perlu memasukkan domain server dan kunci grup yang sama. Opsi Lupakan menghapus pengaturan tersebut.
- **Uji online** menampilkan median, puncak dan jumlah sampel di bawah 60 ms dari 12 pengukuran dengan dua koneksi di satu HP. Di HP tamu, halaman Kalibrasi menunjukkan hitungan terbaru setelah enam sampel. Untuk mengukur jalur internet tanpa pintasan Wi-Fi, gunakan kode biasa.
- Uji integrasi lokal menggunakan Redis dan dua server WSS. Baca tests/HASIL-125.txt untuk cakupan dan batas pengujian. Jalankan bash test.sh, lalu npm ci di server/vercel, kemudian bash test-vercel.sh dari akar proyek dengan Redis lokal dan Node.js 24 di PATH.

## Perubahan 12.4

- Di Online, hubungkan HP ke satu hotspot sebelum admin membuat ruang. Pilih **+ Undang → Salin undangan Wi-Fi cepat** jika tersedia. Teman pilih **Masukkan kode ruang**, tempel seluruh undangan dan tekan **Gabung**. Kirim hanya ke orang yang ikut bermain karena alamat IP privat dan kode ada di dalam undangan. Opsi pindai QR tetap tersedia.
- Pijar HTTPS memisahkan status berkala dari aksi permainan dan hanya menyimpan pembaruan berkala lengkap yang terbaru saat menunggu pengiriman. Uji publik belum menunjukkan penurunan ping secara konsisten. Gunakan Wi-Fi lokal bila semua pemain di lapangan yang sama.
- Website menyediakan tombol WhatsApp dan panduan interaktif. Lihat tests/HASIL-124.txt untuk rincian uji.

## Fitur dari versi sebelumnya

- Tombol **Fitur → Panduan tiga langkah** menampilkan panduan bergambar di lobi. Tamu dapat melihatnya tanpa mengubah pengaturan admin.
- Gunakan **Siang + GPS**. Setelah **Uji bidik** disetujui, HP pembidik bisa menyimpan satu kategori warna baju di RAM per pemain. Ulangi untuk setiap kawan dan lawan. Perubahan daftar pemain dan keluar ruang menghapus profil ini. Sampel dari tengah tubuh yang gelap, pucat, bercampur atau terlalu kecil diabaikan. Konflik jelas dengan warna unik peserta lain menahan bidikan. Warna saja tidak pernah memilih sasaran, membuka tembakan atau menentukan tim. Senter tetap opsional di mode terpisah.
- Pasang hotspot sebelum membuat undangan. Jika alamat LAN terdeteksi saat memakai Online, pindai QR agar HP mencoba koneksi langsung, lalu kembali ke internet bila perlu. QR bisa memuat alamat privat admin. Kode biasa 16 karakter tetap melalui internet. Mode Wi-Fi lokal tersedia untuk main tanpa internet.
- Pembacaan dan pengiriman HTTPS berjalan terpisah. Grafik ping bisa diatur lewat ikon matahari. Tamu melihat waktu pulang-pergi sendiri, admin melihat angka terburuk yang dilaporkan. Lihat tests/HASIL-124.txt untuk batas pengujian.
- Arsip [situs versi 12.4](https://pijar-arena.workspace-tt-5801.chatgpt.site/) memuat panduan lama. Untuk versi terbaru, gunakan [GitHub Releases](https://github.com/3rizqmlna/Pijar-Arena/releases/latest). Lihat PUBLIKASI.md untuk persiapan Google Play.


- Pembuka SANSGAME STATION berlangsung 2,7 detik sebelum menu utama. Ketuk untuk melewatinya.
- [Pijar HTTPS](https://pijar-lintas-4c55.workspace-tt-5801.chatgpt.site) tersedia di port 443. Admin bisa memilihnya langsung atau memakai Otomatis. Buat undangan baru setelah mengganti jalur.
- Saat tubuh kecil di tengah belum terdeteksi, kamera dapat memeriksa ulang potongan tengah 2×. Pemeriksaan tambahan berjalan jika pemrosesan pertama cukup cepat, mode hemat mati, dan pembesaran awal 1×. Tubuh di tepi tetap dihitung.
- Mode Siang + GPS memakai waktu bingkai kamera untuk menimbang sampel kompas serta interpolasi posisi. Posisi penembak atau calon sasaran lebih dari 2,25 detik menahan kunci. Arah yang berimpitan dan kompas yang tidak stabil juga menunda tembakan. Deteksi dari potongan tambahan perlu tiga hasil yang konsisten.

## Uji kesiapan 13.2

1. Untuk percobaan pertama, pilih **Wi-Fi lokal** di kedua HP. Pakai hotspot pribadi admin. Admin memilih **Buat ruang lokal → + Undang**. Teman memilih **Pindai QR teman**. Gunakan **Solo → Free for All**, 3 menit, 3 nyawa, skill nonaktif.
2. Di lobi, buka **Kalibrasi** lalu arahkan kamera ke satu teman. Ketuk **Uji bidik P2** setelah nomor pemain terlihat. Teman boleh tetap di lobi atau di Kalibrasi. Jika pengaturan masih terbuka, tutup dulu dan ulangi. Uji ini opsional dan tidak memakai peluru, nyawa, skor atau statistik.
3. Penerima punya 10 detik untuk memeriksa siapa yang membidik. Pilih **Ya, benar** jika tepat, **Bukan saya** jika keliru. Pengirim menunggu maksimal 12 detik. Ulangi bergantian dari posisi berbeda. Lobi menampilkan jumlah teman berbeda yang mengonfirmasi di HP pengirim. Hasil dihapus jika susunan pemain atau aturan berubah, kalibrasi bersama dimulai lagi, atau layar ditinggalkan.
4. Masuk ronde dan cocokkan hasil satu tembakan. Uji dengan **Team Deathmatch** setelah jumlah pemain cukup. Matikan **Friendly fire**. Uji satu lawan dan satu kawan setelah mengatur tim. Jika identitas tertukar, berhenti, beri jarak dan kalibrasi ulang. Konfirmasi hanya memeriksa satu bidikan saat itu.
5. Untuk mencoba internet, kembali ke beranda dan gunakan **Online → Server → Otomatis → Uji online**. Uji ini termasuk simulasi konfirmasi bidikan. Buat ruang baru dan ulangi langkah 2–4 di jaringan yang akan dipakai. Jika uji koneksi gagal, ada tombol **Wi-Fi lokal**. Semua HP harus memakai jalur yang sama.

Lihat tests/HASIL-122.txt untuk hasil uji kode jaringan lewat internet, jaringan lokal dan simulasi sensor. Koneksi HP di dua jaringan seluler dan akurasi pengenalan di lapangan belum diuji secara fisik.

## Pengenalan dan koneksi

Ruang baru memakai **Siang**. Tidak ada kedipan senter selama pengenalan. Admin bisa memilih **Mode & aturan → Ronde → Pengenalan → Senter → Terapkan** jika seluruh pemain menginginkannya.

- **Duel kamera standar** bekerja tanpa GPS di luar mode dengan tujuan GPS. Kamera mencari satu tubuh di tengah layar. Gunakan area yang bebas dari orang lain.
- **Grup 3–6 orang** mencocokkan tubuh dengan arah kamera dan perkiraan posisi HP. Semua pemain mengaktifkan lokasi presisi dan memerlukan sensor arah. Berdiri menyebar dan periksa nomor teman di Kalibrasi.
- **Uji online** membuka dua koneksi dari satu HP ke layanan internet, membuat ruang sementara, memasukkan tamu, mengukur waktu balasan dan memeriksa balasan uji bidik, mencoba satu tembakan, memutus satu klien dan memeriksa pemulihan skor. Jika berhasil, kedua klien mencatat 10 poin dengan sisa 80 HP untuk admin. Uji tidak membutuhkan kamera atau GPS.
- **Saat bermain online** admin menunggu balasan dua arah sebelum menampilkan kode. Tamu meminta konfirmasi dari admin sebelum masuk. Beri waktu untuk membuat koneksi pertama. Uji online memperingatkan jika waktu bolak-balik di atas 700 ms. Untuk permainan cepat, coba jaringan lain atau satu hotspot pribadi bila respons lambat.

## Main cepat

1. Pasang **[Pijar-Arena-13.2.apk](https://github.com/3rizqmlna/Pijar-Arena/releases/download/v13.2/Pijar-Arena-13.2.apk)** di setiap HP. Buka **Coba kamera**, izinkan kamera belakang dan coba bidik tubuh teman yang setuju bermain.
2. Untuk bermain di lapangan, pilih **Wi-Fi lokal** di semua HP dan gunakan satu hotspot pribadi. Admin membuat ruang lalu memilih **+ Undang** di kanan atas lobi. Teman menekan **Pindai QR teman** dan memindai layar admin. Untuk masuk manual gunakan IP dan PIN 4 digit.
3. Jika memilih internet, pilih **Online → Server → Otomatis** di tiap HP. Gunakan **Uji online** pada jaringan yang ingin dipakai. Setelah berhasil, admin mengetuk **Buat ruang online → + Undang**. Teman memilih **Gabung dengan QR** atau mengetik kode 16 karakter. Jangan memakai kode lama. Bila koneksi gagal, coba pilihan server lain atau jalur lokal.
4. Admin membuka **Mode & aturan**. Pilih **Tim**, **Solo**, **Spesial**, **Lapangan** atau **Baru**, lalu nama mode. Ketuk **Cara main** untuk membaca aturan. Sesuaikan tab lain bila perlu, lalu tekan **Terapkan**. Perubahan pengaturan membatalkan status siap. Semua pemain bisa mengetuk **Cara main** di lobi.
5. Pilih **Senjata**, **Skill & item** dan **Class & alat**. Ketuk nama untuk membaca, lalu **Pakai** untuk memilih. Selesai membaca, ketuk **Selesai**. Untuk grup Siang, buka **Kalibrasi → Aktifkan GPS**, pilih **Presisi** dan izinkan lokasi selama aplikasi digunakan. Kembali ke ruang dan tekan **Saya siap**. Tombol **Aktifkan GPS & siap** dapat langsung menandai siap saat posisi diterima admin. Jika pemain ketiga masuk setelah duel, semua perlu mengaktifkan GPS atau memilih Senter.
6. Ketika semua siap, admin memilih **Mulai ronde**. Jaga aplikasi tetap di depan. Saat admin keluar lewat menu Online, pemain lain dapat beralih ke lobi baru. Setelah ronde selesai, admin bisa memilih **Main lagi**.

## Fitur yang sudah ada sejak 12.0

### Lobi dan panduan

- **Admin** mengundang teman, memilih mode, mengatur ronde dan memulai pertandingan. Tombol **Cara main** di tab Mode menjelaskan pilihan sementara. Tab lainnya mempunyai tombol **Panduan** untuk pengaturan yang sedang dibuka.
- **Semua pemain** dapat memeriksa cara menang dan persyaratan kamera di **Cara main** pada lobi. Angka ms di samping pemain adalah waktu tunggu bolak-balik. Centang menunjukkan siapa yang siap.
- **Persiapanmu** menyediakan pintasan ke senjata, skill, item, class, alat dan kalibrasi. Mengetuk skill hanya membuka pratinjau. Tanda centang tetap pada perlengkapan aktif sampai **Pakai** ditekan. Pilihan tersimpan di HP. Ketuk gembok untuk membaca persyaratan.
- Setelah siap, perlengkapan bisa dilihat tanpa diubah. Ketuk **Batalkan siap** di lobi untuk mengganti pilihan. Jika admin mengubah aturan, tinjau kembali peralatan lalu tekan siap lagi.
- Untuk percobaan berdua, coba **Solo → Free for All** dengan waktu 3 menit dan 3 nyawa. Untuk grup yang baru bermain, coba **Tim → Team Deathmatch**. Aktifkan **Skill pemain** di **Ronde** saat ingin mencobanya.

### Kunci tanpa senter

**Siang** adalah pilihan awal. Admin juga bisa mengetuk **Mode & aturan → Ronde → Pengenalan** hingga muncul **Siang + GPS** untuk mencocokkan arah dalam duel. Pada mode Lapangan, pencocokan posisi sudah aktif dan pilihan itu diganti dengan radius. Dua pemain yang bermain di dalam ruangan bisa memakai duel kamera standar di luar kategori Lapangan.

1. Aktifkan GPS presisi ketika diminta di tiap HP, buka Kalibrasi, lalu berdiri menyebar di area aman. Untuk uji awal coba jarak 12–18 meter dari admin. Ini rentang percobaan dan hasil bisa berbeda di setiap HP.
2. Admin memilih **Uji 30 dtk**. Tamu mengarahkan kamera ke admin. Admin mengikuti nomor di layar. Tahan satu tubuh di tengah dan tunggu lima pembacaan posisi yang konsisten. Jika posisi tidak jelas, kalibrasi tidak diterapkan. Ketuk Kembali ketika selesai.
3. Coba bidik teman secara bergantian dan cek label kawan atau lawan. Empat garis di bawah status menunjukkan kualitas kecocokan, bukan probabilitas identitas. Bila salah, hentikan ronde, ambil jarak, periksa kompas dan ulangi kalibrasi.

Aplikasi mengoreksi selisih kompas hingga 8° bila lima sampel sejalan. Pergerakan menyamping dilacak antargambar. Posisi hanya diproyeksikan hingga 0,8 detik setelah dua perubahan yang searah. Lompatan lokasi, dua kandidat yang segaris, tubuh bertumpuk dan pembacaan yang terlambat menahan bidikan. Kamera mendeteksi tubuh. Tidak ada pengenalan wajah dan aplikasi tidak bisa memastikan orang yang terlihat adalah pemilik HP. Jangan bermain di area ramai.

### Online

Jalur Otomatis menguji beberapa koneksi terenkripsi ke empat layanan publik. Aplikasi menunggu pesan balasan sebelum menampilkan ruang. Pencarian admin bisa diulang bila pesan awal terlambat. Ketuk kode di **+ Undang** untuk menyalin undangan. Tetap gunakan kode acak 16 karakter. QR memudahkan pemain masuk tanpa mengetik.

**Uji online** menjalankan dua klien di satu HP. Uji juga dengan teman pada jaringan yang akan digunakan. Di lobi lihat waktu respons tiap pemain. Admin menunggu respons semua HP sebelum mulai. Untuk menguji dua operator, admin dan tamu bisa menggunakan data seluler masing-masing dengan Wi-Fi mati. Coba satu tembakan, cocokkan HP dan skor serta pantau apakah indikator sambung ulang hilang.

Jika admin memilih Keluar saat tetap terhubung, pemain aktif dengan nomor terkecil akan mencoba membuat lobi pengganti dengan undangan baru. Mode, waktu, pengaturan dan batas senjata ikut dipindahkan. Ronde aktif berakhir dan susunan tim diatur ulang. Fitur ini tidak berjalan jika aplikasi admin dipaksa berhenti atau jaringan tiba-tiba hilang.

Jika muncul **Ruang tidak ditemukan**, pastikan admin masih di lobi. Coba **Server → Pijar HTTPS** dan buat QR baru. Halaman uji web memeriksa kirim-terima saja. Uji online di APK juga menguji logika ruang dan pemulihan skor. Untuk server mandiri opsional lihat server/PANDUAN.md atau server/https/README.md.

### Delapan mode dengan tujuan GPS

Di tab **Ronde** pilih radius 20–45 m. Pusatnya adalah posisi admin saat mulai. Pastikan seluruh lingkaran aman sebelum bermain. Permainan memakai posisi GPS dengan estimasi galat maksimal 6,5 m. Di peta, U menandai utara, panah putih adalah posisimu dan lingkaran putih mengelilingi tujuan. B dan M menunjukkan markas Biru dan Merah. Simbol + menunjukkan suplai. Seret **Peta arena** di **Susun tombol → Tanding** untuk memindahkannya. Ukuran dan opasitas bisa disesuaikan.

| Mode | Pemain | Tujuan |
|---|---|---|
| Capture the Flag | 2–6 | Datangi markas lawan dan bawa bendera ke markas sendiri. KO menghapus bendera yang dibawa. |
| Domination | 2–6 | Setiap titik A, B, C mencetak satu poin tiap detik bila hanya satu tim berada di situ. |
| VIP Escort | 4–6 | Setiap tim perlu minimal dua orang. VIP singgah di markas sendiri lalu mendatangi markas lawan dengan satu pengawal dalam 8 m. |
| Scavenger | 2–6 | Semua bersaing mengambil paket emas. Setelah diambil, lokasi paket berubah. |
| Extraction | 2–6 | Ambil koper di tengah lalu bawa ke markasmu. Jika pembawa gugur, koper kembali ke tengah. |
| Supply Run | 2–6 | Ambil paket dan bawa ke markas tim. Saat gugur, ambil paket baru. |
| Moving Hill | 2–6 | Titik berpindah setiap 20 detik. Satu tim yang menguasainya mendapat satu poin per detik. |
| Spy Hunt | 3–6 | Satu agen mengambil data di tengah dan pergi ke utara. Penjaga harus mencegahnya sampai batas waktu. |

Untuk mengambil objek, tetap di sekitar tujuan hingga dua pembacaan GPS berjarak setidaknya 1,1 detik. Patokan jarak sekitar 5,4 m. Mode Lapangan memakai nyawa tanpa batas dan skor tujuan. Jika sama, hasil seri. Setelah KO, tunggu hingga layar hitam hilang. Kembali ke markas atau tunggu hingga batas perlindungan tambahan 16 detik berakhir. Untuk Scavenger, kembali ke tengah. Untuk Spy Hunt, kembali ke utara. Suplai acak muncul pertama kali setelah 18 detik, lalu setiap 24 detik. Zona mulai menyusut pada paruh kedua ronde. Berada di luar terlalu lama mengurangi HP secara bertahap sampai minimal satu.

### Skill kategori Lapangan

Kelima skill ini hanya berlaku di kategori Lapangan dengan skill pemain diaktifkan admin. Jeda dasar bisa diubah admin. Guardian Angel tetap tersedia di kategori Bantuan untuk mode yang mendukungnya.

| Skill | Efek | Jeda |
|---|---|---|
| Air Strike | Bidik satu lawan. Delapan detik kemudian, lawan yang masih berada dalam 8 m dari titik awal menerima 38 daya dasar. | 38 dtk |
| EMP Dome | Blokir skill lawan dalam radius 10 m selama maksimal 5 detik. | 30 dtk |
| Hologram | Tinggalkan titik palsu di peta lawan selama 7 detik. | 22 dtk |
| Hunter Sense | Tampilkan lawan yang tidak tersembunyi di peta selama 5 detik. | 34 dtk |
| Revenge | Di mode dua tim, aktifkan dalam 10 detik setelah rekan gugur. Daya tembakan naik 25% selama 6 detik. | 24 dtk |

### Karier dan tampilan

Ketuk **Karier** di kiri atas layar utama. Lihat statistik di HP ini, sepuluh hasil terakhir, level dan peringkat. Setiap 120 XP menaikkan level. Di **Skin senjata**, pilih Baja klasik atau Biru laut. Tembaga terbuka di level 3 dan Salju di level 5. Warna berlaku untuk model 3D saat bermain dan tidak mengubah daya. Menghapus data aplikasi menghapus riwayat.

Sepuluh model memiliki animasi tangan dan pengisian ulang. Selongsong muncul pada senjata tertentu. Bunyi pemain lain disesuaikan dengan jarak dan arah relatif saat data lokasi tersedia. Tembakan beruntun dalam jeda maksimal 6,5 detik menampilkan penghargaan sampai Pentakill.

## Mengatur permainan

| Menu admin | Pilihan |
|---|---|
| Mode | 5 mode Tim, 6 Solo, 6 Spesial dan 6 Lapangan. Kategori membuka pratinjau. Ketuk nama lalu Terapkan untuk mengubah lobi. |
| Ronde | 30 detik sampai 10 menit, nyawa sesuai mode, skill, misi langkah, pengenalan Siang atau Senter, satu ronde atau seri best of 3 atau 5. Waktu bangkit 2,2 / 4 / 6 detik dan jeda skill 75 / 100 / 125 persen. |
| Tim | Aktifkan class. Di TDM, VIP, Hill, Estafet dan enam mode tim GPS, ketuk nomor pemain untuk pindah kubu atau acak tim. Class unik mencegah dua kawan memilih class yang sama. Friendly fire mengurangi setengah damage tembakan, minimal tersisa 1 HP. Bom dan alat ofensif tetap memerlukan lawan. Hill juga punya pilihan zona. |
| Event | Aktifkan event dan tentukan pilihannya. Satu event acak dapat muncul tiap 45–60 detik. Pilih ronde minimal dua menit untuk mencobanya. |
| Senjata | Warna biru muda berarti diizinkan. Sisakan satu senjata. Gun Game selalu memakai semua senjata. Admin bisa menetapkan 1–3 bom di mode biasa. |

**Jeda bersama** bisa dipicu pemain mana pun dengan tombol dua garis. Hentikan aktivitas dan perhatikan keadaan sekitar. Waktu permainan dan efek berhenti. Hanya admin dapat melanjutkan atau mengakhiri ronde dan mengembalikan semua orang ke lobi. Selama jeda tetap jaga aplikasi aktif. Jika admin keluar, ronde berhenti. Untuk Online, lihat aturan pengalihan lobi di atas.

**Turnamen** dihitung berdasarkan kemenangan pemain atau kubu. Best of 3 dimenangi pihak pertama yang meraih 2 kemenangan, Best of 5 memerlukan 3 kemenangan. Di mode peran, kemenangan dicatat untuk kubu walau orang yang menjalankan peran berganti. Ronde seri tidak menambah kemenangan. Tekan Main lagi dan pertahankan aturan untuk melanjutkan seri. Mengganti aturan mengulang perhitungan.

## Mode dan skor

| Mode | HP dan nyawa | Penentu kemenangan saat waktu habis |
|---|---|---|
| Klasik | Tim Biru dan Merah masing-masing berbagi 100 HP dan persediaan nyawa. | Poin tim terbanyak. |
| Team Deathmatch | Setiap pemain punya 100 HP dan nyawa sendiri. | KO tim terbanyak. Jika sama, poin tim terbanyak. |
| Free for All | Setiap pemain punya 100 HP dan nyawa sendiri. Semua pemain lain adalah lawan. | Di antara pemain yang bertahan, KO individu terbanyak. Jika sama, poin terbanyak. |
| Zombie Infection | Satu pemain menjadi zombie. Manusia yang gugur terinfeksi. Zombie bangkit kembali. | Zombie menang bila semua terinfeksi. Satu manusia bertahan sampai waktu habis cukup untuk memenangkan kubu manusia. |
| Protect the VIP | Satu VIP per tim. Semua pemain punya satu nyawa. | Jatuhkan VIP lawan untuk menang. Saat waktu habis, sisa HP VIP lalu poin tim menentukan pemenang. |
| Battle Royale | Semua lawan, satu nyawa, hanya bom dan medis. | Pemain terakhir menang. Saat waktu habis, bandingkan KO lalu poin pemain yang bertahan. |
| Gun Game | Semua mulai dari pistol. Tiap KO mengganti senjata otomatis. Nyawa tanpa batas. | Menang dengan 10 KO. Saat waktu habis, bandingkan KO lalu poin. |
| Bounty Hunter | Pemain dengan poin tertinggi menjadi buronan. Mengalahkannya memberi tambahan 50 poin. | Poin tertinggi di antara yang masih bertahan. |
| Hide & Hunt | Satu pemburu mendapat nyawa tanpa batas. Pelari punya satu nyawa. Selama 10 detik awal, kamera pemburu tertutup dan semua serangan terkunci. | Pemburu menang jika semua pelari gugur. Jika ada yang bertahan, para pelari menang. |

Jika masih imbang, ronde berakhir seri kecuali Sudden Death aktif dan syaratnya terpenuhi. Di Klasik, P1, P3 dan P5 masuk Biru. P2, P4 dan P6 masuk Merah. Pembagian ini juga menjadi bawaan untuk mode tim lain. Admin bisa mengubahnya kecuali di Klasik. Peran zombie awal di Infection, pemburu dan VIP bergilir setiap ronde. Di mode peran, perhatikan kubu yang ditampilkan di layar.

### Delapan mode dari versi 11

| Mode | Pemain | Cara menang |
|---|---|---|
| Hot Potato | 2–6 | Pemegang bom memindahkannya dengan menembak pemain lain. Waktu 14 detik tidak diulang saat dioper. Setelah menerima bom, tunggu 1,1 detik untuk mengoper. Saat bom meledak, pemegang kehilangan satu nyawa. Opsi tanpa batas menjadi dua nyawa. Bertahan terakhir atau unggul dalam nyawa lalu poin. |
| King of the Hill | 2–6 | Sepakati zona fisik yang aman sesuai tab Tim. Saat di zona, ketuk Kuasai setiap 5 detik. Satu tim yang sendirian menguasai zona mendapat satu poin per detik. Ketika kedua tim berada di sana, skor berhenti. Lokasi berdasarkan kejujuran pemain. |
| Estafet Pijar | 4–6 | Minimal dua pemain per kubu. Pembawa melangkah delapan kali, membidik kawan dan menekan Oper. Setiap operan sah memberi satu poin. Jika pembawa gugur, rekan mengambil alih. Penghitungan langkah untuk estafet tetap aktif saat misi langkah mati. |
| Traitor | 3–6 | Satu penyusup harus menjatuhkan seluruh warga sebelum waktu habis. Warga menang jika penyusup gugur atau ada warga yang bertahan. Tembakan ke sesama warga mengurangi 25 HP penembak dan menyisakan minimal satu HP. Peran dibuka saat ronde selesai. |
| Juggernaut | 3–6 | Seorang pemain acak mendapat 350 HP dan harus bertahan sampai waktu habis atau menjatuhkan seluruh skuad. Tim lain menang jika berhasil menjatuhkannya. |
| Assassin | 2–6 | Tiap pemain mendapat satu sasaran rahasia. Hanya sasaran tersebut yang bisa ditembak. Kontrak berganti setelah KO. Pemenang ditentukan dari KO lalu poin. |
| Death Confirmed | 2–6 | Hanya pemain yang membuat KO dapat mengonfirmasi. Dalam 9,5 detik, arahkan kamera 1× ke satu tubuh yang mengisi minimal 42% tinggi gambar lalu ketuk Konfirmasi. Satu konfirmasi memberi 50 poin. Pemain bangkit setelah 10 detik. Jumlah konfirmasi diutamakan, lalu poin. Jaga jarak dan jangan menyentuh pemain. |
| Survival Horror | 2–6 | Bertahan sebagai manusia sampai waktu habis. Zombie awal dipilih acak. Manusia yang kalah menjadi zombie. Damage zombie bertambah 3 setiap 30 detik hingga tambahan 18. |

Hot Potato, Traitor dan Assassin menonaktifkan skill, item dan bonus misi. Hanya Blackout yang bisa muncul di tiga mode ini. Battle Royale membatasi item ke satu bom dan medis. Mode peran rahasia mengandalkan permainan jujur bersama teman.

### Class dan alat taktis

Di **Class & alat**, pilih satu class jika diaktifkan admin. Assault mempercepat reload dengan memangkas 15% durasi. Medic menolong dalam 3 detik. Scout mengisi 8 SP per langkah. Defender mendapat 15 HP ekstra kecuali pada HP bersama dan raksasa. Sniper mengurangi goyangan scope. Engineer mendapat satu penggunaan alat ekstra jika mode mengizinkan.

Alat dipilih terpisah dari bom dan skill. Umumnya tersedia sekali setiap ronde. Pilihan yang tidak berlaku di mode aktif diredupkan.

| Alat | Cara pakai |
|---|---|
| Flashbang | Bidik satu lawan. Pandangan target gelap 1,2 detik, disertai denging singkat. |
| Gas | Bidik lawan. Mengurangi 5 HP per detik sampai lima kali. Empat langkah di tempat menghentikannya. |
| Ranjau | Pasang pada lawan yang dibidik. Tiga langkah dalam enam detik memicu 26 damage. Diam hingga peringatan hilang. |
| Adrenalin | Memulihkan hingga 45 stamina. Tersedia jika stamina bisa dipakai. |
| Pelat | Serap hingga 25 damage. |
| Defib | Bidik rekan yang bisa ditolong di TDM dengan nyawa terbatas atau VIP, ketuk alat dan pertahankan bidikan. Waktu bantuan menjadi 1,5 detik. |
| Jammer | Sembunyikan informasi pertandingan di HP sasaran selama enam detik. |

### Event acak

- **Damage 2×** menggandakan damage dasar selama 10 detik.
- **Pistol saja** mengganti senjata selama 10 detik dan mengembalikannya sesudahnya. Berlaku jika pistol diizinkan dan mode bukan Gun Game.
- **Peluru bebas** menghapus pemakaian peluru selama 8 detik.
- **Blackout** menyembunyikan skor dan informasi lawan selama 10 detik. Kamera tetap terlihat.
- **Hujan suplai** memberi hadiah bagi pemain yang menyelesaikan enam langkah dalam 12 detik. Masing-masing dapat satu kali.
- **Sudden Death** hanya muncul saat skor akhir seri dengan setidaknya dua pemain masih aktif. Tambahan waktu 30 detik dan satu nyawa.
- **Tanpa skill** menonaktifkan penggunaan skill baru selama 15 detik.

### Gerakan di lapangan

Aktifkan Misi langkah untuk mencoba **Sprint Boost**. Setiap 12 langkah memberi reload cepat selama 6 detik. Ketika HP turun ke 25 atau kurang, empat langkah dapat mengaktifkan pertahanan selama 3,6 detik, sekali per ronde. Gunakan langkah di tempat. Saat layar tertutup, berhenti berpindah.

Akselerometer memperkirakan gerak turun lalu stabil untuk bonus kestabilan sekitar dua detik. Pegang HP dengan santai dan stabil untuk mengurangi goyangan sniper. Tidak perlu menahan napas, berlari atau melakukan gerakan ekstrem. Sensor tidak mengukur postur atau pernapasan secara langsung. Saat bidikan banyak bergetar, tembakan sniper dapat meleset. Sensor juga bisa salah menghitung gerakan tangan. Kalibrasikan HP sebelum mulai. Jika sensor tidak tersedia, hindari Estafet dan Second Chance.

### Revive

Di Team Deathmatch dengan batas nyawa dan Protect the VIP, rekan yang kehabisan nyawa bisa ditolong sekali per ronde jika masih ada rekan hidup. VIP tidak dapat dibangkitkan. Sebaiknya bermain 2 lawan 2 atau 3 lawan 3.

1. Pemain yang gugur tetap diam dengan HP aktif. Pada mode Siang, HP tetap membagikan posisi selama ronde agar bisa ditemukan. Pada mode Senter, sinyal lampu tetap bergilir selama kesempatan revive.
2. Penolong mengunci tubuh rekan dengan kamera selama 5 detik tanpa menembak atau memakai item. Tunggu hingga lingkaran selesai. Mengalihkan bidikan, kehilangan sinyal terlalu lama atau terkena gangguan dapat mengulang progres.
3. Rekan yang ditolong kembali dengan 45 HP dan perlindungan sesuai waktu bangkit. Jika seluruh tim sudah gugur atau VIP jatuh, hasil ronde berlaku langsung.

## Kalibrasi sebelum mulai

Setelah semua teman masuk, buka **Kalibrasi** pada setiap HP. Periksa indikator tubuh, posisi atau cahaya, identitas serta waktu respons ke admin. Angka di HP admin bisa mendekati nol. Persentase hanya menunjukkan skor deteksi tubuh. Untuk grup Siang, tunggu semua HP mendapat posisi lalu bidik satu pemain dan cocokkan nomornya. Di tim tetap, periksa label kawan atau lawan. Jika memakai Senter, pilih Uji senter di setiap HP dan tunggu satu siklus penuh. Batalkan uji lampu jika mengganggu.

## Main di lapangan

Gunakan lapangan pribadi yang rata dan bebas kendaraan, benda tajam, lalu lintas orang, atau rintangan. Sepakati batas permainan. Jalan santai atau melangkah di tempat. Berhenti saat membidik atau ketika layar tertutup. Hindari berlari sambil melihat HP. Jaga jarak dan jangan mengarahkan senter ke mata. Batasi suara tembakan dengan volume media Android, gunakan earphone dengan volume rendah atau pilih ikon suara untuk mematikan efek agar tidak mengagetkan orang sekitar.

Untuk uji awal Siang, coba jarak sekitar 12–18 meter dengan sudut antarpemain yang jelas. Ini titik awal percobaan, bukan jaminan jangkauan. Hindari membidik ke arah matahari. Jauhkan HP dari magnet dan logam besar. Untuk Senter, cari tempat teduh yang cukup terang. Pemain tetap harus bertemu langsung meski memakai internet.

### Misi langkah

Admin mengaktifkan **Mode & aturan → Ronde → Misi langkah → Terapkan** sebelum pemain menekan **Saya siap**. Opsi ini terpisah dari sakelar skill. Misi juga ada di **Coba kamera**. Setiap pemain memperoleh satu kesempatan per periode 20 detik. Angka yang tampil di panel misi menunjukkan langkah terdeteksi, target dan sisa waktu. Tiga misi berikut berulang mulai dari awal.

| Target | Bonus jika selesai |
|---|---|
| 6 langkah | Pulihkan hingga 12 HP |
| 8 langkah | Benteng mengurangi kerusakan sekitar separuh selama 4 detik |
| 10 langkah | Kembalikan satu item yang terpakai |

Jika HP atau perlengkapan sudah penuh saat bonus terkait diterima, kamu mendapat Benteng 4 detik. HP dan perlindungan mengikuti slot HP tim di Klasik atau per pemain di mode lain. Perlengkapan dipulihkan untuk pemain yang menyelesaikan misi. Sisa langkah tidak dibawa ke periode berikutnya. Jika waktu ronde habis lebih dulu, periode terakhir ikut selesai.

- Saat terkena asap, empat langkah di tempat mempercepat hilangnya asap. Langkah juga menambah progres misi. Jika tidak dilakukan, asap akan hilang sendiri seperti biasa.
- Saat ada rudal, panel hindar mendapat prioritas. Kamu tetap bisa memakai 14 langkah atau enam ketukan. Selama Gelap atau saat gugur, berhenti bergerak.
- Akselerometer memperkirakan langkah dari perubahan percepatan. Gerakan tangan dapat ikut terhitung. Langkah tidak mengukur jarak atau lokasi. Progres berhenti jika permainan di latar belakang, koneksi putus, menu pengaturan dibuka, atau layar terkena Gelap.
- Jika sensor tidak tersedia, kontrol biasa dan ketukan untuk menghindari rudal tetap tersedia. Untuk ronde seimbang, admin bisa menonaktifkan misi.
- HP mengirim total langkah untuk statistik, permintaan elak, permintaan bonus dan nomor periode atau permintaan keluar dari asap. Sampel akselerometer tetap di perangkat. Server memeriksa waktu dan mencegah bonus berulang. Server tidak memverifikasi gerakan fisik secara mandiri.

### Stamina dan gerakan

Saat **Misi langkah** aktif di pertandingan, pemain mulai dengan 100 stamina (SP). Aktivasi biasa memakai 30 SP, Black Market memakai 40 SP. Setiap langkah menambah 5 SP hingga batas 100, atau 8 SP untuk Scout. Last Stand bersifat pasif. Tembakan tetap bisa dilakukan saat stamina rendah. Pasokan dari misi 10 langkah dipilih acak dari item terpakai yang diizinkan mode.

- Setelah diam 15 detik ada peringatan. Setelah 20 detik, Benteng dan Reflect kehilangan efek sampai ada langkah. Tidak ada pengurangan HP otomatis.
- Gerakan pendek ke samping yang terbaca akselerometer membuatmu lolos dari tembakan selama 0,65 detik. Jeda elak berikutnya 12 detik. Ini berbeda dari tantangan rudal. Pastikan area di samping kosong dan hindari gerakan mendadak.
- Di Klasik pertahanan memakai HP bersama. Pilih TDM jika ingin status perlindungan terpisah per orang.

## Bidikan otomatis

**Duel tanpa senter** memerlukan satu bentuk tubuh yang stabil pada minimal tiga hasil deteksi. Jika kamera mendeteksi beberapa orang bersamaan, tembakan tertahan. Jika hanya orang lain yang terlihat, game tetap bisa menganggapnya sebagai lawan. Pakai area khusus dua pemain.

**Siang dengan 3–6 pemain dan Siang + GPS dengan 2–6 pemain** menggabungkan beberapa hasil deteksi tubuh, arah kamera belakang, perkiraan jarak dari ukuran tubuh, serta posisi HP yang dikirim ke ruang. Pengenalan dilakukan sebelum memeriksa kubu, sehingga rekan satu tim tetap ikut dipertimbangkan. Jika tidak ada kandidat tunggal yang jelas, kunci dilepas. Di 1×, ketika deteksi awal kosong dan tersedia cukup waktu, kamera juga memeriksa bagian tengah gambar pada skala 2× tanpa mengubah tampilan. Pengecekan tambahan mati di mode hemat.

- **Tunggu GPS P…** berarti posisi pemain tersebut belum diterima atau sudah lebih dari 3,4 detik. Periksa jaringan dan lokasi presisi pada HP itu. Semua posisi diperlukan agar teman yang belum terbaca tidak diabaikan.
- **Periksa kompas** berarti arah belum stabil atau sensor belum terbaca. Pegang HP tegak dengan kamera menghadap depan. Hindari casing bermagnet.
- **GPS ±… m** menunjukkan perkiraan galat Android. Aplikasi menolak sampel dengan galat di atas 8,5 m. Angka yang lebih kecil tetap bisa meleset.
- **Beri jarak** atau **Dua pemain segaris** berarti beberapa posisi sulit dibedakan. Turunkan HP dan berpisah dahulu. Jangan mengandalkan pengenalan di kerumunan atau ruangan tertutup.

**Senter untuk 2–6 pemain di luar kategori Lapangan** tersedia sebagai pilihan. Semua HP harus mendukung kamera bersamaan dengan lampu belakang dan semua pemain harus menyetujui penggunaan kedipan. Hindari pilihan ini jika ada yang sensitif terhadap kedipan. Langkah berikut berlaku khusus untuk Senter.

1. Pegang HP di depan dada, dengan lensa dan senter belakang menghadap pemain lain. Jangan tutup senter dengan jari. Pilih ruang yang cukup terang, tanpa cermin atau pantulan kuat di belakang pemain.
2. Bidik satu orang dari depan. Kamera perlu melihat tubuh dan sinyal HP orang tersebut. Setiap giliran 0,8 detik dengan nyala sekitar 0,33 detik. Satu putaran memakan waktu 2,4 detik untuk 3 pemain atau 4,8 detik untuk 6 pemain. Jika sinyal terlewat, tunggu giliran berikutnya. Titik di bawah status menandai giliran.
3. Saat **Kawan** muncul dengan warna biru, tahan tembakan. Jika Friendly fire aktif, rekan juga bisa terluka. Saat **Lawan** muncul dengan warna merah dan ada tulisan **Terkunci**, tekan Tembak. Satu identitas dipertahankan hingga sekitar satu putaran selama posisi, ukuran tubuh dan sinyal tetap konsisten. Tekan ulang setelah mengubah sasaran.
4. Jika muncul **Menyinkronkan**, tunggu HP menyamakan waktu dengan admin. Jika terus muncul, coba Wi-Fi lokal. Jika muncul **Cahaya tidak jelas**, usahakan hanya satu tubuh terlihat di pusat bidikan dan hindari jendela, lampu lain atau pantulan.
5. Deteksi dari samping, dari belakang, atau saat HP tertutup bisa gagal. Pada 3–6 pemain game tetap memerlukan sinyal meski pemain lain keluar di tengah ronde. Senter dihentikan ketika aplikasi kehilangan tampilan aktif, saat pemain gugur di luar jendela revive atau konfirmasi atau ketika ronde berakhir.

**Durasi dan nyawa.** Admin dapat memilih 30 detik hingga 10 menit dalam langkah 30 detik. Di Klasik, Team Deathmatch, Free for All dan Bounty Hunter, pilihan nyawa adalah 1–15 atau **Tanpa batas**. Nyawa menghitung kesempatan bermain termasuk nyawa pertama. Setiap kali HP habis, lawan mendapat satu KO. Layar berubah hitam dengan tengkorak, nomor lawan yang mengalahkanmu dan jumlah poinmu. Jika masih ada nyawa, kamu bangkit dengan HP penuh setelah jeda yang ditetapkan mode atau admin. Selama jeda kamu tidak bisa menyerang atau diserang. Di Klasik semua anggota tim gugur bersama. Jika nyawa habis, tengkorak tetap terlihat sampai hasil ronde keluar. Saat gugur atau terkena Gelap, berhenti bergerak sampai kamu bisa melihat area bermain lagi. Jika satu sisi tersisa, sisi itu langsung menang. Jika semua lawan keluar karena putus koneksi, ruang kembali ke lobi. Ruang baru dimulai dengan mode Klasik, 1 menit, nyawa tanpa batas, dan skill OFF.

## Tampilan dan kontrol

Di ikon matahari pilih **Luar ruangan / Grafis & suara** untuk menyesuaikan kontras otomatis, tiga tingkat efek, target tampilan 30, 45 atau 60 FPS, hemat baterai, suara komentator dan kalibrasi gerak 3,5 detik. Dalam mode hemat, target tampilan sekitar 24 FPS. Kecepatan riil tergantung HP. Kontras otomatis mempertegas kontrol saat kamera membaca cahaya tinggi dan memperketat pemeriksaan titik senter. Tetap cari tempat teduh jika silau.

Ketuk panel amunisi saat tidak menggunakan scope atau mengisi ulang untuk menginspeksi senjata 3D. Tembakan menghentikan inspeksi. Busur merah menandai arah serangan hanya bila kamera sedang mengunci penyerang di depan. Tidak ada pelacakan orang di belakang HP.

Ketuk ikon matahari lalu **Preset** untuk menyimpan, memuat atau menimpa tiga slot lokal. **Bagikan tata letak** membuka pemilih aplikasi Android. Penerima mengetuk **Tempel kode dari teman**, menempel seluruh kode PA12 atau kode lama PA11 dan PA10 dan memilih **Pakai**. Simpan pengaturanmu dulu jika ingin kembali ke tata letak sebelumnya. Kode memuat kedua orientasi, posisi, ukuran, transparansi, kecerahan, bidikan, tangan, label dan tampilan senjata. Kode ruang dan pengaturan suara tetap terpisah.

Panel kaca selalu aktif. Ketuk ikon matahari di sebelah **Coba kamera** pada menu utama, saat latihan atau saat bertanding untuk mengatur **Kepekatan** ke 0%, 10%, 20%, 35%, 50% atau 65%. Awalnya 10%. **Kecerahan** mengatur elemen layar permainan dari 60% hingga 100%. Tampilan kamera dan kecerahan Android tidak berubah.

- **Susun tombol** membuka editor untuk 23 elemen permainan termasuk peta. Ketuk nama tampilan di bagian atas panel untuk berpindah antara **Tanding**, **Latihan**, dan **Rudal**. Posisi tombol yang sama berlaku di ketiga tampilan.
- Seret tombol ke posisi pilihanmu. Area sentuh ikut berpindah. Ketuk kontrol atau panah di samping namanya untuk memilih. Ketuk **−** di baris judul untuk melipat panel jika menghalangi. Ketuk **Edit tombol** agar panel muncul kembali.
- Atur **Ukuran** dari 60% hingga 170% dan **Opasitas** dari 10% hingga 100% untuk setiap elemen. Opasitas rendah membuat tombol makin transparan. Bagian kaca mengikuti kepekatan panel umum. Area sentuh memiliki batas minimum.
- Bingkai merah menandai elemen yang banyak bertumpuk. Boleh tetap menyimpan susunan itu. Pisahkan tombol yang sulit dijangkau, atau pilih lewat panah lalu tekan **Reset ini**. **Reset layar** mengatur ulang semua elemen di orientasi aktif. Posisi, ukuran dan opasitas potret disimpan terpisah dari lanskap. Putar HP untuk mengatur orientasi lain.
- Tombol tembak, isi ulang, scope, skill, bom, asap, tameng, medis, suara, tampilan, keluar, dua tombol hindar, amunisi, misi, status bidikan, ganti senjata, paket, uji rudal, jeda, alat taktis dan tombol tujuan dapat diatur. Skor, jam, bilah HP dan pusat bidikan tetap di tempatnya.
- **Ukuran tombol** pada menu umum mengubah ukuran dasar tombol tembak dan isi ulang dari 80% hingga 110%. Setelan per elemen diterapkan di atas nilai dasar ini.
- **Tembak di kiri** menukar sisi bawaan. Tombol yang sudah digeser tetap di posisi khususnya sampai kamu memilih reset di editor.
- **Label tombol** menyembunyikan teks tambahan pada kontrol. Nama skill atau sisa waktu jeda tetap terlihat.
- **Model senjata** bisa dimatikan untuk memperluas pandangan. Amunisi, isi ulang, dan pembesaran sniper tetap bekerja.
- **Bidikan** menyediakan lingkaran, tanda tambah, titik, dan empat sudut. Garis bidik khusus scope tetap sama.
- **Reset** di menu umum mengembalikan tampilan umum. Untuk mengatur ulang posisi khusus, gunakan **Reset layar** di editor.

Perubahan disimpan di HP masing-masing. Ketuk **Selesai** untuk kembali bermain. Waktu ronde tetap berjalan selama panel terbuka. Gunakan **Coba kamera** untuk mengatur tampilan sebelum bertanding.

## Skill dan perlengkapan

Sakelar **Skill pemain** tersedia lewat **Mode & aturan → Ronde** di HP admin. Saat OFF, tombol skill menghilang dari pertandingan dan semua item biasa tetap bisa digunakan. Saat ON, ketuk tombol skill di sisi tombol tembak untuk menggunakan skill yang dipilih di **Skill & item**. Waktu tunggu Kilat, Benteng, Jernih dan Pulih adalah 18 detik. Rudal memerlukan 24 detik. Buka **Skill & item → Skill**. Pilih kategori Serang, Bertahan, Bantuan, Taktik atau Lapangan. Ketuk nama skill untuk membaca efek, sasaran, jeda dan cara pemakaian. Tekan **Pakai** untuk menyimpan. Tiap pemain membawa satu dari 32 skill. Waktu di bawah memakai pengaturan jeda 100%. Efek tim yang sama tidak dapat ditumpuk saat masih aktif. Di Free for All, Benteng dan Jernih hanya berlaku pada pemakainya.

| Skill | Efek |
|---|---|
| Kilat | Langsung mengisi amunisi pemain sampai penuh, termasuk saat animasi isi ulang berlangsung. |
| Benteng | Mengurangi kerusakan yang diterima tim sekitar 50% selama 3 detik. Angkanya dibulatkan ke kelipatan 2 HP. |
| Jernih | Membersihkan asap, gangguan EMP, Gelap dan Macet untuk tim. Kebal terhadap gangguan tersebut selama 4 detik. Kerusakan awal EMP masih berlaku. |
| Rudal | Bidik satu lawan. Setelah 14 detik, ia kehilangan 46 HP jika gagal menghindar dan tidak terlindungi. |
| Pulih | Memulihkan hingga 24 HP. Di Klasik, HP tim dipulihkan. Saat HP penuh, skill tetap tersedia. |
| Gelap | Menutup tampilan kamera dan mencegah tembakan semua lawan yang rentan selama 1,8 detik. Kontrol bertahan tetap terlihat. Jeda 30 detik. |
| Macet | Bidik satu lawan untuk mengunci tembakannya selama 3 detik. Ia masih bisa memakai alat dan isi ulang. Jeda 22 detik. |
| Pasok | Mengembalikan satu alat terpakai dengan urutan prioritas bom, asap, tameng lalu medis. Jeda 30 detik. |
| Redam | Membatalkan bom dan rudal yang sedang menuju tim. Di mode GPS, Redam juga membatalkan zona bom lawan yang mencakup posisimu. Di Free for All, hanya melindungi diri sendiri. Jeda 20 detik. |
| Ghost | Hilang dari kuncian baru hingga 3 detik atau sampai menyerang. Serangan tertunda yang sudah masuk tetap berlaku. Jeda 24 detik. |
| Reflect | Pantulkan 30% kerusakan selama 4 detik, kecuali dari Bom, EMP, dan Tembus. Pantulan menyisakan minimal 1 HP bagi penyerang. Jeda 24 detik. |
| EMP Wave | Blokir aktivasi skill lawan yang rentan selama 4 detik. Jeda 32 detik. |
| Last Stand | Sekali per ronde, bertahan dengan 1 HP saat seharusnya gugur. Otomatis. |
| Vampire | Selama 5 detik, pulihkan sekitar 25% kerusakan yang diberikan. Jeda 24 detik. |
| Sabotase | Paksa lawan yang terkunci mengisi ulang senjatanya. Jeda 21 detik. |
| Medics | Bidik rekan yang masih hidup untuk memulihkan hingga 32 HP. Perlu rekan setim. Jeda 17 detik. |
| Decoy | Kirim peringatan rudal palsu selama sekitar 3 detik. Tanpa ledakan. Jeda 16 detik. |
| Dead Silence | Meredam suara tembakan HP sendiri selama 6 detik. |
| Fake Death | Mengirim berita gugur palsu ke lawan. |
| Second Chance | Sekali per ronde, ambil enam langkah di tempat dalam 12 detik setelah nyawa terakhir habis untuk kembali dengan 25 HP. Tersedia dengan nyawa terbatas di TDM, FFA dan Bounty. |
| Overdrive | Naikkan laju tembakan 25% selama 4 detik. |
| Team Shield | Beri perlindungan kepada kubu sendiri selama 2 detik. |
| Panic Button | Hilangkan gangguan diri, termasuk asap, gas, ranjau dan EMP. |
| Black Market | Tukar 40 SP untuk pasokan acak. |
| Berserker | Tambahan 20% damage saat HP di bawah seperlima. Pasif. |
| Ammo Drain | Bidik lawan untuk mengurangi amunisi sekitar sepertiga kapasitas magazen. |
| Guardian Angel | Bidik satu rekan. Sekali per ronde cegah satu KO dalam 10 detik. Rekan tersebut bertahan dengan 1 HP. |

Gelap dan Macet tidak menembus Tameng aktif atau Jernih. Setelah menerima efek, sasaran tidak dapat terkena Gelap lagi selama 8 detik atau Macet lagi selama 9 detik, dihitung sejak awal efek masing-masing. Macet selalu menarget satu pemain meski HP dibagi bersama. Jika semua sasaran kebal, alat masih lengkap saat Pasok dicoba, atau tidak ada ancaman untuk Redam, jeda skill belum dimulai.

**Saat dikejar rudal**, jalan di tempat hingga indikator mencapai 14 langkah atau ketuk **Kiri** dan **Kanan** bergantian 6 kali mengikuti indikator. Tunggu hingga garis terisi sebelum menekan sisi berikutnya. Tameng yang masih aktif saat ledakan juga menahan rudal. Hanya pemain yang ditargetkan dapat menyelesaikan tantangan. Dalam Klasik kerusakannya mengurangi HP bersama. Rudal tidak dapat diluncurkan jika sisa waktu ronde 14 detik atau kurang, atau jika target yang sama masih dikejar rudal. Di Klasik batas itu berlaku per tim.

Penghitung langkah memperkirakan gerakan dari sensor percepatan. Gerakan tangan juga dapat terhitung. Tantangan rudal memakai langkah atau ketukan. GPS mode Siang tidak dipakai untuk menghitung jarak lari. Jika sensor kurang responsif atau tidak tersedia, gunakan tombol bergantian. Ketuk **Uji rudal** di latihan untuk menguji cara menghindar.

Pada mode biasa ada empat tombol item di sisi yang berlawanan dengan tombol tembak. Satu sampai tiga bom dan satu untuk tiap item lain, dengan jeda antarpemakaian 0,8 detik. Pilih isi tombol pertama dan keempat di **Skill & item**. Pilihan terakhir disimpan di HP.

| Tombol | Pilihan | Efek |
|---|---|---|
| 1 | Bom | Mengurangi 40 HP lawan. |
| 1 | EMP | Mengurangi 14 HP lawan dan mengganggu bidikan target selama 1,4 detik. |
| 1 | Tembus | Mengurangi 22 HP lawan dan melewati tameng item. Benteng dan perlindungan seusai kalah tetap berlaku. |
| 2 | Asap | Menutupi pandangan target dan menghalangi serangan baru yang memerlukan bidikan selama 4 detik. |
| 3 | Tameng | Melindungi dari tembakan, bom biasa dan EMP selama 3 detik. |
| 4 | Medis | Memulihkan hingga 40 HP seketika. |
| 4 | Regenerasi | Memulihkan 10 HP per detik selama 6 detik, sampai HP penuh. Berhenti jika HP tim habis. |

**Tanpa GPS.** Bidik lawan sebelum memakai Bom, EMP, Tembus, atau Asap. Ketiga jenis bom berlaku pada sasaran terkunci dengan jeda 1,45 detik. Asap tidak membatalkan bom yang sudah dilempar. Di Klasik, HP tim dipakai bersama.

**Siang + GPS.** Di pertandingan dengan GPS, posisi sasaran saat lemparan diterima admin menjadi pusat zona tetap. Bom, EMP, dan Tembus memiliki radius 5 m dan jeda 5 detik. Pelempar dan rekan satu tim tidak terkena ledakan. Di Klasik, HP tim tetap dipakai bersama. Reflect tidak memantulkan ketiga jenis bom ini. [Simulasi zona](README.md#pratinjau-zona-ar) · [Panduan AR](docs/pijar-ground-ar.md)

**Latihan sendiri** dapat diakses lewat **Coba kamera**. Tombol **Skill & item** juga tersedia di sini. Bom, EMP, Tembus, asap, Gelap, Macet, dan Rudal ditujukan ke target latihan virtual. HP target dan HP kamu ditampilkan terpisah. Saat target kalah, HP target kembali ke 100. Untuk melatih pertahanan, ketuk **Uji rudal**. Ini memulai serangan dari lawan virtual yang bisa kamu hindari atau tangkis dengan Tameng atau Redam. Item pulih setelah 6 detik dan skill aktif setelah 6,5 detik. Beberapa skill baru hanya menampilkan simulasi dalam latihan. Uji efek antarpemain dalam pertandingan bersama teman.

## Posisi layar

Secara bawaan, seluruh game mengikuti putaran HP. Pegang HP secara mendatar ke kiri atau ke kanan untuk bermain dalam mode landscape. Untuk mengunci posisi, ketuk ikon HP di sebelah kiri ikon suara di menu utama, lalu pilih **Mendatar (landscape)** atau **Tegak (potret)**. Kembalikan ke **Otomatis sesuai putaran HP** bila ingin berganti posisi lagi. Setelan tersimpan di HP masing-masing.

Saat HP diputar dalam mode otomatis, tunggu sejenak sampai kamera kembali siap. Waktu ronde tetap berjalan. Setiap HP dapat memiliki orientasi berbeda. Menu, lobi, pemindai QR, latihan, pertandingan, dan hasil menggunakan tata letak yang menyesuaikan layar.

## Suara dan pilihan senjata

Ada variasi suara isi ulang untuk sepuluh senjata, napas saat stamina rendah dan denging pendek setelah efek ledakan yang mengenai pemain. Mode Tembak pelan juga mematikan denging. Komentator dapat dipilih pria, wanita atau mati. Efek tembakan disintesis untuk permainan.

Di menu ikon matahari, ketuk **Suara normal** untuk mengaktifkan **Tembak pelan**. Level suara tembakan menjadi 28% dari pengaturan biasa. Saat HP 25 atau kurang, detak jantung dan tepian merah menandai kondisi kritis. Setiap senjata memiliki durasi getar berbeda. Ikon pengeras suara mematikan semua efek suara dan getaran.

Buka **Pilih senjata**, ketuk salah satu dari sepuluh senjata, lalu tekan **Coba suara**. Tekan **Pakai** untuk menyimpan pilihan. Tiap senjata memiliki efek sintetis khusus dengan karakter letupan, suara mekanis, dan gema yang disesuaikan. Bunyi dapat sedikit berubah tiap tembakan. Efek ini bukan rekaman senjata asli. Tombol **Coba suara** tidak aktif saat suara dibisukan.

### Pilih senjata

Gunakan panah di samping gambar untuk langsung mengganti senjata. Untuk membandingkan statistik, ketuk **Pilih senjata**, pilih nama senjata, lalu ketuk **Pakai**. Senjata yang dipilih tersimpan untuk sesi selanjutnya. Di **Coba kamera**, ketuk nama senjata untuk mencoba pilihan lain. Di lobi, kamu bisa mengganti senjata sebelum siap. Jika telanjur siap, tekan **Batalkan siap** selagi tombol tersebut masih terlihat. Senjata terkunci selama ronde kecuali di Gun Game.

Sepuluh senjata memakai model tiga dimensi dalam pertandingan dan latihan. Katalog mempertahankan ilustrasi klasik. Tekan atau tahan **Tembak** ketika tanda bidik berubah warna dan muncul **Terkunci**. Ketuk **Isi ulang** untuk mengisi amunisi lebih awal. Senjata mengisi ulang otomatis saat kosong.

Untuk sniper, pilih **Senapan bidik** lalu tekan **Pakai Senapan bidik**. Ketuk **Scope** di sisi tombol tembak untuk berpindah dari 1× ke 2×, 4×, lalu kembali ke 1×. Pembesaran digital memotong bagian tengah pratinjau dan masukan deteksi dengan faktor yang sama. Gambar bisa kurang tajam pada 4×. Isi ulang atau penggunaan item mengembalikan tampilan ke 1×.

| Senjata | Daya | Peluru | Jeda tembak | Isi ulang | Waktu ideal untuk 100 HP |
|---|---:|---:|---:|---:|---:|
| Pistol | 20 | 12 | 280 ms | 1,24 dtk | 1,12 dtk |
| Revolver | 36 | 6 | 565 ms | 1,39 dtk | 1,13 dtk |
| Karabin | 26 | 15 | 380 ms | 1,72 dtk | 1,14 dtk |
| Senapan tuas | 50 | 8 | 1.080 ms | 1,34 dtk | 1,08 dtk |
| Laras kembar | 56 | 2 | 990 ms | 1,28 dtk | 0,99 dtk |
| Submesin | 10 | 30 | 132 ms | 1,72 dtk | 1,188 dtk |
| Senapan bidik | 60 | 5 | 1.130 ms | 1,48 dtk | 1,13 dtk |
| Senapan otomatis | 18 | 20 | 232 ms | 1,94 dtk | 1,16 dtk |
| Senapan pompa | 38 | 6 | 530 ms | 1,43 dtk | 1,06 dtk |
| Senapan mesin | 14 | 40 | 170 ms | 3,04 dtk | 1,19 dtk |

Kolom terakhir dihitung sejak tembakan pertama mengenai lawan, dengan amunisi penuh dan semua tembakan tepat tanpa item, skill atau perlindungan. Laju di katalog mengabaikan waktu isi ulang. Laras kembar dan senapan pompa membutuhkan sosok yang cukup besar di gambar. Senapan bidik mengharuskan penempatan titik yang lebih tepat di tengah tubuh. Tidak ada pengukuran jarak fisik.

Simulasi 500 ronde per senjata pada setiap tingkat akurasi mengukur berapa kali 100 HP bisa dihabiskan dalam 60 detik. Dengan akurasi 60%, rata-rata tiap senjata berada antara 11,67 dan 12,63 kali. Pada 80%, antara 13,95 dan 15,71 kali. Pada 100%, antara 16 dan 19 kali. Simulasi memperhitungkan amunisi, jeda, isi ulang dan pemulihan 2,2 detik. Ini model satu penembak tanpa balasan, item, skill, kendala kamera atau latensi jaringan. Hasil permainan bersama teman dapat berbeda.

## Poin

Untuk setiap 2 HP lawan yang berkurang, pemain mendapat 1 poin. Menghabiskan HP lawan memberi bonus 20 poin. Jika HP tersisa 10 lalu terkena revolver, penembak mendapat 5 poin ditambah bonus 20 poin. Saat pulih selama 2,2 detik, pemain tidak bisa menyerang atau diserang. Pada mode Klasik, masa pemulihan ini berlaku untuk seluruh tim.

### Statistik pertandingan

Ketuk **Gelar** untuk melihat MVP, akurasi tertinggi dari minimal tiga tembakan (Sharpshooter), langkah terbanyak (Marathon Man), revive terbanyak (Guardian), KO terbanyak (Terminator), waktu diam terlama (Camper), penyintas dengan HP terendah (Lucky Survivor) dan tembakan meleset terbanyak (Bullet Donation). Tanda garis berarti belum ada yang memenuhi syarat. Tombol **Bagikan** membuka pemilih aplikasi Android untuk kartu skor PNG yang berisi statistik dan penghargaan, tanpa kamera atau kode undangan.

Riwayat transparan menampilkan hingga tiga KO terkini. Pengumuman tampil dengan suara komentator sintetis dalam bahasa Inggris. First Blood muncul saat KO pertama. Double Kill dan Triple Kill muncul untuk pemain yang mencapai dua atau tiga KO beruntun dengan jeda antarkemenangan maksimal 6,5 detik. Rangkaian berhenti jika gugur.

Layar hasil menampilkan poin, KO, persentase tembakan kena dari tembakan yang diterima admin, total kerusakan termasuk bom dan pantulan, assist, revive dan perkiraan langkah. Tanda garis berarti belum menembak. Assist diberikan jika pemain lain menuntaskan KO dalam 8 detik setelah kamu melukai lawan. MVP dipilih dari pemain yang masih tersambung dengan nilai tertinggi di atas nol. Nilainya dihitung dari poin individu ditambah 12 per assist dan 30 per revive. MVP tidak mengubah pemenang ronde.

## Batas deteksi dan privasi

Pengenalan Siang dan Senter bersifat eksperimental. Orang lain yang segaris, galat sensor, tubuh bertumpuk, kamera silau, dan data yang terlambat bisa menyebabkan salah sasaran atau bidikan tertahan. Main di area khusus dengan orang yang setuju berpartisipasi. Berhenti bergerak saat melihat layar.

Aplikasi memproses bingkai kamera belakang di HP saat memindai undangan, di lobi, saat latihan dan ketika bermain. Bingkai tidak direkam atau dikirim. Tidak ada pendaftaran wajah atau akses mikrofon. HP menyimpan alamat IP terakhir untuk input lokal.

**Lokasi di Siang** hanya digunakan setelah izin untuk grup 3–6 pemain, Siang + GPS atau mode Lapangan. HP mengirim nomor petak, perkiraan galat dan waktu melalui ruang. Nomor petak berulang setiap 0,01 derajat dan resolusinya sekitar satu meter di Indonesia. Koordinat lengkap dan arah bidikan tidak dikirim. Orang yang mengetahui lokasi lapangan bisa memperkirakan posisi tiap pemain. Bagikan undangan hanya dengan teman tepercaya. Tidak ada riwayat lokasi di berkas aplikasi. Tombol Matikan GPS di Kalibrasi menghentikan pembagian dan membatalkan status siap. GPS dimatikan ketika aplikasi masuk latar belakang, saat keluar ruang, atau ketika pertandingan berakhir. Aplikasi dapat melanjutkan sensor saat kembali ke ruang yang sama. Selama masih dalam ronde, termasuk setelah gugur, posisi tetap diperlukan. Duel standar dan mode Senter tidak memerlukan lokasi.

**Online** memakai Pijar HTTPS serta layanan MQTT publik. Perangkat memeriksa nama server dan sertifikat melalui sistem operasi. Jalur WSS menggunakan subprotokol mqtt dan path /mqtt. Dalam mode Otomatis, bila jalur MQTT terpilih, admin mencoba membuka jalur tambahan Pijar HTTPS. Kedua jalur mengarah ke satu pertandingan di HP admin. Tamu memakai satu jalur terkonfirmasi pada satu waktu. Jalur Pribadi tetap terpisah.

Pijar HTTPS menggunakan port 443. Pesan terenkripsi tersedia untuk dibaca selama delapan detik. Entri yang sudah lewat masa tersebut dihapus bertahap saat ada pesan baru. Penyedia layanan bisa memproses metadata jaringan. Ketersediaan dan kecepatan bergantung pada jaringan, kuota dan layanan.

| Layanan MQTT | Alamat | Port TLS | Port WSS |
|---|---|---|---|
| Eclipse | mqtt.eclipseprojects.io | 8883 | 443 |
| EMQX | broker.emqx.io | 8883 | 8084 |
| Mosquitto | test.mosquitto.org | 8886 | 8081 |

Setiap HP perlu akses internet. Operator bisa berbeda. Tamu mengikuti undangan admin dan perlu berhasil bertukar pesan dengan admin. Saat sambungan terputus, aplikasi mencoba masuk kembali ke slot semula. Admin menyimpan slot sekitar 20 detik. Tembakan lama tidak dikirim ulang saat sambung kembali. Jika admin keluar secara normal, pertandingan berakhir dan penerus dapat membuka lobi baru.

Khusus mode Senter, setiap HP melaporkan giliran saat kamera menerima perintah menyalakan lampu. Posisi tubuh, bingkai kamera dan data giroskop untuk bidikan tetap di HP. Data sesi dienkripsi dengan AES-GCM menggunakan kunci dari kode undangan acak yang dibagikan di luar jaringan lewat QR atau input manual. Perantara tetap dapat melihat informasi koneksi seperti IP, waktu dan ukuran paket. Pemegang kode bisa bergabung dan mengakses data permainan. Gunakan hanya dengan teman yang dipercaya. Mode ini belum dirancang untuk kompetisi atau pengguna yang memodifikasi klien. Layanan publik dapat melambat atau berhenti. Informasi layanan tersedia di https://test.mosquitto.org/ dan https://www.emqx.com/en/mqtt/public-mqtt5-broker .

**Wi-Fi lokal** memakai jaringan tepercaya. Protokol permainan memakai TCP lokal di port 39372 dan PIN ruang 4 digit, tanpa enkripsi. PIN, aksi bermain, status, petak posisi grup Siang dan skor dikirim melalui jaringan lokal. Pembuat ruang mengatur waktu dan skor berdasarkan laporan tembakan dari masing-masing HP. Ruang ditutup jika pembuatnya keluar.

## Jika ada kendala

- **Masalah DNS atau jaringan** — Nama server tidak ditemukan atau koneksi ke alamat server gagal. Coba data seluler atau Wi-Fi lain. Jika sekolah atau penyedia jaringan membatasi port, admin dapat mencoba Eclipse yang menyediakan opsi koneksi melalui port 443.
- **TLS atau sertifikat** — Cek tanggal dan jam otomatis. Pilih server lain bila tetap gagal.
- **Ruang tidak ditemukan** — Sambungan ke server sudah terbentuk. Pastikan admin masih di lobi. Pindai ulang QR undangan terbaru, terutama setelah berganti server.
- **Tidak bisa masuk** — Pastikan semua HP memakai versi 13.2 dengan pilihan koneksi yang sama. Jika Online tidak tersambung, periksa internet dan kode atau ganti ke Wi-Fi lokal. Di mode lokal, hubungkan semua HP ke satu jaringan. Wi-Fi tamu dapat memisahkan perangkat. Coba hotspot pribadi. Jika ada lebih dari satu IP, ketuk alamat di HP pembuat ruang untuk menggantinya, lalu pindai lagi.
- **Model 3D tidak muncul** — Periksa di latihan dengan scope 1×. Jika lapisan OpenGL ES 2.0 gagal, game memakai gambar senjata sederhana.
- **Kamera belum siap** — Tutup aplikasi lain yang memakai kamera. Periksa izin kamera dan akses kamera di pengaturan Android. Pilih **Coba kamera** terlebih dahulu.
- **Sulit terkunci** — Perlihatkan sebagian besar tubuh, hindari cahaya terang di belakang lawan, tahan kamera sejenak, lalu ubah jarak. Sisi tubuh yang terpotong, gerakan cepat atau HP yang panas dapat menurunkan keakuratan.
- **Teman keluar** — Jika tidak ada lawan yang tersambung, pertandingan kembali ke ruang tunggu. Jika pembuat keluar, buat ruang baru.
- **Pemasangan** — Paket resmi 13.2 memakai ID id.pijar.arena dan kode versi 22. Aplikasi ini memiliki kunci dan penyimpanan terpisah dari id.pijar.game di 13.1. APK hasil build sendiri dapat memiliki tanda tangan berbeda.

## Membangun dari kode sumber

Proyek Java Android native. Manifest menetapkan Android 8 (API 26) sebagai versi minimum dan API 36 sebagai target. Perlu kamera belakang dan dukungan prosesor yang sesuai. Kinerja bergantung pada perangkat. Tidak semua perangkat diuji.

Gunakan Linux, Bash, Python 3.10 atau lebih baru, JDK 21 dengan keytool, OpenSSL, zip, unzip, Android SDK Platform 36 dan Build Tools 35.0.0. Atur ANDROID_HOME ke direktori SDK. BUILD_TOOLS dapat diatur jika lokasinya berbeda. Dari direktori yang memuat berkas ini jalankan

```sh
export ANDROID_HOME="$HOME/Android/Sdk"
bash test.sh
bash test-hud.sh
bash build.sh
export BUNDLETOOL="$HOME/Android/bundletool-all-1.18.2.jar"
bash build-bundle.sh --built
python3 tests/panduan.py
python3 tests/checkguide.py
```

Hasil ada di tmp/Pijar-Arena-13.2.apk. Build pertama membuat kunci lokal di local-keys. Simpan direktori itu secara pribadi agar pembaruan berikutnya bisa ditandatangani dengan kunci yang sama. Jangan memasukkannya dalam distribusi. Arsip ini tidak memuat kunci penandatangan APK yang dibagikan.

tests/verify_activity.py memeriksa alur lobi, pembatasan admin, pilihan terkunci dan pratinjau. test-hud.sh memeriksa batas sentuh dan tumpang tindih di lima ukuran layar menggunakan simulasi Java AWT. tests/TwelveTest.java memeriksa kalibrasi, mode lapangan, skill, zona, perlindungan tim dan peta. test-relay.sh menjalankan perantara pribadi sementara untuk mengetes koneksi ulang dan alih lobi. tests/TenTest.java meliputi enam mode tambahan, delapan skill baru, revive, stamina, elak, assist, anti-camping dan statistik. tests/ElevenTest.java memeriksa delapan mode versi 11, skill, class, alat, pergerakan, event, jeda bersama dan seri. Simulasi klien mencakup seluruh 23 mode. test.sh memeriksa gambar NV21 untuk deteksi tubuh, QR online dan lokal, 288 skenario identitas cahaya sintetis, langit terang pada tepi bingkai, 23 kontrol, gerakan langkah sintetis dan bonus per periode, sinkronisasi, penolakan sampel lama, mekanisme pertarungan dan jaringan lokal. Uji tambahan memeriksa 54 kombinasi pelempar dan jenis bom di tiga mode. tests/verify_activity.py mengekstrak fungsi dari MainActivity dengan pengganti komponen Android untuk menguji latihan, status enam pemain, skill dan perubahan tampilan di JVM. test-online.sh dijalankan otomatis dengan broker TLS sementara di loopback. Tes mencakup 6 klien, pembuatan dan akses ruang, aturan, sinkronisasi, tembakan, rudal, bonus langkah, perubahan aturan, jeda, pembatalan dan operan Estafet. Data uji cahaya dan badan disimulasikan. Uji belum mencakup internet publik atau kinerja sensor di HP fisik seperti POCO X3 NFC.

FocusTest.java memeriksa 1.632 skenario positif dengan sinyal sintetis serta kasus sinyal terlambat, kembar, terhalang atau hilang. Simulasi integrasi tiga HP menyambungkan urutan gambar sintetis, konfirmasi giliran, identifikasi kawan dan lawan serta skor. OnlineTest.java juga memeriksa pengalihan ke WSS, pemecahan bingkai, penolakan sertifikat dengan nama yang salah dan penyambungan ulang admin serta tamu. Hasil ini tidak dapat dikonversi ke persentase akurasi lapangan.

DayTest.java memeriksa 2.592 variasi posisi sintetis, arah, jumlah pemain dan selisih waktu, serta penolakan data meragukan. Tes tiga pemain di JVM memeriksa kalibrasi, status siap, identifikasi kawan dan lawan, serta hilangnya satu posisi. Tes terpisah menggunakan server WSS lokal untuk menyinkronkan petak dan skor. Uji ini tidak memprediksi persentase akurasi di HP fisik.

Jalankan `bash test-internet.sh` untuk uji otomatis, atau `bash test-internet.sh "Pijar HTTPS"` untuk memaksa perantara HTTPS. Jalankan `bash test-internet.sh --field` untuk tiga klien yang berbagi posisi sintetis di Team Deathmatch. Uji jaringan manual memerlukan internet. Uji standar di test.sh berjalan lokal.

## Uji di lapangan

Mulai berdua. Tambahkan pemain ketiga dan pilih Team Deathmatch. Dalam pengaturan tim awal, P1 seharusnya melihat P3 sebagai kawan dan P2 sebagai lawan. Periksa saat pemain diam, berpindah arah, lalu berdiri segaris. Hentikan ronde bila label keliru. Jika koneksi internet kurang stabil, gunakan Wi-Fi lokal. Jika GPS tidak memadai, coba duel atau gunakan Senter setelah semua setuju.

## Isi

- src/id/pijar/game/MainActivity.java mengatur layar, izin, efek suara dan input.
- Arena.java dan Illustration.java menggambar antarmuka, senjata serta efek bidikan dengan Android Canvas. Safe.java mengatur area layar.
- ArmView.java, Arms.java dan Pose.java membentuk dan menganimasikan model 3D dengan shader arms.vert dan arms.frag.
- ResultProvider.java membagikan kartu hasil melalui pemilih aplikasi Android.
- Gun.java memuat sepuluh profil senjata, aturan bidikan dan skor.
- CameraFeed.java dan Vision.java mengelola kamera, orientasi, pembacaan QR dan inferensi di perangkat.
- Focus.java memasangkan posisi antargambar dan mencocokkan laporan HP. Tracker.java memeriksa perubahan cahaya dan waktu giliran di area tubuh. Escape.java menghitung gerakan dan ketukan.
- Daylight.java dan FieldSensors.java menangani pencocokan arah, sensor dan petak posisi.
- LinkTest.java, Online.java, Relay.java, WebRelay.java, WebTunnel.java dan Mqtt.java mengelola pemeriksaan dan sesi internet.
- Deck.java menyimpan tata letak dalam koordinat relatif. Trail.java memperkirakan langkah dan menentukan hadiah misi.
- FieldGame.java mengelola peta, tujuan, zona dan efek lapangan.
- Room.java mengelola koneksi lokal, tim dan pertandingan. Code.java membuat QR.
- lib memuat dependensi untuk build offline. Model, efek suara, font dan keterangan lisensi ada dalam assets. Lihat assets/NOTICE.txt, berkas lisensi di sana serta META-INF/LICENSE.txt dalam lib/checker.jar.

## Panduan offline

Setelah pengujian antarmuka, jalankan `python3 tests/panduan.py` dari direktori proyek untuk membuat HTML di tmp. Periksa pencarian, isi, gambar dan daftar kesiapan dengan `python3 tests/checkguide.py` (perlu Node.js).

## Uji antarmuka opsional

Jalankan `bash test-hud.sh` dengan JDK yang menyertakan java.desktop dan font sistem. Pengujian ini menggambar layar memakai pengganti Canvas di JVM, memeriksa batas layar dan tumpang tindih untuk tata letak bawaan, lalu menyimulasikan sentuhan geser serta penyesuaian opasitas dan ukuran di lima ukuran layar. Gambar tersimpan di tmp. Hasil simulasi dapat berbeda dari tata letak font, sensor, kamera, dan sentuhan Android asli.
