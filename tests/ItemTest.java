package id.pijar.game;
import static id.pijar.game.MatchTest.*;
public final class ItemTest {
 public static void main(String[] args)throws Exception{
    Room.Match m=new Room.Match(s->{});m.add(s->{});
    m.command(0,"READY 0",0);m.command(1,"READY 1",0);m.command(0,"START",0);
    m.command(0,"USE 3",3000);ensure(m.hp[0]==100&&m.bag[0]==15);
    m.command(0,"USE 0 1",3100);m.command(0,"USE 0 1",4000);
    ensure(m.fuse[1]==4550&&m.bag[0]==14);
    m.command(1,"USE 2",4050);m.cycle(4551);ensure(m.hp[1]==100&&m.fuse[1]==0);
    m.command(0,"SHOT 1",5000);ensure(m.hp[1]==100);
    m.command(1,"USE 1 0",5100);m.command(0,"SHOT 1",8100);ensure(m.hp[1]==100);
    m.command(0,"SHOT 1",9300);ensure(m.hp[1]==80);
    m.command(1,"USE 3",9350);ensure(m.hp[1]==100&&m.bag[1]==1);
    m.command(1,"USE 0 0",9450);ensure(m.fuse[0]==0);
    m.command(1,"USE 0 0",11000);m.cycle(12449);ensure(m.hp[0]==100);
    m.cycle(12450);ensure(m.hp[0]==60&&m.scores[1]==20);
    m.command(1,"USE 0 0",13000);ensure(m.fuse[0]==0);
    m.cycle(63100);m.command(0,"AGAIN",64000);
    m.command(0,"READY 0",64000);m.command(1,"READY 1",64000);m.command(0,"START",64000);
    ensure(m.bag[0]==15&&m.bag[1]==15&&m.hp[0]==100&&m.smoke[0]==0);
    System.out.println("Gear limits, fuse timer, shield deflection, smoke interference, healing, score and rematch OK");
    Player a=new Player(),b=new Player();
    try{
        a.room.host("127.0.0.1");String pin=a.next("ROOM 0 ").split(" ")[2];
        b.room.join("127.0.0.1",pin);b.next("ROOM 1");a.room.send("READY 6");b.room.send("READY 0");
        a.next("S 0 3 3 ");a.room.send("START");b.next("S 1 ");Thread.sleep(3125);
        b.room.send("USE 0 0");for(Player p:new Player[]{a,b}){
            p.next("USE 1 0");String[] s=p.next("E ").split(" ");ensure(Integer.parseInt(s[3])>0&&s[8].equals("14"));
            p.next("BLAST 1 1");p.next("HIT 1 20");ensure(p.next("S 1 ").split(" ")[6].equals("60"));
        }
        a.room.send("USE 3");for(Player p:new Player[]{a,b}){p.next("USE 0 3");ensure(p.next("S 1 ").split(" ")[6].equals("100"));}
        b.room.send("USE 1 0");for(Player p:new Player[]{a,b}){p.next("USE 1 1");ensure(Integer.parseInt(p.next("E ").split(" ")[1])>0);}
        a.room.send("SHOT 1");Thread.sleep(400);ensure(b.next("S 1 ").split(" ")[9].equals("100"));
        System.out.println("Two live sockets agree on grenade, HP, medkit and smoke events");
    }finally{a.room.close();b.room.close();}
 }
}
