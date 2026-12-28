package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
import java.util.*;
import java.util.concurrent.*;
/** Six local players exchange timestamped positions while playing, including
 * a temporary outage of the target GPS. Synthetic, no actual radio or camera. */
public final class LocalFieldTest {
    static final class Player {
        final BlockingQueue<String> frames=new LinkedBlockingQueue<>();
        final List<String> hits=new CopyOnWriteArrayList<>();
        final List<Long> lag=new CopyOnWriteArrayList<>();
        final Room room=new Room(this::event);
        void event(String line){
            if(line.startsWith("HIT "))hits.add(line);
            if(line.startsWith("PONG "))lag.add(Room.now()-Long.parseLong(line.split(" ")[1]));
            else if(line.startsWith("S ")||line.startsWith("ROOM ")||line.startsWith("ERROR "))frames.offer(line);
        }
        String waitFor(String prefix)throws Exception{
            long due=Room.now()+5500;
            while(Room.now()<due){
                String line=frames.poll(500,TimeUnit.MILLISECONDS);
                if(line!=null){
                    if(line.startsWith(prefix))return line;
                    if(line.startsWith("ERROR "))throw new Exception(line);
                }
            }
            throw new Exception("Timeout "+prefix);
        }
        void fix(int k){
            int x=500+new int[]{0,0,12,12,-12,-12}[k],y=500+new int[]{0,15,8,-8,8,-8}[k];
            room.send("G "+x+" "+y+" 22 "+Daylight.phase(Room.now()));
        }
    }
    public static void main(String[] args)throws Exception{
        Player[] group=new Player[6];
        for(int i=0;i<6;i++)group[i]=new Player();
        try{
            Room host=group[0].room;host.host("127.0.0.1");
            String pin=group[0].waitFor("ROOM 0 ").split(" ")[2];
            host.send("SET 1 30000 0 0 0 0");
            for(int i=1;i<6;i++){group[i].room.join("127.0.0.1",pin);group[i].waitFor("ROOM "+i);}
            for(int i=0;i<6;i++){group[i].fix(i);group[i].room.send("DREADY 0 000 "+host.match.revision+" 00");}
            group[0].waitFor("S 0 63 63 ");host.send("START");
            for(Player p:group)p.waitFor("S 1 63 ");
            int probes=0;
            for(int step=0;step<112;step++){
                boolean lost=step>=45&&step<79;
                if(step==45)group[3].room.send("GOFF");
                for(int k=0;k<6;k++){
                    if(step%4==0&&(!lost||k!=3))group[k].fix(k);
                    if(k>0&&step%2==0){group[k].room.send("SYNC "+Room.now());probes++;}
                    if(step%5==0)group[k].room.send("STEP "+(1+step/5));
                }
                if(step==33)group[1].room.send("SHOT 2");
                if(step==37)group[1].room.send("SHOT 3");
                if(step==40)group[2].room.send("SHOT 3");
                if(step==59)group[2].room.send("SHOT 3");
                if(step==84)group[2].room.send("SHOT 3");
                if(step==94)group[0].room.send("SHOT 1");
                Thread.sleep(100);
            }
            int total=0;
            for(Player p:group){
                ensure(p.hits.equals(group[0].hits)&&p.hits.size()==4);
                total+=p.lag.size();
            }
            ensure(total==probes&&host.match.hp[1]==80&&host.match.hp[2]==80&&host.match.hp[3]==60);
            System.out.println("6-player team LAN, "+probes+" replies, positions, steps, teammate immunity, stale target blocked, GPS restored, all 6 clients saw identical hit order and damage OK");
        }finally{for(Player p:group)p.room.close();}
    }
}
