package id.pijar.game;
import static id.pijar.game.Room.*;
import static id.pijar.game.MatchTest.ensure;
import java.util.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;
public final class ThirteenTest {
 static void daylight(){
    long t=DayTest.t;
    Daylight day=DayTest.prepare(3,0,17,0);
    Vision.Box a=DayTest.body(t-160),b=DayTest.body(t-90),c=DayTest.body(t-38);
    a.track=1;b.track=c.track=4;
    ensure(day.aim(0,7,a,t-60,0,45,1)<0);
    ensure(day.aim(0,7,b,t-20,0,45,1)<0);
    ensure(day.aim(0,7,b,t-5,0,45,1)<0);
    ensure(day.aim(0,7,c,t,0,45,1)==1);
    ensure(day.aim(0,7,b,t,0,45,1)<0);
    Tracker tr=new Tracker();
    Vision.Box current=null;
    for(int i=0;i<3;i++){
      Vision.Box raw=DayTest.body(1000+i*90);raw.shirt=i==1?11:0;
      current=tr.identify(null,raw,null,7,7,0,0,false);
      Vision.Box repeat=tr.sample(null,raw,null,7,7,0,0,false,raw.stamp+40);
      ensure(current.steady==(i==2)&&repeat.steady==current.steady);
      ensure((repeat.consensus>=0)==(i==2));
      if(i==2)ensure(current.sameObservation(repeat));
    }
    tr.clear();Vision.Box next=tr.identify(null,DayTest.body(1300),null,7,7,0,0,false);
    ensure(next.track!=current.track&&!next.steady&&next.consensus<0);
    byte[] gray=new byte[320*320*3/2];Arrays.fill(gray,(byte)128);
    Vision v=new Vision(320,320,0);
    ByteBuffer rgb=ByteBuffer.allocate(3*320*320);
    Vision.Box distant=new Vision.Box(.46f,.43f,.54f,.57f,.8f,t);distant.refined=true;
    ensure(v.people(new float[][]{{.12f,.36f,.85f,.51f}},new float[]{0},new float[]{.4f},1,t).length==0);
    ensure(v.blocksCrop(distant));
    v.people(new float[0][],new float[0],new float[0],0,t);ensure(!v.blocksCrop(distant));
    v.convert(gray,rgb);int normal=rgb.get(1)&255;
    v.convert(gray,rgb,60);ensure((rgb.get(1)&255)>normal);
    v.convert(gray,rgb,194);ensure((rgb.get(1)&255)<normal&&gray[0]==(byte)128);
    System.out.println("Track handoff, stale/repeated frames, hue wraparound and adaptive exposure OK");
 }
 static Match round(int mode){
    Match m=new Match(e->{});m.add(e->{});
    m.command(0,"SET "+mode+" 60000 5 1 0 0",1000);
    ensure(m.mode==mode);
    m.command(0,"READY 5 000 "+m.revision+" 70",1010);m.command(1,"READY 8 000 "+m.revision+" 60",1010);
    ensure(m.ready==3&&m.job[0]==7&&m.job[1]==6);
    m.command(0,"START",1020);ensure(m.stage==1);return m;
 }
 static void modes(){
    Match m=round(CHAMBER);ensure(m.rounds[0]==1&&m.kit[1]==0&&m.bag[0]==0&&!m.jobs());
    m.command(0,"MISS",4300);m.command(0,"SHOT 1",6500);ensure(m.frags[0]==0);
    m.command(0,"SHOT 1",10400);ensure(m.frags[0]==1&&m.rounds[0]==1&&m.reload[0]==0);
    m=round(CROWN);int from=m.idx(m.roles),to=1-from;
    m.cycle(m.start+2100);ensure(m.goals[from]==2&&m.hp[from]==160);
    m.damage(to,from,200,m.start+2200);ensure(m.hp[to]==160&&m.hp[from]==100&&m.roles==(1<<to));
    m.cycle(m.start+6100);ensure(m.goals[to]==3);
    m.cycle(m.start+m.duration);ensure(m.winner==to);
    m=round(DARK);m.cycle(m.start+14500);ensure(m.event==3);
    m.cycle(m.start+21_000);ensure(m.event==-1);
    TwelveTest x=new TwelveTest();x.prepare(SUPPLY,0);m=x.m;
    int loot=x.f.state.loot;Arrays.fill(x.pos,2);
    x.stay(0,loot);ensure(x.f.state.armed==1&&x.f.state.loot!=loot);
    x.stay(0,0);ensure(x.f.state.armed==0&&m.homeScore[0]==1);
    x.prepare(MOVING,0);m=x.m;loot=x.f.state.loot;
    Arrays.fill(x.pos,2);x.pos[0]=loot;x.tick(1200);ensure(m.homeScore[0]==1);
    x.pos[1]=loot;x.tick(1300);ensure(m.homeScore[0]==1&&m.homeScore[1]==0);
    x.tick(19000);ensure(x.f.state.loot!=loot);
    System.out.println("Five new modes: selection, GPS pickup, return, contested zone, relocation, crown, blackout, one round and reload OK");
 }
 static void skills(){
    TwelveTest x=new TwelveTest();x.prepare(FLAG,0);
    Match m=x.m;m.options|=1;m.job[0]=6;m.job[2]=7;
    List<String> friend=new ArrayList<>(),enemy=new ArrayList<>();
    m.players[2]=friend::add;m.players[1]=enemy::add;
    Arrays.fill(x.pos,2);x.tick(200);ensure((x.f.state.hunter&1)!=0);
    m.command(0,"MARK",x.now);m.command(0,"MARK",x.now+10);
    ensure(friend.stream().filter(s->s.startsWith("MARK ")).count()==1);
    ensure(enemy.stream().noneMatch(s->s.startsWith("MARK ")));
    m.tool[0]=2;m.command(0,"TOOL",x.now);ensure(x.f.planted[0]>0);
    x.tick(2400);x.tick(500);
    ensure(m.hp[0]==100&&m.hp[2]==100&&m.hp[1]==74&&m.hp[3]==100);
    ensure((x.f.state.hunter&1)==0);
    m.rounds[0]=1;m.damage(2,1,120,x.now);ensure(m.rounds[0]==Gun.ALL[m.kit[0]].capacity);
    m.local=true;m.fieldGrid.forget(3);m.command(0,"SHOT 3",x.now+200);ensure(m.hp[3]==100);
    x.tick(500);m.command(0,"SHOT 3",x.now+300);ensure(m.hp[3]==80);
    System.out.println("Host stale GPS veto, Recon, Support, friendly mine immunity, squad-only ping and rate limit OK");
 }
 static void local()throws Exception{
    Room.Budget budget=new Room.Budget(1000);
    for(int i=0;i<48;i++)ensure(budget.take(1000));
    ensure(!budget.take(1000)&&budget.take(1100));
    MatchTest.Player[] p=new MatchTest.Player[7];for(int i=0;i<p.length;i++)p[i]=new MatchTest.Player();
    try{
      Room host=p[0].room;host.host("127.0.0.1");
      String pin=p[0].next("ROOM 0 ").split(" ")[2];host.send("SET 24 60000 0 0 0 0");
      for(int i=1;i<6;i++){p[i].room.join("127.0.0.1",pin);p[i].next("ROOM "+i);}
      String code=host.referee(true);ensure(code.length()==6);
      p[6].room.observe("127.0.0.1",code);
      ensure(p[6].next("BOARD 24 0 63 ").split(" ").length==49);
      for(int j=0;j<6;j++){
         for(int i=0;i<30;i++)p[j].room.send("SYNC "+(100+i));
         for(int i=0;i<30;i++)p[j].next("PONG "+(100+i)+" ");
      }
      for(int j=0;j<6;j++){
        p[j].room.send("G "+(500+j*9)+" 500 21 "+Daylight.phase(Room.now()));
        if(j!=5)p[j].room.send("MAPOK 1");p[j].room.send("DREADY 0 000 "+host.match.revision+" 00");
      }
      p[0].next("S 0 63 63 ");host.send("START");
      for(int j=0;j<6;j++){p[j].next("PLAY ");p[j].next("X ");p[j].next("S 1 63 ");p[j].next("E ");}
      String[] board=p[6].next("BOARD 24 1 ").split(" ");
      ensure(board[6].equals("0")&&board[17].equals("999"));
      p[6].room.send("PAUSE");p[0].next("PLAY 1 ");ensure(host.match.paused);
      host.send("ABORT");p[0].next("RESET");p[5].room.send("MAPOK 1");p[0].next("REFSTATE 1 63");
      for(int j=0;j<6;j++){
        p[j].room.send("G "+(500+j*9)+" 500 21 "+Daylight.phase(Room.now()));p[j].room.send("DREADY 0 000 "+host.match.revision+" 00");
      }
      p[0].next("S 0 63 63 ");host.send("START");
      String[] yes=p[6].next("BOARD 24 1 63 0 ").split(" ");
      ensure(yes[6].equals("1")&&yes[17].equals("0"));
      System.out.println("LAN loopback: host + five guests + separate referee; 180 ordered replies, synchronized state, optional positions, emergency pause and restart OK");
    }finally{for(MatchTest.Player j:p)j.room.close();}
 }
 public static void main(String[] args)throws Exception{daylight();modes();skills();local();}
}
