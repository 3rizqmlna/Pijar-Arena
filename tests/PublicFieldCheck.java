package id.pijar.game;
import java.util.concurrent.*;


/** Optional external check. Sends only artificial meter grid positions and game events. */
public final class PublicFieldCheck {
 static void ensure(boolean ok){if(!ok)throw new AssertionError();}
 static class Client {
    BlockingQueue<String> q=new LinkedBlockingQueue<>();
    Room room=new Room(q::offer);
    String next(String prefix)throws Exception{
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);
        while(System.nanoTime()<end){
            String line=q.poll(1,TimeUnit.SECONDS);
            if(line==null)continue;
            if(line.startsWith("ERROR "))throw new AssertionError(line);
            if(line.startsWith(prefix))return line;
        }
        throw new AssertionError("timed out waiting for "+prefix);
    }
 }
 public static void main(String[] args)throws Exception{
    String proxy=System.getenv("HTTPS_PROXY");
    if(proxy!=null&&!proxy.isEmpty()){
        java.net.URI u=java.net.URI.create(proxy);
        System.setProperty("https.proxyHost",u.getHost());
        System.setProperty("https.proxyPort",String.valueOf(u.getPort()));
    }
    Client[] p={new Client(),new Client(),new Client()};
    ScheduledExecutorService updates=Executors.newSingleThreadScheduledExecutor();
    try{
        int choice=args.length==0?4:6;
        if(choice==6)CloudCheck.setup(args);
        p[0].room.internet(true,null,choice);
        String code=p[0].next("ROOM 0 ").split(" ")[2];ensure(Relay.group(code)==choice);
        p[0].room.send("SET 1 90000 3 1 0 0");
        p[1].room.internet(false,code);p[2].room.internet(false,code);
        int one=Integer.parseInt(p[1].next("ROOM ").split(" ")[1]);
        int two=Integer.parseInt(p[2].next("ROOM ").split(" ")[1]);
        ensure(one+two==3&&one!=two);if(one==2){Client temp=p[1];p[1]=p[2];p[2]=temp;}
        for(Client x:p)x.next("S 0 7 ");
        System.out.println(Relay.NAMES[choice]+": 3 clients joined one room");
        updates.scheduleAtFixedRate(()->{
            for(int i=0;i<3;i++)p[i].room.send("G "+(i==2?650:664)+" "+(i==1?612:600)+" 25 "+Daylight.phase(Room.now()));
        },0,850,TimeUnit.MILLISECONDS);
        for(Client x:p){
            int mask=0;long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);
            while(mask!=7&&System.nanoTime()<until)mask|=1<<Integer.parseInt(x.next("GRID ").split(" ")[1]);
            ensure(mask==7);
        }
        System.out.println("All three clients received all artificial positions");
        for(Client x:p)x.room.send("DREADY 0 001 1");
        p[0].next("S 0 7 7 ");p[0].room.send("START");
        for(Client x:p)x.next("S 1 7 7 ");
        Thread.sleep(3200);
        long start=System.nanoTime();p[1].room.send("PINGCAL 155");p[1].next("CAL 155 ");
        System.out.println("TDM started, calibration RTT "+TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start)+" ms");
        p[0].room.send("SHOT 2");p[0].room.send("SHOT 1");
        for(Client x:p)x.next("HIT 0 10 1");
        ensure(p[0].room.match.hp[1]==80&&p[0].room.match.hp[2]==100);
        System.out.println("PASS: teammate 100 HP, opponent 80 HP; same hit event on all three clients");
    }finally{updates.shutdownNow();for(Client x:p)x.room.close();}
 }
}
