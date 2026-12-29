package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
import java.util.*;

public final class DayTest {
    static long t=190000;
    static Vision.Box body(long now){
        Vision.Box box=new Vision.Box(.465f,.408f,.535f,.592f,.81f,now);
        box.steady=true;return box;
    }
    static void point(Daylight d,double a,long at){
        for(int i=0;i<12;i++)d.heading(a+(i%3-1)*.6,7,at-220+i*20);
    }
    static Daylight prepare(int count,int angle,int dist,int off){
        Daylight d=new Daylight();d.enabled=true;
        d.locate(-6.20001,106.80999,2.2f,t-250);
        for(int i=0;i<count;i++){
            double aim=Math.toRadians(angle+(i-1)*360.0/(count-1));
            int x=(d.u+(int)Math.round((i==0?0:dist)*Math.sin(aim))+1000)%1000;
            int y=(d.v+(int)Math.round((i==0?0:dist)*Math.cos(aim))+1000)%1000;
            ensure(d.grid.put(i,x,y,24,t-250+off,t+off));
        }
        point(d,angle,t);
        return d;
    }
    static int sense(Daylight d,int mask,int off){
        d.aim(0,mask,body(t-160),t-60,off,45,1);
        return d.aim(0,mask,body(t-90),t,off,45,1);
    }
    public static void main(String[]args){
        ensure(Daylight.cell(-6.20001)==999&&Daylight.delta(4,999)==5&&Daylight.delta(998,3)==-5);
        ensure(Daylight.expand(99750,200106)==199750&&Daylight.expand(100,299980)==300100);
        float[] m=new float[9];m[5]=-1;
        ensure(Daylight.bearing(m,3)==3);m[5]=0;m[2]=-1;ensure(Daylight.bearing(m,0)==90);
        m[2]=0;ensure(Double.isNaN(Daylight.bearing(m,0)));
        int n=0;
        for(int a=-180;a<180;a+=5)for(int k=3;k<=6;k++)for(int r:new int[]{8,12,17})for(int off:new int[]{-99990,0,83721}){
            Daylight d=prepare(k,a,r,off);
            int mask=(1<<k)-1;
            ensure(d.aim(0,mask,body(t-160),t-60,off,45,1)<0);
            ensure(sense(d,mask,off)==1);n++;
        }
        Daylight d=prepare(3,0,11,0);
        ensure(sense(d,7,0)==1);
        Vision.Box b=body(t);b.crowded=true;ensure(d.aim(0,7,b,t,0,45,1)<0);
        ensure(d.aim(0,7,null,t,0,45,1)<0);
        ensure(d.aim(0,7,body(t-400),t,0,45,1)<0);
        ensure(d.aim(0,7,body(t),t,0,45,1)<0);
        ensure(d.aim(0,7,body(t),t,0,45,1)<0);
        d.grid.put(2,d.u,13,24,t,t);ensure(sense(d,7,0)<0);
        d=prepare(3,0,11,0);d.grid.forget(2);ensure(sense(d,7,0)<0);
        d=prepare(3,0,11,0);d.grid.stamp[2]=t-3500;ensure(sense(d,7,0)<0);
        d=prepare(3,0,11,0);d.grid.y[2]=d.v;ensure(sense(d,7,0)<0);
        d=prepare(3,0,11,0);d.heading(75,8,t);ensure(sense(d,7,0)<0);
        d=prepare(3,0,11,0);d.heading(0,40,t);ensure(sense(d,7,0)<0);
        d=prepare(3,0,11,0);d.locate(-6.20001,106.80999,18,t);ensure(sense(d,7,0)<0&&d.packet(t,0)==null);
        for(int num=3;num<=6;num++)for(int deg=0;deg<360;deg+=5){
            d=prepare(num,deg,12,0);
            int i=num-1,mask=(1<<num)-1;
            d.grid.stamp[i]=t-3401;
            ensure(sense(d,mask,0)<0); // short range: cannot rule out a crossing
            d.grid.x[i]=Math.floorMod(d.u-(int)Math.round(50*Math.sin(Math.toRadians(deg))),1000);
            d.grid.y[i]=Math.floorMod(d.v-(int)Math.round(50*Math.cos(Math.toRadians(deg))),1000);
            ensure(sense(d,mask,0)==1); // far behind the camera
            d.grid.stamp[i]=t-5501;
            ensure(sense(d,mask,0)<0);
            d.grid.x[i]=d.grid.x[1];d.grid.y[i]=d.grid.y[1];d.grid.stamp[i]=t-3500;
            ensure(sense(d,mask,0)<0);
        }
        d.clear();ensure(d.fix==-1&&d.grid.missing(7,t)==0&&!d.enabled&&d.packet(t,0)==null);
        List<String> events=new ArrayList<>();
        Room.Match h=new Room.Match(events::add);h.add(s->{});h.add(s->{});
        for(int k=0;k<3;k++){
            for(String s:new String[]{"DREADY 0","READY 0","LREADY 0","G 1 1 40 500","G 0 0 90 90000","G 9999 4 22 90000","PULSE 0 1 80"})h.command(k,s,t);
        }
        ensure(h.ready==0&&events.stream().noneMatch(x->x.startsWith("GRID")||x.startsWith("LIGHT")));
        for(int k=0;k<3;k++){
            h.command(k,"G 123 "+(30+k*9)+" 25 89900",t);
            h.command(k,"DREADY 0",t);
        }
        ensure(h.ready==7);h.command(2,"GOFF",t+1);ensure(h.ready==3);
        h.command(0,"START",t+2);ensure(h.stage==0);
        h.cycle(t+4600);ensure(h.ready==0);
        h.command(0,"SET 0 60000 0 0 1 0",t+4700);ensure(h.strictDuel);
        h.command(1,"G 1 2 30 94701",t+4701);ensure(h.fieldGrid.stamp[1]<0);
        System.out.println(n+" daylight geometry cases passed; missing, crowded, delayed, ambiguous, stale, compass drift, gates + consent cleanup OK");
    }
}
