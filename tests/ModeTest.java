package id.pijar.game;
import static id.pijar.game.MatchTest.*;
import java.util.*;

public final class ModeTest {
    static Room.Match room(int count,int game,int lives,int duration){
        Room.Match m=new Room.Match(s->{});m.strictDuel=true;
        for(int i=1;i<count;i++)ensure(m.add(s->{})==i);
        m.command(1,"SET 2 600000 14 1",100);ensure(m.mode==0&&m.limit==0&&!m.skills);
        m.command(1,"LREADY 0 010 0",120);ensure(m.ready==2);
        m.command(0,"SET 2 30001 10 1",121);m.command(0,"SET 2 30000 16 1",122);
        ensure(m.ready==2&&m.revision==0);
        m.command(0,"SET "+game+" "+duration+" "+lives+" 1 1",125);
        ensure(m.mode==game&&m.limit==lives&&m.duration==duration&&m.ready==0);
        m.command(1,"LREADY 3 002 0",150);ensure(m.ready==0);
        for(int i=0;i<count;i++)m.command(i,"LREADY 3 "+(i==0?"001":i==1?"002":"000")+" 1",170);
        m.command(0,"START",200);ensure(m.stage==1&&m.start==3200);
        m.command(0,"SET 0 60000 0 0",2000);ensure(m.mode==game&&m.duration==duration&&m.skills);
        return m;
    }
    public static void main(String[] args)throws Exception{
        Room.Match m=room(4,2,1,30000);
        m.command(0,"SHOT 0",3300);m.command(1,"SHOT 4",3300);m.command(1,"SHOT",3300);
        ensure(m.rounds[0]==8&&m.rounds[1]==8);
        m.command(0,"SHOT 2",3500);m.command(0,"SHOT 2",4600);
        ensure(m.lives[2]==0&&m.hp[2]==0&&m.stage==1&&m.ko[0]==1);
        m.command(2,"USE 3",4670);m.command(2,"SHOT 3",5500);
        ensure(m.hp[2]==0&&m.hp[3]==100&&m.bag[2]==15);
        m.command(0,"SHOT 1",5800);m.command(0,"SHOT 1",6900);
        m.command(3,"SHOT 0",8100);m.command(3,"SHOT 0",9200);
        ensure(m.stage==2&&m.winner==3&&m.ko[0]==2&&m.ko[3]==1);
        m.command(0,"AGAIN",9500);ensure(m.stage==0&&m.ready==0&&m.mode==2&&m.limit==1);
        for(int i=0;i<4;i++)m.command(i,"LREADY 1 000 1",9650);
        m.command(0,"START",9700);ensure(m.stage==1&&m.hp[2]==100&&m.lives[2]==1&&m.ko[0]==0&&m.winner==-1);
        m.cycle(42699);ensure(m.stage==1);m.cycle(42700);ensure(m.stage==2&&m.winner==-1);
        m=room(6,1,2,600000);
        m.command(0,"SHOT 2",3300);m.command(0,"USE 0 4",3300);
        ensure(m.hp[2]==100&&m.fuse[4]==0&&m.bag[0]==15);
        m.command(0,"SHOT 5",3500);m.command(2,"SHOT 5",3500);
        ensure(m.lives[5]==1&&m.hp[5]==100&&m.teamKo[0]==1&&m.hp[3]==100&&m.ko[2]==1);
        m.command(4,"SHOT 5",5600);ensure(m.hp[5]==100);
        m.command(2,"SHOT 5",5800);m.command(2,"SHOT 5",7100);ensure(m.hp[5]==0&&m.stage==1);
        m.command(0,"CAST",7200);ensure(m.armor[2]==10200&&m.armor[4]==10200&&m.armor[3]==0);
        m.command(0,"USE 1 3",7300);ensure(m.smoke[3]>7300&&m.smoke[1]==0);
        m.command(1,"CAST",7400);ensure(m.clear[3]>7400&&m.smoke[3]==0);
        m.command(4,"USE 0 3",7900);m.cycle(9400);ensure(m.hp[3]==60&&m.hp[1]==100);
        m.cycle(603199);ensure(m.stage==1);m.cycle(603200);ensure(m.stage==2&&m.winner==0&&m.teamKo[0]==2);
        m=room(2,0,1,90000);m.command(1,"SHOT 0",3800);m.command(1,"SHOT 0",4900);ensure(m.winner==1&&m.stage==2);
        m=room(3,2,0,30000);m.command(0,"CAST",3300);ensure(m.armor[2]==0);
        m.command(0,"USE 0 2",3400);m.cycle(5100);ensure(m.hp[2]==60&&m.hp[1]==100);
        m.command(0,"SHOT 2",5400);m.command(0,"SHOT 2",6600);
        ensure(m.hp[2]==100&&m.lives[2]==0&&m.stage==1&&m.winner==-1);
        m.cycle(33200);ensure(m.stage==2&&m.winner==0);
        m=room(4,1,1,30000);m.command(0,"SHOT 1",3300);m.command(2,"SHOT 1",3400);
        m.command(0,"SHOT 3",4700);m.command(2,"SHOT 3",4900);ensure(m.stage==2&&m.winner==0);
        System.out.println("Three modes, administrative bounds, stale readiness, targets, KO, elimination, skills, time, replay and draws OK");
        socket(2);socket(1);
    }
    static void socket(int mode)throws Exception{
        Player[] ps=new Player[6];
        try{
            for(int i=0;i<6;i++)ps[i]=new Player();
            Player a=ps[0];a.room.host("127.0.0.1");
            String pin=a.next("ROOM 0 ").split(" ")[2];
            a.room.send("SET "+mode+" 90000 1 1 1");
            String rule="RULE 1 "+mode+" 90000 1 1";
            a.next(rule);
            for(int j=1;j<6;j++){
                ps[j].room.join("127.0.0.1",pin);
                ps[j].next("ROOM "+j);ps[j].next(rule);
            }
            for(Player u:ps)u.room.send("LREADY 3 000 1");
            a.next("S 0 63 63 ");a.room.send("START");
            for(Player u:ps){
                String[] s=u.next("S 1 63 63 ").split(" ");
                ensure(s.length==47&&Integer.parseInt(s[4])>90000&&s[34].equals("1")&&s[42].equals("63"));
                ensure(u.next("E ").split(" ").length==67);
            }
            Thread.sleep(3200);
            ps[2].room.send("SHOT 5");
            for(Player u:ps)u.next("HIT 2 25 5");
            ps[0].room.send("SHOT 5");
            for(Player u:ps){
                u.next("HIT 0 45 5");
                String[] s=u.next("S 1 ").split(" ");
                ensure(s[27].equals("0")&&s[34].equals("0")&&s[35].equals("1")&&s[39].equals("0"));
            }
            ps[4].room.send("USE 1 3");
            for(Player u:ps){
                u.next("USE 4 1 0 3");
                String[] e=u.next("E ").split(" ");
                ensure(Integer.parseInt(e[28])>0&&e[4].equals("0")&&e[11].equals("13"));
            }
            System.out.println("Six TCP clients, "+Room.MODES[mode]+" late join, individual hit, final life and smoke OK");
        }finally{for(Player p:ps)if(p!=null)p.room.close();}
    }
}
