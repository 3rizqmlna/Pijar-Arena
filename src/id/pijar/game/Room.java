package id.pijar.game;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Private 2–6 player rooms. One host owns the game clock, health and scoring. */
public final class Room implements Closeable {
    public interface Receiver { void onEvent(String line); }
    static final int PORT=39372;
    static long now(){return System.nanoTime()/1000000L;}
    public static String addresses(){
        ArrayList<String> addrs=new ArrayList<>();
        try {
            Enumeration<NetworkInterface> is=NetworkInterface.getNetworkInterfaces();
            while(is.hasMoreElements()){
                NetworkInterface n=is.nextElement();
                try{if(!n.isUp()||n.isLoopback()||n.isPointToPoint())continue;}catch(Exception unavailable){}
                for(InetAddress a:Collections.list(n.getInetAddresses()))if(a instanceof Inet4Address && a.isSiteLocalAddress()){
                    if(n.getName().startsWith("wlan")||n.getName().startsWith("ap"))addrs.add(0,a.getHostAddress());
                    else addrs.add(a.getHostAddress());
                }
            }
        }catch(Exception ignored){}
        return String.join(",",addrs);
    }
    private static InetAddress address(String s) throws IOException {
        if(s==null||!s.matches("([0-9]{1,3}\\.){3}[0-9]{1,3}"))throw new IOException();
        String[] parts=s.split("\\.");
        byte[] bytes=new byte[4];
        for(int i=0;i<4;i++){
            int v=Integer.parseInt(parts[i]); if(v>255)throw new IOException();
            bytes[i]=(byte)v;
        }
        InetAddress a=InetAddress.getByAddress(bytes);
        if(!a.isSiteLocalAddress()&&!a.isLoopbackAddress())throw new IOException();
        return a;
    }
    final Receiver ui;
    private final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor();
    private final ExecutorService pool=Executors.newCachedThreadPool();
    private final Set<Socket> sockets=Collections.synchronizedSet(new HashSet<Socket>());
    private final AtomicInteger connections=new AtomicInteger();
    private volatile boolean closed=false;
    private volatile ServerSocket server;
    private volatile Peer upstream;
    volatile Match match;
    boolean preferVerifiedDuel,shortcut,localTest;
    void viaCode(String code,String ip){
        Relay.Path[] paths=Relay.routes(Relay.group(code));
        if(Relay.group(code)!=3&&(Nearby.local(ip)||localTest&&"127.0.0.1".equals(ip))){
            paths=Arrays.copyOf(paths,paths.length+1);
            paths[paths.length-1]=new Relay.Path(5,0,new Nearby(ip));
        }
        internet(false,code,new Relay(paths),-1);
    }
    Match createMatch(){
        Match next=new Match(ui);
        next.strictDuel=preferVerifiedDuel;
        return next;
    }
    volatile Online link;
    void internet(boolean admin,String code){internet(admin,code,-1);}
    void internet(boolean admin,String code,int preferred){
        internet(admin,code,new Relay(Relay.routes(admin?preferred:Relay.group(code))),preferred);
    }
    void internet(boolean admin,String code,Mqtt mqtt){
        internet(admin,code,new Relay(new Relay.Path(0,0,mqtt)),-1);
    }
    void internet(boolean admin,String code,Relay relay,int preferred){
        if(closed)return;
        Online o=new Online(this,admin,code,relay,preferred);link=o;
        pool.execute(()->o.connect(pool,clock));
    }
    private final SecureRandom rand=new SecureRandom();
    private String pin;
    public Room(Receiver receiver){ui=receiver;}

    private static String readLine(InputStream in) throws IOException {
        StringBuilder s=new StringBuilder();
        while(s.length()<512){
            int c=in.read();
            if(c<0)throw new EOFException();
            if(c=='\n')return s.toString();
            if(c<32||c>126)throw new IOException();
            s.append((char)c);
        }
        throw new IOException();
    }
    // Allow brief bursts (several shots, movement, sync and positions in one frame).
    // A sustained flood still costs the connection.
    static final class Budget {
        long at,credit=48000;
        Budget(long time){at=time;}
        boolean take(long time){
            credit=Math.min(48000,credit+Math.min(2000,Math.max(0,time-at))*32);
            at=time;credit-=1000;return credit>=0;
        }
    }
    private final class Peer implements Receiver {
        final Socket socket;
        final InputStream in;
        final OutputStream out;
        final BlockingQueue<String> pending=new ArrayBlockingQueue<>(112);
        Peer(Socket s) throws IOException {
            socket=s;s.setTcpNoDelay(true);s.setKeepAlive(true);s.setSoTimeout(6500);in=new BufferedInputStream(s.getInputStream());out=s.getOutputStream();
        }
        void start(){
            pool.execute(()->{
                try{
                    while(!closed&&!socket.isClosed()){
                        String m=pending.poll(2,TimeUnit.SECONDS);
                        if(m==null)continue;
                        if(pending.isEmpty()){sendNow(m);continue;}
                        StringBuilder burst=new StringBuilder(m);
                        for(int i=0;i<24&&burst.length()<8192;i++){
                            String line=pending.poll();if(line==null)break;
                            burst.append('\n').append(line);
                        }
                        sendNow(burst.toString());
                    }
                }catch(Exception ignored){}finally{drop(socket);}
            });
        }
        void sendNow(String line) throws IOException {out.write((line+"\n").getBytes(StandardCharsets.US_ASCII));out.flush();}
        public void onEvent(String line){if(!pending.offer(line))drop(socket);}
    }
    private void drop(Socket s){sockets.remove(s);try{s.close();}catch(IOException ignored){}}
    void fail(String cause){if(!closed){ui.onEvent("ERROR "+cause);close();}}
    public void host(){host(null);}
    void host(String testAddress){
        pool.execute(()->{
            try{
                pin=String.valueOf(1000+rand.nextInt(9000));String addrs=testAddress!=null?testAddress:addresses();
                if(addrs.isEmpty()){fail("wifi");return;}
                ServerSocket srv=null;
                // A new room may open while the previous accept thread is shutting down.
                for(int attempt=0;attempt<7;attempt++){
                    if(closed)return;
                    srv=new ServerSocket();server=srv;
                    if(closed){srv.close();return;}
                    try{srv.setReuseAddress(true);srv.bind(new InetSocketAddress(PORT),8);break;}
                    catch(BindException busy){srv.close();if(attempt==6)throw busy;Thread.sleep(70);}
                }
                if(closed)return;
                match=createMatch();match.local=true;ui.onEvent("ROOM 0 "+pin+" "+addrs);ui.onEvent(match.rule());
                clock.scheduleAtFixedRate(()->match.cycle(now()),0,125,TimeUnit.MILLISECONDS);
                while(!closed){
                    Socket s=srv.accept();InetAddress remote=s.getInetAddress();
                    if(closed || (!remote.isSiteLocalAddress()&&!remote.isLoopbackAddress()) || connections.get()>=8){s.close();continue;}
                    sockets.add(s);connections.incrementAndGet();pool.execute(()->serve(s));
                }
            }catch(Exception e){fail("host");}
        });
    }
    private void serve(Socket s){
        int id=-1;Peer peer=null;
        try{
            peer=new Peer(s);
            String hello=readLine(peer.in);
            if(hello.matches("REF [0-9]{6}")){
                if(!match.attach(peer,hello.substring(4))){peer.sendNow("ERROR pin");return;}
                peer.start();Budget watchBudget=new Budget(now());
                while(!closed){
                    String control=readLine(peer.in);
                    if(!watchBudget.take(now())||!match.watchControl(peer,control,now()))return;
                }
                return;
            }
            if(!hello.equals("PIJAR1D "+pin)){peer.sendNow("ERROR pin");return;}
            id=match.add(peer);
            if(id<0){peer.sendNow("ERROR full");return;}
            peer.start();
            Budget budget=new Budget(now());
            while(!closed){
                String msg=readLine(peer.in);
                long t=now();if(!budget.take(t))break;
                if(!msg.equals("PING"))match.command(id,msg,t);
            }
        }catch(Exception ignored){}finally{
            if(id>0)match.remove(id,peer);else if(peer!=null&&match!=null)match.detach(peer);drop(s);connections.decrementAndGet();
        }
    }
    String referee(boolean enable){
        if(match==null||!match.local)return "";
        return match.allowRef(enable?String.valueOf(100000+rand.nextInt(900000)):"");
    }
    void observe(String ip,String code){
        pool.execute(()->{
            Socket s=new Socket();sockets.add(s);
            try{
                if(closed||!code.matches("[0-9]{6}"))throw new IOException();
                s.connect(new InetSocketAddress(address(ip),PORT),4500);if(closed)return;
                Peer peer=new Peer(s);upstream=peer;
                peer.sendNow("REF "+code);peer.start();
                clock.scheduleAtFixedRate(()->peer.onEvent("PING"),1,1,TimeUnit.SECONDS);
                while(!closed){
                    String line=readLine(peer.in);
                    if(line.matches("BOARD( [0-9-]+){1,64}"))ui.onEvent(line);
                    else if(line.equals("ERROR pin")){fail("pin");return;}
                    else break;
                }
            }catch(Exception ignored){}finally{drop(s);fail("lost");}
        });
    }
    public void join(String ip,String code){
        pool.execute(()->{
            Socket s=new Socket();sockets.add(s);
            try{
                if(closed)return;
                if(!code.matches("[0-9]{4}")){fail("pin");return;}
                InetAddress addr;
                try{addr=address(ip);}catch(Exception e){fail("address");return;}
                s.connect(new InetSocketAddress(addr,PORT),4500);
                if(closed)return;
                Peer peer=new Peer(s);upstream=peer;
                peer.sendNow("PIJAR1D "+code);peer.start();
                clock.scheduleAtFixedRate(()->peer.onEvent("PING"),1,1,TimeUnit.SECONDS);
                boolean inRoom=false;
                while(!closed){
                    String line=readLine(peer.in);
                    if(line.startsWith("ERROR ")){fail(line.substring(6));return;}
                    if(!line.matches("[A-Z]+( [0-9-]+){0,80}"))continue;
                    if(line.startsWith("ROOM "))inRoom=true;
                    if(inRoom)ui.onEvent(line);
                }
            }catch(Exception e){fail(upstream==null?"join":"lost");}finally{drop(s);}
        });
    }
    public void send(String msg){
        if(closed||msg==null||msg.length()>28||link!=null&&(link.reconnecting||link.awaitingSlot))return;
        Match m=match;Peer p=upstream;
        if(m!=null)m.command(0,msg,now());else if(link!=null)link.send(msg);else if(p!=null)p.onEvent(msg);
    }
    public synchronized void close(){
        if(closed)return;closed=true;
        if(server!=null)try{server.close();}catch(IOException ignored){}
        if(link!=null)link.close();clock.shutdownNow();pool.shutdownNow();
        synchronized(sockets){for(Socket s:new HashSet<>(sockets))drop(s);}
    }
    // Item bits in each player's inventory. Effects are shared by the affected team.
    static final int FUSE=1450, SMOKE=4000, GUARD=3000, COOLDOWN=800;
    static final int SKILL_CD=18000, ROCKET_CD=24000;
    static final int BLACKOUT=1800,STALL=3000,RESPAWN=2200;
    static final String[] SKILL={"Kilat","Benteng","Jernih","Rudal","Pulih","Gelap","Macet","Pasok","Redam","Ghost","Reflect","EMP Wave","Last Stand","Vampire","Sabotase","Medics","Decoy","Dead Silence","Fake Death","Second Chance","Overdrive","Team Shield","Panic Button","Black Market","Berserker","Ammo Drain","Guardian Angel","Air Strike","EMP Dome","Hologram","Hunter Sense","Revenge"};
    static final String[] HELP={
        "Langsung isi penuh magazen.",
        "Tim menerima separuh kerusakan selama 3 dtk.",
        "Hapus semua gangguan dan kebal 4 dtk.",
        "Rudal memberi 46 daya setelah 14 detik.",
        "Pulihkan hingga 24 HP milikmu.",
        "Gelapkan layar semua lawan selama 1,8 dtk.",
        "Kunci senjata satu lawan selama 3 dtk.",
        "Kembalikan satu alat yang sudah terpakai.",
        "Batalkan semua bom dan rudal yang menuju tim.",
        "Hilang dari kuncian 3 dtk, berakhir saat menyerang.",
        "Pantulkan 30% selama 4 dtk, kecuali bom.",
        "Blokir skill aktif semua lawan selama 4 dtk.",
        "Pasif, bertahan dengan 1 HP sekali per ronde.",
        "Selama 5 detik, ubah 25% daya serangan menjadi HP.",
        "Paksa satu lawan mengisi ulang senjatanya.",
        "Bidik kawan untuk memulihkan hingga 32 HP.",
        "Kirim peringatan rudal palsu pada satu lawan.",
        "Redam suara senjata sendiri 6 detik.","Kirim kabar gugur palsu ke lawan.",
        "Sekali, 6 langkah saat gugur untuk kembali dengan 25 HP.","Tembak 25% lebih cepat selama 4 detik.",
        "Lindungi tim selama 2 detik.","Bersihkan gangguan pada dirimu.",
        "Tukar 40 stamina untuk pasokan acak.","Pasif, daya naik 20% saat HP di bawah 20%.",
        "Kurangi sepertiga magazen lawan.","Bidik kawan. Cegah satu KO dalam 10 detik.",
        "Serang area di sekitar posisi awal lawan.",
        "Blokir skill lawan di sekitarmu selama 5 detik.",
        "Buat jejak palsu di radar musuh selama 7 detik.",
        "Tampilkan posisi lawan selama 5 detik.",
        "Setelah rekan KO, daya naik 25% selama 6 detik."
    };
    static int cd(int skill){
        switch(skill){case 27:return 38000;case 28:return 30000;case 29:return 22000;case 30:return 34000;case 31:return 24000;case 17:return 18000;case 18:return 25000;case 19:case 24:return 0;case 20:return 24000;case 21:return 35000;case 22:return 24000;case 23:return 22000;case 25:return 21000;case 26:return 60000;case 9:case 10:case 13:return 24000;case 11:return 32000;case 12:return 0;case 14:return 21000;case 15:return 17000;case 16:return 16000;case 3:return ROCKET_CD;case 5:return 30000;case 6:return 22000;case 7:return 30000;case 8:return 20000;default:return SKILL_CD;}
    }
    static int stockBit(int bag){return Integer.lowestOneBit((~bag)&15);}
    static int bombPower(int kind){return kind==1?14:kind==2?22:40;}
    static final int HOT=9,HILL=10,RELAY=11,TRAITOR=12,BOSS=13,CONTRACT=14,CONFIRM=15,HORROR=16,
        FLAG=17,DOM=18,ESCORT=19,SCAVENGE=20,EXTRACT=21,SPY=22,SUPPLY=23,MOVING=24,CROWN=25,DARK=26,CHAMBER=27;
    static boolean outdoor(int m){return m>=FLAG&&m<=MOVING;}
    static int radius(int z){return 20+z*5;}
    static final String[] JOB={"Assault","Medic","Scout","Defender","Sniper","Engineer",
        "Recon",
        "Support"};
    static final String[] PASSIVE={"Isi ulang 15% lebih cepat","Revive dalam 3 detik","Pulih 8 stamina tiap langkah","Tambahan 15 HP","Scope lebih stabil","Satu alat taktis ekstra",
        "Pindai radar 2 detik tiap 20 detik",
        "KO mengisi magazen rekan setim"};
    static final String[] TOOL={"Flashbang","Gas","Ranjau","Adrenalin","Pelat","Defib","Jammer"};
    static final String[] TIP={"Gelapkan bidikan lawan 1,2 dtk","5 HP per detik. Lolos dengan 4 langkah","Lapangan • Pasang di lokasi. Lainnya • 3 langkah","Tambah 45 stamina","Serap hingga 25 damage","Revive rekan dalam 1,5 dtk","Sembunyikan informasi lawan 6 dtk"};
    static final String[] EVENT={"Damage 2×","Pistol saja","Peluru bebas","Blackout","Hujan suplai","Sudden Death","Tanpa skill"};
    static final String[] FIELD={"Tengah lapangan","Dekat pohon","Garis putih","Dekat bangku","Lingkaran tengah","Titik pilihan admin"};
    static final String[] BRIEF={"Kumpulkan poin dengan tim. HP dipakai bersama.","Kumpulkan KO tim. Revive saat nyawa terakhir habis.","Setiap orang lawan. Raih KO terbanyak.","Satu zombie mulai berburu. Manusia yang gugur tertular.","Jaga VIP timmu. Sekali VIP gugur, lawan menang.","Satu nyawa. Hanya bom dan medis. Bertahan sampai akhir.","Semua mulai dari pistol. Raih KO dengan 10 senjata.","Buru pemimpin skor untuk mendapat 50 poin ekstra.","Pelari bersembunyi selama 10 detik. Pemburu lalu mencari.","Tembak orang lain untuk mengoper bom sebelum meledak.","Masuk ke titik yang disepakati. Ketuk Kuasai setiap 5 detik.","Jalan 8 langkah lalu bidik kawan dan ketuk Oper.","Temukan pengkhianat. Salah tembak kawan melukai dirimu.","Satu raksasa punya 350 HP. Kalahkan bersama timmu.","Tembak target rahasia. Kontrak baru muncul setelah KO.","Sesudah KO, bidik tubuh lebih dekat dan ketuk Konfirmasi.","Manusia harus bertahan. Zombie makin kuat tiap 30 detik.",
        "Ambil bendera di markas lawan, bawa ke markasmu.",
        "Duduki A, B atau C tanpa lawan untuk mencetak poin.",
        "Kawal VIP dari markas sendiri ke markas lawan.",
        "Rebut paket emas sebelum pemain lain. Lokasi berganti.",
        "Ambil koper di tengah lalu bawa ke titik evakuasi.",
        "Agen mencuri data di tengah. Penjaga harus mencegatnya.",
        "Bawa paket dari titik emas ke markas tim. KO menjatuhkan paket.",
        "Kuasai zona bertanda. Titiknya berpindah tiap 20 detik.",
        "Rebut gelar raksasa lewat KO. Pertahankan selama mungkin.",
        "Setiap 20 detik, penanda bidik dan skor hilang selama 6 detik.",
        "Satu peluru pistol. KO langsung mengisi ulang. Jika gagal, tunggu 6 detik."};
    static final int[][] GROUPS={{1,4,10,11,0},{2,5,6,7,14,15},{9,12,13,3,8,16},{17,18,19,20,21,22},{23,24,25,26,27}};
    static final String[] CATEGORIES={"Tim","Solo","Spesial","Lapangan","Baru"};
    static int category(int mode){for(int g=0;g<GROUPS.length;g++)for(int k:GROUPS[g])if(mode==k)return g;return 0;}
    static int minimum(int m){return m==RELAY||m==ESCORT?4:m==SPY||m==TRAITOR||m==BOSS?3:2;}
    static boolean split(int m){return m==TDM||m==VIP||m==HILL||m==RELAY||m==FLAG||m==DOM||m==ESCORT||m==EXTRACT||m==SUPPLY||m==MOVING;}
    static boolean infected(int m){return m==ZOMBIE||m==HORROR;}
    static boolean secret(int m){return m==TRAITOR||m==CONTRACT;}
    static int side(int bits,int id){return bits>>id&1;}
    static int jobHP(int job,boolean active){return active&&job==3?115:100;}
    static int reloadTime(int gun,boolean fast){return Gun.ALL[gun].load*(fast?85:100)/100;}
    static int castDelay(int k,int rate){return cd(k)*rate/100;}
    static final int CLASSIC=0, TDM=1, FFA=2, ZOMBIE=3,VIP=4,ROYAL=5,GUN=6,BOUNTY=7,HUNT=8,HIDE=10000;
    static final String[] MODES={"Klasik","Team Deathmatch","Free for All","Zombie Infection","Protect the VIP","Battle Royale","Gun Game","Bounty Hunter","Hide & Hunt","Hot Potato","King of the Hill","Estafet Pijar","Traitor","Juggernaut","Assassin","Death Confirmed","Survival Horror","Capture the Flag","Domination","VIP Escort","Scavenger","Extraction","Spy Hunt",
        "Supply Run",
        "Moving Hill",
        "Juggernaut Relay",
        "Blackout",
        "One in the Chamber"};
    static final String[] SHORT={"Klasik","TDM","FFA","Infection","VIP","Royale","Gun Game","Bounty","Hide & Hunt","Hot Potato","King of the Hill","Estafet Pijar","Traitor","Juggernaut","Assassin","Death Confirmed","Survival Horror","Capture the Flag","Domination","VIP Escort","Scavenger","Extraction","Spy Hunt",
        "Supply Run",
        "Moving Hill",
        "Juggernaut Relay",
        "Blackout",
        "One Bullet"};
    static final String[] GOAL={"HP bersama. Raih poin tim terbanyak.","KO tim terbanyak. Bantu kawan yang gugur.","Semua lawan. Kumpulkan KO terbanyak.","Kalahkan manusia untuk menginfeksi mereka.","Jaga VIP. Kalahkan VIP lawan untuk menang.","Satu nyawa. Bertahan sampai akhir.","Ganti senjata tiap KO. Raih 10 KO.","Kalahkan buronan untuk +50 poin.","Sembunyi 10 dtk, lalu hindari pemburu.","Oper bom. Jangan pegang saat waktunya habis.","Jaga zona untuk mengumpulkan detik.","8 langkah, bidik rekan lalu oper Pijar.","Temukan penyusup di antara temanmu.","Tim melawan satu pemain dengan 350 HP.","Buru satu target rahasia setiap kali.","Dekati lawan setelah KO lalu konfirmasi.","Bertahan dari zombie yang makin kuat.","Rebut bendera lawan lalu pulang.","Jaga A, B dan C untuk raih poin.","Dampingi VIP dari markas ke markas.","Kejar paket emas di peta.","Bawa koper dari pusat ke markasmu.","Agen ke pusat lalu kabur ke utara.",
        "Antar paket terbanyak ke markas tim.",
        "Satu poin per detik saat timmu sendirian di zona.",
        "Jadi raksasa paling lama.",
        "Solo. Raih KO terbanyak meski penanda hilang.",
        "KO terbanyak dengan satu peluru per kesempatan."};
    static boolean solo(int m){return m==FFA||m==ROYAL||m==GUN||m==BOUNTY||m==HOT||m==CONTRACT||m==CONFIRM||m==SCAVENGE||m==CROWN||m==DARK||m==CHAMBER;}
    static boolean special(int m){return infected(m)||m==HUNT||m==BOSS||m==TRAITOR||m==SPY;}
    static int stock(int m,int n){return outdoor(m)||m>=CROWN?0:m==ROYAL||m==HUNT||m==VIP||m==TRAITOR||m==BOSS?1:infected(m)||m==GUN||m==HILL||m==RELAY||m==CONTRACT||m==CONFIRM?0:m==HOT&&n==0?2:n;}
    static boolean fixed(int m){return m>=3&&m!=BOUNTY&&m!=HOT;}
    static boolean rivals(int m,int bits,int a,int b){
        return special(m)?((bits>>a^bits>>b)&1)!=0:enemy(m,a,b);
    }
    static int supply(int mode,int bag){return stockBit(mode==ROYAL?bag|6:bag);}
    static boolean teammateMode(int m){return split(m)||m==CLASSIC||special(m)&&m!=TRAITOR;}
    static boolean secondChance(int m,int lives){return lives>0&&(m==TDM||m==FFA||m==BOUNTY);}
    static boolean canAid(int m){return m==TDM||m==VIP;}
    static String role(int mode,int roles,int vips,int id){
        boolean set=(roles&(1<<id))!=0;
        return mode==CROWN?(set?"Raksasa":"Perebut"):mode==SPY?(set?"Agen":"Penjaga"):mode==BOSS?(set?"Raksasa":"Skuad"):mode==TRAITOR?(set?"Penyusup":"Warga"):infected(mode)?(set?"Zombie":"Manusia"):mode==HUNT?(set?"Pemburu":"Pelari"):
               mode==VIP&&(vips&(1<<id))!=0?"VIP":solo(mode)?"Solo":(id&1)==0?"Biru":"Merah";
    }
    static boolean validRules(int mode,int length,int lives){
        return mode>=0&&mode<=CHAMBER&&length>=30000&&length<=600000&&length%30000==0&&lives>=0&&lives<=15;
    }
    static int slot(int mode,int player){return mode==CLASSIC?player&1:player;}
    static boolean enemy(int mode,int a,int b){return solo(mode)?a!=b:((a^b)&1)!=0;}
    static String timer(long ms){
        int sec=(int)Math.max(0,(ms+999)/1000);
        return sec/60+":"+(sec%60<10?"0":"")+(sec%60);
    }
    // Fixed in the existing shared field grid. Times are on the host clock.
    static final class Zone {
        static final int RADIUS=5, DELAY=5000;
        final int source,mark,kind,x,y,width;
        long end;
        Zone(int s,int m,int k,int u,int v,int w,long t){
            source=s;mark=m;kind=k;x=u;y=v;width=w;end=t;
        }
        static boolean usable(Daylight.Grid g,int i,long t){
            return g.fresh(i,t)&&t-g.stamp[i]<=1200&&g.err[i]<=50&&g.unstable[i]<=g.stamp[i];
        }
        double east(Daylight.Grid g,int i){return Daylight.delta(g.x[i],x)*Daylight.STEP*width/1000.;}
        double north(Daylight.Grid g,int i){return Daylight.delta(g.y[i],y)*Daylight.STEP;}
        double meters(Daylight.Grid g,int i){return Math.hypot(east(g,i),north(g,i));}
        boolean inside(Daylight.Grid g,int i,long t){
            return i!=source&&usable(g,i,t)&&g.stamp[i]<=t&&meters(g,i)<=RADIUS;
        }
        String packet(){return "ZONE "+source+" "+mark+" "+kind+" "+x+" "+y+" "+width+" "+end;}
        static Zone read(String[] v){
            if(v.length!=8)return null;
            int s=Integer.parseInt(v[1]),m=Integer.parseInt(v[2]),k=Integer.parseInt(v[3]);
            int x=Integer.parseInt(v[4]),y=Integer.parseInt(v[5]),w=Integer.parseInt(v[6]);
            if(s<0||s>=6||m<0||m>=6||k<0||k>2||x<0||x>=1000||y<0||y>=1000||w<225||w>1000)return null;
            return new Zone(s,m,k,x,y,w,Long.parseLong(v[7]));
        }
    }
    static final class Match {
        // Host settings. A room revision locks rules and player choices together.
        int red=42,options,eventMask=127,bombs=1,rate=100,respawn=RESPAWN,seriesLength=1,banned,spot;
        int gameNo,seriesWinner=-1;
        int[] wins=new int[6],job=new int[6],tool=new int[6],uses=new int[6],extraBomb=new int[6],hpCap=new int[6],plate=new int[6],
            goals=new int[6],target=new int[6],hand=new int[2],homeFeet=new int[2],homeScore=new int[2],gasFrom=new int[6],
            gasBase=new int[6],mineBase=new int[6],trapFrom=new int[6],confirmBy=new int[6],stride=new int[6],eventFeet=new int[6],restartFeet=new int[6],
            longest=new int[6],defib=new int[6],normalGun=new int[6];
        long[] claim=new long[6],gas=new long[6],mine=new long[6],gasTick=new long[6],boost=new long[6],rapid=new long[6],
            jammer=new long[6],rescue=new long[6],confirmTime=new long[6],lastTool=new long[6],guardian=new long[6];
        int hot=-1,event=-1,lastPass=-1,adrenaline,earned;
        long hotUntil,returnAt,lastHill,nextEvent,eventUntil,pauseAt;
        boolean overtime,paused;
        boolean opt(int bit){return (options&bit)!=0;}
        boolean jobs(){return mode!=CHAMBER&&opt(1);}
        boolean job(int i,int j){return jobs()&&job[i]==j;}
        int sideOf(int i){return split(mode)?side(red,i):i&1;}
        int allies(int s){return (s==1?red:~red)&mask();}
        int ceiling(int k){return hpCap[k]>0?hpCap[k]:100;}
        int load(int i,long t){return mode==CHAMBER?6000:reloadTime(kit[i],job(i,0)||boost[i]>t);}
        int connectedAlive(){int n=0;for(int i=0;i<6;i++)if(players[i]!=null&&hp[slot(i)]>0)n|=1<<i;return n;}
        boolean hazard(){return mode==HOT||mode==TRAITOR||mode==CONTRACT||mode==CHAMBER;}
        boolean validTeams(){
            if(Integer.bitCount(mask())<minimum(mode))return false;
            if(!split(mode))return both();
            int each=mode==RELAY||mode==ESCORT?2:1;
            return Integer.bitCount(allies(0))>=each&&Integer.bitCount(allies(1))>=each;
        }
        String config(){
            return "FIELD "+red+" "+options+" "+eventMask+" "+bombs+" "+rate+" "+respawn+" "+seriesLength+" "+banned+" "+spot;
        }
        void clearSeries(){gameNo=0;seriesWinner=-1;Arrays.fill(wins,0);}
        void revised(){if(replayConsent!=0){replayConsent=0;broadcast("REPLAY 0");}resetTrials();calEnds=0;fieldGrid.clear();clearSeries();revision++;ready=0;broadcast(config());broadcast(rule());}
        boolean configure(int i,String line){
            if(i!=0)return false;
            if(line.matches("CFG [0-9]{1,2} [0-9]{1,3} [1-3] [012] [012] [135] [0-9]{1,4} [0-5]")){
                String[] a=line.split(" ");
                int flags=Integer.parseInt(a[1]),em=Integer.parseInt(a[2]),ban=Integer.parseInt(a[7]);
                if(flags>31||em>127||ban>1022)return true;
                int count=Integer.parseInt(a[3]),cool=new int[]{75,100,125}[Integer.parseInt(a[4])],rise=new int[]{2200,4000,6000}[Integer.parseInt(a[5])],series=Integer.parseInt(a[6]),zone=Integer.parseInt(a[8]);
                if(flags!=options||em!=eventMask||count!=bombs||cool!=rate||rise!=respawn||seriesLength!=series||ban!=banned||spot!=zone){
                    options=flags;eventMask=em;bombs=count;rate=cool;respawn=rise;seriesLength=series;banned=ban;spot=zone;revised();
                }
                return true;
            }
            if(line.matches("TEAMS [0-9]{1,2}")){
                int v=Integer.parseInt(line.substring(6));if(v<=63&&v!=red){red=v;revised();}return true;
            }
            return false;
        }
        void initField(){
            if(seriesWinner>=0)clearSeries();
            paused=overtime=false;adrenaline=earned=0;
            for(int[] v:new int[][]{plate,goals,homeFeet,homeScore,gasBase,mineBase,stride,eventFeet,restartFeet,longest,defib})Arrays.fill(v,0);
            for(int[] v:new int[][]{target,gasFrom,trapFrom,confirmBy})Arrays.fill(v,-1);
            for(long[] v:new long[][]{claim,gas,mine,gasTick,boost,rapid,jammer,rescue,confirmTime,lastTool,guardian})Arrays.fill(v,0);
            lastHill=start;hot=-1;lastPass=-1;returnAt=0;event=-1;nextEvent=start+45000+ThreadLocalRandom.current().nextInt(15001);eventUntil=0;
            if(mode==BOSS||mode==HORROR||mode==TRAITOR||mode==CROWN)roles=pick(roster);
            if(mode==HOT){hot=idx(pick(roster));hotUntil=start+14000;}
            if(mode==VIP||mode==ESCORT)vips=bitChoice(allies(0),roundNo-1)|bitChoice(allies(1),roundNo-1);
            for(int s=0;s<2;s++)hand[s]=idx(bitChoice(allies(s),roundNo-1));
            for(int i=0;i<6;i++){
                uses[i]=mode==ROYAL||hazard()?0:job(i,5)?2:1;
                extraBomb[i]=mode==ROYAL?0:bombs-1;
                if(mode==CHAMBER){kit[i]=0;rounds[i]=1;}
                hpCap[i]=mode==CROWN&&side(roles,i)==1?160:mode==BOSS&&side(roles,i)==1?350:mode==CLASSIC?100:jobHP(job[i],jobs());
                hp[i]=hpCap[i];
                if(hazard()){bag[i]=0;extraBomb[i]=0;}
                if(mode==CONTRACT)assign(i);
                if(mode==TRAITOR&&players[i]!=null)players[i].onEvent("SECRET "+side(roles,i));
            }
        }
        int idx(int n){return n==0?-1:Integer.numberOfTrailingZeros(n);}
        int pick(int pool){return pool==0?0:bitChoice(pool,ThreadLocalRandom.current().nextInt(Integer.bitCount(pool)));}
        void assign(int i){
            if(players[i]==null)return;
            int m=mask()&~(1<<i);if(Integer.bitCount(m)>1&&target[i]>=0)m&=~(1<<target[i]);
            target[i]=idx(pick(m));players[i].onEvent("SECRET "+target[i]);
        }
        void gift(int i){
            int bit=randomDrop(i);
            if(bit!=0){bag[i]|=bit;players[i].onEvent("DROP "+Integer.numberOfTrailingZeros(bit));}
            else if(uses[i]<2&&mode!=ROYAL)uses[i]++;
            else plate[slot(i)]=Math.max(plate[slot(i)],20);
        }
        void steps(int i,long ts){
            int k=slot(i);
            if(feet[i]-stride[i]>=12&&walking&&!hazard()){
                boost[i]=ts+6000;stride[i]=feet[i];players[i].onEvent("BONUS 0");
            }
            if(!hazard()&&walking&&hp[k]<=25&&hp[k]>0&&(adrenaline&(1<<i))==0&&feet[i]-restartFeet[i]>=4){
                adrenaline|=1<<i;armor[k]=ts+3600;players[i].onEvent("BONUS 1");
            }
            if(event==4&&feet[i]-eventFeet[i]>=6&&(earned&(1<<i))==0){earned|=1<<i;gift(i);players[i].onEvent("BONUS 2");}
            if(gas[i]>ts&&feet[i]-gasBase[i]>=4){gas[i]=0;players[i].onEvent("BONUS 3");}
            if(mine[i]>ts&&feet[i]-mineBase[i]>=3){mine[i]=0;damage(trapFrom[i],k,26,ts);}
        }
        void announce(long t){
            if(event==1){
                for(int i=0;i<6;i++){kit[i]=normalGun[i];rounds[i]=Gun.ALL[kit[i]].capacity;reload[i]=0;}
            }
            if(event==2)for(int i=0;i<6;i++){rounds[i]=Gun.ALL[kit[i]].capacity;reload[i]=0;}
            int em=eventMask&~32;
            if(mode==GUN||(banned&1)!=0)em&=~2;
            if(!skills)em&=~64;
            if(hazard())em&=(1<<3);
            event=idx(pick(em));nextEvent=t+45000+ThreadLocalRandom.current().nextInt(15001);
            if(event<0)return;
            eventUntil=t+new int[]{10000,10000,8000,10000,12000,30000,15000}[event];
            earned=0;
            for(int i=0;i<6;i++){
                eventFeet[i]=feet[i];
                if(event==1){normalGun[i]=kit[i];kit[i]=0;}
                if(event==1||event==2){rounds[i]=Gun.ALL[kit[i]].capacity;reload[i]=0;}
            }
        }
        void transfer(int who,long t){
            int prev=idx(roles);
            if(prev>=0){hpCap[prev]=jobHP(job[prev],jobs());hp[prev]=Math.min(hp[prev],hpCap[prev]);}
            roles=1<<who;hp[who]=hpCap[who]=160;lastHill=t;
            broadcast("CROWN "+who);
        }
        void refill(int i){
            rounds[i]=mode==CHAMBER?1:Gun.ALL[kit[i]].capacity;reload[i]=0;
            players[i].onEvent("REFILL "+rounds[i]);
        }
        void updateField(long t){
            if(t<start||t>start+duration)return;
            if(!overtime&&event>=0&&t>=eventUntil){
                if(event==1||event==2)for(int i=0;i<6;i++){
                    if(event==1)kit[i]=normalGun[i];rounds[i]=Gun.ALL[kit[i]].capacity;reload[i]=0;
                }
                event=-1;
            }
            if(mode==DARK&&!overtime){
                long phase=(t-start)%20000;
                if(phase>=14000){event=3;eventUntil=t+20000-phase;}else event=-1;
            }
            if(mode==CROWN){
                int alive=connectedAlive();
                if((roles&alive)==0&&alive!=0)transfer(idx(pick(alive)),t);
                int who=idx(roles);
                if(who>=0&&t-lastHill>=1000){
                    int seconds=(int)((t-lastHill)/1000);lastHill+=1000L*seconds;
                    goals[who]+=seconds;contribution[who]+=seconds;
                }
            }
            if(mode!=CHAMBER&&mode!=DARK&&!overtime&&opt(2)&&t>=nextEvent&&t<start+duration-2000)announce(t);
            if(mode==HOT){
                int alive=connectedAlive();
                if(hot<0||(alive&(1<<hot))==0){hot=idx(pick(alive));hotUntil=t+14000;}
                else if(t>=hotUntil){
                    int loser=hot;lives[loser]--;broadcast("POP "+loser);
                    if(lastPass>=0&&players[lastPass]!=null){contribution[lastPass]+=50;scores[lastPass]+=50;goals[lastPass]++;}
                    if(lives[loser]<=0){hp[loser]=0;broadcast("DOWN "+loser+" "+lastPass);}
                    hot=idx(pick(connectedAlive()&~(1<<loser)));lastPass=-1;hotUntil=t+14000;returnAt=t+1000;
                }
            }
            if(mode==HILL&&t-lastHill>=1000){
                int held=0;lastHill=t;
                for(int i=0;i<6;i++)if(claim[i]>t&&active(i)&&shield[i]<=t)held|=1<<sideOf(i);
                if(held==1||held==2){
                    int team=held-1;homeScore[team]++;
                    for(int i=0;i<6;i++)if(claim[i]>t&&active(i)&&sideOf(i)==team){goals[i]++;contribution[i]++;}
                }
            }
            for(int i=0;i<6;i++)if(players[i]!=null){
                int k=slot(i);
                if(active(k)&&tsafe(k,t))longest[i]=Math.max(longest[i],(int)Math.max(0,(t-moved[i])/1000));
                if(gas[i]>t&&gasTick[i]<=t&&active(k)){
                    gasTick[i]=t+1000;
                    if(tsafe(k,t)&&guard[k]<=t)damage(gasFrom[i],k,5,t);
                }
                if(mode==RELAY&&!active(hand[sideOf(i)])){
                    int s=sideOf(i),n=idx(allies(s)&connectedAlive());
                    if(n>=0){hand[s]=n;homeFeet[s]=feet[n];}
                }
            }
        }
        boolean tsafe(int k,long t){return t>=shield[k];}
        boolean fieldAction(int i,String msg,long t){
            int k=slot(i),s=sideOf(i);
            if(msg.equals("MARK")&&field!=null){field.mark(i,t);return true;}
            if(msg.equals("CLAIM")&&mode==HILL){claim[i]=t+5100;return true;}
            if(msg.matches("PASS [0-5]")&&mode==RELAY){
                int d=msg.charAt(5)-48;
                if(hand[s]==i&&feet[i]-homeFeet[s]>=8&&d!=i&&active(d)&&!hostile(i,d)&&tsafe(d,t)&&blind[k]<=t&&smoke[k]<=t){
                    hand[s]=d;homeFeet[s]=feet[d];homeScore[s]++;contribution[i]+=40;goals[i]++;broadcast("PASS "+i+" "+d);
                }
                return true;
            }
            if(msg.matches("TAKE [0-5]")&&mode==CONFIRM){
                int d=msg.charAt(5)-48;
                if(confirmBy[d]==i&&confirmTime[d]>t&&blind[k]<=t&&smoke[k]<=t){
                    goals[i]++;contribution[i]+=50;scores[i]+=50;confirmTime[d]=0;confirmBy[d]=-1;players[i].onEvent("BONUS 4");
                }
                return true;
            }
            if(msg.matches("TOOL( [0-5])?")){
                if(mode==ROYAL||hazard()||uses[i]<=0||t-lastTool[i]<1000||t<blind[k])return true;
                int n=tool[i],d=msg.length()==6?msg.charAt(5)-48:-1,u=d<0?-1:slot(d);
                if(n==2&&field!=null){
                    if(jam[k]>t||!field.plant(i,t))return true;
                    unmask(i);
                }else if(n==0||n==1||n==2||n==6){
                    if(d<0||d==i||!valid(i,u)||concealed(d,t)||shield[u]>t||guard[u]>t||clear[u]>t||jam[k]>t||smoke[k]>t)return true;
                    if(n==0){if(immune[u]>t)return true;blind[u]=t+1200;immune[u]=t+8000;players[d].onEvent("RING");}
                    if(n==1){gas[d]=t+5500;gasFrom[d]=i;gasBase[d]=feet[d];gasTick[d]=t+1000;}
                    if(n==2){mine[d]=t+6000;trapFrom[d]=i;mineBase[d]=feet[d];}
                    if(n==6)jammer[d]=t+6000;
                    unmask(i);
                }else if(n==3){if(energy[i]>=100)return true;energy[i]=Math.min(100,energy[i]+45);}
                else if(n==4){if(plate[k]>0)return true;plate[k]=25;}
                else if(n==5){
                    if(d<0||d==i||!canAid(mode)||hostile(i,d)||fallen[d]<=t||hp[d]>0)return true;
                    defib[i]=d+1;resuscitate(i,d,t);
                }
                lastTool[i]=t;uses[i]--;players[i].onEvent("TOOLED "+n);return true;
            }
            return false;
        }
        boolean highSkill(int i,int perk,int d,long t){
            int k=slot(i);
            switch(perk){
            case 27:case 28:case 29:case 30:case 31:return field!=null&&field.cast(i,perk,d,t);
            case 17:quietUntil[i]=t+6000;break;
            case 18:
                for(int j=0;j<6;j++)if(players[j]!=null&&hostile(i,j))players[j].onEvent("FAKE "+i);break;
            case 19:case 24:return false;
            case 20:rapid[i]=t+4000;break;
            case 21:
                for(int a=0;a<6;a++)if(active(a)&&!hostile(i,a))guard[a]=Math.max(guard[a],t+2000);break;
            case 22:smoke[k]=jam[k]=blind[k]=mute[i]=stall[i]=gas[i]=mine[i]=jammer[i]=0;break;
            case 23:if(energy[i]<40)return false;energy[i]-=40;gift(i);break;
            case 25:
                if(blind[k]>t||smoke[k]>t||jam[k]>t||d<0||players[d]==null||!valid(i,slot(d))||guard[slot(d)]>t||clear[slot(d)]>t||shield[slot(d)]>t||concealed(d,t))return false;
                rounds[d]=Math.max(1,rounds[d]-Math.max(1,Gun.ALL[kit[d]].capacity/3));
                players[d].onEvent("DRAIN "+rounds[d]);break;
            case 26:
                if(blind[k]>t||smoke[k]>t||jam[k]>t||d<0||d==i||players[d]==null||hostile(i,d)||!active(slot(d))||(spent&(1<<i))!=0)return false;
                guardian[slot(d)]=t+10000;spent|=1<<i;break;
            default:return false;
            }
            return true;
        }
        void fieldStatus(long t){
            int zone=0;
            for(int i=0;i<6;i++)if(claim[i]>t&&players[i]!=null&&hp[i]>0)zone|=1<<i;
            StringBuilder b=new StringBuilder("PLAY ").append(paused?1:0).append(' ').append(event).append(' ').append(Math.max(0,eventUntil-t))
              .append(' ').append(hot).append(' ').append(Math.max(0,hotUntil-t)).append(' ').append(hand[0]).append(' ').append(hand[1])
              .append(' ').append(homeScore[0]).append(' ').append(homeScore[1]).append(' ').append(zone);
            for(int i=0;i<6;i++){
                int s=sideOf(i);
                int timers=(gas[i]>t?1:0)|(mine[i]>t?2:0)|(boost[i]>t?4:0)|(rapid[i]>t?8:0)|(jammer[i]>t?16:0)|(guardian[slot(i)]>t?32:0);
                b.append(' ').append(uses[i]).append(' ').append(extraBomb[i]).append(' ').append(plate[slot(i)]).append(' ').append(timers)
                 .append(' ').append(hand[s]==i?Math.max(0,feet[i]-homeFeet[s]):0).append(' ').append(confirmTime[i]>t?confirmBy[i]:-1)
                 .append(' ').append(job[i]).append(' ').append(goals[i]).append(' ').append(rescue[i]>t?Math.max(0,6-(feet[i]-restartFeet[i])):-1);
            }
            broadcast(b.toString());
        }
        boolean decide(long t){
            if(!finished(t))return false;
            if(winner<0&&field==null&&!overtime&&!hazard()&&opt(2)&&(eventMask&32)!=0&&t>=start+duration&&Integer.bitCount(connectedAlive())>1){
                if(event==1||event==2)for(int i=0;i<6;i++){
                    if(event==1)kit[i]=normalGun[i];rounds[i]=Gun.ALL[kit[i]].capacity;reload[i]=0;
                }
                Arrays.fill(lastPulse,-1);overtime=true;event=5;eventUntil=t+30000;start=t+30000-duration;
                for(int i=0;i<6;i++)if(hp[i]>0)lives[i]=1;
                broadcast("FINAL");return false;
            }
            return true;
        }
        void endSeries(){
            if(seriesLength>1&&winner>=0){gameNo++;wins[winner]++;if(wins[winner]>seriesLength/2)seriesWinner=winner;}
            if(mode==TRAITOR)broadcast("REVEAL "+roles);
        }
        void awards(){
            StringBuilder b=new StringBuilder("MEDALS ").append(gameNo).append(' ').append(seriesWinner);
            for(int i=0;i<6;i++)b.append(' ').append(wins[i]).append(' ').append(longest[i]).append(' ').append(hp[slot(i)]);
            broadcast(b.toString());
        }
        void resumeClock(long t){
            long gap=Math.max(0,t-pauseAt);
            for(long[] list:new long[][]{shield,last,reload,smoke,guard,fuse,useAt,jam,armor,clear,nextHeal,castAt,until,blind,stall,immune,stallSafe,smokeAt,ghost,mirror,mute,vamp,evade,swerve,moved,stepAt,streakAt,fallen,aidSince,aidPing,claim,gas,mine,gasTick,boost,rapid,jammer,rescue,confirmTime,lastTool,guardian,quietUntil})
                for(int i=0;i<list.length;i++)if(list[i]!=0)list[i]+=gap;
            for(long[] row:recent)for(int i=0;i<6;i++)if(row[i]!=0)row[i]+=gap;
            for(Zone z:zones)if(z!=null)z.end+=gap;
            nextZones=0;
            if(field!=null)field.resume(gap);
            start+=gap;lastHill+=gap;nextEvent+=gap;if(eventUntil>0)eventUntil+=gap;if(hotUntil>0)hotUntil+=gap;if(returnAt>0)returnAt+=gap;
            paused=false;
        }

        final Receiver[] players=new Receiver[6];
        final int[] scores=new int[6], hp=new int[6], contribution=new int[6], rounds=new int[6],kit=new int[6];
        final int[] lives=new int[6],ko=new int[6],teamKo=new int[2],teamScore=new int[2];
        final long[] shield=new long[6],last=new long[6],reload=new long[6];
        final int[] bag=new int[6],owner=new int[6],incoming=new int[6];
        final long[] smoke=new long[6],guard=new long[6],fuse=new long[6],useAt=new long[6];
        final int[] bomb=new int[6],aid=new int[6],ability=new int[6],regen=new int[6];
        final long[] jam=new long[6],armor=new long[6],clear=new long[6],nextHeal=new long[6],castAt=new long[6];
        final int[] launcher=new int[6];
        final long[] until=new long[6];
        final long[] blind=new long[6],stall=new long[6],immune=new long[6],stallSafe=new long[6];
        boolean strictDuel,walking;
        final Daylight.Grid fieldGrid=new Daylight.Grid();
        FieldGame field;
        final int[] latency=new int[6];
        final long[] checked=new long[6],quietUntil=new long[6];
        int calRound,gridWidth=1000;
        long nextCheck,calEnds,nextNet;
        boolean daylight(){return !strictDuel&&(outdoor(mode)||opt(16)||Integer.bitCount(stage==1?roster:mask())>2);}
        // A trial is a private prompt, never a damage event. No target can
        // have two pending prompts, and only its authenticated slot may reply.
        final int[] checkDest=new int[6],checkCode=new int[6];
        final long[] checkEnd=new long[6],checkNext=new long[6];
        long nextRules;
        void resetTrials(){
            java.util.Arrays.fill(checkEnd,0L);
            java.util.Arrays.fill(checkNext,0L);
        }
        void trial(int id,String msg,long t){
            if(msg.matches("TEST [0-5] [1-9][0-9]{0,7}")){
                int k=msg.charAt(5)-48,code=Integer.parseInt(msg.substring(7));
                if(k==id||players[k]==null||t<checkNext[id]||t<checkEnd[id])return;
                checkNext[id]=t+1400;
                for(int i=0;i<6;i++)if(checkEnd[i]>t&&(i==k||checkDest[i]==k||checkDest[i]==id)){
                    players[id].onEvent("CHECKED "+k+" "+code+" 2");return;
                }
                if(daylight()&&fieldGrid.missing(mask(),t)>=0){
                    players[id].onEvent("CHECKED "+k+" "+code+" 3");return;
                }
                checkDest[id]=k;checkCode[id]=code;checkEnd[id]=t+12000;
                players[k].onEvent("CHECK "+id+" "+code);
            }else if(msg.matches("ANSWER [0-5] [1-9][0-9]{0,7} [012]")){
                String[] v=msg.split(" ");
                int k=Integer.parseInt(v[1]),code=Integer.parseInt(v[2]);
                if(checkEnd[k]<=t||checkDest[k]!=id||checkCode[k]!=code||players[k]==null)return;
                checkEnd[k]=0;
                players[k].onEvent("CHECKED "+id+" "+code+" "+v[3]);
            }
        }
        void checkLinks(long t){
            if(t<nextCheck)return;
            nextCheck=t+750;
            // Also repair missed QoS 0 lobby settings without changing revision or ready state.
            if(t>=nextRules){nextRules=t+3000;broadcast(config());broadcast(rule());}
            StringBuilder b=new StringBuilder("LINK");
            for(int i=0;i<6;i++)b.append(' ').append(checked[i]>0&&t-checked[i]<4500?latency[i]:-1);
            broadcast(b.toString());
        }
        void position(int i,String text,long t){
            if(paused||stage>1||!daylight())return;
            if(text.equals("GOFF")){
                if(replayConsent!=0){replayConsent=0;broadcast("REPLAY 0");}
                if((mapConsent&1<<i)!=0){mapConsent&=~(1<<i);notifyRef();}
                fieldGrid.forget(i);if(stage==0)ready&=~(1<<i);
                broadcast("DROPGRID "+i);return;
            }
            if(!text.matches("G [0-9]{1,3} [0-9]{1,3} [1-9][0-9]? [0-9]{1,5}"))return;
            String[] f=text.split(" ");
            int x=Integer.parseInt(f[1]),y=Integer.parseInt(f[2]),e=Integer.parseInt(f[3]);
            long stamp=Daylight.expand(Integer.parseInt(f[4]),t);
            // A fix taken after detonation must not overwrite the last pre-blast sample.
            if(stage==1)for(Zone z:zones)if(z!=null&&z.end<=t&&stamp>z.end){resolve(t);break;}
            if(fieldGrid.put(i,x,y,e,stamp,t))broadcast("GRID "+i+" "+x+" "+y+" "+e+" "+stamp);
        }
        final int[] walked=new int[6];
        final long[] smokeAt=new long[6];
        boolean skills;
        int stage,ready,mode,duration=60000,limit,revision,roster,winner=-1;
        long start;
        final long[] lastPulse={-1,-1,-1,-1,-1,-1};
        final long[] testPulse={-1,-1,-1,-1,-1,-1};
        // The host supplies the sender identity. A client can only announce its own current turn.
        void acknowledgeLight(int who,String msg,long t){
            if(!strictDuel||paused||stage>1||!msg.matches("PULSE [01] [0-9]{1,13} [0-9]{1,3}"))return;
            String[] v=msg.split(" ");
            if(stage!=v[1].charAt(0)-48)return;
            long slot=Long.parseLong(v[2]);int phase=Integer.parseInt(v[3]);
            long pos=slot*Tracker.SLOT+phase,elapsed=stage==1?t-start:t;
            int ids=stage==1?roster:mask();
            if(phase>=Tracker.ON||elapsed-pos < -160||elapsed-pos>1200||
               Tracker.owner(ids,pos)!=who||(!strictDuel&&Integer.bitCount(ids)<3))return;
            long[] last=stage==1?lastPulse:testPulse;
            if(slot<=last[who])return;
            last[who]=slot;
            broadcast("LIGHT "+stage+" "+who+" "+slot+" "+phase);
        }
        final long[] ghost=new long[6],mirror=new long[6],mute=new long[6],vamp=new long[6],evade=new long[6],swerve=new long[6],
            moved=new long[6],stepAt=new long[6],streakAt=new long[6],fallen=new long[6],aidSince=new long[6],aidPing=new long[6];
        final int[] shots=new int[6],hits=new int[6],dealt=new int[6],assists=new int[6],feet=new int[6],energy=new int[6],
            chain=new int[6],frags=new int[6],saves=new int[6],helperTarget=new int[6];
        final long[][] recent=new long[6][6];
        int roles,vips,spent,returned,bounty=-1,downs,roundNo,master=-1;
        final int[] mirrorOwner=new int[6];
        boolean hostile(int a,int b){return split(mode)?sideOf(a)!=sideOf(b):rivals(mode,roles,a,b);}
        boolean waiting(long t){return mode==HUNT&&t<start+HIDE;}
        int bitChoice(int bits,int n){
            if(bits==0)return 0;
            n%=Integer.bitCount(bits);while(n-->0)bits&=bits-1;
            return Integer.lowestOneBit(bits);
        }
        void resetExtras(long ts){
            for(long[] a:new long[][]{ghost,mirror,mute,vamp,evade,swerve,streakAt,fallen,aidSince,aidPing})Arrays.fill(a,0);
            for(long[] a:recent)Arrays.fill(a,0);
            for(int[] a:new int[][]{shots,hits,dealt,assists,feet,chain,frags,saves})Arrays.fill(a,0);
            Arrays.fill(helperTarget,-1);Arrays.fill(energy,100);Arrays.fill(moved,start);Arrays.fill(stepAt,start-350);
            roles=(mode==ZOMBIE||mode==HUNT)?bitChoice(roster,roundNo):0;
            vips=mode==VIP?bitChoice(roster&21,roundNo)|bitChoice(roster&42,roundNo):0;
            roundNo++;spent=returned=downs=0;master=bounty=-1;
            for(int i=0;i<6;i++){
                if(mode==GUN){kit[i]=0;rounds[i]=Gun.ALL[0].capacity;}
                if(mode==ROYAL)bag[i]=1|8;
                if(mode==HUNT&&((roles>>i)&1)==1)lives[i]=0;
            }
        }
        void unmask(int id){ghost[id]=0;}
        boolean concealed(int id,long t){return id>=0&&id<6&&ghost[id]>t;}
        boolean camp(int i,long t){return walking&&t-moved[i]>=20000;}
        boolean resuscitate(int id,int k,long t){
            if(k==id||players[k]==null||hostile(id,k)||fallen[k]<=t||hp[k]>0||blind[id]>t||jam[id]>t||smoke[id]>t)return false;
            if(helperTarget[id]!=k||t-aidPing[id]>780){helperTarget[id]=k;aidSince[id]=t;}
            aidPing[id]=t;
            if(t-aidSince[id]>=(defib[id]==k+1?1500:job(id,1)?3000:5000)){
                defib[id]=0;
                hp[k]=45;lives[k]=1;shield[k]=t+respawn;fallen[k]=0;returned|=1<<k;
                helperTarget[id]=-1;saves[id]++;moved[k]=t;
                broadcast("SAVED "+id+" "+k);cycle(t);
            }
            return true;
        }
        boolean extras(int id,String msg,long ts,int team){
            if(msg.matches("STEP [1-9][0-9]{0,3}")){
                int requested=Integer.parseInt(msg.substring(5));
                int steps=Math.min(requested-feet[id],Math.min(6,(int)((ts-stepAt[id])/250)));
                if(steps>0){
                    feet[id]+=steps;stepAt[id]=ts;
                    if(walking||ability[id]==23)energy[id]=Math.min(100,energy[id]+steps*(job(id,2)?8:5));moved[id]=ts;steps(id,ts);
                }
                return true;
            }
            if(msg.equals("SWERVE")){
                if(walking&&!hazard()&&ts>=swerve[id]&&ts>=blind[team]&&ts>=smoke[team]){
                    evade[id]=ts+650;swerve[id]=ts+12000;players[id].onEvent("SLIP");
                }
                return true;
            }
            if(msg.matches("HELP [0-5]")){
                resuscitate(id,msg.charAt(5)-48,ts);return true;
            }
            if(msg.equals("STOP")){helperTarget[id]=-1;return true;}
            return false;
        }
        void deny(int id,int k){players[id].onEvent("DENY "+k);}
        boolean castNew(int id,int k,int dest,long ts){
            int me=slot(id),other=dest<0?-1:slot(dest);
            if(k>=14){
                if(dest<0||dest==id||players[dest]==null||!active(other)||shield[other]>ts||blind[me]>ts||smoke[me]>ts||jam[me]>ts)return false;
                if(k==15){
                    if(hostile(id,dest)||hp[other]>=ceiling(other))return false;
                    hp[other]=Math.min(ceiling(other),hp[other]+32);players[dest].onEvent("CURED "+id);return true;
                }
                if(!hostile(id,dest)||guard[other]>ts||clear[other]>ts||concealed(dest,ts))return false;
                if(k==14){
                    if(reload[dest]>ts)return false;
                    reload[dest]=ts+load(dest,ts)-65;players[dest].onEvent("FORCE "+id);
                }else players[dest].onEvent("DECOY "+id);
                return true;
            }
            if(k==9)ghost[id]=ts+3000;
            if(k==10){mirror[me]=ts+4000;mirrorOwner[me]=id;}
            if(k==11){
                if(blind[me]>ts||smoke[me]>ts||jam[me]>ts)return false;
                int n=0;
                for(int j=0;j<6;j++)if(players[j]!=null&&hostile(id,j)&&active(slot(j))&&ts>=shield[slot(j)]&&ts>=clear[slot(j)]&&ts>=guard[slot(j)]&&ts>=mute[j]){
                    mute[j]=ts+4000;n++;
                }
                if(n==0)return false;
            }
            if(k==12)return false;
            if(k==13)vamp[id]=ts+5000;
            return true;
        }
        int randomDrop(int id){
            int pool=(~bag[id])&15;
            if(mode==ROYAL)pool&=9;
            if(pool==0)return 0;
            return bitChoice(pool,ThreadLocalRandom.current().nextInt(Integer.bitCount(pool)));
        }
        void updateBounty(){
            if(mode!=BOUNTY)return;
            int best=0;bounty=-1;
            for(int j=0;j<6;j++)if(active(j)&&scores[j]>best){bounty=j;best=scores[j];}
        }
        void report(int id,int victim,long ts){
            frags[id]++;downs++;chain[id]=ts-streakAt[id]<=6500?chain[id]+1:1;streakAt[id]=ts;
            int label=downs==1?1:chain[id]>=2?Math.min(chain[id],5):0;
            for(int j=0;j<6;j++){
                if(id!=j&&players[j]!=null&&recent[victim][j]>0&&ts-recent[victim][j]<=8000&&hostile(j,victim))assists[j]++;
                recent[victim][j]=0;
                if(slot(j)==victim){
                    chain[j]=0;helperTarget[j]=-1;ghost[j]=vamp[j]=mute[j]=evade[j]=0;moved[j]=ts;
                }
            }
            mirror[victim]=0;
            if(!secret(mode))broadcast("KILL "+id+" "+victim+" "+label+" "+(bounty==victim?1:0));
            if(mode==GUN){
                if(frags[id]>=Gun.ALL.length){master=id;return;}
                kit[id]=frags[id];rounds[id]=Gun.ALL[kit[id]].capacity;reload[id]=0;
                players[id].onEvent("SWAP "+kit[id]);
            }
        }
        void status(long t){
            int concealed=0;
            for(int j=0;j<6;j++)if(ghost[j]>t)concealed|=1<<j;
            StringBuilder b=new StringBuilder("X ").append(mode==TRAITOR&&stage==1?0:roles).append(' ').append(vips).append(' ').append(bounty).append(' ').append(concealed).append(' ').append(spent);
            for(int i=0;i<6;i++){
                b.append(' ').append(energy[i]).append(' ').append(Math.max(0,mute[i]-t)).append(' ').append(Math.max(0,fallen[i]-t))
                 .append(' ').append(walking?Math.max(0,Math.min(20,(t-moved[i])/1000)):0).append(' ').append(Math.max(0,swerve[i]-t));
            }
            broadcast(b.toString());
        }
        void stats(){
            StringBuilder b=new StringBuilder("STATS");
            for(int i=0;i<6;i++)b.append(' ').append(frags[i]).append(' ').append(shots[i]).append(' ').append(hits[i]).append(' ').append(dealt[i])
              .append(' ').append(assists[i]).append(' ').append(feet[i]).append(' ').append(saves[i]).append(' ').append(contribution[i]);
            broadcast(b.toString());
        }
        Match(Receiver host){players[0]=host;Arrays.fill(owner,-1);Arrays.fill(hp,100);}
        String rule(){return "RULE "+(skills?1:0)+" "+mode+" "+duration+" "+limit+" "+revision+" "+(strictDuel?1:0)+" "+(walking?1:0);}
        synchronized void reconnect(int i,Receiver p){
            if(i<1||players[i]!=p)return;
            resetTrials();
            if(replayConsent!=0){replayConsent=0;broadcast("REPLAY 0");}
            p.onEvent("ROOM "+i);p.onEvent(rule());p.onEvent(config());
                if(local&&!refCode.isEmpty())p.onEvent("REFSTATE 1 "+mapConsent);
            if(stage>0&&mode==TRAITOR)p.onEvent("SECRET "+side(roles,i));
            if(stage>0&&mode==CONTRACT)p.onEvent("SECRET "+target[i]);
            cycle(now());
        }
        synchronized int add(Receiver p){
            if(stage!=0)return -1;
            int prefer=Integer.bitCount(mask()&21)>Integer.bitCount(mask()&42)?1:0;
            for(int j=0;j<2;j++)for(int i=prefer^j;i<6;i+=2)if(players[i]==null){
                p.onEvent("ROOM "+i);p.onEvent(rule());p.onEvent(config());
                if(local&&!refCode.isEmpty())p.onEvent("REFSTATE 1 "+mapConsent);
                if(!strictDuel&&Integer.bitCount(mask())==2){
                    ready=0;
                }
                if(replayConsent!=0){replayConsent=0;broadcast("REPLAY 0");}
                fieldGrid.forget(i);checked[i]=calEnds=0;resetTrials();players[i]=p;return i;
            }
            return -1;
        }
        int mask(){int m=0;for(int i=0;i<6;i++)if(players[i]!=null)m|=1<<i;return m;}
        boolean both(){if(split(mode))return allies(0)!=0&&allies(1)!=0;return (solo(mode)||special(mode))?Integer.bitCount(mask())>=2:(mask()&21)!=0&&(mask()&42)!=0;}
        int slot(int id){return Room.slot(mode,id);}
        boolean active(int k){return k>=0&&k<6&&(mode==CLASSIC?k<2:players[k]!=null)&&hp[k]>0;}
        boolean valid(int id,int target){return active(target)&&hostile(id,target);}
        synchronized void remove(int id,Receiver p){
            if(id<=0||players[id]!=p)return;
            if(zones[id]!=null)finishZone(zones[id],-1,0);
            wantsImpact[id]=false;
            if(replayConsent!=0){replayConsent=0;broadcast("REPLAY 0");}
            players[id]=null;mapConsent&=~(1<<id);if(!refCode.isEmpty())notifyRef();resetTrials();ready&=~(1<<id);fieldGrid.forget(id);
            calEnds=0;
            if(stage==1&&mode==ESCORT&&(vips&1<<id)!=0){
                vips=(vips&~(1<<id))|pick(allies(sideOf(id)));
            }
            if(stage==0&&!strictDuel&&Integer.bitCount(mask())<=2){fieldGrid.clear();ready=0;}
            if(stage==1&&mode==CONTRACT)for(int j=0;j<6;j++)if(target[j]==id)assign(j);
            if(stage==1&&mode==HOT&&lastPass==id)lastPass=-1;
            if(stage==0)clearSeries();
            
            for(int k=0;k<6;k++)if(k==id||launcher[k]==id)endRocket(k,2);
            for(int j=0;j<6;j++)if(owner[j]==id||mode!=CLASSIC&&j==id){owner[j]=-1;fuse[j]=0;}
            updateBounty();
            if(stage==1&&(!both()||mode==ESCORT&&!validTeams())){replayConsent=0;paused=false;stage=0;ready=0;broadcast("RESET");}
            cycle(now());
        }
        // Separate, opt-in referee socket. Never forward player traffic to it.
        private String refCode="";
        private Receiver referee;
        int replayConsent;
        int mapConsent,latestKiller=-1,latestVictim=-1;
        private long nextBoard;
        synchronized String allowRef(String code){
            if(!local||stage!=0)return refCode;
            if(referee!=null){referee.onEvent("STOP");referee=null;}
            refCode=code;mapConsent=0;notifyRef();return code;
        }
        void notifyRef(){
            if(local)broadcast("REFSTATE "+(refCode.isEmpty()?0:1)+" "+mapConsent);
        }
        synchronized boolean attach(Receiver p,String code){
            if(!local||referee!=null||code.isEmpty()||!code.equals(refCode))return false;
            referee=p;nextBoard=0;board(now());return true;
        }
        synchronized void detach(Receiver p){if(referee==p)referee=null;}
        synchronized boolean watchControl(Receiver p,String msg,long t){
            if(referee!=p)return false;
            if(msg.equals("PAUSE")&&stage==1&&!paused)command(0,"PAUSE",t);
            return msg.equals("PING")||msg.equals("PAUSE");
        }
        void board(long t){
            if(referee==null||now()<nextBoard)return;
            nextBoard=now()+450;
            int members=mask();
            boolean locate=stage==1&&field!=null&&!paused&&(mapConsent&members)==members;
            StringBuilder b=new StringBuilder("BOARD "+mode+" "+stage+" "+members+" "+(paused?1:0)+" "+
                (stage==1?Math.max(0,start+duration-t):0)+" "+(locate?1:0)+" "+latestKiller+" "+latestVictim+" "+winner+
                " "+homeScore[0]+" "+homeScore[1]+" "+red);
            for(int i=0;i<6;i++){
                boolean valid=locate&&reliableFix(i,t);
                b.append(' ').append(hp[slot(i)]).append(' ').append(frags[i]).append(' ').append(contribution[i])
                 .append(' ').append(goals[i]).append(' ').append(valid?field.state.east(fieldGrid.x[i]):999)
                 .append(' ').append(valid?field.state.north(fieldGrid.y[i]):999);
            }
            referee.onEvent(b.toString());
        }
        Receiver downstream;
        boolean local;
        // Only the local socket transport accepts a multi-line frame. The host
        // and every relay still receive their original single-line protocol.
        private StringBuilder frame;
        private void flushState(){
            String s=frame.toString();frame=null;
            for(int i=1;i<6;i++)if(players[i]!=null)players[i].onEvent(s);
        }
        boolean reliableFix(int k,long t){
            return fieldGrid.fresh(k,t)&&t-fieldGrid.stamp[k]<=2550&&
                fieldGrid.unstable[k]<=fieldGrid.stamp[k]&&(!outdoor(mode)||fieldGrid.err[k]<=65);
        }
        void broadcast(String line){
            if(frame!=null){
                if(frame.length()>0)frame.append('\n');
                frame.append(line);players[0].onEvent(line);return;
            }
            if(downstream!=null){players[0].onEvent(line);downstream.onEvent(line);}
            else for(Receiver r:players)if(r!=null)r.onEvent(line);
        }
        void settings(int game,int length,int stock,boolean on,boolean strict,boolean move){
            if(!validRules(game,length,stock))return;
            stock=Room.stock(game,stock);if(outdoor(game)||opt(16))strict=false;
            if(mode==game&&duration==length&&limit==stock&&on==skills&&strict==strictDuel&&move==walking)return;
            mode=game;duration=length;limit=stock;skills=on;strictDuel=strict;walking=move;
            revised();
        }
        void begin(long ts){
            if(replayConsent!=0)broadcast("REPLAY "+replayConsent);
            resetTrials();latestKiller=latestVictim=-1;
            Arrays.fill(lastPulse,-1);
            for(int[] a:new int[][]{scores,teamScore,ko,teamKo,contribution,regen,incoming})Arrays.fill(a,0);
            for(long[] a:new long[][]{shield,reload,useAt,smoke,guard,fuse,castAt,jam,armor,clear,nextHeal,blind,stall,immune,stallSafe})Arrays.fill(a,0);
            Arrays.fill(walked,-1);Arrays.fill(smokeAt,0);Arrays.fill(last,ts-1500);Arrays.fill(hp,100);Arrays.fill(lives,limit);
            Arrays.fill(zones,null);nextZones=0;
            Arrays.fill(owner,-1);Arrays.fill(bag,15);Arrays.fill(until,0);Arrays.fill(launcher,-1);
            for(int i=0;i<6;i++)rounds[i]=Gun.ALL[kit[i]].capacity;
            winner=-1;roster=mask();stage=1;start=ts+3000;resetExtras(ts);initField();calEnds=0;
            Arrays.fill(quietUntil,0);
            field=outdoor(mode)?new FieldGame(this):null;
        }
        // Optional per-recipient detail. HIT and DOWN keep their original wire format.
        final boolean[] wantsImpact=new boolean[6];
        void impact(int source,int victim,int weapon){
            if(secret(mode)||!Gun.valid(weapon))return;
            for(int i=0;i<players.length;i++)
                if(wantsImpact[i]&&players[i]!=null&&slot(i)==victim)
                    players[i].onEvent("IMPACT "+source+" "+weapon);
        }
        synchronized void command(int id,String msg,long ts){
            if(id<0||id>5||players[id]==null)return;
            if(stage==0&&daylight()&&(msg.equals("REPLAYOK 0")||msg.equals("REPLAYOK 1"))){
                if(msg.endsWith("1"))replayConsent|=1<<id;else replayConsent&=~(1<<id);
                broadcast("REPLAY "+replayConsent);return;
            }
            if(msg.equals("DETAIL 1")||msg.equals("DETAIL 0")){
                wantsImpact[id]=msg.endsWith("1");return;
            }
            if(local&&!refCode.isEmpty()&&msg.matches("MAPOK [01]")&&stage==0){
                if(msg.endsWith("1"))mapConsent|=1<<id;else mapConsent&=~(1<<id);
                notifyRef();return;
            }
            if(msg.startsWith("G ")||msg.equals("GOFF")){position(id,msg,ts);return;}
            if(stage==1&&id>0&&msg.matches("LAT [0-9]{1,4}")){
                latency[id]=Integer.parseInt(msg.substring(4));checked[id]=ts;return;
            }
            if(stage==1&&daylight()&&msg.matches("PINGCAL [0-9]{1,14}")){
                players[id].onEvent("CAL "+msg.substring(8)+" "+ts);return;
            }
            if(msg.startsWith("PULSE ")){acknowledgeLight(id,msg,ts);return;}
            if(msg.matches("SYNC [0-9]{1,14}")){
                players[id].onEvent("PONG "+msg.substring(5)+" "+(stage==1?Math.max(0,start+duration-ts):0));return;
            }
            if(stage==0){
                if(msg.startsWith("TEST ")||msg.startsWith("ANSWER ")){trial(id,msg,ts);return;}
                if(configure(id,msg)){cycle(ts);return;}
                if(id==0&&msg.matches("SCALE [0-9]{3,4}")){gridWidth=Math.min(1000,Math.max(225,Integer.parseInt(msg.substring(6))));return;}
                if(msg.matches("LAT [0-9]{1,4}")){
                    latency[id]=Integer.parseInt(msg.substring(4));checked[id]=ts;return;
                }
                if(id==0&&msg.equals("ALIGN")&&daylight()&&ts>=calEnds&&Integer.bitCount(mask())>=2){
                    resetTrials();calEnds=ts+30000;
                    broadcast("ALIGN "+(++calRound)+" "+idx(mask()&~1));return;
                }
                if(msg.matches("PINGCAL [0-9]{1,14}")){
                    players[id].onEvent("CAL "+msg.substring(8)+" "+ts);return;
                }
                if(id==0&&msg.matches("SET ([0-9]|1[0-9]|2[0-7]) [0-9]{5,6} [0-9]{1,2} [01]( [01])?( [01])?")){
                    String[] v=msg.split(" ");
                    settings(Integer.parseInt(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]),v[4].equals("1"),v.length>=6&&v[5].equals("1"),v.length==7&&v[6].equals("1"));
                }
                if(msg.startsWith("DREADY ")){
                    if(!daylight()||!fieldGrid.fresh(id,ts)||outdoor(mode)&&fieldGrid.err[id]>65)return;
                    msg=msg.substring(1);
                }else if(msg.startsWith("LREADY ")){
                    if(!strictDuel)return;
                    msg=msg.substring(1);
                }
                else if(msg.startsWith("READY ")&&(strictDuel||daylight()))return;
                if(msg.matches("READY [0-9]( [0-2][01]([0-9]|1[0-9]|2[0-9]|3[01]))?( [0-9]{1,8})?( [0-7][0-6])?")&&(ready&(1<<id))==0){
                    String[] v=msg.split(" ");
                    int version=v.length>=4?Integer.parseInt(v[3]):0;
                    int value=msg.charAt(6)-48;
                    if(Gun.valid(value)&&version==revision&&(v.length==2||v[2].matches("[0-2][01]([0-9]|1[0-9]|2[0-9]|3[01])"))){
                        if(mode!=GUN&&mode!=CHAMBER&&(banned&(1<<value))!=0){players[id].onEvent("WARN 1");return;}
                        int pick=v.length==5?v[4].charAt(0)-48:0;
                        if(jobs()&&opt(8)&&split(mode))for(int j=0;j<6;j++)if(j!=id&&(ready&(1<<j))!=0&&!hostile(id,j)&&job[j]==pick){players[id].onEvent("WARN 2");return;}
                        job[id]=pick;tool[id]=v.length==5?v[4].charAt(1)-48:0;
                        kit[id]=value;ready|=1<<id;
                        String code=v.length>=3?v[2]:"000";
                        bomb[id]=code.charAt(0)-48;aid[id]=code.charAt(1)-48;ability[id]=Integer.parseInt(code.substring(2));
                    }
                }
                if("WAIT".equals(msg))ready&=~(1<<id);
                if(id==0&&"START".equals(msg)&&outdoor(mode)){
                    for(int j=0;j<6;j++)if(players[j]!=null&&fieldGrid.err[j]>65)return;
                }
                if(id==0&&"START".equals(msg)&&validTeams()&&ready==mask()&&(!daylight()||fieldGrid.missing(mask(),ts)<0))begin(ts);
                cycle(ts);return;
            }
            if(stage==2){
                if(id==0&&"AGAIN".equals(msg)){replayConsent=0;ready=0;stage=0;cycle(ts);}
                return;
            }
            if(msg.equals("PAUSE")){if(!paused){pauseAt=ts;paused=true;Arrays.fill(helperTarget,-1);}cycle(ts);return;}
            if(paused){
                if(id==0&&msg.equals("RESUME")){resumeClock(ts);cycle(ts);}
                else if(id==0&&msg.equals("ABORT")){replayConsent=0;paused=false;ready=stage=0;clearSeries();broadcast("RESET");cycle(ts);}
                return;
            }
            if(msg.matches("RETURN [1-6]")&&rescue[id]>ts&&ts<start+duration){
                int n=msg.charAt(7)-48;
                if(ts-(rescue[id]-12000)>=n*250&&feet[id]-restartFeet[id]<n){
                    feet[id]=restartFeet[id]+n;
                    if(n==6){rescue[id]=0;hp[id]=25;lives[id]=1;shield[id]=ts+respawn;broadcast("SAVED "+id+" "+id);cycle(ts);}
                }
                return;
            }
            resolve(ts);
            if(finished(ts)){cycle(ts);return;}
            int team=slot(id),other=-1;
            if(ts<start||!active(team)||ts<shield[team]||waiting(ts))return;
            if(extras(id,msg,ts,team))return;
            if(fieldAction(id,msg,ts))return;
            if(hazard()&&(msg.startsWith("CAST")||msg.startsWith("USE")||msg.startsWith("WALK")))return;
            if(!msg.equals("PING"))helperTarget[id]=-1;
            if(walking&&ts>=blind[team]&&msg.matches("WALK [0-9]{1,2}")){
                int period=(int)((ts-start)/Trail.PERIOD);
                if(Integer.parseInt(msg.substring(5))!=period||walked[id]>=period||
                   ts-start-period*Trail.PERIOD<Trail.target(period)*Trail.MIN_STEP)return;
                walked[id]=period;
                int bonus=period%3;
                int drop=randomDrop(id);if(bonus==0&&hp[team]>=ceiling(team)||bonus==2&&drop==0)bonus=1;
                if(bonus==0)hp[team]=Math.min(ceiling(team),hp[team]+12);
                if(bonus==1)armor[team]=Math.max(ts+4000,armor[team]);
                if(bonus==2){bag[id]|=drop;players[id].onEvent("DROP "+Integer.numberOfTrailingZeros(drop));}
                players[id].onEvent("WON "+period+" "+bonus);cycle(ts);return;
            }
            if(walking&&"AIR".equals(msg)&&ts>=blind[team]&&smoke[team]>ts&&ts-smokeAt[team]>=4*Trail.MIN_STEP){
                smoke[team]=0;players[id].onEvent("AIR");cycle(ts);return;
            }
            if(msg.matches("DODGE [01]")){
                long elapsed=ts-(until[id]-Escape.TIME);
                if(until[id]>ts&&elapsed>=(msg.endsWith("0")?3700:(Escape.TAPS-1)*Escape.MIN_GAP-220))endRocket(id,0);
                return;
            }
            if(msg.matches("CAST( [0-5])?")){
                if(!skills||event==6||ts<castAt[id])return;
                int perk=ability[id];
                if(mute[id]>ts&&perk!=22||walking&&energy[id]<30&&perk!=23){deny(id,perk);return;}
                int locked=msg.length()==6?msg.charAt(5)-48:-1;
                if((perk==3||perk==6)&&concealed(locked,ts))return;
                if(perk>=17){
                    if(!highSkill(id,perk,locked,ts)){deny(id,perk);return;}
                }else if(perk>=9){
                    if(!castNew(id,perk,locked,ts)){deny(id,perk);return;}
                }else if(perk==5){
                    if(ts<blind[team]||ts<jam[team]||ts<smoke[team])return;
                    int affected=0;
                    for(int k=0;k<6;k++)if(valid(id,k)&&ts>=shield[k]&&ts>=guard[k]&&ts>=clear[k]&&ts>=immune[k]){
                        blind[k]=ts+BLACKOUT;immune[k]=ts+8000;affected++;
                    }
                    if(affected==0){players[id].onEvent("DENY 5");return;}
                }else if(perk==6){
                    if(msg.length()!=6||ts<jam[team]||ts<smoke[team]||ts<blind[team])return;
                    int dest=msg.charAt(5)-48,k=slot(dest);
                    if(players[dest]==null||!valid(id,k)||ts<shield[k]||ts<guard[k]||ts<clear[k]||ts<stallSafe[dest]){
                        players[id].onEvent("DENY 6");return;
                    }
                    stall[dest]=ts+STALL;stallSafe[dest]=ts+9000;
                    players[dest].onEvent("FAULT "+id);
                }else if(perk==7){
                    int bit=supply(mode,bag[id]);
                    if(bit==0){players[id].onEvent("DENY 7");return;}
                    bag[id]|=bit;
                }else if(perk==8){
                    int removed=0;
                    for(int k=0;k<6;k++)if(!hostile(id,k)){
                        if(fuse[k]!=0){broadcast("BLAST "+owner[k]+" 0 "+k);fuse[k]=0;owner[k]=-1;removed++;}
                        if(until[k]!=0){endRocket(k,3);removed++;}
                    }
                    for(Zone z:zones)if(z!=null&&hostile(z.source,id)&&z.inside(fieldGrid,id,ts)){
                        finishZone(z,-1,0);removed++;
                    }
                    if(removed==0){players[id].onEvent("DENY 8");return;}
                }else if(perk==3){
                    if(msg.length()!=6||ts<blind[team]||ts+Escape.TIME>=start+duration||ts<jam[team]||ts<smoke[team])return;
                    int dest=msg.charAt(5)-48,k=slot(dest);
                    if(players[dest]==null||!valid(id,k)||ts<shield[k]||ts<guard[k])return;
                    for(int i=0;i<6;i++)if(slot(i)==k&&until[i]!=0){players[id].onEvent("BUSY");return;}
                    launcher[dest]=id;until[dest]=ts+Escape.TIME;
                    broadcast("ROCKET "+id+" "+dest);
                }else if(perk==4){
                    if(hp[team]>=ceiling(team))return;
                    hp[team]=Math.min(ceiling(team),hp[team]+24);
                }else if(perk==0){
                    if(rounds[id]>=Gun.ALL[kit[id]].capacity&&reload[id]==0)return;
                    if(reload[id]>0&&ts>=reload[id])return;
                    reload[id]=0;rounds[id]=Gun.ALL[kit[id]].capacity;
                }else{
                    if(ts<(perk==1?armor[team]:clear[team]))return;
                    for(int k=0;k<6;k++)if(active(k)&&!hostile(id,k)){
                        if(perk==1)armor[k]=ts+3000;
                        else{
                            jam[k]=smoke[k]=blind[k]=0;clear[k]=ts+4000;
                            for(int j=0;j<6;j++)if(slot(j)==k)stall[j]=mute[j]=0;
                        }
                    }
                }
                if(walking&&perk!=23)energy[id]-=30;
                if(perk==27||perk==28||perk==25||perk==3||perk==5||perk==6||perk==11||perk==14||perk==16)unmask(id);
                castAt[id]=ts+castDelay(perk,rate);
                broadcast("CAST "+id+" "+perk);cycle(ts);return;
            }
            if(msg.startsWith("USE ")){
                if(!msg.matches("USE [0-3]( [0-5])?"))return;
                int k=msg.charAt(4)-48;
                if(msg.length()==7){
                    int dest=msg.charAt(6)-48;
                    if(players[dest]==null)return;
                    other=slot(dest);
                }
                if(k<2&&(concealed(msg.length()==7?msg.charAt(6)-48:-1,ts)||!valid(id,other)||other==team||ts<blind[team]||ts<jam[team]||ts<smoke[team]))return;
                if(ts<useAt[id]||(bag[id]&(1<<k))==0)return;
                switch(k){
                  case 0:
                    if(daylight()){
                        if(msg.length()!=7||zones[id]!=null||ts+Zone.DELAY>=start+duration)return;
                        int mark=msg.charAt(6)-48;
                        if(mark==id||!hostile(id,mark)||!Zone.usable(fieldGrid,mark,ts)
                            ||!Zone.usable(fieldGrid,id,ts)){
                            players[id].onEvent("ZGPS");return;
                        }
                        zones[id]=new Zone(id,mark,bomb[id],fieldGrid.x[mark],fieldGrid.y[mark],gridWidth,ts+Zone.DELAY);
                        nextZones=0;break;
                    }
                    if(fuse[other]!=0||ts<smoke[team]||ts<shield[other]||(ts<guard[other]&&bomb[id]!=2)||ts<jam[team]||ts+FUSE>=start+duration)return;
                    fuse[other]=ts+FUSE;owner[other]=id;incoming[other]=bomb[id];break;
                  case 1:
                    if(ts<smoke[other]||ts<clear[other]||ts<shield[other])return;
                    smokeAt[other]=ts;smoke[other]=ts+SMOKE;break;
                  case 2:
                    if(ts<guard[team])return;
                    guard[team]=ts+GUARD;break;
                  case 3:
                    if(hp[team]>=ceiling(team))return;
                    if(aid[id]==0)hp[team]=Math.min(ceiling(team),hp[team]+40);
                    else{if(regen[team]>0)return;regen[team]=6;nextHeal[team]=ts+1000;}
                    break;
                }
                if(k<2)unmask(id);
                if(k==0&&extraBomb[id]>0)extraBomb[id]--;else bag[id]&=~(1<<k);useAt[id]=ts+COOLDOWN;
                broadcast("USE "+id+" "+k+" "+(k==0?bomb[id]:k==3?aid[id]:0)+" "+(k<2?other:team));
                cycle(ts);return;
            }
            Gun gun=Gun.ALL[kit[id]];
            if(reload[id]!=0 && ts>=reload[id]){rounds[id]=mode==CHAMBER?1:gun.capacity;reload[id]=0;}
            if(reload[id]!=0)return;
            if(mode!=CHAMBER&&"RELOAD".equals(msg)&&rounds[id]<gun.capacity){reload[id]=ts+load(id,ts)-65;return;}
            if(ts<blind[team]||ts<stall[id])return;
            boolean miss=msg.equals("MISS");
            if(!miss){
                if(!msg.matches("SHOT [0-5]"))return;
                int dest=msg.charAt(5)-48;
                if(players[dest]==null)return;
                other=slot(dest);
                if(id==dest||!active(other))return;
                if(mode==CONTRACT&&dest!=target[id])return;
                if(mode==HOT&&(hot!=id||ts<returnAt))return;
                if(!valid(id,other)&&mode!=TRAITOR&&!(opt(4)&&split(mode)))return;
                if(concealed(dest,ts)||evade[dest]>ts)miss=true;
                if(local&&daylight()&&(!reliableFix(id,ts)||!reliableFix(dest,ts)))miss=true;
            }
            int interval=rapid[id]>ts?gun.interval*80/100:gun.interval;
            if(ts-last[id]<interval-Math.min(46,interval/5))return;
            last[id]=ts;shots[id]++;unmask(id);
            if(daylight()&&!secret(mode)&&quietUntil[id]<=ts)broadcast("SFX "+id+" "+kit[id]);
            if(event!=2&&--rounds[id]<=0)reload[id]=ts+load(id,ts)-65;
            if(miss||ts<smoke[team]||ts<jam[team]||ts<shield[other]||ts<guard[other])return;
            hits[id]++;
            if(mode==HOT){
                hot=other;lastPass=id;returnAt=ts+1100;contribution[id]+=5;scores[id]+=5;broadcast("PASS "+id+" "+other);
            }else if(mode==TRAITOR&&!hostile(id,other)){
                hp[id]=Math.max(1,hp[id]-25);players[id].onEvent("WARN 3");
            }else if(!hostile(id,other)&&opt(4)&&split(mode)){
                hp[other]=Math.max(1,hp[other]-gun.power/2);broadcast("HIT "+id+" 0 "+other);
                impact(id,other,kit[id]);
            }else damage(id,other,mode==CHAMBER?500:field!=null&&field.revenge[id]>ts?gun.power*5/4:gun.power,ts,true,kit[id]);
            cycle(ts);
        }
        void damage(int id,int other,int power,long ts){
            damage(id,other,power,ts,true);
        }
        void damage(int id,int other,int power,long ts,boolean reflectable){
            damage(id,other,power,ts,reflectable,-1);
        }
        // Capture the gun before report() advances the shooter's loadout in Gun Game.
        void damage(int id,int other,int power,long ts,boolean reflectable,int weapon){
            if(id<0||id>5)return;
            int team=slot(id);
            if(!valid(id,other)||team==other||players[id]==null)return;
            int defender=other;
            if(mode==CLASSIC){
                while(defender<6&&players[defender]==null)defender+=2;
                if(skills)for(int i=other;i<6;i+=2)if(players[i]!=null&&ability[i]==12&&(spent&(1<<i))==0){defender=i;break;}
            }
            if(defender>=6)return;
            if(event==0)power*=2;
            if(skills&&!hazard()&&event!=6&&ability[id]==24&&hp[team]*5<ceiling(team)&&hp[team]>0)power=power*12/10;
            if(mode==HORROR&&side(roles,id)==1)power+=Math.min(18,(int)((ts-start)/30000)*3);
            int absorb=Math.min(power,plate[other]);plate[other]-=absorb;power-=absorb;if(power<=0)return;
            if(hp[other]>25)restartFeet[defender]=feet[defender];
            int damage=Math.min(!camp(defender,ts)&&ts<armor[other]?2*((power+2)/4):power,hp[other]);
            boolean reflected=reflectable&&ts<mirror[other]&&!camp(defender,ts);
            if(damage>=hp[other]&&guardian[other]>ts){
                guardian[other]=0;damage=hp[other]-1;broadcast("SURVIVE "+defender);
            }else if(damage>=hp[other]&&skills&&!hazard()&&event!=6&&ability[defender]==12&&(spent&(1<<defender))==0){
                damage=hp[other]-1;spent|=1<<defender;
                broadcast("SURVIVE "+defender);
            }
            if(damage<=0)return;
            hp[other]-=damage;dealt[id]+=damage;recent[other][id]=ts;
            if(vamp[id]>ts&&hp[team]>0)hp[team]=Math.min(ceiling(team),hp[team]+damage/4);
            boolean down=hp[other]<=0;
            int points=Gun.points(damage,down)+(down&&bounty==other?50:0);
            if(down){
                for(int k=0;k<6;k++)if(slot(k)==other){endRocket(k,2);stall[k]=0;}
                if(fuse[other]!=0){broadcast("BLAST "+owner[other]+" 0 "+other);fuse[other]=0;owner[other]=-1;}
                blind[other]=jam[other]=smoke[other]=armor[other]=clear[other]=0;
                latestKiller=secret(mode)?-1:id;latestVictim=other;broadcast("DOWN "+other+" "+latestKiller);
                ko[team]++;teamKo[sideOf(id)]++;regen[other]=0;guard[other]=0;
                report(id,other,ts);
                if(mode==CROWN&&roles==(1<<other))transfer(id,ts);
                if(mode==CHAMBER)refill(id);
                if(split(mode)&&job(id,7))for(int j=0;j<6;j++)
                    if(j!=id&&players[j]!=null&&!hostile(id,j)&&active(j))refill(j);
                if(field!=null)field.down(other,ts);
                claim[other]=0;plate[other]=0;
                for(int j=0;j<6;j++)if(slot(j)==other){gas[j]=mine[j]=rapid[j]=jammer[j]=0;defib[j]=0;}
                if(mode==RELAY&&hand[sideOf(other)]==other){int s=sideOf(other);int j=idx(allies(s)&connectedAlive());if(j>=0){hand[s]=j;homeFeet[s]=feet[j];}else homeFeet[s]=feet[other];}
                if(mode==CONFIRM){confirmBy[other]=id;confirmTime[other]=ts+9500;}
                if(mode==CONTRACT){goals[id]++;assign(id);}
                boolean convert=infected(mode)&&(roles&(1<<other))==0;
                if(convert){
                    roles|=1<<other;
                    for(int i=0;i<6;i++){
                        if(owner[i]==other){owner[i]=-1;fuse[i]=0;}
                        if(launcher[i]==other)endRocket(i,2);
                    }
                    broadcast("TURN "+other);
                }
                if(!overtime&&(limit==0||mode==HUNT&&(roles&(1<<other))!=0)||--lives[other]>0){
                    hp[other]=ceiling(other);shield[other]=ts+(mode==CONFIRM?10000:respawn);}
                else{
                    if(!overtime&&skills&&event!=6&&ability[other]==19&&secondChance(mode,limit)&&(spent&(1<<other))==0){
                        rescue[other]=ts+12000;spent|=1<<other;restartFeet[other]=feet[other];
                    }else if(!overtime&&canAid(mode)&&(vips&(1<<other))==0&&(returned&(1<<other))==0)fallen[other]=ts+18000;
                    shield[other]=jam[other]=smoke[other]=fuse[other]=armor[other]=clear[other]=0;owner[other]=-1;
                    for(int i=0;i<6;i++)if(until[i]!=0&&slot(launcher[i])==other)endRocket(i,2);
                    for(int i=0;i<6;i++)if(owner[i]!=-1&&slot(owner[i])==other){fuse[i]=0;owner[i]=-1;}
                }
            }
            scores[team]+=points;contribution[id]+=points;teamScore[sideOf(id)]+=points;
            if(secret(mode)){
                // Preserve the HIT shape. Only the shooter needs the score confirmation.
                players[id].onEvent("HIT "+id+" "+points+" "+other);
                if(players[other]!=null)players[other].onEvent("HIT -1 0 "+other);
            }else broadcast("HIT "+id+" "+points+" "+other);
            impact(id,other,weapon);
            if(reflected&&hp[team]>1&&ts>=shield[team]&&guard[team]<=ts){
                int n=Math.min(hp[team]-1,Math.max(1,damage*3/10));
                if(players[mirrorOwner[other]]!=null)defender=mirrorOwner[other];
                hp[team]-=n;dealt[defender]+=n;
                broadcast("HIT "+defender+" 0 "+team);
            }
            updateBounty();
        }
        private void heal(int team,long t){
            while(regen[team]>0&&nextHeal[team]<=t&&nextHeal[team]<start+duration){
                hp[team]=Math.min(ceiling(team),hp[team]+10);nextHeal[team]+=1000;regen[team]--;
            }
        }
        // outcome 0 = evaded, 1 = damage, 2 = cancelled, 3 = shield
        private void endRocket(int k,int outcome){
            if(until[k]==0)return;
            int id=launcher[k];until[k]=0;launcher[k]=-1;
            broadcast("ENDROCKET "+id+" "+k+" "+outcome);
        }
        final Zone[] zones=new Zone[6];
        long nextZones;
        void finishZone(Zone z,int hits,int blocked){
            zones[z.source]=null;
            broadcast("ZEND "+z.source+" "+z.end+" "+hits+" "+blocked);
        }
        void explode(Zone z){
            int id=z.source,hit=0,stopped=0,seen=0;
            long at=z.end;
            if(players[id]==null||at>=start+duration){finishZone(z,-1,0);return;}
            for(int p=0;p<6;p++){
                int k=slot(p),bit=1<<k;
                if(players[p]==null||p==id||k==slot(id)||!valid(id,k)||!hostile(id,p)
                    ||(seen&bit)!=0||!z.inside(fieldGrid,p,at))continue;
                seen|=bit; // Classic has one shared HP pool per side.
                heal(k,at);
                if(shield[k]>at||(guard[k]>at&&z.kind!=2)){stopped|=bit;continue;}
                if(z.kind==1&&clear[k]<=at)jam[k]=at+1400;
                hit|=bit;
                damage(id,k,bombPower(z.kind),at,false);
            }
            finishZone(z,hit,stopped);
        }
        private void resolve(long t){
            updateField(t);if(field!=null)field.tick(t);
            // Process detonations in chronological order, even on a delayed network tick.
            while(true){
                int who=-1;
                for(int k=0;k<6;k++)if(fuse[k]!=0&&fuse[k]<=t&&(who<0||fuse[k]<fuse[who]))who=k;
                int dest=-1;
                for(int k=0;k<6;k++)if(until[k]!=0&&until[k]<=t&&(dest<0||until[k]<until[dest]))dest=k;
                Zone first=null;
                for(Zone z:zones)if(z!=null&&z.end<=t&&(first==null||z.end<first.end))first=z;
                if(first!=null&&(who<0||first.end<=fuse[who])&&(dest<0||first.end<=until[dest])){
                    explode(first);continue;
                }
                if(dest>=0&&(who<0||until[dest]<fuse[who])){
                    int id=launcher[dest],k=slot(dest);long when=until[dest];
                    if(players[dest]==null||players[id]==null||!active(k)||when>=start+duration){endRocket(dest,2);continue;}
                    heal(k,when);
                    boolean blocked=when<guard[k]||when<shield[k];
                    endRocket(dest,blocked?3:1);
                    if(!blocked)damage(id,k,46,when);
                    continue;
                }
                if(who<0)break;
                long when=fuse[who];int id=owner[who];fuse[who]=0;owner[who]=-1;
                if(id<0||players[id]==null||!valid(id,who)||when>=start+duration)continue;
                heal(who,when);
                boolean blocked=(when<guard[who]&&bomb[id]!=2)||when<shield[who];
                broadcast("BLAST "+id+" "+(blocked?0:1)+" "+who);
                if(!blocked){
                    if(bomb[id]==1&&when>=clear[who])jam[who]=when+1400;
                    damage(id,who,bombPower(bomb[id]),when,false);
                }
            }
            for(int k=0;k<6;k++)heal(k,t);
        }
        boolean finished(long t){
            if(field!=null)return field.finished(t);
            int live=0,alive=0;
            for(int k=0;k<6;k++)if(active(k)||rescue[k]>t&&players[k]!=null){live|=1<<(solo(mode)?k:sideOf(k));alive|=1<<k;}
            if(special(mode)){
                if((alive&~roles)==0){winner=1;return true;}
                if((alive&roles)==0||t>=start+duration){winner=t>=start+duration&&mode==BOSS&&(alive&roles)!=0?1:0;return true;}
                return false;
            }
            if(mode==VIP){
                int vip=alive&vips;
                if((vip&~red)==0||(vip&red)==0){winner=vip==0?-1:(vip&~red)!=0?0:1;return true;}
            }
            if(mode==GUN&&master>=0){winner=master;return true;}
            if(Integer.bitCount(live)==1){winner=Integer.numberOfTrailingZeros(live);return true;}
            if(t<start+duration)return false;
            int best=-1;winner=-1;
            for(int i=0;i<(solo(mode)?6:2);i++){
                if((live&(1<<i))==0)continue;
                int total=mode==HILL||mode==RELAY?homeScore[i]:mode==HOT?lives[i]*100000+scores[i]:mode==CONFIRM||mode==CROWN?goals[i]*100000+scores[i]:mode==CLASSIC?teamScore[i]:mode==BOUNTY?scores[i]:
                        mode==VIP?hp[Integer.numberOfTrailingZeros(vips&(i==0?~red:red))]*100000+teamScore[i]:
                        mode==TDM?teamKo[i]*100000+teamScore[i]:ko[i]*100000+scores[i];
                if(total>best){best=total;winner=i;}else if(total==best)winner=-1;
            }
            return true;
        }
        synchronized void cycle(long t){
            if(paused)t=pauseAt;
            if(stage==0)checkLinks(t);
            if(stage==1&&!paused&&t>=nextNet){
                nextNet=t+1100;
                int slow=-1;
                for(int i=1;i<6;i++)if(players[i]!=null&&checked[i]>=start-3000&&checked[i]>0&&t-checked[i]<4100&&
                    (slow<0||latency[i]>latency[slow]))slow=i;
                if(slow>0)players[0].onEvent("NET "+slow+" "+latency[slow]);
            }
            if(stage==0&&daylight())for(int i=0;i<6;i++)if(!fieldGrid.fresh(i,t)||outdoor(mode)&&fieldGrid.err[i]>65)ready&=~(1<<i);
            if(stage==2){fieldGrid.clear();replayConsent=0;}
            if(stage==1&&!paused){resolve(t);if(decide(t)){stage=2;endSeries();}}
            if(stage==1&&!paused&&t>=nextZones){
                for(Zone z:zones)if(z!=null)broadcast(z.packet());
                nextZones=t+500;
            }
            if(stage==1&&field!=null)field.map(t);
            if(local&&referee!=null)board(t);
            if(stage==1&&local)frame=new StringBuilder(1024);
            if(stage>0){fieldStatus(t);if(stage==2)awards();}
            if(stage>0){status(t);if(stage==2)stats();}
            StringBuilder line=new StringBuilder("S ").append(stage).append(' ').append(mask()).append(' ').append(ready)
                .append(' ').append(stage==1?Math.max(0,start+duration-t):0);
            for(int i=0;i<2;i++)appendStats(line,i,t);
            for(int score:contribution)line.append(' ').append(score);
            for(int i=2;i<6;i++)appendStats(line,i,t);
            for(int k:lives)line.append(' ').append(k);
            for(int k:ko)line.append(' ').append(k);
            line.append(' ').append(winner).append(' ').append(roster);
            for(int i=0;i<2;i++)line.append(' ').append(teamKo[i]).append(' ').append(teamScore[i]);
            broadcast(line.toString());
            if(stage!=1)return;
            StringBuilder e=new StringBuilder("E");
            for(int i=0;i<2;i++)appendTime(e,i,t);
            for(int item:bag)e.append(' ').append(item);
            for(int i=0;i<2;i++)appendEffects(e,i,t);
            for(int i=2;i<6;i++){appendTime(e,i,t);appendEffects(e,i,t);}
            for(int k:incoming)e.append(' ').append(k);
            for(long tEnd:blind)e.append(' ').append(Math.max(0,tEnd-t));
            for(long tEnd:stall)e.append(' ').append(Math.max(0,tEnd-t));
            broadcast(e.toString());if(frame!=null)flushState();
        }
        void appendStats(StringBuilder b,int i,long t){
            b.append(' ').append(scores[i]).append(' ').append(hp[i]).append(' ').append(Math.max(0,shield[i]-t));
        }
        void appendTime(StringBuilder b,int i,long t){
            b.append(' ').append(Math.max(0,smoke[i]-t)).append(' ').append(Math.max(0,guard[i]-t)).append(' ').append(Math.max(0,fuse[i]-t));
        }
        void appendEffects(StringBuilder e,int i,long t){
            e.append(' ').append(Math.max(0,jam[i]-t)).append(' ').append(Math.max(0,armor[i]-t))
                .append(' ').append(Math.max(0,clear[i]-t)).append(' ').append(regen[i]);
        }
    }
}
