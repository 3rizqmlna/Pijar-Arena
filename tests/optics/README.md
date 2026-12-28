# Uji tambahan dengan model APK

Pengujian ini menggunakan satu contoh tubuh di tengah gambar, dengan empat orientasi kamera. Gunakan masukan uji sendiri dengan izin. Contoh gambar pengguna dan bingkai kamera tidak disertakan dalam ZIP.

Siapkan NV21 berformat Y serta VU 4:2:0 dalam tmp/img0.nv21, tmp/img90.nv21, tmp/img180.nv21 dan tmp/img270.nv21. Semua menampilkan subjek yang sama di tengah setelah orientasi dikoreksi. Gunakan 480×640 untuk 0° dan 180°, serta 640×480 untuk 90° dan 270°. Perlu Python dengan NumPy dan ai-edge-litert. Jalankan dari akar proyek setelah test.sh.

```sh
javac -cp tmp/test -d tmp/test tests/optics/*.java
java -cp tmp/test id.pijar.game.CropTest
python3 tests/optics/testscope.py
java -cp tmp/test id.pijar.game.SmallTest
python3 tests/optics/small.py
java -cp tmp/test id.pijar.game.SmallTest read
```

CropTest menguji 1×, 2× dan 4× pada masukan yang diperkecil sebanding dengan zoom, ditambah gambar kosong. SmallTest menguji tujuh ukuran kecil di masing-masing orientasi, dengan latar seragam. Perbandingan menghitung apakah kotak deteksi berada di bidikan sebelum dan sesudah pemeriksaan tambahan 2×. Di HP, pemeriksaan tambahan hanya dijalankan jika waktunya cukup. Uji ini tidak mengukur keberhasilan mengunci identitas, ketepatan GPS, atau tembakan dalam pertandingan.
