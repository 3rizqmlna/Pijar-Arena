package id.pijar.game;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** The host tests two separate clients against the actual pair of room
 * topics. Only the first client survives. No test player appears on the roster. */
final class LinkTest implements Closeable {
    static void receive(Mqtt client,Online.Envelope envelope,String expected,long until)throws Exception{
        while(Room.now()<until){
            client.timeout((int)Math.max(100,until-Room.now()));
            String got=envelope.open(client.receive(),client.incoming);
            if(got!=null&&Arrays.asList(got.split("\n")).contains(expected))return;
        }
        throw new SocketTimeoutException("pair");
    }
    static void verify(Mqtt host,Mqtt guest,String code)throws Exception{
        Online.Envelope a=new Online.Envelope(code),b=new Online.Envelope(code);
        long until=Room.now()+(host instanceof WebRelay?12400:6200);
        // MQTT QoS 0 can lose an initial probe. Retry with fresh nonces
        // inside the same deadline instead of abandoning the route immediately.
        for(int attempt=0;attempt<2;attempt++){
            long due=attempt==0?until-(host instanceof WebRelay?5000:3100):until;
            String challenge="CHECK "+Online.token(16),reply="OK "+Online.token(16);
            try{
                guest.publish(b.seal(challenge,guest.outgoing));
                receive(host,a,challenge,due);
                host.publish(a.seal(reply,host.outgoing));
                receive(guest,b,reply,due);
                host.timeout(10500);
                return;
            }catch(SocketTimeoutException lost){
                if(attempt==1||Room.now()>=until)throw lost;
            }
        }
    }

    /** Optional complete online match test from a single handset. */
    static final class Peer {
        final BlockingQueue<String> inbox=new LinkedBlockingQueue<>();
        final Room room=new Room(inbox::offer);
    }
    final Peer a=new Peer(),b=new Peer();
    volatile boolean cancelled;
    String path="",step="";
    String await(Peer p,String prefix,int budget)throws Exception{
        long due=Room.now()+budget;
        while(!cancelled&&Room.now()<due){
            String s=p.inbox.poll(120,TimeUnit.MILLISECONDS);
            if(s==null)continue;
            if(s.startsWith("ERROR "))throw new IOException(s.substring(6));
            if(s.startsWith("PATH ")){
                String[] v=s.split(" ");
                path=Relay.NAMES[Integer.parseInt(v[1])]+" / "+v[2];
            }
            if(s.equals("LINKDOWN"))throw new IOException("lost");
            if(s.startsWith(prefix))return s;
        }
        throw new IOException("timeout");
    }
    static String stats(long[] samples) {
        long[] sorted=samples.clone();
        Arrays.sort(sorted);
        int fast=0;
        for(long sample:sorted)if(sample<60)fast++;
        int n=sorted.length;
        long mid=sorted[(n-1)/2]+sorted[n/2];
        return "Median "+mid/2+(mid%2==0?"":",5")+" ms  •  Puncak "+sorted[n-1]+" ms\n"+
            fast+" dari "+n+" di bawah 60 ms\nDua koneksi di satu HP. Cek lagi di HP tamu saat main.";
    }
    String run(int pick,Relay.Path[] paths,Room.Receiver progress){
        try{
            progress.onEvent(step="Membuat ruang uji");
            a.room.internet(true,null,new Relay(paths),pick);
            String code=await(a,"ROOM 0 ",33000).split(" ")[2];
            String admin=path;
            progress.onEvent(step="Menyambungkan pemain kedua");
            b.room.internet(false,code,new Relay(paths),-1);
            await(b,"ROOM 1",30300);
            String guest=path;
            await(a,"S 0 3 ",6000);
            long[] samples=new long[12];
            for(int j=0;j<samples.length;j++){
                if(cancelled)throw new InterruptedException();
                progress.onEvent(step="Uji ping  "+(j+1)+" / 12");
                int seq=117+j;
                long start=Room.now();
                b.room.send("PINGCAL "+seq);
                await(b,"CAL "+seq+" ",6000);
                samples[j]=Room.now()-start;
                Thread.sleep(95);
            }
            long rtt=0;
            for(long v:samples)rtt=Math.max(rtt,v);
            progress.onEvent(step="Menguji konfirmasi bidikan");
            b.room.send("TEST 0 111");await(a,"CHECK 1 111",5800);
            a.room.send("ANSWER 1 111 1");await(b,"CHECKED 0 111 1",5800);
            a.room.send("READY 0");b.room.send("READY 0");
            await(a,"S 0 3 3 ",6000);a.room.send("START");
            progress.onEvent(step="Menguji tembakan dan skor");
            await(b,"S 1 3 3 ",6000);
            long delay=a.room.match.start+125-Room.now();
            if(delay>0)Thread.sleep(delay);
            b.room.send("SHOT 0");
            await(a,"HIT 1 10 0",6000);await(b,"HIT 1 10 0",6000);
            String s=await(b,"S 1 3 3 ",5000);
            if(!s.split(" ")[6].equals("80")||a.room.match.hp[0]!=80)throw new IOException("skor");
            progress.onEvent(step="Menguji sambung ulang");
            b.room.link.channel.close();
            long stop=Room.now()+19500;boolean restored=false,down=false,assigned=false;
            while(!cancelled&&Room.now()<stop){
                String evt=b.inbox.poll(120,TimeUnit.MILLISECONDS);if(evt==null)continue;
                if(evt.startsWith("ERROR "))throw new IOException(evt.substring(6));
                if(evt.equals("LINKDOWN"))down=true;
                if(down&&evt.equals("ROOM 1"))assigned=true;
                if(assigned&&evt.startsWith("S 1 3 3 ")){
                    String[] fields=evt.split(" ");
                    restored=fields[6].equals("80")&&fields[8].equals("10");break;
                }
            }
            if(!restored)throw new IOException("resume");
            return "OK\nAdmin  •  "+admin+"\nTamu  •  "+guest+"\n"+stats(samples)+"\n\nUji bidik dan sambung ulang berhasil. Skor tetap 10 dan HP admin 80."+
                (rtt>700?"\n\nRespons lambat. Tembakan bisa terlambat. Coba jaringan lain atau Wi-Fi lokal sebelum bertanding.":"");
        }catch(Exception e){
            String why=e instanceof IOException?e.getMessage():"transport";
            return "FAIL\n"+step+(path.isEmpty()?"":"\n"+path)+"\n"+why;
        }finally{close();}
    }
    public void close(){cancelled=true;b.room.close();a.room.close();}
}
