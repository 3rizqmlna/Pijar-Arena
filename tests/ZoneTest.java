package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
import java.util.*;
public class ZoneTest {
    static final ArrayList<String> packets=new ArrayList<>();
    static void pos(Room.Match m,int p,int x,int err,long t){
        m.command(p,"G "+x+" 200 "+err+" "+Daylight.phase(t),t);
    }
    static Room.Match init(int mode,int type){
        Room.Match m=new Room.Match(packets::add);
        for(int i=1;i<6;i++)m.add(s->{});
        m.command(0,"SET "+mode+" 90000 3 1 0",10);
        for(int i=0;i<6;i++){
            pos(m,i,999,20,100);
            m.command(i,"DREADY 0 005 "+m.revision,100);
        }
        m.command(0,"START",200);
        ensure(m.stage==1&&m.daylight());
        m.bomb[0]=type;
        for(int i=0;i<6;i++)pos(m,i,i==3?12:999,20,3400);
        m.command(0,"USE 0 1",3500);
        ensure(m.zones[0]!=null&&m.zones[0].end==8500);
        ensure(Room.Zone.read(m.zones[0].packet().split(" ")).x==999);
        return m;
    }
    public static void main(String[] args){
        for(int type=0;type<3;type++){
            Room.Match m=init(1,type);
            m.mirror[3]=12000;m.mirrorOwner[3]=3;
            pos(m,0,999,20,8300);pos(m,1,4,20,8300);pos(m,2,999,20,8300);
            pos(m,3,3,20,8300);pos(m,5,999,20,8300);
            m.cycle(8499);ensure(m.hp[3]==100);
            m.cycle(8500);m.cycle(8501);
            ensure(m.zones[0]==null&&m.hp[0]==100&&m.hp[1]==100&&m.hp[2]==100);
            ensure(m.hp[3]==100-Room.bombPower(type)&&m.hp[5]==m.hp[3]);
            ensure((m.jam[3]>8500)==(type==1)&&m.jam[1]==0&&m.jam[0]==0);
            m=init(1,type);pos(m,1,999,20,8400);m.guard[1]=10000;m.cycle(8500);
            ensure(m.hp[1]==(type==2?78:100));
        }
        Room.Match m=init(0,0);
        pos(m,1,999,20,8400);pos(m,3,999,20,8400);m.cycle(8500);
        ensure(m.hp[0]==100&&m.hp[1]==60);
        m=init(2,0);pos(m,0,999,20,8400);pos(m,1,999,65,8400);pos(m,2,999,20,8400);
        m.cycle(8500);ensure(m.hp[0]==100&&m.hp[1]==100&&m.hp[2]==60&&m.hp[5]==100);
        m=init(1,0);m.command(0,"PAUSE",4000);m.command(0,"RESUME",6000);
        ensure(m.zones[0].end==10500);pos(m,1,4,20,10400);m.cycle(10500);ensure(m.hp[1]==100);
        m=init(1,0);m.command(1,"GOFF",8000);m.cycle(8500);ensure(m.hp[1]==100);
        ensure(packets.stream().anyMatch(s->s.startsWith("ZONE "))&&packets.stream().anyMatch(s->s.startsWith("ZEND ")));
        System.out.println("GPS zone: dodge, entry, multi-hit, owner, teams, Classic, EMP, guard, reflection, stale/poor fixes, pause, GPS off and wrap OK");
    }
}
