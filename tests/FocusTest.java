package id.pijar.game;
import java.util.*;
import static id.pijar.game.MatchTest.ensure;

/** Deterministic synthetic NV21 luma, no images of real players. */
public class FocusTest {
    static final long origin=40000;
    static final Vision v=new Vision(640,480,0);
    static final int[] roster={3,7,13,23,31,63};
    static float[] rect(float x){return new float[]{.18f,x-.092f,.82f,x+.092f};}
    static Vision.Box[] bodies(long now,float...xs){
        float[][] r=new float[xs.length][];
        float[] c=new float[xs.length];
        for(int i=0;i<xs.length;i++){r[i]=rect(xs[i]);c[i]=.89f;}
        return v.people(r,new float[xs.length],c,c.length,now);
    }
    static byte[] raw(int background,int peak,float...spots){
        byte[] y=new byte[v.width*v.height];Arrays.fill(y,(byte)background);
        for(float x:spots)for(int j=-4;j<=4;j++)for(int k=-4;k<=4;k++)
            y[(211+j)*v.width+Math.round(x*v.width)+k]=(byte)peak;
        return y;
    }
    static Vision.Box tick(Focus focus,Focus.Signals ack,int mask,long t,byte[] raw,float...x){
        return focus.update(v,bodies(origin+t,x),raw,mask,mask,0,origin,true,origin+t,true,ack);
    }
    static int scenarios(){
        int count=0;
        Focus f=new Focus();
        Focus.Signals a=new Focus.Signals();
        for(int mask:roster)for(int k=1;k<6;k++)if((mask&(1<<k))!=0){
            long slot=Integer.bitCount(mask)+Integer.bitCount(mask&((1<<k)-1)),base=slot*Tracker.SLOT;
            for(int bg:new int[]{20,82,164,184})for(int peak:new int[]{235,253})for(int lag:new int[]{0,33,83,130})for(int gap:new int[]{50,68,88}){
                f.reset();a.reset();
                byte[] low=raw(bg,peak),high=raw(bg,peak,.5f);
                Vision.Box b=null;
                for(int i=-2;i<=Math.ceil(330./gap)+2;i++){
                    int phase=lag+i*gap;
                    if(phase>=0)a.record(k,slot,0,origin+base+phase);
                    b=tick(f,a,mask,base+phase,phase>=lag&&phase<lag+330?high:low,.5f);
                    if(phase<lag+330)ensure(b.id<0);
                }
                if(b.id!=k)throw new AssertionError("slot="+slot+" result="+b.id+" expected="+k+" bg="+bg+" lag="+lag+" dt="+gap);
                count++;
            }
        }
        return count;
    }
    static void negative(){
        byte[] on=raw(60,235,.5f),off=raw(60,235),mirror=raw(60,235,.5f,.81f);
        Focus f=new Focus();Focus.Signals a=new Focus.Signals();
        for(int test=0;test<10;test++){
            f.reset();a.reset();
            if(test!=0)a.record(test==1?2:1,test==2?0:1,test==3?310:0,origin+800);
            for(int t=650;t<=1430;t+=60){
                byte[] frame=(t>=810&&t<1140)?on:off;
                if(test==4)frame=on;
                if(test==5&&frame==on)frame=mirror;
                if(test==6&&t<1080)frame=off;
                if(test==7)frame=off;
                if(test==8&&frame==on)frame=raw(60,235,.48f,.55f);
                Vision.Box b=tick(f,a,7,t,frame,test==9?new float[]{.5f,.56f}:new float[]{.5f,.81f});
                if(b.id>=0)throw new AssertionError("false match "+test+" t="+t);
            }
        }
        // A weaker second detection should still veto a centered hit.
        Vision.Box[] same=v.people(new float[][]{rect(.5f),rect(.59f)},new float[2],new float[]{.91f,.38f},2,origin);
        ensure(same[0].crowded);
        f.reset();a.reset();
        for(int i=0;i<5;i++)ensure(f.update(v,bodies(origin+i*70,.5f,.81f),off,3,3,0,-1,false,origin+i*70,false,a).people==2);
        ensure(f.update(v,same,off,3,3,0,-1,false,origin+400,false,a)==null);
    }
    static void crossing(){
        Focus f=new Focus();Focus.Signals a=new Focus.Signals();
        byte[] off=raw(60,235),on=raw(60,235,.72f);
        a.record(1,1,10,origin+850);Vision.Box b=null;
        for(int t=650;t<=1250;t+=60){
            b=tick(f,a,7,t,t>=850&&t<1160?on:off,.26f,.72f);
            ensure(!b.onTarget());
        }
        for(int j=1;j<=10;j++)b=tick(f,a,7,1250+j*64,off,.26f,.72f-.022f*j);
        ensure(b.onTarget()&&b.id==1);
        // A jump to a different scale or a rapid pan must not transfer the previous ID.
        b=tick(f,a,7,1970,off,.5f,.59f);ensure(b.crowded&&b.id<0);
        b=tick(f,a,7,2030,off,.50f);ensure(b.id<0&&!b.steady);
        // Brightness on its own is insufficient. A late, matching report can resolve a waiting track.
        a.reset();f.reset();on=raw(60,235,.5f);
        for(int t=650;t<=1250;t+=60)b=tick(f,a,7,t,t>=850&&t<1160?on:off,.50f);
        ensure(b.id==Tracker.WAIT);a.record(1,1,0,origin+1260);
        ensure(tick(f,a,7,1320,off,.5f).id==1);
        ensure(tick(f,a,7,1380,off,.563f).id<0);
        f.reset();a.reset();ensure(!a.confirms(1,1,10,origin+1320));
    }
    static void signals(){
        List<String> log=new ArrayList<>();
        Room.Match m=new Room.Match(log::add);m.strictDuel=true;m.add(s->{});m.add(s->{});
        m.command(0,"PULSE 0 1 33",854);
        m.command(1,"PULSE 1 1 33",854);
        m.command(1,"PULSE 0 1 350",1154);
        m.command(1,"PULSE 0 1 30",2900);
        ensure(log.isEmpty());
        m.command(1,"PULSE 0 1 33",854);m.command(1,"PULSE 0 1 33",865);
        ensure(log.size()==1&&log.get(0).equals("LIGHT 0 1 1 33"));
        for(int i=0;i<3;i++)m.command(i,"LREADY 0",1300);
        m.command(0,"START",1400);log.clear();
        m.command(1,"PULSE 1 1 25",5300);m.command(2,"PULSE 1 1 25",5300);
        ensure(log.size()==1&&log.get(0).equals("LIGHT 1 1 1 25"));
    }
    public static void main(String[] args){
        int n=scenarios();negative();crossing();signals();
        System.out.println(n+" verified synthetic pulses OK. Delayed, missing and duplicate confirmations, glare, bystanders, crossings and wrong sender tests OK.");
    }
}
