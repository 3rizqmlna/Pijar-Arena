package id.pijar.game;
import java.util.Arrays;

/** Simultaneous play, interleaved light IDs. All samples and the short track stay on this phone. */
final class Tracker {
    boolean glare;
    static final int NONE=-1,CONFLICT=-2,WAIT=-3;
    static final int SLOT=800,ON=330;
    static int owner(int roster,long elapsed){
        int n=Integer.bitCount(roster&63);
        if(elapsed<0||n<2)return NONE;
        int j=(int)(elapsed/SLOT%n);
        for(int i=0;i<6;i++)if((roster&(1<<i))!=0&&j--==0)return i;
        return NONE;
    }
    static boolean emit(int id,int roster,long elapsed){
        return elapsed>=0&&elapsed%SLOT<ON&&owner(roster,elapsed)==id;
    }
    // Match clock from a minimum-RTT sample. Never assume wall clocks on different phones agree.
    static final class Sync {
        long start=-1,best=Long.MAX_VALUE,last,window;
        void reset(){start=-1;best=Long.MAX_VALUE;last=window=0;}
        void observe(long sent,long now,long remain,long duration){
            long rtt=now-sent;
            if(rtt<0||rtt>540||remain<=0||remain>duration+3100)return;
            if(now-window>8500){window=now;best=Long.MAX_VALUE;}
            last=now;
            if(rtt<=best){
                long sample=now-rtt/2+remain-duration;
                if(start<0||Math.abs(sample-start)>125)start=sample;
                else start=(start*2+sample)/3;
                best=rtt;
            }
        }
        boolean valid(long t){return start>=0&&last>0&&t-last<4100;}
    }
    long matched=-1,riseAt=-1,litAt=-1;
    int firstSeen,latestRise;
    long lastPerson=-1;
    long seen,lastLow=-10000,signalSlot=-1,acquired=-10000;
    int identity=NONE,pending=NONE,hits,stable;
    private static final java.util.concurrent.atomic.AtomicLong ids=new java.util.concurrent.atomic.AtomicLong();
    private long trackId;
    private final int[] colours=new int[5];
    private int consensus=-1;
    // Never let repeats of an inference constitute new observations.
    private void observe(int hue){
        if(stable==0){trackId=ids.incrementAndGet();java.util.Arrays.fill(colours,-1);}
        colours[stable%5]=hue;consensus=-1;
        if(hue<0)return;
        int matches=0;
        for(int c:colours)if(c>=0&&(Math.abs(c-hue)<=1||Math.abs(c-hue)==11))matches++;
        if(matches>=3)consensus=hue;
    }
    float centerX,centerY,spanW,spanH,spotX,spotY,sx,sy;
    void clear(){
        matched=riseAt=litAt=-1;firstSeen=latestRise=0;seen=0;lastPerson=-1;identity=pending=NONE;signalSlot=-1;hits=stable=0;lastLow=acquired=-10000;
    }
    // Work in the native luma buffer. A small, clipped highlight must contrast with its neighbourhood.
    private final byte[] grid=new byte[256*256],visited=new byte[256*256];
    private final int[] queue=new int[256*256];
    int spots(Vision v,Vision.Box b,byte[] raw){
        int rw=v.rot%180==0?v.width:v.height,rh=v.rot%180==0?v.height:v.width;
        float bh=b.b-b.t,bw=b.r-b.l;
        int x0=(int)Math.max(0,rw*(.5+(b.l-.5+.055*bw)/v.zoom));
        int y0=(int)Math.max(0,rh*(.5+(b.t-.5+.06*bh)/v.zoom));
        int x1=(int)Math.min(rw,rw*(.5+(b.r-.5-.055*bw)/v.zoom));
        int y1=(int)Math.min(rh,rh*(.5+(b.t-.5+(b.b>.97?.90:.68)*bh)/v.zoom));
        int step=Math.max(1,(Math.max(x1-x0,y1-y0)+254)/255);
        int w=(x1-x0)/step,h=(y1-y0)/step;
        if(w<12||h<12)return -1;
        Arrays.fill(visited,0,w*h,(byte)0);
        // Many NV21 cameras clip white at 235, including in daylight.
        int threshold=glare?221:211;
        int bright=0;
        for(int j=0;j<h;j++)for(int i=0;i<w;i++){
            int x=x0+i*step,y=y0+j*step,z;
            switch(v.rot){
                case 90:z=(v.height-1-x)*v.width+y;break;
                case 180:z=(v.height-1-y)*v.width+v.width-1-x;break;
                case 270:z=x*v.width+v.width-1-y;break;
                default:z=y*v.width+x;
            }
            grid[j*w+i]=raw[z];if((raw[z]&255)>=threshold)bright++;
        }
        if(bright<4)return 0;
        if(bright>w*h/6)return -1;
        int count=0;
        for(int start=0;start<w*h;start++){
            if(visited[start]!=0||(grid[start]&255)<threshold)continue;
            int head=0,end=1;queue[0]=start;visited[start]=1;
            int xl=w,xr=0,yt=h,yb=0,sum=0,peak=0;
            while(head<end){
                int z=queue[head++],x=z%w,y=z/w,q=grid[z]&255;
                sum+=q;peak=Math.max(peak,q);
                xl=Math.min(xl,x);xr=Math.max(xr,x);yt=Math.min(yt,y);yb=Math.max(yb,y);
                for(int d=0;d<4;d++){
                    if((d==0&&x==0)||(d==1&&x==w-1))continue;
                    int u=z+(d==0?-1:d==1?1:d==2?-w:w);
                    if(u>=0&&u<w*h&&visited[u]==0&&(grid[u]&255)>=threshold){visited[u]=1;queue[end++]=u;}
                }
            }
            int width=xr-xl+1,height=yb-yt+1;
            if(peak<(glare?230:222)||end<4||end>w*h/12||width<2||height<2||width>3*height||height>3*width||end*3<width*height)continue;
            // Sky at the edge of a body crop can look like a second white LED.
            // Skip wide clipped regions. Keep small edge spots and ambiguous pairs conservative.
            if((xl==0||xr==w-1||yt==0||yb==h-1)&&(width*6>=w||height*6>=h))continue;
            int cx=(xl+xr)/2,cy=(yt+yb)/2,r=Math.max(5,Math.max(width,height)+3);
            int ring=0,n=0;
            for(int i=-r;i<=r;i+=Math.max(1,r/3))for(int side=0;side<4;side++){
                int a=cx+(side<2?i:side==2?-r:r),d=cy+(side>=2?i:side==0?-r:r);
                if(a>=0&&d>=0&&a<w&&d<h){ring+=grid[d*w+a]&255;n++;}
            }
            if(n<8||sum/end-ring/n<(glare?44:49))continue;
            sx=cx/(float)w;sy=cy/(float)h;
            if(++count>1)return count;
        }
        return count;
    }
    Vision.Box identify(Vision v,Vision.Box b,byte[] raw,int mask,int roster,int me,long elapsed,boolean light){
        return sample(v,b,raw,mask,roster,me,elapsed,light,b==null?0:b.stamp);
    }
    // Optical samples can be faster than body detection. Never extend the freshness of the original box.
    Vision.Box sample(Vision v,Vision.Box b,byte[] raw,int mask,int roster,int me,long elapsed,boolean light,long now){
        if(b==null||!b.onTarget()){clear();return b;}
        return track(v,b,raw,mask,roster,me,elapsed,light,now);
    }
    Vision.Box track(Vision v,Vision.Box b,byte[] raw,int mask,int roster,int me,long elapsed,boolean light,long now){
        if(b==null||b.crowded){clear();return b;}
        if(now-b.stamp>315||now<b.stamp){clear();return null;}
        boolean refined=b.refined,other=b.otherPossible;int hue=b.shirt;
        b=new Vision.Box(b.l,b.t,b.r,b.b,b.confidence,b.stamp);b.refined=refined;b.otherPossible=other;b.shirt=hue;
        float x=(b.l+b.r)/2,y=(b.t+b.b)/2,w=b.r-b.l,h=b.b-b.t;
        if(seen==0||now<=seen||now-seen>315||Math.abs(x-centerX)>Math.min(spanW,w)*(light?.24f:.44f)||
           Math.abs(y-centerY)>Math.min(spanH,h)*.20f||w>spanW*1.42||w<spanW*.70||h>spanH*1.39||h<spanH*.72)clear();
        centerX=x;centerY=y;spanW=w;spanH=h;seen=now;
        if(lastPerson!=b.stamp){lastPerson=b.stamp;observe(hue);stable++;}
        b.track=trackId;b.consensus=consensus;
        if(!light){b.steady=stable>=3&&b.confidence>=.52f;return b;}
        b.steady=stable>=2;
        if(elapsed<0){identity=pending=NONE;lastLow=-10000;hits=0;return b;}
        int n=spots(v,b,raw);
        long slot=elapsed/SLOT,phase=elapsed%SLOT;
        int who=owner(roster,elapsed);
        if(identity>=0&&(now-acquired>Integer.bitCount(roster)*SLOT+80||(mask&(1<<identity))==0))identity=NONE;
        if(n==0){
            lastLow=now;
            if(pending>=0&&hits>=2&&slot==signalSlot&&phase>=ON-65&&phase<=ON+315&&
               litAt-riseAt>=100&&now-riseAt>=175&&now-riseAt<=540&&now-litAt<=180&&b.steady){
                identity=pending;acquired=now;matched=signalSlot;firstSeen=latestRise;
            }
            pending=NONE;hits=0;
        }else if(n!=1||sx<.085||sx>.915||who<0||who==me||(mask&(1<<who))==0||phase>ON+170){
            pending=identity=NONE;lastLow=-10000;hits=0;b.id=CONFLICT;return b;
        }else{
            if(identity>=0&&identity!=who)identity=NONE;
            if(pending==who&&signalSlot==slot&&Math.abs(spotX-sx)<.14&&Math.abs(spotY-sy)<.14&&now-litAt<=175){
                hits++;litAt=now;
            }else{
                pending=NONE;hits=0;
                if(now-lastLow<230&&phase<=280&&lastLow<=now-phase+200){
                    pending=who;signalSlot=slot;riseAt=litAt=now;latestRise=(int)phase;hits=1;spotX=sx;spotY=sy;
                }
            }
        }
        b.id=identity>=0?identity:pending>=0?WAIT:NONE;
        return b;
    }
}
