package id.pijar.game;
import java.util.*;
import static id.pijar.game.MatchTest.ensure;
import static id.pijar.game.Room.*;
public class TwelveTest {
    Match m;
    FieldGame f;
    int[] pos=new int[4];
    long now=10000;
    List<String> lines=new ArrayList<>();
    void place(int i,int j){
        int x=500+(int)Math.round(f.state.px(j)/Daylight.STEP),y=500+(int)Math.round(f.state.py(j)/Daylight.STEP);
        m.fieldGrid.forget(i);m.fieldGrid.put(i,x,y,24,now,now);
    }
    void prepare(int mode,int skill){
        lines.clear();m=new Match(lines::add);for(int j=1;j<4;j++)m.add(e->{});
        m.command(0,"SET "+mode+" 60000 5 1 1 0",now);
        ensure(m.mode==mode&&m.limit==0&&!m.strictDuel&&m.daylight());
        for(int i=0;i<4;i++){
            m.command(i,"G 500 500 25 "+Daylight.phase(now),now);
            m.command(i,"DREADY 0 00"+(i==0?skill:0)+" "+m.revision+" 00",now);
        }
        ensure(m.ready==15&&m.ability[0]==skill);
        m.command(0,"START",now);ensure(m.stage==1);
        now=m.start;f=m.field;Arrays.fill(pos,8);
    }
    void tick(long gap){
        now+=gap;
        for(int i=0;i<4;i++)place(i,pos[i]);
        m.cycle(now);
    }
    void stay(int k,int j){
        pos[k]=j;tick(300);tick(1300);
    }
    void modes(){
        for(int mode=17;mode<=22;mode++){
            prepare(mode,30);
            if(mode==FLAG){stay(0,1);ensure(f.state.armed==1);stay(0,0);}
            if(mode==DOM){stay(0,0);ensure(f.state.zone[0]==0);pos[1]=0;tick(1200);ensure(f.state.zone[0]<0);}
            if(mode==ESCORT){int i=Integer.numberOfTrailingZeros(m.vips&5);stay(i,0);pos[2-i]=1;stay(i,1);}
            if(mode==SCAVENGE){int a=f.state.loot;Arrays.fill(pos,2);stay(0,a);ensure(a!=f.state.loot&&m.goals[0]==1);}
            if(mode==EXTRACT){stay(0,2);ensure(f.state.carrier==0);stay(0,0);}
            if(mode==SPY){int i=Integer.numberOfTrailingZeros(m.roles);stay(i,2);stay(i,3);ensure(m.winner==1&&m.stage==2);}
            else{
                if(mode!=SCAVENGE)ensure(m.homeScore[0]==1);
                m.cycle(m.start+60000);ensure(m.stage==2&&m.winner==0);
            }
            for(String s:lines){
                ensure(s.length()<512&&s.matches("[A-Z]+( [0-9-]+){0,80}"));
                if(s.startsWith("MAP ")){FieldGame.Map copy=new FieldGame.Map();copy.read(s.split(" "),now);ensure(s.equals(copy.packet()));}
            }
        }
        prepare(SPY,0);m.cycle(m.start+60000);ensure(m.winner==0);
        prepare(EXTRACT,0);stay(0,2);m.damage(1,0,150,now);ensure(f.state.carrier==-1);
        tick(2700);ensure(m.shield[0]>now);pos[0]=0;tick(650);ensure(m.shield[0]<=now);
        Arrays.fill(pos,2);tick(20000);ensure(f.state.bonus>=4);pos[1]=f.state.bonus;tick(500);ensure(f.state.bonus==-1);
        tick(20000);ensure(f.state.safe<f.state.r);
        m.fieldGrid.forget(1);m.fieldGrid.put(1,539,500,22,now+300,now+300);m.cycle(now+300);ensure((f.state.out&2)>0);
    }
    void skills(){
        for(int k=27;k<=31;k++){
            prepare(FLAG,k);tick(200);
            if(k==31){m.command(0,"CAST",now);ensure(m.castAt[0]==0);m.damage(1,2,101,now);}
            m.command(0,k==27?"CAST 1":"CAST",now);ensure(m.castAt[0]>now);
            tick(500);
            if(k==27){
                ensure((f.state.danger&5)==0&&(f.state.danger&2)>0);
                pos[3]=0;tick(7600);
                ensure(m.hp[0]==100&&m.hp[1]==62&&m.hp[2]==100&&m.hp[3]==100);
            }
            if(k==28)ensure(m.mute[0]==0&&m.mute[1]>now&&m.mute[2]==0);
            if(k==29)ensure(f.state.ghost==1);
            if(k==30)ensure(f.state.hunter==1);
            if(k==31){m.command(0,"SHOT 1",now);ensure(m.hp[1]==75);}
        }
    }
    void duel(){
        m=new Match(lines::add);m.add(e->{});
        m.command(0,"CFG 16 127 1 1 0 1 0 0",now);
        m.command(0,"SET 1 60000 1 0 0 0",now);
        ensure(m.daylight()&&!m.strictDuel);
        for(int i=0;i<2;i++){
            m.command(i,"READY 0 000 "+m.revision,now);ensure((m.ready&1<<i)==0);
            m.command(i,"G 500 "+(510+i*16)+" 23 "+Daylight.phase(now),now);
            m.command(i,"DREADY 0 000 "+m.revision,now);
        }
        ensure(m.ready==3);m.command(0,"START",now);ensure(m.stage==1&&m.daylight());
    }
    void perception(){
        Daylight d=new Daylight();d.enabled=true;d.startCal(1,1);
        for(int i=0;i<6;i++){
            now+=650;d.locate(0,0,2,now);d.grid.put(0,0,0,20,now,now);d.grid.put(1,0,15,20,now,now);
            DayTest.point(d,-7,now);d.sample(0,3,DayTest.body(now),now,0);
        }
        ensure(d.calibrated&&Math.abs(d.bias-7)<1);
        d.startCal(2,1);ensure(!d.calibrated&&d.bias==0);
        Daylight.Grid g=d.grid;
        for(int i=1;i<=2;i++){now+=1000;g.put(1,2*i,15,20,now,now);}
        ensure(g.vx[1]>1&&g.lead(1,now+3000)==.8);
        now+=300;g.put(1,200,9,22,now,now);ensure(g.vx[1]==0&&g.unstable[1]>now);
        g.forget(1);ensure(g.unstable[1]==0);
        Vision.Box b=DayTest.body(now),c=new Vision.Box(.486f,.408f,.556f,.592f,.8f,now+68);
        ensure(Focus.distance(b,c)==Float.MAX_VALUE&&Focus.distance(b,c,true)<.44);
        d.clear();ensure(d.bias==0&&d.anchor<0);
    }
    public static void main(String[] args){
        TwelveTest t=new TwelveTest();t.perception();t.duel();t.modes();t.skills();
        System.out.println("12.0 calibration, GPS tracks, 6 outdoor modes, objectives, respawn, zone, drops, 5 skills and ally immunity OK");
    }
}
