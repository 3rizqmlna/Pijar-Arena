package id.pijar.game;
import java.util.concurrent.*;
public final class MatchTest {
 static void ensure(boolean b){if(!b)throw new AssertionError();}
 static class Player {
  final LinkedBlockingQueue<String> q=new LinkedBlockingQueue<>();
  final Room room=new Room(q::offer);
  String next(String prefix)throws Exception{
   long end=Room.now()+4500;
   while(Room.now()<end){String s=q.poll(200,TimeUnit.MILLISECONDS);if(s==null)continue;
    if(s.startsWith(prefix))return s;
    if(s.startsWith("ERROR"))throw new Exception(s);
   }throw new Exception("Timeout "+prefix);
  }
 }
 static void impact(){
    java.util.List<String> host=new java.util.ArrayList<>(),guest=new java.util.ArrayList<>();
    Room.Match m=new Room.Match(host::add);m.add(guest::add);
    m.command(0,"READY 2",1);m.command(1,"READY 0",2);m.command(0,"START",4);
    m.command(0,"SHOT 1",3400);
    ensure(guest.contains("HIT 0 13 1")&&!guest.contains("IMPACT 0 2"));
    m.command(1,"DETAIL 1",3420);m.command(0,"DETAIL 1",3430);
    m.quietUntil[0]=9000;m.plate[1]=26;m.command(0,"SHOT 1",3900);
    ensure(!guest.contains("IMPACT 0 2"));
    m.command(0,"SHOT 1",4500);
    ensure(guest.indexOf("IMPACT 0 2")==guest.lastIndexOf("HIT 0 13 1")+1&&!host.contains("IMPACT 0 2"));
    guest.clear();m.damage(0,1,10,4600);m.command(0,"MISS",5050);
    m.command(1,"DETAIL 0",5060);m.command(0,"SHOT 1",5550);
    ensure(!guest.contains("IMPACT 0 2"));
    m=new Room.Match(host::add);m.add(guest::add);
    m.command(0,"SET 6 90000 0 0 0",1);m.command(1,"DETAIL 1",2);
    for(int i=0;i<2;i++)m.command(i,"READY 0 000 1",3);
    m.command(0,"START",4);m.hp[1]=10;guest.clear();m.command(0,"SHOT 1",3500);
    ensure(guest.contains("DOWN 1 0")&&guest.contains("IMPACT 0 0")&&m.kit[0]==1);
    System.out.println("Impact: opt-in, private recipient, armour, quiet shot, non-gun, miss and pre-swap KO OK");
 }
 static void gear(){
  for(int id=0;id<Gun.ALL.length;id++){
    Gun w=Gun.ALL[id];
    Room.Match m=new Room.Match(s->{});m.add(s->{});
    m.command(0,"READY 25",0);ensure(m.ready==0);
    m.command(0,"READY "+id,1);m.command(1,"READY 0",2);
    m.command(0,"READY 0",3);ensure(m.kit[0]==id);
    m.command(0,"START",4);ensure(m.rounds[0]==w.capacity);
    long t=3700;
    m.command(0,"SHOT 1",t);ensure(m.hp[1]==100-w.power&&m.scores[0]==w.power/2);
    m.command(0,"SHOT 1",t+15);ensure(m.rounds[0]==w.capacity-1);
    for(int j=1;j<w.capacity;j++){t+=w.interval;m.command(0,"MISS",t);}
    ensure(m.rounds[0]==0);
    m.command(0,"MISS",t+90);ensure(m.rounds[0]==0);
    m.command(0,"SHOT 1",t+w.load);
    ensure(m.rounds[0]==w.capacity-1);
    if(w.power>=50)ensure(m.scores[0]==70&&m.shield[1]>t+w.load);
  }
  Vision.Box near=new Vision.Box(.3f,.2f,.7f,.8f,1,0),far=new Vision.Box(.4f,.39f,.6f,.61f,1,0);
  ensure(Gun.accepts(4,near)&&!Gun.accepts(8,far)&&Gun.accepts(0,far));
  ensure(!Gun.accepts(6,new Vision.Box(.45f,.2f,.7f,.8f,1,0))&&Gun.accepts(6,near));
  System.out.println("All ten kits, locked selection, rates, damage, reload and close/precision hit filters OK");
 }
 static void inputs(){
  Room.Match m=new Room.Match(s->{});int k=m.add(s->{});ensure(k==1);
  m.command(0,"READY 0",100);m.command(0,"START",110);ensure(m.stage==0);
  m.command(1,"READY 0",120);m.command(0,"START",130);ensure(m.stage==1);
  m.command(0,"SHOT 1",2100);ensure(m.hp[1]==100);
  m.command(0,"MISS",3200);m.command(0,"SHOT 1",3250);ensure(m.hp[1]==100);
  for(int j=0;j<5;j++)m.command(0,"SHOT 1",3500+300*j);
  ensure(m.scores[0]==70&&m.shield[1]==6900&&m.hp[1]==100);
  m.command(1,"SHOT 0",5100);ensure(m.hp[0]==100);
  m.command(0,"RELOAD",7400);m.command(0,"SHOT 1",7700);ensure(m.hp[1]==100);
  m.command(0,"SHOT 1",8900);ensure(m.hp[1]==80);
  m.command(1,"SHOT 0",63130);ensure(m.hp[0]==100);
  m.cycle(63200);ensure(m.stage==2);m.command(0,"AGAIN",64000);ensure(m.stage==0&&m.ready==0);
  System.out.println("Start gate, misses, fire limits, reload, HP, shield, score, time limit and replay OK");
 }
 static void game(int count,boolean full)throws Exception {
   Player[] p=new Player[count];Player host=p[0]=new Player(),wrong=new Player();
   try{
    host.room.preferVerifiedDuel=count>2;host.room.host("127.0.0.1");String pin=host.next("ROOM 0 ").split(" ")[2];
    wrong.room.join("127.0.0.1","0000");wrong.next("ERROR pin");
    for(int i=1;i<count;i++){p[i]=new Player();p[i].room.join("127.0.0.1",pin);p[i].next("ROOM "+i);}
    p[1].room.send("TEST 0 41");host.next("CHECK 1 41");
    host.room.send("ANSWER 1 41 1");p[1].next("CHECKED 0 41 1");
    host.room.send("TEST 1 77");p[1].next("CHECK 0 77");
    p[1].room.send("ANSWER 0 77 0");host.next("CHECKED 1 77 0");
    ensure(host.room.match.ready==0&&host.room.match.shots[0]==0&&host.room.match.hp[0]==100);
    System.out.println(count+" TCP clients: two-way trial acknowledgement, refusal and untouched lobby OK");
    for(int i=1;i<count;i++)p[i].room.send(count>2?"LREADY 0":"READY 0");
    int all=(1<<count)-1;
    host.room.send(count>2?"LREADY 0":"READY 0");host.next("S 0 "+all+" "+all+" ");host.room.send("START");
    for(Player u:p)ensure(u.next("S 1 ").split(" ").length==47);
    Thread.sleep(3150);p[1].room.send("SHOT 0");
    for(Player u:p){u.next("HIT 1 10");String s=u.next("S 1 ");ensure(s.split(" ")[6].equals("80"));}
    System.out.println(count+" players joined and saw the same first hit");
    if(!full){for(int j=1;j<count;j+=2)p[j].room.close();host.next("RESET");System.out.println("Last opponent leaves -> lobby OK");return;}
    int shots=1;
    while(true){
      String s=host.next("S ");
      if(s.startsWith("S 2 ")){
       for(int i=1;i<count;i++)ensure(s.equals(p[i].next("S 2 ")));
       int total=Integer.parseInt(s.split(" ")[5])+Integer.parseInt(s.split(" ")[8]);
       ensure(total>=80);System.out.println("All devices confirm same game results after 60s, "+total+" points");
       host.room.send("AGAIN");for(Player u:p)u.next("S 0 "+all+" 0 ");
       System.out.println("Rematch all players ready to re-enter OK");break;
      }
      int ms=Integer.parseInt(s.split(" ")[4]);
      if(ms<60000-shots*950&&ms>1100){p[shots%count].room.send("SHOT "+(1-((shots%count)&1)));shots++;}
    }
   }finally{wrong.room.close();for(Player u:p)if(u!=null)u.room.close();}
 }
 public static void main(String[] args)throws Exception{
  impact();gear();inputs();game(6,false);game(2,true);
 }
}
