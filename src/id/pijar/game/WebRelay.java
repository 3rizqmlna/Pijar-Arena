package id.pijar.game;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

/** Concurrent HTTPS reader and ordered writer. Both responses use the same monotonic cursor. No invite, plaintext game events, camera or location in the transport header. */
final class WebRelay extends Mqtt {
    static final String DOMAIN="pijar-lintas-4c55.workspace-tt-5801.chatgpt.site";
    private final BlockingQueue<byte[]> inbox=new ArrayBlockingQueue<>(256);
    private static final byte[] STOP=new byte[0];
    private final Set<HttpsURLConnection> active=Collections.newSetFromMap(new ConcurrentHashMap<HttpsURLConnection,Boolean>());
    private volatile IOException failure;
    private volatile Thread worker;
    private volatile int timeout=11500;
    private String arena;
    private int lane;
    private volatile long cursor;
    static final boolean debug=Boolean.getBoolean("pijar.test.log");
    void log(String msg){if(debug)System.err.println("HTTPS "+lane+" "+Room.now()+" "+msg);}
    WebRelay(){super(DOMAIN,443,true);}
    @Override Mqtt fresh(){return new WebRelay();}
    @Override void timeout(int ms){timeout=ms;}
    @Override void connect(String id,String rx,String tx)throws IOException{
        incoming=rx;outgoing=tx;
        if(!rx.matches("pijar1d/[0-9a-f]{32}/(up|down)"))throw new ProtocolException("room");
        arena=rx.split("/")[1];lane=rx.endsWith("/up")?0:1;
        // Advance cursor past pre-connect commands before discovery.
        for(int page=0;exchange(null,true)>=48;page++)
            if(page>=6)throw new IOException("history");
        if(closed)throw new EOFException();
    }
    private synchronized void start(){
        if(worker!=null||closed)return;
        worker=new Thread(this::loop,"PijarHTTPS");worker.setDaemon(true);worker.start();
    }
    @Override void publish(byte[] data)throws IOException{
        // The channel writer already has its own thread. Do not wait behind an empty poll.
        if(closed||failure!=null)throw new IOException("send");
        exchange(data,false);
    }
    // Piggyback the most recent periodic update on the reader's next request.
    // The FIFO writer remains available to send controls, shots and their acknowledgments.
    // The sequence is assigned before dispatch. An overtaken sample cannot rewind state.
    private final java.util.concurrent.atomic.AtomicReference<byte[]> latest=
        new java.util.concurrent.atomic.AtomicReference<>();
    void periodic(byte[] packet)throws IOException{
        if(closed||failure!=null)throw new IOException("closed");
        latest.set(packet);
    }
    @Override void ping(){}
    @Override byte[] receive()throws IOException{
        start();
        try{
            byte[] b=inbox.poll(timeout,TimeUnit.MILLISECONDS);
            if(failure!=null)throw failure;
            if(b==STOP||closed)throw new EOFException();
            if(b==null)throw new SocketTimeoutException("receive");
            return b;
        }catch(InterruptedException stop){Thread.currentThread().interrupt();throw new EOFException();}
    }
    private void loop(){
        try{
            while(!closed){
                try{
                    byte[] update=latest.getAndSet(null);
                    int n=exchange(update,false);
                    if(n==0)Thread.sleep(8);
                }catch(SocketTimeoutException slow){
                    // Drop a timed-out periodic update. Never retry a write.
                    if(closed)break;
                    Thread.sleep(60);
                }
            }
        }catch(Exception error){failure=error instanceof IOException?(IOException)error:new IOException("relay");}
        finally{inbox.offer(STOP);}
    }
    private int exchange(byte[] bytes,boolean warm)throws IOException{
        HttpsURLConnection http=(HttpsURLConnection)URI.create("https://"+DOMAIN+"/v1").toURL().openConnection();
        active.add(http);boolean success=false;long began=Room.now();if(warm)log("begin");
        try{
            if(closed)throw new EOFException();
            http.setUseCaches(false);http.setInstanceFollowRedirects(false);
            http.setConnectTimeout(warm?11000:5000);http.setReadTimeout(warm?12000:6600);
            http.setRequestMethod("POST");http.setDoOutput(true);http.setRequestProperty("Content-Type","text/plain");
            if(!warm&&bytes==null&&lane==1)http.setRequestProperty("X-Pijar-Wait","1");
            String b=bytes==null?"-":Base64.getEncoder().encodeToString(bytes);
            byte[] req=(arena+" "+lane+" "+cursor+" "+b).getBytes(StandardCharsets.US_ASCII);
            http.setFixedLengthStreamingMode(req.length);
            try(OutputStream stream=http.getOutputStream()){stream.write(req);}
            int status=http.getResponseCode();
            if(status!=200)throw new ProtocolException("HTTP "+status);
            ByteArrayOutputStream answer=new ByteArrayOutputStream();
            try(InputStream stream=http.getInputStream()){
                byte[] tmp=new byte[4096];int n;
                while((n=stream.read(tmp))!=-1){
                    if(answer.size()+n>480000)throw new ProtocolException("length");
                    answer.write(tmp,0,n);
                }
            }
            String[] lines=new String(answer.toByteArray(),StandardCharsets.US_ASCII).split("\n");
            if(lines.length<1||!lines[0].equals("PA122"))throw new ProtocolException("invalid response");
            // Responses may arrive out of order. Each response is a complete ordered
            // page since its cursor. Advance and enqueue a whole page atomically.
            synchronized(inbox){
            for(int i=1;i<lines.length;i++){
                int space=lines[i].indexOf(' ');
                if(space<1||space>15)throw new ProtocolException("record");
                long seq=Long.parseLong(lines[i].substring(0,space));
                if(seq<=cursor)continue;
                cursor=seq;
                if(!warm&&!inbox.offer(Base64.getDecoder().decode(lines[i].substring(space+1))))throw new IOException("queue");
            }
            if(!warm&&lines.length==1&&inbox.isEmpty())inbox.offer(new byte[1]);
            }
            if(warm||Room.now()-began>1000)log("ms "+(Room.now()-began)+" rows "+lines.length);
            success=true;return lines.length-1;
        }catch(IOException e){log(e.getClass().getSimpleName()+" "+e.getMessage());throw e;}catch(IllegalArgumentException malformed){throw new ProtocolException("format");}
        finally{
            // Only one owner disconnects a failed request. A simultaneous close may
            // have removed it already. The JDK can throw when its HTTPS stream just closed.
            if(active.remove(http)&&!success)release(http);
        }
    }
    private static void release(HttpsURLConnection connection){
        try{connection.disconnect();}catch(RuntimeException alreadyClosed){}
    }
    @Override public void close(){
        closed=true;inbox.offer(STOP);
        Thread w=worker;if(w!=null)w.interrupt();latest.set(null);
        if(!active.isEmpty()){
            Thread closer=new Thread(()->{for(HttpsURLConnection conn:active)if(active.remove(conn))release(conn);},"PijarClose");
            closer.setDaemon(true);closer.start();
        }
    }
}
