package id.pijar.game;

import java.util.*;

public final class FieldKitTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        for(int mask:new int[]{15,29,63}){
            FieldKit.Cup cup=new FieldKit.Cup(mask);
            int n=Integer.bitCount(mask);
            int[][] pair=new int[6][6];
            Set<Integer> seen=new HashSet<>();
            for(int k=0;k<(n==6?10:3);k++){
                int red=cup.red();
                check(Integer.bitCount(red)==n/2&&(red&mask)==red);
                check(!seen.contains(red^mask)&&seen.add(red));
                for(int i=0;i<6;i++)for(int j=i+1;j<6;j++)if((mask&1<<i)!=0&&(mask&1<<j)!=0&&Room.side(red,i)==Room.side(red,j))pair[i][j]++;
                cup.finish(k%2,k%2==0?-1:1);
            }
            for(int i=0;i<6;i++)for(int j=i+1;j<6;j++)if((mask&1<<i)!=0&&(mask&1<<j)!=0)check(pair[i][j]==(n==6?4:1));
            check(Integer.bitCount(cup.red())==n/2);
            cup.finish(-1,0);check(!cup.done());cup.finish(1,3);check(cup.done()&&cup.report().contains("Juara"));
        }
        String preset="PA132/1/90000/3/1/0/1/16/127/1/1/1/3/0/3/42";
        check(FieldKit.rules(preset)[14]==42);
        for(String invalid:new String[]{"",preset+"\nSET 0",preset.replace("90000","89999"),preset.replace("/42","/64"),preset.replace("/127/","/128/")})
            check(FieldKit.rules(invalid)==null);
        FieldKit.Network line=new FieldKit.Network();
        line.add(-1);line.add(40000);for(int i=0;i<19;i++)line.add(45);line.add(60);
        check(line.report().contains("19/20")&&line.report().contains("P95 45")&&line.report().contains("Jitter 0.8"));
        FieldKit.Effects fx=new FieldKit.Effects();for(int i=1;i<=37;i++)fx.frame(55*i,60);
        check(fx.reduced);for(int i=1;i<=145;i++)fx.frame(55*37+i*19,60);check(!fx.reduced);
        FieldKit.Aim a=new FieldKit.Aim();a.observe(true,-1,100);a.observe(true,1,250);a.observe(true,1,450);
        check(a.observations==1&&a.total==150);
        Daylight d=DayTest.prepare(3,0,12,0);FieldKit.Replay map=new FieldKit.Replay();
        map.capture(d,7,DayTest.t,0);check(map.frames.isEmpty());
        map.allowed=true;map.capture(d,7,DayTest.t,0);map.capture(d,7,DayTest.t,100);
        check(map.frames.size()==1&&map.frames.get(0)[0]==0&&map.frames.get(0)[3]>0);
        map.clear();check(!map.allowed&&map.frames.isEmpty()&&map.x0==0);
        List<String> events=new ArrayList<>();
        Room.Match m=new Room.Match(events::add);m.add(s->{});m.add(s->{});
        for(int i=0;i<3;i++)m.command(i,"REPLAYOK 1",10);
        check(m.replayConsent==7);m.command(2,"REPLAYOK 0",20);check(m.replayConsent==3);
        m.command(1,"GOFF",30);check(m.replayConsent==0&&events.contains("REPLAY 0"));
        m.command(0,"DETAIL 1",40);
        for(int mode:new int[]{Room.TRAITOR,Room.CONTRACT,Room.FFA}){
            m.mode=mode;events.clear();m.impact(1,0,1);
            check(events.contains("IMPACT 1 1")== (mode==Room.FFA));
        }
        for(int mode:new int[]{Room.TRAITOR,Room.CONTRACT}){
            List<String> shooter=new ArrayList<>(),victim=new ArrayList<>();
            Room.Match round=new Room.Match(shooter::add);
            round.add(victim::add);round.add(s->{});
            round.mode=mode;round.roles=1;round.stage=1;round.wantsImpact[1]=true;
            round.hp[1]=5;round.damage(0,1,30,5000,true,2);
            check(victim.contains("DOWN 1 -1")&&victim.contains("HIT -1 0 1"));
            check(victim.stream().noneMatch(s->s.startsWith("KILL ")||s.startsWith("HIT 0 ")||s.startsWith("IMPACT ")));
            check(shooter.stream().anyMatch(s->s.startsWith("HIT 0 ")));
        }
        System.out.println("13.2: cup rotation, decider, presets, network, frame budget, aim, map consent, role privacy OK");
    }
}
