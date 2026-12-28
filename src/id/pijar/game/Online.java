package id.pijar.game;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Private match data inside a public, transient message transport.
 * The room invite is shared by QR or typed locally, never sent to the relay.
 * Only anonymous game events are allowed through the wire format. */
final class Online implements Closeable {
    static final String ALPHABET="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final SecureRandom RAND=new SecureRandom();
    static String token(int n){
        StringBuilder s=new StringBuilder();
        for(int j=0;j<n;j++)s.append(ALPHABET.charAt(RAND.nextInt(32)));
        return s.toString();
    }
    static String format(String s){return s.replaceAll("(.{4})(?=.)","$1 ");}
    static boolean valid(String key){return key!=null&&key.matches("[A-HJ-NP-Z2-9]{16}");}
    static final class Envelope {
        final SecretKeySpec key;
        final String topic;
        final byte[] prefix=new byte[8];
        final Map<String,Long> seen=new LinkedHashMap<>();
        long counter;
        static byte[] bytes(String s){return s.getBytes(StandardCharsets.US_ASCII);}
        Envelope(String invite)throws Exception{
            if(!valid(invite))throw new IllegalArgumentException();
            MessageDigest sha=MessageDigest.getInstance("SHA-256");
            key=new SecretKeySpec(sha.digest(bytes("Pijar1D:game:"+invite)),"AES");
            StringBuilder path=new StringBuilder("pijar1d/");
            byte[] hash=sha.digest(bytes("Pijar1D:room:"+invite));
            for(int i=0;i<16;i++)path.append(Integer.toHexString((hash[i]&255)|256).substring(1));
            topic=path.toString();RAND.nextBytes(prefix);
        }
        synchronized byte[] seal(String s,String address)throws Exception{
            if(++counter>Integer.MAX_VALUE)throw new IOException();
            byte[] iv=ByteBuffer.allocate(12).put(prefix).putInt((int)counter).array();
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));c.updateAAD(bytes(address));
            byte[] data=c.doFinal(bytes(s));
            return ByteBuffer.allocate(12+data.length).put(iv).put(data).array();
        }
        synchronized String open(byte[] packet,String address){
            if(packet==null||packet.length<29||packet.length>7000)return null;
            try{
                Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
                c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOf(packet,12)));c.updateAAD(bytes(address));
                byte[] decoded=c.doFinal(packet,12,packet.length-12);
                ByteBuffer b=ByteBuffer.wrap(packet);String id=Long.toHexString(b.getLong());
                long seq=b.getInt();Long old=seen.get(id);
                if(seq<=0||old!=null&&seq<=old)return null;
                if(old==null&&seen.size()>=64)seen.remove(seen.keySet().iterator().next());
                seen.put(id,seq);
                return new String(decoded,StandardCharsets.US_ASCII);
            }catch(Exception ignored){return null;}
        }
    }
    final Room room;
    final Relay relay;
    volatile Mqtt channel;
    final int preferred;
    volatile boolean reconnecting;
    final boolean admin;
    volatile String invite;
    final String self=token(14);
    // Independent writers isolate a slow relay. A single guest uses only one
    // confirmed route at a time and never replays unacknowledged shots.
    final class Pipe{
        final Mqtt socket;final int group;
        final BlockingQueue<String> pending=new ArrayBlockingQueue<>(180);
        Pipe(Relay.Link r){socket=r.channel;group=r.group;}
        void push(String line){if(!socket.closed&&!pending.offer(line))socket.close();}
    }
    final CopyOnWriteArrayList<Pipe> pipes=new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<Pipe> near=new CopyOnWriteArrayList<>();
    volatile Nearby.Hub nearby;
    volatile long lastAck,disconnectedAt;
    volatile boolean awaitingSlot;
    volatile long firstAttempt;long lastCycle;
    final Map<String,Remote> people=new HashMap<>();
    final class Remote implements Room.Receiver{
        final String id;int player=-1,received;
        long heard,window;
        Remote(String id,long now){this.id=id;heard=window=now;}
        public void onEvent(String line){queue(id+" "+line);}
    }
    volatile boolean closed,joined;
    volatile long lastHeard;
    Envelope box;
    Online(Room room,boolean admin,String code,Relay relay,int preferred){
        this.room=room;this.admin=admin;this.invite=admin&&!valid(code)?null:code;this.relay=relay;this.preferred=preferred;
    }
    // Planned departure rotates the invite and starts an empty lobby on the next online handset.
    boolean handover(){
        if(!admin||closed||reconnecting||channel==null||room.match==null)return false;
        int elected=6;
        synchronized(people){
            for(Remote r:people.values())if(Room.now()-r.heard<5000&&r.player>0)elected=Math.min(elected,r.player);
        }
        if(elected>=6)return false;
        String next=Relay.invite(Relay.group(invite));
        queue("ALL TRANSFER "+elected+" "+next);return true;
    }
    void queue(String line){
        if(!closed&&!reconnecting){
            for(Pipe p:pipes)p.push(line);
            for(Pipe p:near)p.push(line);
        }
    }
    void send(String line){queue(self+" "+line);}
    void connect(ExecutorService pool,ScheduledExecutorService clock){
        firstAttempt=Room.now();
        try{
            Relay.Link route;
            try{route=relay.open(pool,admin,invite,self,preferred,admin?20200:17700,true);}
            catch(Exception e){
                if(closed)return;
                int remaining=(admin?31900:25500)-(int)(Room.now()-firstAttempt);
                boolean temporary=!"access".equals(relay.reason)&&!"redis".equals(relay.reason)&&!"tls".equals(relay.reason)&&!"protocol".equals(relay.reason);
                if(!temporary||remaining<5300||admin&&preferred>=0&&preferred!=4||!admin&&(!valid(invite)||Relay.group(invite)==3))throw e;
                // Only rerun discovery. No JOIN or combat event has been sent yet.
                Thread.sleep(390+RAND.nextInt(240));
                route=relay.open(pool,admin,invite,self,preferred,remaining-700,true);
            }
            if(closed){relay.release(route.channel);return;}
            invite=route.code;box=new Envelope(invite);
            Pipe primary=new Pipe(route);install(primary);
            if(admin){
                Room.Match m=room.createMatch();
                m.downstream=line->queue("ALL "+line);
                room.match=m;
                String wifi="";
                if(room.shortcut&&route.group!=3){
                    String address=room.localTest?"127.0.0.1":Nearby.wifi();
                    if(!address.isEmpty())try{
                        Nearby.Hub hub=new Nearby.Hub(this,pool,address);
                        nearby=hub;
                        if(closed){hub.close();return;}
                        pool.execute(hub::accept);wifi=" "+address;
                    }catch(IOException|SecurityException unavailable){}
                }
                room.ui.onEvent("ROOM 0 "+invite+" ONLINE"+wifi);room.ui.onEvent(m.rule());
                clock.scheduleAtFixedRate(()->{
                    long now=Room.now();
                    if(near.isEmpty()&&now-lastCycle<220)return;
                    lastCycle=now;m.cycle(now);
                },0,120,TimeUnit.MILLISECONDS);
                if(preferred<0&&route.group<3&&relay.hasWeb())pool.execute(()->spare(pool));
            }else send("JOIN");
            clock.scheduleAtFixedRate(this::tick,850,920,TimeUnit.MILLISECONDS);
            maintain(pool,primary,false);
        }catch(Exception e){if(!closed)room.fail(channel==null?relay.reason:"lost");}
    }
    void spare(ExecutorService pool){
        // Private and manually selected MQTT rooms never mirror data to this path.
        Relay bridge=new Relay(relay.paths);
        while(!closed){
            try{
                Relay.Link alt=bridge.open(pool,true,invite,self,4,14000,false,true);
                bridge.active.remove(alt.channel);relay.active.add(alt.channel);
                if(closed){relay.release(alt.channel);return;}
                Pipe p=new Pipe(alt);install(p);maintain(pool,p,true);return;
            }catch(Exception e){
                if(closed)return;
                try{Thread.sleep(12500);}catch(InterruptedException stopped){bridge.close();return;}
            }
        }
    }
    synchronized void install(Pipe p){
        if(closed){relay.release(p.socket);return;}
        boolean wasEmpty=pipes.isEmpty();
        pipes.add(p);
        if(wasEmpty){
            channel=p.socket;lastHeard=lastAck=Room.now();reconnecting=false;
            room.ui.onEvent("PATH "+p.group+" "+channel.port);
        }
        if(admin&&pipes.size()>1)room.ui.onEvent("BACKUP "+p.group+" "+p.socket.port);
    }
    synchronized void detach(Pipe p){
        if(!pipes.remove(p)||closed)return;
        if(pipes.isEmpty()){
            if(disconnectedAt==0)disconnectedAt=Room.now();
            reconnecting=true;channel=null;room.ui.onEvent("LINKDOWN");
        }else{
            Pipe fallback=pipes.get(0);
            channel=fallback.socket;
            room.ui.onEvent("PATH "+fallback.group+" "+channel.port);
            room.ui.onEvent("BACKUP -1 0");
        }
    }
    void maintain(ExecutorService pool,Pipe pipe,boolean secondary){
        while(!closed){
            final Pipe current=pipe;
            Mqtt c=pipe.socket;
            Future<?> writer=pool.submit(()->write(current));
            try{
                while(!closed&&!c.closed){
                    String s=box.open(c.receive(),c.incoming);
                    if(s!=null)for(String event:s.split("\n"))receive(event,pipe);
                }
            }catch(IOException lost){}finally{
                writer.cancel(true);detach(pipe);relay.release(c);
            }
            if(closed)return;
            int retries=0;
            while(!closed){
                if(!admin&&(joined&&disconnectedAt!=0&&Room.now()-disconnectedAt>18500||
                   !joined&&Room.now()-firstAttempt>29600)){room.fail(joined?"lost":"invite");return;}
                if(admin&&pipes.isEmpty()&&Room.now()-disconnectedAt>18500){room.fail("lost");return;}
                try{
                    Thread.sleep(retries==0?250:Math.min(5000,350+750*retries));
                    Relay.Link r=relay.open(pool,admin,invite,self,preferred,11700,false,secondary);
                    if(closed){relay.release(r.channel);return;}
                    pipe=new Pipe(r);
                    if(!admin)awaitingSlot=joined;
                    install(pipe);
                    if(!admin)send(joined?"RESUMEID":"JOIN");
                    else{
                        disconnectedAt=0;
                        synchronized(people){
                            for(Remote remote:people.values())room.match.reconnect(remote.player,remote);
                        }
                    }
                    break;
                }catch(InterruptedException stop){return;}catch(Exception retry){retries++;}
            }
        }
    }
    static boolean urgent(String packet){
        int index=packet.indexOf(' ')+1;
        for(String key:FAST)if(packet.startsWith(key,index))return true;
        return false;
    }
    static final String[] FAST={"SHOT ","HIT ","MISS","CAST ","USE ","RELOAD","DODGE ","SYNC ","PONG ","PINGCAL ","CAL ","WELCOME ","JOIN","RESUMEID","CHECK ","CHECKED ","ANSWER ","TEST ","START","ACK "};
    // Only periodic messages that may be superseded are eligible for the background slot.
    // A shot, hit, mode change, confirmation or any mixed event batch stays on the ordered writer.
    static boolean periodic(String message){
        int i=message.indexOf(' ')+1;
        if(i<=1)return false;
        if(message.startsWith("ALL "))return message.startsWith("S 1 ",i)||message.startsWith("PLAY ",i)
            ||message.startsWith("X ",i)||message.startsWith("E ",i)||message.startsWith("MAP ",i);
        return false;
    }
    void write(Pipe p){
        Mqtt c=p.socket;
        try{
            long lastPing=Room.now();
            while(!closed&&!c.closed){
                String first=p.pending.poll(1050,TimeUnit.MILLISECONDS);
                if(first!=null){
                    StringBuilder batch=new StringBuilder(first);
                    boolean background=c instanceof WebRelay&&periodic(first);
                    if(!urgent(first)&&c instanceof WebRelay)Thread.sleep(4);
                    while(batch.length()<5400){
                        String more=p.pending.poll();if(more==null)break;
                        background=background&&periodic(more);
                        batch.append('\n').append(more);
                    }
                    if(c.closed||closed)return;
                    byte[] payload=box.seal(batch.toString(),c.outgoing);
                    // Only complete recurring frames can replace an older frame.
                    if(background&&first.startsWith("ALL ")&&batch.indexOf("ALL S 1 ")>=0&&batch.indexOf("ALL E ")>=0)
                        ((WebRelay)c).periodic(payload);
                    else c.publish(payload);
                }
                if(Room.now()-lastPing>2400){c.ping();lastPing=Room.now();}
            }
        }catch(Exception e){if(!closed)c.close();}
    }
    void tick(){
        if(closed||reconnecting||channel==null)return;
        long t=Room.now();
        if(admin){
            synchronized(people){
                Iterator<Remote> it=people.values().iterator();
                while(it.hasNext()){
                    Remote r=it.next();
                    if(t-r.heard>20800){it.remove();room.match.remove(r.player,r);}
                }
            }
        }else if(!joined&&t-firstAttempt>30000)room.fail("invite");
        else if(joined&&(t-lastHeard>6200||t-lastAck>7600)||!joined&&t-lastHeard>6800){
            // Broker keepalives alone do not prove the admin can still see us.
            Mqtt stale=channel;if(stale!=null)stale.close();
        }else if(joined&&(awaitingSlot||t-lastHeard>3100))send("RESUMEID");
        else send(joined?"PING":"JOIN");
    }
    void receive(String text,Pipe origin){
        if(text.length()>520||closed)return;
        int sep=text.indexOf(' ');if(sep<0)return;
        String endpoint=text.substring(0,sep),line=text.substring(sep+1);
        long t=Room.now();
        if(admin){
            if(endpoint.equals("HELLO")&&line.matches("[A-HJ-NP-Z2-9]{18}")){
                origin.push("WELCOME "+line);return;
            }
            if(!endpoint.matches("[A-HJ-NP-Z2-9]{14}")||line.length()>28)return;
            synchronized(people){
                Remote r=people.get(endpoint);
                if(r==null){
                    if(line.equals("RESUMEID")){new Remote(endpoint,t).onEvent("ERROR expired");return;}
                    if(!line.equals("JOIN"))return;
                    r=new Remote(endpoint,t);int k=room.match.add(r);
                    if(k<0){r.onEvent("ERROR full");return;}
                    r.player=k;people.put(endpoint,r);
                }else{
                    if(t-r.window>=1000){r.window=t;r.received=0;}
                    if(++r.received>32)return;
                    r.heard=t;
                    if(line.equals("JOIN")||line.equals("RESUMEID")){
                        room.match.reconnect(r.player,r);
                    }else if(line.equals("PING"))origin.push(endpoint+" ACK 0");
                    else room.match.command(r.player,line,t);
                }
            }
        }else if(self.equals(endpoint)||"ALL".equals(endpoint)){
            if(line.equals("ERROR expired")){room.fail("lost");return;}
            if(line.equals("ERROR full")){room.fail("full");return;}
            if(joined&&line.matches("TRANSFER [1-5] [A-HJ-NP-Z2-9]{16}")&&Relay.group(line.substring(11))==Relay.group(invite)){
                room.ui.onEvent(line);return;
            }
            if(!line.matches("[A-Z]+( [0-9-]+){0,80}"))return;
            if(line.matches("ROOM [1-5]")&&self.equals(endpoint)){
                joined=true;awaitingSlot=false;disconnectedAt=0;lastAck=t;
            }
            if(awaitingSlot)return;
            if(line.equals("ACK 0")&&self.equals(endpoint)){lastAck=t;return;}
            if(joined){lastHeard=t;room.ui.onEvent(line);}
        }
    }
    public void close(){closed=true;Nearby.Hub hub=nearby;if(hub!=null)hub.close();near.clear();relay.close();pipes.clear();}
}
