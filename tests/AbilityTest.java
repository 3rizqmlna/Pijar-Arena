package id.pijar.game;
import static id.pijar.game.MatchTest.*;
public final class AbilityTest{
 static Room.Match duel(boolean enabled,String choice,String enemy){
  Room.Match m=new Room.Match(s->{});m.add(s->{});
  m.command(1,"SET 0 60000 0 1",30);ensure(!m.skills);
  m.command(1,"READY 0",32);
  if(enabled){
    m.command(0,"SET 0 60000 0 1",40);ensure(m.skills&&m.ready==0);
    m.command(1,"READY 0 "+enemy+" 1",50);
  }
  m.command(0,"READY 0 "+choice+(enabled?" 1":""),50);m.command(0,"START",60);
  ensure(m.stage==1);m.command(0,enabled?"SET 0 60000 0 0":"SET 0 60000 0 1",100);ensure(m.skills==enabled);return m;
 }
 public static void main(String[] args)throws Exception{
  Room.Match m=duel(false,"000","000");
  m.command(0,"SHOT 1",3200);m.command(0,"CAST",3400);ensure(m.rounds[0]==11);
  m=duel(true,"000","001");
  m.command(0,"SHOT 1",3200);m.command(0,"CAST",3400);ensure(m.rounds[0]==12);
  m.command(1,"CAST",3500);m.command(0,"SHOT 1",3900);m.command(0,"CAST",4000);
  ensure(m.hp[1]==70&&m.rounds[0]==11);
  m.command(0,"CAST",22400);ensure(m.rounds[0]==12);
  m=duel(true,"100","012");
  m.command(0,"USE 0 1",3200);m.cycle(4700);
  ensure(m.hp[1]==86&&m.jam[1]>4700);
  m.command(1,"SHOT 0",4800);ensure(m.hp[0]==100);
  m.command(1,"CAST",5000);m.command(1,"SHOT 0",5300);ensure(m.hp[0]==80&&m.jam[1]==0);
  m.command(0,"USE 1 1",5400);ensure(m.smoke[1]==0&&m.bag[0]==14);
  m=duel(true,"200","010");m.command(1,"USE 2",3500);m.command(0,"USE 0 1",3600);m.cycle(5051);
  ensure(m.hp[1]==78);m.command(1,"USE 3",5200);m.cycle(6200);ensure(m.hp[1]==88);
  m.cycle(12000);ensure(m.hp[1]==100&&m.regen[1]==0);
  System.out.println("Admin lock, skills, cooldown, EMP, piercing grenade and regen OK");
  Player a=new Player(),b=new Player();
  try{
    a.room.host("127.0.0.1");String pin=a.next("ROOM 0 ").split(" ")[2];
    b.room.join("127.0.0.1",pin);b.next("ROOM 1");b.next("RULE 0");
    b.room.send("READY 0 012");a.next("S 0 3 2 ");a.room.send("SET 0 60000 0 1");
    b.next("RULE 1");a.next("S 0 3 0 ");b.next("S 0 3 0 ");
    a.room.send("READY 0 000 1");b.room.send("READY 0 112 1");
    a.next("S 0 3 3 ");a.room.send("START");b.next("S 1 ");Thread.sleep(3150);
    a.room.send("USE 1 1");b.next("USE 0 1");b.room.send("CAST");
    for(Player p:new Player[]{a,b}){p.next("CAST 1 2");String[] e=p.next("E ").split(" ");ensure(e.length==67&&e[4].equals("0")&&Integer.parseInt(e[19])>0);}
    System.out.println("Room owner rules and skill effects agree on two sockets");
  }finally{a.room.close();b.room.close();}
 }
}
