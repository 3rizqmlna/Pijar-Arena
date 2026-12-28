package id.pijar.game;
import static id.pijar.game.MatchTest.*;
public final class AutoTest {
    static Room.Match make(int mode){
        Room.Match m=new Room.Match(s->{});
        for(int i=1;i<=3;i++)ensure(m.add(s->{})==i);
        m.command(3,"SET 0 60000 0 1 1",1);ensure(!m.strictDuel);
        m.command(0,"SET "+mode+" 60000 0 1 1",2);ensure(m.strictDuel&&m.skills);
        for(int i=0;i<4;i++)m.command(i,"LREADY 0 00"+(i==1?4:3)+" 1",10);
        m.command(0,"START",100);ensure(m.stage==1&&m.ability[0]==3&&m.ability[1]==4);return m;
    }
    static void checkMotion(){
        Escape s=new Escape();s.reset(0);
        for(int i=1;i<=130;i++)s.motion(i*20,0,0,9.81f);
        ensure(s.steps==0);
        for(int k=0;k<15;k++)for(int i=0;i<25;i++)s.motion(3000+500*k+20*i,0,0,i<5?12:9.8f);
        ensure(s.steps==14);
        s.reset(0);
        for(int i=0;i<6;i++){
            ensure(!s.tap(i*900,1-(i&1)));
            ensure(s.tap(i*900,i&1));ensure(!s.tap(i*900+50,1-(i&1)));
        }
        ensure(s.taps==6);
    }
    static void skills(){
        for(int mode=0;mode<3;mode++){
            Room.Match m=make(mode);int k=m.slot(3);
            m.command(0,"SHOT",3110);m.command(0,"CAST",3120);m.command(0,"CAST 0",3130);
            if(mode!=2){m.command(0,"SHOT 2",3140);m.command(0,"CAST 2",3150);m.command(0,"USE 1 2",3160);}
            ensure(m.castAt[0]==0&&m.bag[0]==15&&m.rounds[0]==12);
            m.command(0,"CAST 3",3200);ensure(m.until[3]==17200&&m.castAt[0]==27200);
            m.command(2,"CAST 3",3210);ensure(m.castAt[2]==0);
            m.command(3,"DODGE 0",3300);m.command(1,"DODGE 1",7800);ensure(m.until[3]==17200);
            m.command(3,"DODGE 1",8000);ensure(m.until[3]==0);
            m.command(2,"CAST 3",8100);m.cycle(22100);ensure(m.hp[k]==54&&m.until[3]==0);
            m.command(0,"CAST 3",28000);m.command(3,"USE 2",41100);m.cycle(42100);ensure(m.hp[k]==54&&m.until[3]==0);
            m.command(0,"SHOT 1",42500);int old=m.hp[1];
            m.command(1,"CAST",43000);ensure(m.hp[1]==Math.min(100,old+24));
            m.command(2,"CAST 3",53000);ensure(m.until[3]==0);
            m=make(mode);m.command(0,"CAST 3",3200);m.command(3,"DODGE 0",7900);ensure(m.until[3]==0);
            m=make(mode);m.command(0,"CAST 3",3200);
            for(int i=0;i<5;i++)m.command(2,"SHOT 3",3500+i*350);
            ensure(m.hp[k]==100&&m.shield[k]>0&&m.until[3]==0);
            m=make(mode);m.command(2,"CAST 3",3200);m.remove(2,m.players[2]);ensure(m.until[3]==0);
        }
        System.out.println("3 modes: friendly protection, rockets, shield, dodge, disconnect, healing, cooldown, KO and room settings OK");
    }
    public static void main(String[] args)throws Exception{
        checkMotion();skills();
        Room.Match lobby=new Room.Match(s->{});
        lobby.add(s->{});lobby.command(0,"READY 0",1);lobby.command(1,"READY 0",2);
        ensure(lobby.ready==3);lobby.add(s->{});ensure(lobby.ready==0);
        lobby.command(1,"READY 0",3);ensure(lobby.ready==0);lobby.command(0,"START",3);ensure(lobby.stage==0);
        Player a=new Player(),b=new Player(),c=new Player();
        Player[] players={a,b,c};
        try{
            a.room.host("127.0.0.1");String pin=a.next("ROOM 0 ").split(" ")[2];
            b.room.join("127.0.0.1",pin);b.next("ROOM 1");
            c.room.join("127.0.0.1",pin);c.next("ROOM 2");
            a.room.send("SET 1 60000 3 1 1");
            for(Player p:players){p.next("RULE 1 1 60000 3 1 1");p.room.send("LREADY 0 003 1");}
            a.next("S 0 7 7 ");a.room.send("START");
            for(Player p:players)p.next("S 1 7 7 ");
            Thread.sleep(3140);
            a.room.send("CAST 2");a.room.send("CAST 1");
            for(Player p:players)p.next("ROCKET 0 1");
            Thread.sleep(4350);b.room.send("DODGE 1");
            for(Player p:players)p.next("ENDROCKET 0 1 0");
            System.out.println("3 TCP peers agree on light rule, denied friendly fire, missile target and escape");
        }finally{for(Player p:players)p.room.close();}
    }
}
