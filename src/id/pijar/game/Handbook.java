package id.pijar.game;

/** Copy presented to the players. Array indices are the stable protocol IDs in Room. */
final class Handbook {
    static final String[] WIN={
        "Biru dan Merah berbagi HP di tim masing-masing. Tim dengan poin terbanyak menang.",
        "Kumpulkan KO bersama tim. Jika jumlah KO sama, tim dengan poin lebih tinggi menang.",
        "Semua pemain adalah lawan. Bertahan dan raih KO terbanyak. Poin memecah seri.",
        "Zombie mengubah pemain yang gugur. Manusia menang jika ada yang bertahan sampai akhir.",
        "Jatuhkan VIP lawan. Bila waktu habis, tim dengan sisa HP VIP lebih banyak unggul.",
        "Semua punya satu nyawa, bom dan medis. Jadilah pemain terakhir yang bertahan.",
        "Setiap KO mengganti senjata. Raih 10 KO lebih dulu untuk menang.",
        "Pemain teratas jadi buronan. KO buronan memberi 50 poin ekstra. Kumpulkan poin terbanyak.",
        "Pelari punya 10 detik untuk bersembunyi. Pemburu harus menemukan dan mengalahkan semua pelari.",
        "Tembak pemain lain untuk mengoper bom. Setelah 14 detik, pemegangnya kehilangan satu nyawa.",
        "Di zona yang disepakati, ketuk Kuasai tiap 5 detik. Jika timmu sendirian, dapat 1 poin per detik.",
        "Ambil 8 langkah, bidik kawan lalu ketuk Oper. Tim dengan operan terbanyak menang.",
        "Penyusup harus mengalahkan semua warga. Warga menang jika penyusup gugur atau waktu habis.",
        "Kalahkan raksasa dengan 350 HP bersama timmu. Raksasa menang jika bertahan sampai akhir.",
        "Hanya kontrak di layar yang bisa ditembak. Tiap KO memberi target baru. Raih KO terbanyak.",
        "Setelah KO, bidik lagi pada 1× dalam 9,5 detik lalu ketuk Konfirmasi. Raih konfirmasi terbanyak.",
        "Manusia yang gugur menjadi zombie. Zombie makin kuat tiap 30 detik. Bertahan sampai waktu habis.",
        "Ambil bendera di markas lawan. Bawa pulang ke markas timmu untuk mencetak satu poin.",
        "Jaga A, B atau C tanpa lawan di sana. Setiap titik yang dikuasai memberi satu poin per detik.",
        "VIP mulai di markas tim lalu ke markas lawan. Saat tiba, satu pengawal harus berjarak maksimal 8 m.",
        "Kumpulkan paket emas terbanyak. Cek peta lagi setelah tiap paket diambil karena lokasinya berubah.",
        "Ambil koper di tengah lalu bawa ke markas timmu. Jika pembawa gugur, koper kembali ke tengah.",
        "Agen mengambil data di tengah lalu ke utara. Penjaga harus mencegahnya sampai waktu habis.",
        "Menang dengan mengantar paket terbanyak ke markas tim.",
        "Tim dengan waktu penguasaan zona terlama menang.",
        "Akumulasi detik sebagai raksasa paling lama menang.",
        "Pemain dengan KO terbanyak menang.",
        "Kumpulkan KO terbanyak menggunakan pistol satu peluru."};
    static final String[] TIP={
        "P1, P3 dan P5 satu tim. Kerusakan yang kamu terima ikut mengurangi HP rekan.",
        "Jika nyawa terbatas, bidik kawan yang baru gugur pada nyawa terakhir untuk menolongnya.",
        "Cocok untuk duel. Di mode Siang berdua, pastikan hanya lawanmu yang ada di arena.",
        "Satu pemain mulai sebagai zombie. Zombie yang gugur bangkit kembali.",
        "Periksa peran saat mulai. Lindungi VIP sendiri meskipun ada lawan yang mudah diserang.",
        "Tanpa asap, tameng atau alat taktis. Simpan medis sampai HP berkurang.",
        "Mulai dari pistol. Daftar larangan senjata admin tidak berlaku di sini.",
        "Lihat siapa yang memimpin poin. Target buronan dapat berubah selama ronde.",
        "Selama hitung mundur awal, pandangan pemburu tertutup dan serangan belum aktif.",
        "Waktu bom terus berjalan saat dioper. Sisakan setidaknya 1,1 detik untuk mengoper lagi.",
        "Sepakati batas zona bersama. Skor berhenti saat kedua tim berada di dalam zona.",
        "Butuh minimal dua orang per tim. Jika pembawa gugur, kawan mengambil alih.",
        "Peran dirahasiakan. Warga yang salah menembak kawan kehilangan hingga 25 HP.",
        "Raksasa juga bisa menang dengan mengalahkan seluruh skuad sebelum waktu habis.",
        "Cek nomor target setelah tiap KO. Pemain lain punya kontrak masing-masing.",
        "Jaga jarak aman. Tubuh lawan harus mengisi minimal 42% tinggi kamera untuk konfirmasi.",
        "Jaga kawan tetap hidup. Tambahan daya zombie naik 3 tiap 30 detik, maksimum 18.",
        "Diam sejenak saat tiba di titik. Bendera hilang jika pembawanya gugur.",
        "Utara ada di atas peta. Bagi tim untuk menjaga lebih dari satu titik sekaligus.",
        "Butuh dua orang per tim. Tunggu GPS mencatat titik awal sebelum bergerak bersama.",
        "Main sendiri-sendiri. Tanda + menunjukkan suplai tambahan.",
        "Hanya satu orang membawa koper. Lindungi pembawa sampai kembali ke markas sendiri.",
        "Peran dibagikan saat mulai. Agen harus singgah di pusat sebelum ke titik utara.",
        "Ikuti titik emas, diam hingga paket terambil lalu kembali ke markas. Lokasi pengambilan berpindah. Jika gugur, ambil paket baru.",
        "Zona bergeser setiap 20 detik. Tanpa lawan di zona, tim mendapat satu poin per detik.",
        "Raksasa mendapat 160 HP. Kalahkan dia untuk mewarisi gelar. Skor menjadi penentu jika waktu seri.",
        "Mulai detik ke-14, informasi target dan skor menghilang 6 detik setiap 20 detik. Kamera dan verifikasi bidikan tetap bekerja.",
        "Satu hit sah memberi KO kecuali saat target kebal. Setelah meleset, tunggu 6 detik. Tanpa class, item maupun skill."};
    static final String[] GROUP={"Serang","Bertahan","Bantuan","Taktik","Lapangan"};
    static final int[][] PICKS={{3,5,6,14,20,25,13,24},{1,2,8,10,12,21,22},{0,4,7,15,19,23,26},{9,11,16,17,18},{27,28,29,30,31}};
    static int group(int skill){
        for(int g=0;g<PICKS.length;g++)for(int k:PICKS[g])if(k==skill)return g;
        throw new IllegalArgumentException("skill");
    }
    static boolean passive(int k){return k==12||k==19||k==24;}
    static String target(int k){
        switch(k){
            case 3:case 6:case 14:case 16:case 25:case 27:return "Bidik satu lawan";
            case 15:case 26:return "Bidik satu rekan";
            case 1:case 2:case 8:case 21:return "Untuk tim sendiri";
            case 5:case 11:case 18:return "Semua lawan";
            case 28:return "Di sekitarmu";
            case 29:case 30:return "Peta arena";
            default:return "Diri sendiri";
        }
    }
    static final String[] USE={
        "Tekan saat peluru hampir habis atau ketika sedang mengisi ulang.",
        "Aktifkan sebelum tim menerima serangan. Di mode solo, hanya kamu yang terlindungi.",
        "Pakai saat tim terkena asap, Gelap, Macet atau EMP. Kerusakan awal tetap masuk.",
        "Lawan bisa lolos dengan 14 langkah di tempat atau 6 ketukan bergantian. Sisa ronde harus lebih dari 14 detik.",
        "Gunakan setelah terluka. Di Klasik, HP yang dipulihkan adalah HP tim.",
        "Tekan saat pandanganmu jelas. Lawan yang dilindungi tameng bisa lolos.",
        "Kunci dulu. Lawan masih bisa mengisi ulang dan memakai perlengkapan.",
        "Gunakan setelah item terpakai. Urutannya bom, asap, tameng lalu medis.",
        "Tekan ketika ada peringatan bom atau rudal masuk. Tidak perlu membidik.",
        "Gunakan untuk berpindah. Serangan yang sudah diluncurkan tetap bisa mengenai kamu.",
        "Aktifkan saat diserang. Pantulan menyisakan sedikitnya 1 HP bagi penyerang.",
        "Tekan saat bidikan jelas. Efek yang sudah aktif tetap berjalan.",
        "Aktif otomatis saat serangan seharusnya menghabiskan HP. Hanya sekali per ronde.",
        "Serang selama efek aktif. HP tidak bisa melebihi batas awal.",
        "Gunakan saat lawan masih menembak. Tidak bekerja jika dia sedang mengisi ulang.",
        "Kunci rekan yang terluka dan masih hidup. Rekan dengan HP penuh tidak memerlukan bantuan.",
        "Target menerima peringatan selama sekitar 3 detik. Tidak ada ledakan.",
        "Tekan sebelum menembak. Suara dari HP milikmu diredam sementara.",
        "Kamu tetap bermain. Pengumuman palsu hanya muncul di layar lawan.",
        "Saat nyawa terakhir habis, ambil 6 langkah di tempat dalam 12 detik. Sekali per ronde.",
        "Aktifkan sebelum menembak. Perhatikan sisa peluru karena lebih cepat habis.",
        "Tekan saat tim diserang. Di mode solo, hanya kamu yang terlindungi.",
        "Bisa dipakai saat terkena EMP. Juga menghapus gas, ranjau dan gangguan bidikan.",
        "Butuh 40 stamina. Bergerak dengan langkah teratur untuk mengisinya kembali.",
        "Otomatis aktif saat HP sangat rendah. Efek berhenti setelah HP pulih melewati ambang.",
        "Bidik lawan yang masih punya peluru. Jumlah yang hilang bergantung kapasitas magazen.",
        "Gunakan sebelum rekan gugur. Ia bertahan dengan 1 HP jika terkena serangan fatal. Sekali per ronde.",
        "Setelah 8 detik, lawan dalam jarak 8 m dari titik awal terkena 38 daya dasar. Mereka bisa menjauh.",
        "Pusat efek ikut bergerak bersamamu. Lawan bisa menjauh dari radius 10 m.",
        "Tekan lalu pindah posisi. Jejak palsu tetap berada di lokasi awal.",
        "Periksa peta setelah menekan tombol. Lawan yang bersembunyi dari kuncian tidak terlihat.",
        "Aktifkan dalam 10 detik setelah rekan gugur. Efek hanya untuk tembakanmu."
    };
    static final String[] JOB={
        "Lama isi ulang berkurang 15%. Cocok untuk senjata dengan magazen besar.",
        "Tolong kawan yang gugur dalam 3 detik. Berlaku di TDM dengan nyawa terbatas dan Protect the VIP.",
        "Setiap langkah memulihkan 8 stamina. Cocok untuk misi langkah dan Black Market.",
        "Dapat tambahan 15 HP, kecuali saat berbagi HP di Klasik atau menjadi raksasa.",
        "Goyangan berkurang saat memakai scope senapan bidik. Daya tembak tetap sama.",
        "Dapat satu pemakaian alat taktis ekstra selama mode mengizinkan alat.",
        "Pada mode Lapangan, lihat posisi lawan yang terlihat radar selama 2 detik setiap 20 detik.",
        "Setiap KO yang kamu raih mengisi magazen semua rekan yang masih aktif dalam mode dua tim."};
    static final String[] TOOL={
        "Bidik lawan. Pandangannya gelap dan terdengar denging selama 1,2 detik.",
        "Bidik lawan. Gas mengurangi 5 HP per detik hingga 5 kali. Target bisa lepas dengan 4 langkah.",
        "Di Lapangan, pasang di posisimu. Aktif setelah 2,2 detik hingga detik 30. Memberi 26 damage pada satu lawan dalam 4,5 m. Mode lain, bidik lawan lalu tunggu 3 langkah.",
        "Pulihkan hingga 45 stamina sendiri. Gunakan setelah stamina berkurang.",
        "Serap hingga 25 poin kerusakan berikutnya. Tidak bisa ditumpuk.",
        "Bidik kawan yang baru gugur, tekan alat dan tahan bidikan selama 1,5 detik untuk menolongnya.",
        "Bidik lawan untuk menyembunyikan informasi pertandingan di layarnya selama 6 detik."
    };
    static final String[] EVENT={
        "Tembakan memberi dua kali daya selama 10 detik.",
        "Pakai pistol selama 10 detik. Perlu pistol diizinkan dan mode selain Gun Game.",
        "Amunisi tidak berkurang selama 8 detik.",
        "Skor dan informasi lawan hilang selama 10 detik. Kamera tetap terlihat.",
        "Ambil 6 langkah dalam 12 detik untuk mendapat satu hadiah.",
        "Saat imbang dengan dua pemain aktif, lanjut 30 detik dengan satu nyawa. Tidak berlaku di Lapangan.",
        "Aktivasi skill baru berhenti selama 15 detik."
    };
    static String rules(int tab,int mode){
        if(tab==0)return Room.MODES[mode]+"\n"+WIN[mode]+"\n\n"+TIP[mode]+"\n\n"+(Room.outdoor(mode)?"GPS presisi di setiap HP. Pusat arena mengikuti posisi admin saat mulai. Tunggu di tujuan sampai peta berubah.":"Siang memakai kamera untuk duel. Mulai tiga pemain, aktifkan GPS presisi di setiap HP.")+"\n\nPilih kategori lalu nama mode. Hanya Terapkan yang mengubah lobi.";
        if(tab==1)return "Durasi dan nyawa\nPakai tombol − dan +. Beberapa mode memiliki jumlah nyawa tetap. Waktu respawn adalah jeda untuk kembali setelah KO.\n\nSkill dan langkah\nSkill memberi satu kemampuan pilihan per pemain. Misi langkah menambah tantangan gerak dan stamina. Jeda 75% mempercepat pemakaian ulang, 125% memperlambat.\n\nPengenalan\nSiang tanpa senter. GPS otomatis untuk grup. Pilih Siang + GPS untuk duel dengan posisi. Di Lapangan wajib GPS, radius diukur dari posisi awal admin.\n\nTurnamen\nBest of 3 perlu 2 kemenangan. Best of 5 perlu 3 kemenangan.";
        if(tab==2)return "Class memberi bonus otomatis. Class unik membatasi satu pemain per class di setiap tim.\n\nKetuk nomor untuk memindahkan pemain. Acak tim menyeimbangkan jumlah anggota. Reset mengembalikan nomor ganjil ke Biru dan genap ke Merah.\n\nFriendly fire membuat tembakan ke teman mengurangi HP kawan dengan separuh daya dan menyisakan minimal 1 HP. Bom tetap hanya untuk lawan.";
        if(tab==3){
            StringBuilder b=new StringBuilder("Nyalakan Event acak lalu pilih kejadian yang boleh muncul setiap 45–60 detik. Coba ronde 2 menit atau lebih.");
            for(int i=0;i<EVENT.length;i++)b.append("\n\n").append(Room.EVENT[i]).append("\n").append(EVENT[i]);
            return b.toString();
        }
        return "Ketuk nama senjata untuk mengizinkan atau melarangnya. Biru muda berarti boleh dipakai. Sisakan minimal satu senjata.\n\nGun Game selalu memakai semua senjata secara bergantian. Di mode biasa, admin dapat memberi 1–3 bom per pemain. Battle Royale hanya memberi satu bom. Hot Potato, Traitor dan Assassin tidak memakai item.";
    }
}
