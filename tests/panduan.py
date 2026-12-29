from pathlib import Path
import re, base64, html, json
from html import escape as esc
root=Path('src/id/pijar/game')
room=(root/'Room.java').read_text()
hand=(root/'Handbook.java').read_text()
arena=(root/'Arena.java').read_text()
def data(contents,arr):
    return re.findall(r'"([^"]+)"', re.search(r'\b'+arr+r'=\{(.*?)\};',contents,re.S).group(1))
def group(contents,name):
    return json.loads(re.search(r'\b'+name+r'=(\{\{.*?\}\});',contents,re.S).group(1).replace('{','[').replace('}',']'))
def shot(name,cap):
    return '<figure><img width="800" height="360" alt="'+esc(cap)+'" src="data:image/png;base64,'+base64.b64encode(Path('tmp/800-360-'+name+'.png').read_bytes()).decode()+'"><figcaption>'+esc(cap)+'</figcaption></figure>'
def item(n,tag,*lines):
    return '<details><summary><b>'+esc(n)+'</b><i>'+esc(tag)+'</i></summary>'+''.join('<p>'+esc(t)+'</p>' for t in lines if t)+'</details>'
def section(title,rows):
    return '<section class="part"><h3>'+esc(title)+'</h3>'+''.join(rows)+'</section>'
modes,skills=[],[]
for tag,ids in zip(data(room,'CATEGORIES'),group(room,'GROUPS')):
    rows=[]
    for i in ids:
        need=4 if i in (11,19) else 3 if i in (12,13,22) else 2
        rows.append(item(data(room,'MODES')[i],str(need)+'–6 pemain'+(' · GPS' if 17<=i<=24 else ''),data(hand,'WIN')[i],data(hand,'TIP')[i]))
    modes.append(section(tag,rows))
delay={int(x):int(y) for x,y in re.findall(r'case (\d+):return (\d+);',room[room.index('static int cd('):room.index('static int stockBit')])}
delay.update({3:24000,12:0,19:0,24:0})
for tag,ids in zip(data(hand,'GROUP'),group(hand,'PICKS')):
    rows=[]
    for i in ids:
        cd=delay.get(i,18000)
        label='Pasif' if not cd else '1× per ronde' if i==26 else 'Jeda '+str(cd//1000)+' dtk'
        rows.append(item(data(room,'SKILL')[i],label,data(room,'HELP')[i],data(hand,'USE')[i]))
    skills.append(section(tag,rows))
extra=[]
for title,source,ids,src,meta in [('Item',arena,'ITEMS',arena,'ITEM_TIP'),('Class',room,'JOB',hand,'JOB'),('Alat taktis',room,'TOOL',hand,'TOOL'),('Event',room,'EVENT',hand,'EVENT')]:
    answers=data(src,meta)
    extra.append(section(title,[item(n,title,answers[i]) for i,n in enumerate(data(source,ids))]))
guns=re.findall(r'new Gun\("([^"]+)",\s*(\d+),(\d+),(\d+),(\d+),"([^"]+)"', (root/'Gun.java').read_text())
assert len(guns)==10
extra.append(section('Senjata',[item(n,ammo+' peluru',tip+'.',f'Daya {power} per tembakan. Sekitar {60000//int(period)} peluru per menit. Isi ulang {int(load)/1000:g} detik.'.replace('.',',',0).replace('0.','0.')) for n,ammo,power,period,load,tip in guns]))
doc='''<!doctype html><html lang="id"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Pijar Arena 13.2 · Panduan pemain</title><style>
*{box-sizing:border-box}html{background:#081525;color:#f2f7fe;font:16px/1.55 system-ui,sans-serif;color-scheme:dark;scroll-padding-top:12px}body{max-width:824px;margin:0 auto;padding:24px clamp(15px,4vw,32px) 60px}header{display:flex;align-items:center;gap:13px;font-weight:750;letter-spacing:.05em;margin-bottom:30px}header span{font-size:.78rem;color:#96ceff;margin-left:auto}h1,h2{font-family:Georgia,serif;line-height:1.15;letter-spacing:-.025em}h1{font-size:clamp(36px,7vw,54px);margin:0 0 10px}h2{font-size:30px;margin:39px 0 10px;border-top:1px solid #315073;padding-top:22px}h3{color:#a5d8ff;margin:22px 0 10px;font-size:17px}p,li{color:#ccdaec;margin:8px 0 12px}strong{color:#f5faff}ol{padding-left:25px}li::marker{color:#93ccff;font-weight:700}figure{margin:20px 0 10px}img{display:block;width:100%;height:auto;border-radius:13px;border:1px solid #304868}figcaption,footer{font-size:.83rem;color:#a7bdd4;margin:8px 0}nav{display:flex;flex-wrap:wrap;gap:8px;margin:18px 0}a{color:#a7d9ff}nav a{padding:8px 14px;background:#173454;color:#e6f4ff;border-radius:8px;font-size:.95rem;font-weight:650;text-decoration:none}nav a:first-child{background:#97d2ff;color:#0a1b32}aside{padding:12px 16px;border-left:3px solid #ecc27e;background:#192b40;color:#efe6d2;margin:16px 0}details{border-bottom:1px solid #28415d}details[open]{background:#102740;border-radius:9px;padding:0 12px 4px}summary{list-style:none;display:flex;cursor:pointer;gap:10px;align-items:center;padding:14px 3px}summary::-webkit-details-marker{display:none}summary:after{content:'+';color:#a6d8ff;font-weight:700}details[open] summary:after{content:'−'}summary i{margin-left:auto;color:#a1c5ea;font-size:.85rem;font-style:normal}summary b{font-weight:650}input{display:block;border:1px solid #47729b;background:#0e243c;color:#fff;font-size:1rem;padding:14px 13px;width:100%;border-radius:9px;margin:8px 0}input::placeholder{color:#a3bad0}label{font-weight:650}output{font-size:14px;color:#a2cdef}footer{margin-top:36px}svg{flex-shrink:0}button{border:0;background:transparent;color:#a5d8ff;padding:9px 0 9px 12px;font-size:15px;cursor:pointer}#status{display:flex;align-items:center;justify-content:space-between}.part{break-inside:avoid}a:focus-visible,summary:focus-visible,button:focus-visible{outline:2px solid #ffd28d} 
.cek{display:flex;gap:12px;align-items:center;min-height:50px;border-bottom:1px solid #2a4058;padding:10px 3px;line-height:1.4;cursor:pointer;font-weight:500}
.cek input{margin:0;flex:none;width:22px;height:22px;accent-color:#92d0ff}.cek:has(:checked){color:#a7d6ff}
#progres{display:flex;align-items:center;justify-content:space-between;gap:10px}progress{accent-color:#8bceff;width:100%;height:10px;display:block}
</style><body id="atas"><header><svg width="40" height="40" viewBox="0 0 108 108" aria-hidden="true"><circle cx="54" cy="54" r="53" fill="#07121a" stroke="#537296"/><path d="M13 84L38 24H46L21 84" fill="#24dbc7"/><path d="M27 84L52 24H85L92 35L80 61H56L62 47H70L74 38H62L43 84" fill="#cbff47"/><path d="M55 70H85L80 84H49" fill="white"/></svg>PIJAR ARENA <span>VERSI 13.2</span></header>
<h1>Main bareng di lapangan</h1><p>Untuk 2–6 teman di tempat yang sama. Pasang 13.2 di semua HP. Buka ikon Pijar Arena 13.2. Aplikasi 13.1 dan progresnya tetap terpisah. Ketuk layar untuk melewati animasi SANSGAME STATION. Panduan ini bisa dibaca tanpa internet.</p>
<nav><a href="#siap">Cek kesiapan</a><a href="#main">Buat ruang</a><a href="#bidik">Kalibrasi</a><a href="#uji">Uji bidik</a><a href="#cari">Cari panduan</a><a href="#mode">28 mode</a><a href="#skill">32 skill</a><a href="#alat">Peralatan &amp; event</a></nav>
'''+shot('LOBI','Simulasi lobi admin. Centang menandai pemain yang sudah siap.')+'''
<h2 id="siap">Siap untuk ronde pertama?</h2>
<p>Mulai berdua di tempat pribadi yang bebas lalu lintas. Coba <strong>Free for All · 3 menit · 3 nyawa</strong> dengan skill dimatikan. Centang sendiri hasil uji di bawah. Daftar ini hanya berlaku selama halaman terbuka.</p>
<div id="progres"><output id="jumlah" aria-live="polite">0 dari 5 diperiksa</output><button id="ulang" type="button">Ulangi cek</button></div>
<progress id="bar" value="0" max="5" aria-label="Pemeriksaan selesai"></progress>
<label class="cek"><input type="checkbox">Semua HP memakai versi 13.2. Coba kamera sudah menampilkan gambar.</label>
<label class="cek"><input type="checkbox">Semua pemain terlihat di lobi yang sama. Waktu respons setiap tamu sudah muncul.</label>
<label class="cek"><input type="checkbox">Uji bidik berhasil bergantian. HP yang menerima permintaan sesuai orang yang dibidik.</label>
<label class="cek"><input type="checkbox">Setelah bergeser dan berhenti, nomor pemain tetap benar. Jika bermain tim, label Kawan dan Lawan juga benar.</label>
<label class="cek"><input type="checkbox">Dalam ronde uji, satu tembakan mengurangi kesehatan lawan dan skor akhir sama di kedua HP.</label>
<p id="pesan">Jika ada yang gagal, ulangi langkah itu sebelum menambah pemain.</p>
<h2 id="main">Buat ruang bersama</h2>
<p><strong>Wi-Fi lokal</strong> · Untuk percobaan pertama, nyalakan hotspot pribadi di HP admin dan sambungkan HP lain ke sana. Pilih Wi-Fi lokal di semua HP. Admin menekan <strong>Buat ruang lokal → + Undang</strong>. Teman memilih <strong>Pindai QR teman</strong>. Jika QR sulit terbaca, gunakan IP dan PIN empat digit dari undangan. Lanjutkan ke langkah 3.</p>
'''+shot('LOCAL','Pilih Wi-Fi lokal. HP admin membuat ruang, sedangkan rekan memindai QR.')+'''
<h3>Mulai di lapangan dengan 13.2</h3>
<p>Untuk empat pemain, coba <strong>Team Deathmatch</strong> selama tiga menit. Di tab Ronde, pilih <strong>Siang + GPS</strong>. Nonaktifkan Friendly fire. Uji bidik semua pemain bergantian. Setelah itu coba <strong>Mode &amp; aturan → Baru</strong>. Supply Run dan Moving Hill memakai GPS termasuk saat berdua.</p>
<p>Di mode tim dengan peta, ketuk <strong>Tandai</strong> untuk membagikan titikmu ke rekan selama 6 detik. Jeda pemakaian 8 detik. Ranjau dipasang di lokasi pemain dan hanya bereaksi pada lawan. Saat memperhatikan layar, berhentilah di tempat aman.</p>
'''+shot('BARU','Pilih Mode & aturan lalu Baru untuk melihat lima mode tambahan. Perhatikan tulisan GPS di dalam keterangan.')+'''
<h3>Sebelum mulai</h3>
<p>Ketuk <strong>Fitur</strong> di lobi. Pilih <strong>Cek jaringan &amp; GPS</strong> untuk melihat balasan terbaru tiap HP. Admin mendapat peringatan jika respons lambat atau GPS lemah. Aktifkan <strong>Preset siang</strong> untuk kontras otomatis, bentuk bidik, kecerahan HUD 100%, panel 20% dan grafik ping. Efek grafis berkurang sementara saat laju gambar turun.</p>
<p>Di <strong>Kalibrasi</strong>, bidik satu teman dan ketuk <strong>Uji bidik</strong>. Teman di HP yang dituju menjawab <strong>Ya, benar</strong> atau <strong>Bukan saya</strong>. Ketuk <strong>Tanpa kunci</strong> bila gagal. Lihat rekap dan reset di <strong>Fitur → Hasil uji bidik</strong>. Persentase benar hanya memakai jawaban pemain. Penolakan dari rekan setim dihitung tersendiri. Waktu penguncian diukur sejak tubuh masuk tengah kamera saat kalibrasi. Statistik ini terpisah dari tembakan kena.</p>
<p>Bidikan siang tetap memerlukan lokasi segar untuk pembidik dan sasaran. Bila GPS orang ketiga terlambat 3,4–5,5 detik, aplikasi memperhitungkan galat dan kemungkinan gerak. Jika ia cukup jauh di luar arah bidik, pemain lain masih bisa terkunci. Posisi hilang, terlalu lama, bertumpuk, atau meragukan tetap menghalangi identifikasi.</p>
<p>Aktifkan <strong>Bentuk</strong> di pengaturan tampilan. Belah ketupat berarti siap, lingkaran terputus berarti tunggu, dua tanda panah berarti kawan, dan perisai berarti target terlindungi. <strong>Info kena</strong> opsional menampilkan penembak dan senjata sekitar 1,8 detik. Traitor dan Assassin menyembunyikan penembak selama ronde.</p>
<h3>Turnamen dan preset admin</h3>
<p>Di <strong>Fitur → Preset pertandingan</strong>, simpan aturan saat ini ke satu dari empat slot atau bagikan kode PA132. Admin penerima bisa memeriksa dan menerapkannya di menu yang sama. Kode tidak memuat PIN ruang.</p>
<p><strong>Turnamen bergilir</strong> memakai TDM untuk empat atau enam orang. Ada tiga ronde penyisihan untuk 2v2 atau sepuluh untuk 3v3. Menang memberi tiga poin dan seri memberi satu. Selisih KO lalu nomor pemain menentukan urutan jika poin sama. Buka <strong>Laporan → Klasemen turnamen</strong> di HP admin untuk melihat bagan. Tekan <strong>Main lagi</strong> untuk rotasi tim otomatis. Klasemen menentukan tim final. Jika final seri, ulangi ronde. Pergantian peserta atau keluar dari ruang mengakhiri turnamen.</p>
<h3>Setelah ronde</h3>
<p>Buka <strong>Laporan</strong> untuk melihat performa atau membagikan kartu skor. P95 menunjukkan batas 95% ping tercepat. Jitter dihitung dari rata-rata perubahan antarbalasan. Sampel admin berasal dari tamu paling lambat pada tiap pengukuran. Cek juga persentase ping di bawah 60 ms di HP tamu.</p>
<p>Untuk <strong>Replay 2D</strong>, setiap pemain harus menyetujui <strong>Fitur → Replay 2D</strong> di lobi Siang + GPS setelah peserta dan aturan ditentukan. Izin berlaku satu ronde dan dapat dicabut di lobi. Setelah pertandingan, ketuk <strong>Laporan → Replay 2D</strong>. Ketuk peta untuk jeda atau lanjut, geser untuk mencari. Utara ada di atas. Peta memakai perkiraan posisi relatif, tanpa video kamera. Data peta hanya ada di memori sampai keluar dari hasil atau memilih Hapus. Kartu skor dan catatan uji tidak menyertakan lintasan.</p>
<p>Di beranda, ketuk <strong>Karier +</strong>. Misi berganti setiap tanggal lokal dan memberi 40 XP sekali sehari. Pencapaian baru memberi 15 XP. Battle Pass gratis membuka warna senjata sampai level 10 tanpa mengubah kekuatan. Statistik mencatat kemenangan, KO, gugur, senjata awal favorit dan perkiraan jarak dari langkah yang tercatat.</p>
<p><strong>Catatan uji</strong> mati secara bawaan. Bila diaktifkan, maksimal 20 ringkasan disimpan lokal termasuk ronde terputus. Isinya antara lain versi, jalur, jumlah pemain, tembakan, ping, galat GPS, baterai, dan suhu. Laporan yang dibagikan menambahkan model HP dan versi Android. Tidak ada koordinat atau PIN. Matikan pencatatan atau hapus riwayat dari menu tersebut.</p>
<h3>Zona bom dan radar di 13.2</h3>
<p>Di pertandingan <strong>Siang + GPS</strong>, bidik lawan lalu gunakan Bom, EMP, atau Tembus. Zona beradius 5 meter tetap di posisi awal sasaran. Ledakan terjadi 5 detik setelah HP admin menerima lemparan. Pelempar dan rekan satu tim tidak terkena. Tanpa GPS, jeda untuk sasaran terkunci tetap 1,45 detik.</p>
<p>Perhatikan radar. Merah berarti masih di dalam zona lawan, hijau berarti di luar, dan kuning menandai batas yang belum pasti. Zona sendiri bergaris biru muda putus-putus. Arahkan kamera sedikit ke bawah saat berdiri diam. Garis bisa bergeser atau menghilang jika GPS atau kompas kurang akurat. Gunakan lapangan datar bebas rintangan dan hentikan gerakan saat memeriksa layar.</p>
<h3>HP wasit opsional</h3>
<p>Di Wi-Fi lokal, admin mengetuk <strong>+ Undang → Aktifkan wasit</strong>. Pada HP tambahan pilih <strong>Masuk sebagai wasit</strong> di beranda lalu masukkan IP admin dan PIN wasit enam digit. Wasit melihat skor, KO terakhir dan bisa menjeda ronde. Admin yang melanjutkan. Ketuk PIN wasit di undangan untuk memutus akses.</p>
<p>Angka posisi timur/utara dari pusat arena hanya muncul saat semua pemain memberi izin di lobi lewat <strong>Cara main → Peta wasit</strong>. Izin ini untuk ruang yang sedang digunakan dan bisa dibatalkan di lobi. Peta wasit terpisah dari pertukaran lokasi antarpemain saat menggunakan GPS. Gunakan jaringan pribadi bersama teman tepercaya.</p>
<h3>Jika memakai internet</h3><ol><li>Di semua HP, pilih <strong>Online → Server → Otomatis</strong>. Jalankan <strong>Uji online</strong>. Tes ini membuat dua koneksi dari satu HP, menyimulasikan konfirmasi bidikan, mencoba satu tembakan, lalu memeriksa pemulihan skor setelah sambung ulang.</li>
<li>Admin menekan <strong>Buat ruang online → + Undang</strong>. Teman menekan <strong>Gabung dengan QR</strong>. Jika kamera sulit membaca, ketuk kode di HP admin untuk menyalin 16 karakter. Bagikan hanya kepada teman bermain.</li>
<li>Di <strong>Mode &amp; aturan</strong>, pilih kategori dan nama mode. Ketuk <strong>Cara main</strong> untuk melihat cara menang. Di tab <strong>Ronde</strong>, atur durasi, nyawa dan skill. Tekan <strong>Terapkan</strong> sebelum semua memilih siap.</li>
<li>Buka <strong>Skill &amp; item</strong> atau <strong>Class &amp; alat</strong>. Ketuk nama untuk membaca. Tombol <strong>Pakai</strong> menyimpan pilihan. Gunakan <strong>Selesai</strong> untuk kembali. Pilihan terkunci tetap bisa dibaca.</li>
<li>Buka <a href="#uji">Kalibrasi dan uji bidik</a>, lalu ketuk <strong>Saya siap</strong>. Admin menunggu centang dan waktu respons setiap HP sebelum menekan <strong>Mulai ronde</strong>. Coba satu tembakan dan bandingkan skor kedua HP.</li></ol>
<aside><strong>Ruang tidak ditemukan?</strong> Minta admin memilih <strong>Online → Server → Pijar HTTPS</strong>, menjalankan Uji online, lalu membuat ruang baru. Pindai QR terbaru. <a href="https://pijar-lintas-4c55.workspace-tt-5801.chatgpt.site" rel="noreferrer">Uji jalur Pijar di peramban</a> memeriksa pertukaran pesan saja. Uji di dalam game juga memeriksa skor dan sambung ulang. Bila hasilnya lambat, coba Otomatis atau gunakan satu hotspot dengan Wi-Fi lokal di semua HP.</aside>
<h2>Jalur cepat dan grafik ping</h2>
<h3>Server Vercel pribadi</h3><p>Semua HP perlu versi 13.2. Buka <strong>Online → Server → Vercel</strong>. Masukkan domain produksi server dan kunci grup PIJAR_KEY yang diberikan admin. Jangan gunakan kata sandi Redis. Pilih Simpan, lalu Uji online. Untuk menghapus alamat dan kunci di HP, pilih Lupakan.</p>
<p>Uji online memakai dua koneksi di satu HP. Lihat median, puncak dan berapa dari 12 balasan yang di bawah 60 ms. Untuk memeriksa rute internet antarpemain, gunakan kode ruang biasa, lalu buka Kalibrasi di HP tamu. Setelah enam sampel, angka seperti <strong>42 ms • 11/12 &lt;60</strong> berarti 11 dari 12 sampel terakhir di bawah 60 ms. Perhatikan juga grafik saat main. Koneksi bisa terputus sebentar saat fungsi Vercel mencapai batas 300 detik dan game menyambung ulang.</p><h3>Hotspot dan grafik</h3>
<p>Pakai satu jaringan sebelum admin membuat ruang. Di Online, undangan QR dapat menawarkan jalur LAN langsung jika alamat lokal HP admin terdeteksi. Jika QR sulit dibaca, admin bisa mengetuk <strong>Salin undangan Wi-Fi cepat</strong> saat tersedia. Kirim hanya ke teman tepercaya karena undangan memuat IP lokal dan kode. Di mode Online, pilih <strong>Masukkan kode ruang</strong>, tempel seluruh teks di layar Gabung online, lalu tekan <strong>Gabung</strong>. Kode 16 karakter biasa memakai internet. Bila jalur langsung putus, game mencoba memulihkan koneksi lewat perantara. Gunakan <strong>Wi-Fi lokal</strong> untuk bermain tanpa internet. Matikan isolasi klien di hotspot pribadi bila HP tidak bisa saling terhubung.</p>
<p><strong>POCO X3 NFC</strong> · Sebagai titik awal, coba 720p, deteksi seimbang, efek sedang dan target 45 FPS. Di Grafis &amp; suara ketuk tombol Kamera untuk mengganti resolusi atau kecepatan deteksi. Buka kembali kamera agar resolusi terdekat diterapkan. Angka FPS menunjukkan laju gambar antarmuka, Bat menunjukkan suhu baterai bila tersedia. Mode hemat membatasi beban saat HP panas.</p>
'''+shot('OUTDOOR','Di Grafis & suara, ketuk Kamera untuk menyesuaikan tampilan dan deteksi. Pilih Seimbang untuk mencoba.')+'''
<p>Ikon matahari membuka pengaturan tampilan. Kepekatan panel mulai dari 10% dan bisa dijadikan 0%. Aktifkan <strong>Grafik ping</strong> untuk melihat 18 sampel terakhir. Di HP tamu angka menunjukkan waktu bolak-balik ke admin. Admin melihat nilai tertinggi yang dilaporkan tamu. Biru hingga 150 ms, kuning hingga 320 ms, merah di atasnya. Garis putus atau tanda — menunjukkan data belum tersedia atau sudah lama.</p>
<h2 id="bidik">Bidik tanpa senter</h2>
<p>Untuk main di lapangan, pilih <strong>Siang + GPS</strong>, termasuk saat berdua. Saat membidik, usahakan tubuh terlihat utuh dan jangan berdiri segaris. Jika nama atau tim meleset, hentikan ronde dan ulangi kalibrasi.</p>
<p><strong>Duel pertama</strong> · Coba Solo → Free for All selama 3 menit dengan 3 nyawa. Dalam mode Siang biasa, kamera menganggap satu tubuh yang terlihat sebagai lawan. Gunakan tempat pribadi tanpa orang lain. Untuk menambah pemeriksaan posisi, pilih <strong>Ronde → Pengenalan → Siang + GPS</strong>.</p>
<p><strong>Grup atau kategori Lapangan</strong> · Di setiap HP buka Kalibrasi → Aktifkan GPS. Beri izin lokasi presisi selama bermain. HP membagikan perkiraan posisi dalam petak kepada peserta ruang. Bagikan QR hanya kepada teman. Kamera diproses di HP. Pijar HTTPS meneruskan paket permainan terenkripsi yang bisa diambil selama delapan detik. Entri lama dibersihkan bertahap saat ada kiriman baru.</p>
'''+shot('DAY','Simulasi kalibrasi. Angka di bagian Tubuh menunjukkan deteksi tubuh. Cek nomor pemain di Identitas.')+'''
<p>Berdiri menyebar sekitar 12–18 m dari admin untuk percobaan awal. Admin menekan <strong>Uji 30 dtk</strong>. Tamu membidik admin. Admin mengikuti nomor yang ditampilkan. Tahan kamera sampai lima pembacaan konsisten. Periksa label kawan dan lawan secara bergantian.</p>
<p>Penanda biru menunjukkan kawan. Merah menunjukkan lawan yang terkunci. Jika dua orang berpapasan atau segaris, berhenti dan tunggu sampai nomor target benar. Kamera menyesuaikan kontras untuk deteksi tubuh jika Kontras otomatis aktif. Saat identitas atau jalur gerakan berubah, game memeriksa ulang beberapa gambar baru.</p>
<p>Game mencocokkan deteksi tubuh dengan posisi HP dan arah kompas saat gambar diambil. Ketika sasaran kecil, kamera dapat memeriksa bagian tengah lagi pada pembesaran 2× saat deteksi Seimbang atau Cepat aktif dan HP tidak dalam mode hemat. Tunggu beberapa gambar stabil. Jika tertulis <strong>Tunggu GPS baru</strong>, diam dulu. Jika dua pemain segaris, bergeserlah ke samping. Jauhi benda logam besar bila arah kompas meleset.</p>
<p>Kamera tidak mengenali wajah. Orang yang berdiri di arah yang sama dengan pemain bisa keliru dikenali. Gunakan lapangan khusus dan hindari orang yang tidak bermain.</p>
<h2 id="uji">Uji bidik bergantian</h2>
<p>Ketuk <strong>Fitur → Panduan tiga langkah</strong> di lobi. Untuk memanfaatkan warna baju, setiap pemain perlu melakukan Uji bidik terhadap teman satu tim dan lawan satu per satu. Setelah ada konfirmasi, satu kategori warna baju yang cukup jelas disimpan sementara di memori HP pembidik. Foto dan sampel warna tidak dikirim. Saat daftar pemain berubah atau keluar ruang, data warna dihapus.</p>
<p>Warna baju tidak menentukan tim. Saat posisi dan arah mengarah ke satu orang tetapi warna yang jelas cocok dengan satu pemain lain yang sudah dikalibrasi, game menahan bidikan. Ubah sudut lalu coba lagi. Warna serupa, kelabu, terlalu gelap, terang, atau bercampur bisa diabaikan. Ulangi konfirmasi jika berganti baju atau cahaya berubah. Dalam mode Senter, sinyal lampu tetap diperlukan.</p>
<ol><li>Misalnya, P1 membidik P2. Di <strong>Kalibrasi</strong>, cek nomor yang muncul lalu tekan <strong>Uji bidik P2</strong>. P2 cukup berada di lobi atau layar Kalibrasi.</li>
<li>Di HP P2 muncul permintaan selama 10 detik. Lihat langsung siapa yang membidik. Tekan <strong>Ya, benar</strong> jika tepat. Jika P1 ternyata membidik orang lain, pilih <strong>Bukan saya</strong>.</li></ol>
'''+shot('ASK','Layar P2 saat menerima permintaan dari P1. Uji ini tidak memakai peluru dan tidak mengubah skor atau nyawa.')+'''
<p>P1 menunggu balasan hingga 12 detik. Jika tidak ada jawaban, cek versi dan koneksi, lalu ulangi. Setelah dikonfirmasi, gantian P2 yang membidik. Angka seperti <strong>Uji bidik 1/3</strong> berarti satu dari tiga teman sudah menjawab benar di HP ini. Mengubah aturan atau susunan pemain menghapus hasil uji.</p>
<p><strong>Untuk empat pemain</strong> · Coba Team Deathmatch 2 lawan 2. Matikan Friendly fire. Dengan tim awal, P1 akan melihat P3 sebagai Kawan dan P2 sebagai Lawan. Lakukan uji ke keduanya. Sesudah uji, coba satu ronde singkat dan cocokkan hasilnya.</p>
<p>Jika dua orang segaris, GPS meleset, atau kompas tidak stabil, bidikan dapat tertahan atau salah. Berhenti, ubah sudut dan ulangi kalibrasi. Di dalam ruangan, coba duel Siang biasa. Berjalan perlahan di area yang sudah diperiksa dan jangan berlari sambil melihat layar.</p>
'''+shot('LAPANGAN','Simulasi menu Lapangan. Semua mode di kategori ini memerlukan GPS, termasuk saat berdua.')+'''
<p>Admin berdiri di tengah arena dan memilih radius 20–45 m. Pastikan seluruh area aman. Peta menghadap utara. Tunggu di setiap tujuan sampai GPS mencatatnya. Untuk memindahkan peta, buka Susun tombol → Tanding → Peta arena.</p>
<h2 id="cari">Cari panduan</h2>
<label for="q">Nama atau efek</label><input type="search" id="q" placeholder="Coba rudal, pulih, VIP atau GPS" autocomplete="off"><div id="status"><output id="found" for="q"></output><button id="clear" type="button">Hapus pencarian</button></div>
<main><article id="mode"><h2>28 mode</h2><p>Pilih nama untuk membaca tujuan dan tips. KO berarti pemain gugur. HP menunjukkan sisa kesehatan.</p>'''+''.join(modes)+'''</article>
<article id="skill"><h2>32 skill</h2><p>Setiap pemain membawa satu skill jika admin mengaktifkannya. Jeda di sini memakai aturan 100%. Jika Misi langkah aktif, skill aktif umumnya memakai 30 stamina. Black Market memakai 40 stamina. Skill pasif bekerja otomatis.</p>'''+shot('USE','Simulasi pilihan skill. Rudal masih dipakai. Tekan Pakai Macet untuk menggantinya.')+''.join(skills)+'''</article>
<article id="alat"><h2>Peralatan &amp; event</h2><p>Pilih satu jenis bom dan satu obat. Asap dan Tameng otomatis dibawa di mode biasa. Hot Potato, Traitor, Assassin dan One in the Chamber menonaktifkan item dan skill. Battle Royale membatasi item ke satu bom dan medis.</p>'''+''.join(extra)+'''</article></main>
<footer><a href="#atas">Kembali ke atas ↑</a><p>SANSGAME STATION · Pijar Arena 13.2 · Gambar berasal dari simulasi antarmuka. Hasil sensor di lapangan bergantung pada HP dan lingkungan.</p></footer>
<script>
const $=id=>document.getElementById(id),entries=[...document.querySelectorAll("details")];
const checks=[...document.querySelectorAll(".cek input")];
function periksa(){
 const n=checks.filter(e=>e.checked).length;
 $("bar").value=n;
 $("jumlah").textContent=n+" dari "+checks.length+" diperiksa";
 $("pesan").textContent=n===checks.length?"Semua langkah sudah kamu cek. Saat menambah pemain, ulangi uji bidik setelah tim dibagi.":"Jika ada yang gagal, ulangi langkah itu sebelum menambah pemain.";
}
for(const e of checks)e.addEventListener("change",periksa);
$("ulang").onclick=()=>{for(const e of checks)e.checked=false;periksa()};periksa();
function filter(){
 const q=$("q").value.trim().toLowerCase();let count=0;
 for(const e of entries){e.hidden=!e.textContent.toLowerCase().includes(q);e.open=Boolean(q)&&!e.hidden;if(!e.hidden)count++}
 for(const s of document.querySelectorAll(".part,article"))s.hidden=!s.querySelector("details:not([hidden])");
 $("found").textContent=count?count+" entri"+(q?" sesuai":" tersedia"):"Tidak ditemukan. Coba istilah lain.";
}
$("q").addEventListener("input",filter);
$("clear").onclick=()=>{$("q").value="";filter();$("q").focus()};
document.querySelectorAll("nav a").forEach(a=>a.addEventListener("click",()=>{$("q").value="";filter()}));filter();
</script></body></html>'''
doc=re.sub(r'Isi ulang (\d)\.(\d+)',r'Isi ulang \1,\2',doc)
assert doc.count('<details>')==99,doc.count('<details>')
from fieldguide import render
doc=render(doc)
Path('tmp/Pijar-Arena-13.2-Panduan.html').write_text(doc)
