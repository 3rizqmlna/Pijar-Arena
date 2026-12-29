# Pijar Arena 13.2 · Batas bom di kamera

Gunakan [APK 13.2](https://github.com/3rizqmlna/Pijar-Arena/releases/latest) untuk admin dan semua pemain. Mode GPS mengirim peristiwa ZONE dan ZEND. AR memakai sensor Android yang sudah tersedia di aplikasi. Mode tanpa GPS tetap memakai target terkunci.

## Memakai fitur

Pilih pertandingan Siang + GPS yang menyediakan bom. Kalibrasikan kompas dan tunggu GPS stabil di semua HP. Pilih lapangan terbuka dan datar tanpa kendaraan atau halangan. Uji sambil berdiri dulu. Tetap lihat lingkungan sekitar saat berpindah.

- Garis merah menunjukkan batas zona lawan saat posisi terdeteksi di dalam. Hijau menandakan posisi di luar zona tersebut. Kuning menandai ketidakpastian di dekat batas. Garis biru muda putus-putus menandai bom sendiri. Tanpa arah kamera yang andal, huruf U di radar menunjukkan utara.
- Radar menampilkan hitung mundur, bahkan ketika kamera menghadap menjauhi batas. Saat ada beberapa bom, radar mengutamakan satu ancaman, kamera dapat menggambar beberapa batas.
- Arahkan kamera sedikit ke bawah. Dari dalam lingkaran, hanya busur yang berada dalam bidang pandang yang terlihat. Dekat garis, batas bisa berada tepat di bawah kaki atau di belakang HP.
- Aturan GPS lama tetap berlaku. Radius 5 m, ledakan 5 detik sejak host menerima lemparan. Pelempar dan sekutu tidak terkena bom tersebut. Untuk mode Klasik, HP tim dibagi. Gunakan TDM untuk tes HP individual.
- Jika lingkaran tidak tampil, cek pengaturan Siang + GPS, jam host, kamera belakang, akurasi GPS dan sensor kompas. Sampel rotasi lebih tua dari 250 ms, sensor tidak andal, bidang pandang kamera tidak valid, atau posisi yang tidak memenuhi aturan GPS akan menonaktifkan proyeksi.

## Model dan batas

Daylight.Ground menggunakan matriks rotasi Android, deklinasi magnetis, koreksi arah hasil kalibrasi, orientasi layar, sudut pandang vertikal, pemotongan pratinjau dan zoom. Arena memproyeksikan 64 garis putus-putus dari lingkaran dalam meter ke Canvas kamera. Titik pusat tetap pada petak GPS awal. Proyeksi mengasumsikan tanah datar dengan pusat kamera 1,45 m di atasnya. Sesuaikan HEIGHT di Daylight.Ground bila tinggi pemakaian berbeda.

Tidak ada deteksi kedalaman, pelacakan permukaan atau pemotongan oleh objek nyata. Garis dapat terlihat di atas orang atau benda. GPS, kompas, tinggi HP dan lereng dapat menggeser batas beberapa meter. Host menentukan damage dari data posisi yang diterimanya. Gunakan radar dan beri jarak tambahan dari garis.

## Pemeriksaan

Jalankan bash test.sh untuk rangkaian pengujian logika yang mencakup GroundTest dan ZoneTest. Jalankan bash test-hud.sh, kemudian perintah berikut untuk simulasi perspektif pemain yang menghindar.

    java -Djava.awt.headless=true -cp tmp/render:lib/qr.jar id.pijar.game.Test gps

Frame di tmp/gps dirender pada 20 fps memakai lapangan sintetis dan pertandingan simulasi. Uji lapangan yang masih diperlukan meliputi arah layar kanan/kiri dan potret, zoom, menunduk, kehilangan GPS, dua HP dan batas fisik yang sudah diukur.
