package id.pijar.game;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import static id.pijar.game.MatchTest.*;
/** Test-only, isolated TLS broker serving a single match locally. */
public final class OnlineTest {
    static class Hub implements Closeable{
        final SSLServerSocket server;
        final List<Connection> peers=new CopyOnWriteArrayList<>();
        final ExecutorService pool=Executors.newCachedThreadPool();
        final boolean web;
        boolean dropNext;
        Hub()throws Exception{this(false);}
        Hub(boolean ws)throws Exception{
            web=ws;
            server=(SSLServerSocket)SSLServerSocketFactory.getDefault().createServerSocket(0,8,InetAddress.getByName("127.0.0.1"));
            pool.submit(()->{
                try{while(!server.isClosed()){
                    Connection c=new Connection(server.accept());peers.add(c);pool.submit(c);
                }}catch(IOException ignored){}
            });
        }
        class Connection implements Runnable{
            Socket socket;volatile String sub="";
            Connection(Socket s){socket=s;}
            void frame(int op,byte[] packet)throws Exception{
                DataOutputStream d=new DataOutputStream(socket.getOutputStream());
                d.writeByte(op);
                if(packet.length<126)d.writeByte(packet.length);else{d.writeByte(126);d.writeShort(packet.length);}
                d.write(packet);d.flush();
            }
            synchronized void respond(int head,byte[] bytes)throws Exception{
                byte[] data=Mqtt.packet(head,bytes);
                if(!web)socket.getOutputStream().write(data);
                else if(head==48&&data.length>64){
                    frame(2,Arrays.copyOf(data,4));
                    frame(137,new byte[]{55});
                    frame(128,Arrays.copyOfRange(data,4,data.length));
                }else frame(130,data);
            }
            void upgrade(DataInputStream in)throws Exception{
                if(in.readUnsignedByte()!=71)throw new EOFException();String req="G"+WebTunnel.header(in);ensure(req.startsWith("GET /mqtt HTTP/1.1")&&req.contains("Sec-WebSocket-Protocol: mqtt"));
                String key=req.split("Sec-WebSocket-Key: ")[1].split("\r\n")[0];
                String response="HTTP/1.1 101 Switching Protocols\r\nConnection: Upgrade\r\nUpgrade: websocket\r\nSec-WebSocket-Protocol: mqtt\r\nSec-WebSocket-Accept: "+WebTunnel.accept(key)+"\r\n\r\n";
                socket.getOutputStream().write(response.getBytes("US-ASCII"));
            }
            byte[] request(DataInputStream in)throws Exception{
                if(!web)return Mqtt.read(in);
                while(true){
                    int head=in.readUnsignedByte(),n=in.readUnsignedByte();ensure((n&128)!=0);
                    n&=127;if(n==126)n=in.readUnsignedShort();
                    byte[] mask=new byte[4],data=new byte[n];in.readFully(mask);in.readFully(data);
                    for(int i=0;i<n;i++)data[i]^=mask[i%4];
                    if(head==138){ensure(n==1&&data[0]==55);continue;}
                    ensure(head==130);return Mqtt.read(new DataInputStream(new ByteArrayInputStream(data)));
                }
            }
            public void run(){
                try{
                    DataInputStream in=new DataInputStream(socket.getInputStream());
                    if(web)upgrade(in);
                    while(true){
                        byte[] p=request(in);
                        DataInputStream data=new DataInputStream(new ByteArrayInputStream(p,1,p.length-1));
                        switch(p[0]&255){
                            case 16:ensure(data.readUTF().equals("MQTT")&&data.readByte()==4&&data.readByte()==2);respond(32,new byte[]{0,0});break;
                            case 130:ensure(data.readShort()==1);sub=data.readUTF();ensure(data.readByte()==0);respond(144,new byte[]{0,1,0});break;
                            case 192:respond(208,new byte[0]);break;
                            case 48:
                                String topic=data.readUTF();
                                if(dropNext){dropNext=false;break;}
                                ensure(!new String(p,"ISO-8859-1").contains("LREADY "));
                                for(Connection c:peers)if(topic.equals(c.sub))try{c.respond(48,Arrays.copyOfRange(p,1,p.length));}catch(IOException e){peers.remove(c);}
                                break;
                            default:throw new AssertionError();
                        }
                    }
                }catch(Exception ignored){}finally{peers.remove(this);}
            }
        }
        public void close()throws IOException{server.close();for(Connection c:peers)c.socket.close();pool.shutdownNow();}
    }
    public static void main(String[] args)throws Exception{
        String key=Online.token(16);Online.Envelope a=new Online.Envelope(key),b=new Online.Envelope(key);
        byte[] one=a.seal("HELLO","A");
        ensure(b.open(one,"B")==null&&b.open(one,"A").equals("HELLO")&&b.open(one,"A")==null);
        ensure(!Online.valid("0000")&&Online.valid(key));
        ensure(WebTunnel.accept("dGhlIHNhbXBsZSBub25jZQ==").equals("s3pPLMBiTxaQ9kYGzzhZRbK+xOo="));
        for(int i=0;i<3;i++)for(int j=0;j<30;j++)ensure(Relay.group(Relay.invite(i))==i);
        try(Hub hub=new Hub(true)){
            int port=hub.server.getLocalPort();
            Relay.Path path=new Relay.Path(1,0,new Mqtt("localhost",port,true));
            hub.dropNext=true;
            String outcome=new LinkTest().run(-1,new Relay.Path[]{path},s->{});
            if(!outcome.startsWith("OK"))throw new AssertionError(outcome);
            System.out.println("Uji online passed via WSS loopback: join, 2 clients, first probe lost, aim acknowledgement, shot and score, 80 HP");
            Player[] p={new Player(),new Player(),new Player()};
            try{
                p[0].room.internet(true,null,new Relay(path),-1);
                String code=p[0].next("ROOM 0 ").split(" ")[2];
                p[0].room.send("SET 1 90000 3 1 0 0");
                for(int i=1;i<3;i++){
                    p[i].room.internet(false,code,new Relay(path),-1);
                    p[i].next("ROOM "+i);p[i].next("RULE 1 1 90000 3 1 0 0");
                }
                for(Player x:p)x.next("S 0 7 ");
                for(int i=0;i<3;i++){
                    p[i].room.send("G "+(i==2?650:664)+" "+(i==1?612:600)+" 30 "+Daylight.phase(Room.now()));
                    for(Player x:p)x.next("GRID "+i+" ");
                    p[i].room.send("DREADY 0 001 1");
                }
                p[0].next("S 0 7 7 ");p[0].room.send("START");
                for(Player x:p)x.next("S 1 7 7 ");
                Thread.sleep(3120);
                p[1].room.send("DETAIL 1");
                p[1].room.send("PINGCAL 155");p[1].next("CAL 155 ");
                for(int i=0;i<3;i++){
                    p[i].room.send("G "+(i==2?650:664)+" "+(i==1?612:600)+" 30 "+Daylight.phase(Room.now()));
                    for(Player x:p)x.next("GRID "+i+" ");
                }
                p[0].room.send("SHOT 2");p[0].room.send("SHOT 1");
                for(Player x:p)x.next("HIT 0 10 1");
                p[1].next("IMPACT 0 0");
                ensure(p[0].room.match.hp[1]==80&&p[0].room.match.hp[2]==100);
                System.out.println("Three clients over local WSS: new daylight protocol, 3-way GPS exchange, ally blocked, enemy HP synchronized");
            }finally{for(Player x:p)x.room.close();}
        }
        try(Hub hub=new Hub(true)){
            Player admin=new Player(),guest=new Player(),denied=new Player();
            int port=hub.server.getLocalPort();
            try{
                Relay.Path fail=new Relay.Path(0,0,new Mqtt("localhost",port));
                Relay.Path good=new Relay.Path(1,90,new Mqtt("localhost",port,true));
                Relay.Path mismatch=new Relay.Path(2,0,new Mqtt("127.0.0.1",port,true));
                denied.room.internet(true,null,new Relay(mismatch),-1);
                String error=denied.q.poll(4,TimeUnit.SECONDS);
                if(!"ERROR tls".equals(error))throw new AssertionError("expected bad certificate hostname rejection, got "+error);
                admin.room.preferVerifiedDuel=true;
                admin.room.internet(true,null,new Relay(fail,good),-1);
                String code=admin.next("ROOM 0 ").split(" ")[2];ensure(Relay.group(code)==1);
                guest.room.internet(false,code,new Relay(mismatch,good),-1);
                guest.next("ROOM 1");guest.next("RULE 0 0 60000 0 0 1 0");admin.next("S 0 3 ");
                admin.room.send("SET 1 90000 3 1 1 1");guest.next("RULE 1 1 ");
                admin.room.send("DETAIL 1");
                guest.room.link.channel.socket.close();
                guest.next("LINKDOWN");guest.next("PATH 1 ");guest.next("ROOM 1");guest.next("RULE 1 1 ");
                admin.room.send("LREADY 0 001 1");guest.room.send("LREADY 0 002 1");
                admin.next("S 0 3 3 ");admin.room.send("START");guest.next("S 1 3 3 ");
                admin.room.link.channel.socket.close();
                admin.next("LINKDOWN");admin.next("PATH 1 ");guest.next("ROOM 1");guest.next("S 1 3 3 ");
                long base=admin.room.match.start;
                Thread.sleep(Math.max(0,base+30-Room.now()));
                admin.room.send("PULSE 1 0 30");guest.next("LIGHT 1 0 0 30");
                Thread.sleep(Math.max(0,base+860-Room.now()));
                guest.room.send("PULSE 1 1 60");admin.next("LIGHT 1 1 1 60");
                guest.room.send("SHOT 0");admin.next("HIT 1 ");guest.next("HIT 1 ");admin.next("IMPACT 1 0");
                ensure(admin.room.match.mask()==3&&admin.room.match.hp[0]==80);
                System.out.println("WSS: hostname verification, fallback, fragmented frames, ping/pong, reconnection of both peers, optical receipts and scoring OK");
            }finally{admin.room.close();guest.room.close();denied.room.close();}
        }
        try(Hub east=new Hub();Hub west=new Hub()){
            Relay.Path primary=new Relay.Path(1,0,new Mqtt("localhost",east.server.getLocalPort()));
            Relay.Path web=new Relay.Path(4,1200,new Mqtt("localhost",west.server.getLocalPort()));
            Player hAdmin=new Player(),hGuest=new Player();
            try{
                hAdmin.room.internet(true,null,new Relay(primary,web),-1);
                String invite=hAdmin.next("ROOM 0 ").split(" ")[2];ensure(Relay.group(invite)==1);
                hAdmin.next("BACKUP 4 ");hGuest.room.internet(false,invite,new Relay(web),-1);
                hGuest.next("ROOM 1");hAdmin.next("S 0 3 ");hGuest.room.send("TEST 0 41");
                hAdmin.next("CHECK 1 41");hAdmin.room.send("ANSWER 1 41 1");hGuest.next("CHECKED 0 41 1");
                hAdmin.room.link.channel.close();hAdmin.next("PATH 4 ");
                hGuest.room.send("PINGCAL 29");hGuest.next("CAL 29 ");ensure(hAdmin.room.match.mask()==3);
                System.out.println("Two isolated TLS relays: backup join, aim receipt, active primary lost and calibration via alternate route OK");
            }finally{hAdmin.room.close();hGuest.room.close();}
        }
        try(Hub hub=new Hub()){
            int port=hub.server.getLocalPort();
            Player[] p={new Player(),new Player(),new Player(),new Player(),new Player(),new Player()};
            try{
                p[0].room.internet(true,null,new Mqtt("localhost",port));
                String code=p[0].next("ROOM 0 ").split(" ")[2];ensure(Online.valid(code));
                p[0].room.send("SET 1 90000 3 1 1 1");
                for(int i=1;i<6;i++){
                    p[i].room.internet(false,code,new Mqtt("localhost",port));
                    p[i].next("ROOM "+i);p[i].next("RULE 1 1 90000 3 1 1 1");
                }
                for(Player u:p){u.room.send("PINGCAL 15000");u.next("CAL 15000 ");}
                for(int i=0;i<6;i++)p[i].room.send("LREADY 0 "+(i==5?"0011":"003")+" 1");
                p[0].next("S 0 63 63 ");p[0].room.send("START");
                for(Player x:p){x.next("S 1 63 63 ");x.room.send("SYNC 123456");x.next("PONG 123456 ");}
                Thread.sleep(3170);
                p[1].room.send("SHOT 3");p[1].room.send("SHOT 4");
                for(Player x:p)x.next("HIT 1 10 4");
                p[3].room.send("CAST 0");
                for(Player x:p)x.next("ROCKET 3 0");
                Thread.sleep(2000);p[4].room.send("WALK 0");p[4].next("WON 0 0");
                p[5].room.send("CAST");
                for(Player u:p){
                    u.next("CAST 5 11");String[] x=u.next("X ").split(" ");
                    ensure(x.length==36&&Integer.parseInt(x[7])>0&&Integer.parseInt(x[31])==70);
                }
                p[2].room.send("PAUSE");
                for(Player u:p)ensure(u.next("PLAY 1 ").split(" ").length==65);
                p[0].room.send("ABORT");
                for(Player u:p){u.next("RESET");u.next("S 0 63 0 ");}
                p[0].room.send("CFG 3 127 2 1 1 3 0 4");
                p[0].room.send("SET 11 90000 0 1 1 1");
                for(Player u:p){u.next("FIELD 42 3 127 2 100 4000 3 0 4");u.next("RULE 1 11 90000 0 3 1 1");}
                for(int i=0;i<6;i++)p[i].room.send("LREADY 0 0020 3 "+i+"4");
                p[0].next("S 0 63 63 ");p[0].room.send("START");
                for(Player u:p)u.next("S 1 63 63 ");
                Thread.sleep(3300);p[0].room.send("CAST");p[4].room.send("TOOL");
                for(Player u:p)u.next("CAST 0 20");p[4].next("TOOLED 4");
                int carrier=Integer.parseInt(p[0].next("PLAY 0 ").split(" ")[6]);ensure(carrier==2);
                Thread.sleep(1250);p[carrier].room.send("STEP 5");Thread.sleep(1120);p[carrier].room.send("STEP 8");
                p[carrier].room.send("PASS 0");
                for(Player u:p)u.next("PASS 2 0");
                System.out.println("TLS MQTT loopback: pause, reset, new settings, six classes, tactical item, skill and relay OK");
                System.out.println("TLS MQTT loopback: six clients, calibration, sync, shots, rocket, walking, EMP and stamina OK");
            }finally{for(Player x:p)x.room.close();}
        }
    }
}
