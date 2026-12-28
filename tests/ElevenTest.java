package id.pijar.game;
import java.util.*;
import static id.pijar.game.MatchTest.ensure;
public class ElevenTest {
  List<String> log=new ArrayList<>();
  Room.Match m;
  void ready(int perk,int tool,long t){
    for(int i=0;i<4;i++)m.command(i,"LREADY 0 00"+(i==0?perk:0)+" "+m.revision+" "+i+tool,t);
    ensure(m.ready==15);
  }
  void fresh(int game,int perk,int tool){
    log.clear();m=new Room.Match(log::add);
    for(int i=1;i<4;i++)m.add(s->{});
    m.command(0,"CFG 1 127 2 1 0 3 0 1",1);
    m.command(0,"SET "+game+" 60000 1 1 1 1",5);
    ready(perk,tool,10);
    m.command(0,"START",1000);
    ensure(m.stage==1&&m.mode==game&&m.hp[3]==(game==13&&m.roles==8?350:115)&&m.ability[0]==perk);
  }
  void ko(int i,int j,long t){m.hp[j]=5;m.command(i,"SHOT "+j,t);}
  void run(){
    fresh(9,12,0);int src=m.hot,dst=(src+1)%4;
    m.command(src,"SHOT "+dst,4250);ensure(m.hot==dst);
    m.command(dst,"SHOT "+src,4700);ensure(m.hot==dst);m.cycle(18000);
    ensure(m.hp[dst]==0&&m.hot!=dst&&m.goals[src]==1);
    fresh(10,0,0);m.command(0,"CLAIM",4300);m.cycle(5500);
    ensure(m.homeScore[0]==1);m.command(1,"CLAIM",5600);m.cycle(6800);ensure(m.homeScore[1]==0&&m.homeScore[0]==1);
    m.cycle(64000);ensure(m.winner==0&&m.wins[0]==1);
    m.command(0,"AGAIN",65000);ready(0,0,65001);m.command(0,"START",66000);m.command(0,"CLAIM",70500);m.cycle(72000);m.cycle(129000);
    ensure(m.seriesWinner==0&&m.gameNo==2);
    fresh(11,0,1);m.command(0,"PASS 2",4400);ensure(m.hand[0]==0);
    m.command(0,"STEP 5",6000);m.command(0,"STEP 8",7500);m.command(0,"PASS 1",7800);ensure(m.hand[0]==0);
    m.command(0,"PASS 2",8000);ensure(m.hand[0]==2&&m.homeScore[0]==1);
    ko(1,2,8500);ensure(m.hand[0]==0);
    fresh(12,12,0);int traitor=m.idx(m.roles),x=(traitor+1)%4,y=(traitor+2)%4;
    m.command(x,"SHOT "+y,4400);ensure(m.hp[x]==m.hpCap[x]-25&&m.hp[y]==m.hpCap[y]);
    ko(x,traitor,5100);ensure(m.stage==2&&m.winner==0&&log.contains("REVEAL "+m.roles));
    fresh(13,0,0);x=m.idx(m.roles);ensure(m.hp[x]==350);m.cycle(64000);ensure(m.winner==1);
    fresh(14,0,1);int goal=m.target[0];ensure(goal>0&&log.contains("SECRET "+goal));int bad=goal%3+1;
    m.command(0,"SHOT "+bad,4200);ensure(m.hp[bad]==m.hpCap[bad]);ko(0,goal,5000);ensure(m.target[0]!=goal&&m.goals[0]==1);
    fresh(15,0,0);ko(0,1,4200);m.command(2,"TAKE 1",4600);ensure(m.confirmBy[1]==0);
    m.command(0,"TAKE 1",4800);m.command(0,"TAKE 1",4900);ensure(m.goals[0]==1);
    fresh(16,0,0);x=m.idx(m.roles);y=(x+1)%4;m.command(x,"SHOT "+y,35100);ensure(m.hp[y]==m.hpCap[y]-23);
    ko(x,y,36500);ensure((m.roles>>y&1)==1);
    fresh(1,20,4);m.command(0,"CAST",4400);m.command(0,"TOOL",4500);ensure(m.rapid[0]==8400&&m.plate[0]==25);
    m.command(2,"PAUSE",5200);m.command(1,"SHOT 0",5400);m.command(1,"RESUME",5600);ensure(m.paused&&m.plate[0]==25);
    m.command(0,"RESUME",10200);ensure(!m.paused&&m.start==9000&&m.rapid[0]==13400);
    m.command(1,"SHOT 0",10600);ensure(m.hp[0]==100&&m.plate[0]==5);
    m.command(0,"STEP 6",11600);m.command(0,"STEP 12",13600);ensure(m.boost[0]>13600&&m.energy[0]==100);
    fresh(1,19,3);ko(1,0,4450);ensure(m.rescue[0]>4450);m.command(0,"RETURN 6",4650);ensure(m.hp[0]==0);
    m.command(0,"RETURN 6",7800);ensure(m.hp[0]==25&&m.lives[0]==1);
    fresh(1,23,3);m.command(0,"CAST",4400);ensure(m.energy[0]==60);m.command(0,"TOOL",4500);ensure(m.energy[0]==100);
    fresh(1,21,1);m.command(0,"CAST",4400);ensure(m.guard[2]>4400&&m.guard[1]==0);
    m.command(0,"TOOL 1",4500);m.cycle(5600);ensure(m.hp[1]==95);m.command(1,"STEP 4",6000);ensure(m.gas[1]==0);
    fresh(1,25,2);m.command(0,"CAST 1",4500);ensure(m.rounds[1]<Gun.ALL[0].capacity);
    m.command(0,"TOOL 1",4700);m.command(1,"STEP 3",5900);ensure(m.hp[1]==74);
    fresh(1,26,0);m.command(0,"CAST 2",4300);ko(1,2,4500);ensure(m.hp[2]==1);
    m.command(0,"TOOL 1",5100);ensure(m.blind[1]==6300);
    fresh(1,22,6);m.command(0,"TOOL 1",4250);ensure(m.jammer[1]>4250);
    m.blind[0]=m.jam[0]=m.gas[0]=m.mute[0]=9999;m.command(0,"CAST",4500);ensure(m.blind[0]+m.jam[0]+m.gas[0]+m.mute[0]==0);
    fresh(1,24,5);m.hp[0]=19;m.command(0,"SHOT 1",4400);ensure(m.hp[1]==76);
    ko(1,2,5000);m.command(0,"TOOL 2",5200);for(int t=5500;t<7100;t+=300)m.command(0,"HELP 2",t);ensure(m.hp[2]==45&&m.saves[0]==1);
    fresh(1,17,0);m.command(0,"CAST",4300);ensure(log.contains("CAST 0 17"));
    fresh(1,18,0);m.command(0,"CAST",4300);ensure(log.contains("CAST 0 18"));
    for(int ev=0;ev<7;ev++){
        fresh(1,0,0);m.options|=2;m.eventMask=1<<ev;m.nextEvent=50000;m.cycle(ev==5?64000:50000);
        ensure(m.event==ev);m.cycle(ev==5?94100:65500);ensure(m.stage==2);
    }
    for(String line:log)ensure(line.length()<512&&line.matches("[A-Z]+( [0-9-]+){0,80}"));
    fresh(1,0,0);m.command(1,"PAUSE",4800);m.command(0,"ABORT",5200);ensure(m.stage==0&&!m.paused);
    m.command(0,"CFG 9 0 3 2 1 1 2 2",5500);m.command(0,"LREADY 1 000 "+m.revision+" 00",5600);
    ensure(m.ready==0);m.command(0,"LREADY 0 000 "+m.revision+" 00",5700);m.command(2,"LREADY 0 000 "+m.revision+" 00",5800);
    ensure(m.ready==1&&m.bombs==3&&m.rate==125&&m.respawn==4000);
    System.out.println("11.0 objectives, skills, classes, movement, events, items, series and pause OK");
  }
  public static void main(String[] args){new ElevenTest().run();}
}
