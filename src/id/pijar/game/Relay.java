package id.pijar.game;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.SSLException;

/** One authority per room. Automatic hosts bridge their primary MQTT path to Pijar HTTPS.
 * Race the encrypted transports, including WebSocket on 443, with a short stagger. */
final class Relay implements Closeable {
    static final String[] NAMES={"Eclipse","EMQX","Mosquitto","Pribadi","Pijar HTTPS","Wi-Fi cepat","Vercel"};
    static final class Path {
        final int group,delay;
        final Mqtt socket;
        Path(int id,int ms,Mqtt s){group=id;delay=ms;socket=s;}
    }
    static volatile String custom="",vercel="",access="";
    static int vercelPort=443;
    static boolean validAccess(String s){return s!=null&&s.matches("[A-Za-z0-9_-]{12,64}");}
    static String domain(String text){
        if(text==null||text.length()>280)return "";
        String d=text.trim().toLowerCase(Locale.ROOT).replaceFirst("^(https|wss)://","").replaceFirst("(/api/ws)?/?$","").replaceFirst(":443$","");
        if(d.length()>253||!d.matches("(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}"))return "";
        return d;
    }
    static boolean configured(){return !domain(vercel).isEmpty()&&validAccess(access);}
    static boolean validHost(String text){
        if(text==null||text.length()>200||!text.matches("[a-zA-Z0-9.-]+:[0-9]{1,5}"))return false;
        int p=text.lastIndexOf(':'),n=Integer.parseInt(text.substring(p+1));
        return n>0&&n<65536&&text.charAt(0)!='.'&&(text.indexOf('.')>0||text.startsWith("localhost:"))&&!text.contains("..");
    }
    static Path[] routes(){
        return routes(-1);
    }
    static Path[] routes(int pick){
        String where=custom;
        if(pick==6){
            if(!configured()&&!(vercel.equals("localhost")&&vercelPort!=443&&validAccess(access)))return new Path[0];
            return new Path[]{new Path(6,0,new Mqtt.Cloud(vercel,vercelPort,access))};
        }
        if(pick==3){
            if(!validHost(where))return new Path[0];
            String[] v=where.split(":");
            return new Path[]{new Path(3,0,new Mqtt(v[0],Integer.parseInt(v[1])))};
        }
        return new Path[]{
            new Path(4,0,new WebRelay()),
            new Path(0,930,new Mqtt("mqtt.eclipseprojects.io",443,true)),
            new Path(1,350,new Mqtt("broker.emqx.io",8883)),
            new Path(2,1100,new Mqtt("test.mosquitto.org",8886)),
            new Path(1,0,new Mqtt("broker.emqx.io",8084,true)),
            new Path(0,2200,new Mqtt("mqtt.eclipseprojects.io",8883)),
            new Path(2,2100,new Mqtt("test.mosquitto.org",8081,true))
        };
    }
    static int group(String code){
        if(!Online.valid(code))return -1;
        int lead=Online.ALPHABET.indexOf(code.charAt(0));
        return lead>=16&&lead%4==3?6:lead>=16&&lead%4==0?4:lead%4;
    }
    static String invite(int group){
        if(group<0||group==5||group>6)throw new IllegalArgumentException();String s;do{s=Online.token(16);}while(group(s)!=group);return s;
    }
    static final class Link{
        final Mqtt channel;
        final String code;final int group;
        Link(Mqtt s,String c,int g){channel=s;code=c;group=g;}
    }
    final Path[] paths;
    final Set<Mqtt> active=Collections.newSetFromMap(new ConcurrentHashMap<Mqtt,Boolean>());
    volatile boolean closed;
    String reason="transport";
    Relay(Path... paths){this.paths=paths;}
    static String reason(Throwable e){
        if(e instanceof IOException&&("access".equals(e.getMessage())||"redis".equals(e.getMessage())))return e.getMessage();
        if(e instanceof SSLException)return "tls";
        if(e instanceof ProtocolException)return "protocol";
        if(e instanceof UnknownHostException)return "dns";
        if(e instanceof SocketTimeoutException)return "invite".equals(e.getMessage())?"invite":"timeout";
        if(e instanceof ConnectException||e instanceof NoRouteToHostException)return "route";
        return "transport";
    }
    boolean hasWeb(){
        for(Path p:paths)if(p.group==4)return true;
        return false;
    }
    static boolean eligible(int group,int selected,boolean admin){
        if(group==5)return !admin&&selected>=0&&selected!=3;
        if(group==6||selected==6)return group==selected;
        if(selected<0)return group!=3;
        if(selected==3)return group==3;
        return group==selected||(!admin&&group==4);
    }
    Link open(ExecutorService pool,boolean admin,String code,String self,int preferred,int budget,boolean initial)throws Exception{
        return open(pool,admin,code,self,preferred,budget,initial,false);
    }
    Link open(ExecutorService pool,boolean admin,String code,String self,int preferred,int budget,boolean initial,boolean secondary)throws Exception{
        int selected=secondary?4:code==null?preferred:group(code);
        if(code!=null&&selected<0){reason="invite";throw new IOException();}
        String[] codes=new String[NAMES.length];
        for(int k=0;k<5;k++)codes[k]=code==null?invite(k):code;
        codes[5]=code;codes[6]=code==null?invite(6):code;
        boolean local=false;
        for(Path p:paths)if(p.group==5&&!admin)local=true;
        final boolean shortcut=local;
        CompletionService<Link> completed=new ExecutorCompletionService<>(pool);
        Set<Mqtt> trials=Collections.newSetFromMap(new ConcurrentHashMap<Mqtt,Boolean>());
        List<Future<Link>> jobs=new ArrayList<>();
        Link winner=null;
        try{
            int first=Integer.MAX_VALUE;
            for(Path path:paths)if(eligible(path.group,selected,admin))first=Math.min(first,path.delay);
            final int base=first;
            for(Path path:paths){
                if(!eligible(path.group,selected,admin))continue;
                Mqtt socket=path.socket.fresh();
                trials.add(socket);active.add(socket);
                if(closed)throw new EOFException();
                jobs.add(completed.submit(()->{
                    int delay=path.delay-base;
                    if(shortcut&&path.group!=5)delay+=initial?410:120;
                    if(!admin&&path.group==4&&selected!=4)delay+=initial?950:280;
                    if(delay>0)Thread.sleep(delay);
                    if(closed||socket.closed)throw new EOFException();
                    String key=codes[path.group],top=new Online.Envelope(key).topic;
                    // Different client IDs so concurrent candidates cannot eject each other.
                    socket.connect("PA1D"+self+Online.token(5),top+(admin?"/up":"/down"),top+(admin?"/down":"/up"));
                    if(admin&&initial&&!secondary){
                        Mqtt probe=path.socket.fresh();
                        trials.add(probe);active.add(probe);
                        try{
                            if(closed||socket.closed)throw new EOFException();
                            probe.connect("PA1D"+Online.token(19),top+"/down",top+"/up");
                            LinkTest.verify(socket,probe,key);
                        }finally{release(probe);}
                    }else if(!admin){
                        // Each route must actually reach this host before it can win.
                        // No guest slot is reserved until the winning client sends JOIN.
                        Online.Envelope ask=new Online.Envelope(key);
                        String proof=Online.token(18);
                        // The new host might still be finishing its round-trip test.
                        // Retry only the side-effect-free discovery request, never combat events.
                        int tries=socket instanceof WebRelay&&initial?4:3;
                        for(int attempt=0;attempt<tries;attempt++){
                            socket.publish(ask.seal("HELLO "+proof,socket.outgoing));
                            try{LinkTest.receive(socket,ask,"WELCOME "+proof,Room.now()+(socket instanceof WebRelay?3100:2150));break;}
                            catch(SocketTimeoutException timeout){if(attempt+1==tries)throw new SocketTimeoutException("invite");}
                        }
                        socket.timeout(10500);
                    }else{
                        socket.timeout(10500);
                    }
                    return new Link(socket,key,path.group);
                }));
            }
            long deadline=Room.now()+budget;
            Map<String,Integer> failure=new LinkedHashMap<>();
            int max=0;
            reason="timeout";
            for(int i=0;i<jobs.size()&&!closed;i++){
                Future<Link> f=completed.poll(Math.max(1,deadline-Room.now()),TimeUnit.MILLISECONDS);
                if(f==null){reason="timeout";break;}
                try{
                    Link l=f.get();
                    if(!closed){winner=l;return winner;}
                }catch(ExecutionException ex){
                    if(WebRelay.debug)System.err.println("route "+ex.getCause().getClass().getSimpleName());
                    String err=reason(ex.getCause());int n=1+failure.getOrDefault(err,0);
                    failure.put(err,n);if(err.equals("invite")||n>max&&!reason.equals("invite")){max=n;reason=err;}
                }
            }
            throw new IOException(reason);
        }finally{
            for(Future<?> task:jobs)task.cancel(true);
            for(Mqtt m:trials)if(winner==null||m!=winner.channel){m.close();active.remove(m);}
        }
    }
    void release(Mqtt socket){if(socket!=null){socket.close();active.remove(socket);}}
    public void close(){closed=true;for(Mqtt m:active)m.close();active.clear();}
}
