# Panduan kerja Pijar Arena

- Baca CONTRIBUTING.md. Batasi perubahan pada tugas yang diminta. Pisahkan refactor besar dari perubahan gameplay agar mudah diuji dan ditinjau.
- Pertahankan kompatibilitas paket jaringan antara host dan klien. Jika format berubah, uji pengiriman, penerimaan, dan penyambungan ulang.
- Host menentukan damage. Gunakan Room.Zone.RADIUS dan Room.Zone.DELAY untuk zona GPS. Jangan beri damage kepada pelempar. Periksa posisi valid saat ledakan, termasuk pemain yang sudah keluar.
- Untuk perubahan logika, jalankan bash test.sh dari root. Untuk perubahan tampilan, jalankan juga bash test-hud.sh. Jika memindahkan metode MainActivity, cek tests/verify_activity.py dan tests/hud/sync.py yang menyalin bagian sumber untuk simulasi.
- Uji kamera, GPS, getaran, dan keterbacaan HUD di perangkat nyata sebelum rilis. Laporkan hasil simulasi dan hasil lapangan secara terpisah.
- Jangan commit kunci penandatanganan, kredensial, konfigurasi privat, hasil build lokal, maupun data lokasi pemain.
