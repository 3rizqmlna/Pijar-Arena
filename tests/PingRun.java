package id.pijar.game;
import java.util.*;
import java.util.concurrent.*;
/** Two independent HTTPS stacks in one JVM. Same SYNC/PONG used in a match.
 * No warmup samples discarded. Does not require camera, storage or actual GPS. */
public final class PingRun {
 static class Node{
   final LinkedBlockingQueue<String> queue=new LinkedBlockingQueue<>();
   final Room room=new Room(queue::offer);
   String next(String prefix,int ms)throws Exception{
     long start=System.nanoTime(),stop=start+ms*1000000L;
     while(System.nanoTime()<stop){
       String msg=queue.poll(100,TimeUnit.MILLISECONDS);
       if(msg==null)continue;
       if(msg.startsWith(prefix))return msg;
       if(msg.startsWith("ERROR ")||msg.equals("LINKDOWN"))throw new Exception("Link "+msg);
     }
     throw new AssertionError("Timeout "+prefix);
   }
 }
 public static void main(String[] args)throws Exception{
   String proxy=System.getenv("HTTPS_PROXY");
   if(proxy!=null&&!proxy.isEmpty()){
     java.net.URI uri=java.net.URI.create(proxy);
     System.setProperty("https.proxyHost",uri.getHost());
     System.setProperty("https.proxyPort",String.valueOf(uri.getPort()));
   }
   final Node a=new Node(),b=new Node();
   try{
     a.room.internet(true,null,4);
     String invite=a.next("ROOM 0 ",34000).split(" ")[2];
     b.room.internet(false,invite);
     b.next("ROOM 1",32000);a.next("S 0 3 ",8000);
     a.room.send("READY 0");b.room.send("READY 0");
     a.next("S 0 3 3 ",8000);a.room.send("START");
     b.next("S 1 3 3 ",8000);Thread.sleep(3000);
     int[] all=new int[12];int total=0;
     for(int i=0;i<all.length;i++){
       long start=Room.now();b.room.send("SYNC "+start);
       b.next("PONG "+start+" ",8500);all[i]=(int)(Room.now()-start);total+=all[i];
       System.out.println("sample "+(i+1)+" "+all[i]+" ms");Thread.sleep(71+((i*43)%151));
     }
     Arrays.sort(all);
     System.out.println("RTT n=12 min="+all[0]+" median="+(all[5]+all[6])/2.0+" mean="+total/12.0+" max="+all[11]+" ms");
   }finally{a.room.close();b.room.close();}
 }
}
