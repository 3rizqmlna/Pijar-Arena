package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
import java.util.Arrays;

public final class TrackerTest {
    static Vision.Box body(long t){return new Vision.Box(.24f,.08f,.76f,.94f,.91f,t+10000);}
    static byte[] sample(Vision v,int points){
        byte[] y=new byte[v.width*v.height];Arrays.fill(y,(byte)86);
        for(int i=0;i<points;i++){
            int size=Math.max(2,7/v.zoom);
            for(int j=-size;j<=size;j++)for(int x=-size;x<=size;x++){
                if(x*x+j*j<=size*size)y[(v.height/2+j)*v.width+v.width/2+x+(i==0?0:38/v.zoom)]=(byte)236;
            }
        }
        return y;
    }
    public static void main(String[] args){
        int count=0;
        for(int rot:new int[]{0,90,180,270})for(int zoom:new int[]{1,2,4}){
            Vision v=new Vision(640,480,rot,zoom);
            byte[] off=sample(v,0),on=sample(v,1),multi=sample(v,2);
            for(int player=0;player<6;player++)for(int offset:new int[]{0,30,80,100}){
                int me=(player+1)%6;long slot=(player+6)*Tracker.SLOT;
                Tracker scan=new Tracker();
                for(int i=-2;i<=5;i++){
                    long t=slot+offset+i*85;
                    Vision.Box b=scan.identify(v,body(t),i>=0&&i<4?on:off,63,63,me,t,true);
                    if(i==5&&b.id!=player)throw new AssertionError("zoom "+zoom+" rot "+rot+" delay "+offset+" id "+player+" result "+b.id);
                }
                count++;
                Vision.Box b=body(slot+640);b.crowded=true;ensure(scan.identify(v,b,on,63,63,me,slot+640,true).id<0);
                for(int j=0;j<20;j++){
                    long t=slot+700+j*82;
                    ensure(scan.identify(v,body(t),on,63,63,me,t,true).id<0);
                    ensure(scan.identify(v,body(t+20),multi,63,63,me,t+20,true).id<0);
                }
            }
        }
        Tracker quick=new Tracker();
        Vision v=new Vision(640,480,0);Vision.Box one=body(700);
        byte[] off=sample(v,0),on=sample(v,1);
        ensure(!quick.sample(v,one,off,7,7,0,750,true,10750).steady);
        ensure(!quick.sample(v,one,on,7,7,0,820,true,10820).steady);
        ensure(quick.sample(v,body(850),on,7,7,0,920,true,10920).steady);
        ensure(quick.sample(v,body(850),on,7,7,0,1000,true,11000).id<0);
        ensure(quick.sample(v,body(1030),off,7,7,0,1140,true,11140).id==1);
        ensure(quick.sample(v,body(1030),off,7,7,0,1400,true,11400)==null);
        ensure(Tracker.owner(37,800)==2&&Tracker.owner(37,1600)==5&&Tracker.owner(37,2400)==0);
        ensure(!Tracker.emit(1,63,0)&&Tracker.emit(1,63,900)&&!Tracker.emit(1,63,1200));
        byte[] sun=sample(v,0),multi=sample(v,2);
        int left=(int)(640*(.24+.055*.52)),top=(int)(480*(.08+.06*.86));
        for(int j=0;j<24;j++)for(int i=0;i<64;i++){
            int k=(top+j)*640+left+i;
            sun[k]=on[k]=multi[k]=(byte)248;
        }
        ensure(quick.spots(v,one,sun)==0&&quick.spots(v,one,on)==1&&quick.spots(v,one,multi)==2);
        System.out.println("Clipped sky with zero, one or two foreground lights OK");
        Tracker.Sync t=new Tracker.Sync();t.observe(1500,1580,60460,60000);ensure(t.start==2000&&t.valid(1590));
        t.observe(1900,2700,59200,60000);ensure(t.start==2000&&!t.valid(6000));
        System.out.println(count+" synthetic optical IDs, brightness, rotation, zoom, multiple reflections and timing OK");
    }
}
