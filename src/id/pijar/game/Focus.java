package id.pijar.game;

import java.util.Arrays;

/** Short-lived geometric tracks. Only a recent verified optical pulse can name a track.
 * All coordinates are relative to the displayed crop. No color descriptors or face data. */
final class Focus {
    static final int LIMIT=6;
    static final Vision.Box[] EMPTY=new Vision.Box[0];
    final Tracker[] tracks=new Tracker[LIMIT];
    final Vision.Box[] prior=new Vision.Box[LIMIT];
    final int[] assigned=new int[LIMIT];
    final boolean[] taken=new boolean[LIMIT];
    final Vision.Box[] result=new Vision.Box[LIMIT];
    Vision.Box[] frame=EMPTY;
    int total;
    long lastTime=-1,previousStart=-1;
    Focus(){for(int i=0;i<LIMIT;i++)tracks[i]=new Tracker();}
    void reset(){
        frame=EMPTY;total=0;lastTime=previousStart=-1;
        Arrays.fill(prior,null);Arrays.fill(result,null);
        for(Tracker t:tracks)t.clear();
    }
    static float overlap(Vision.Box a,Vision.Box b){
        float dx=Math.max(0,Math.min(a.r,b.r)-Math.max(a.l,b.l));
        float dy=Math.max(0,Math.min(a.b,b.b)-Math.max(a.t,b.t));
        return dx*dy/Math.max(.00001f,Math.min((a.r-a.l)*(a.b-a.t),(b.r-b.l)*(b.b-b.t)));
    }
    static boolean clash(Vision.Box a,Vision.Box b){
        return overlap(a,b)>.16f||a.onTarget()&&b.onTarget();
    }
    static float distance(Vision.Box a,Vision.Box b){return distance(a,b,false);}
    static float distance(Vision.Box a,Vision.Box b,boolean lateral){
        float w=a.r-a.l,h=a.b-a.t,x=b.r-b.l,y=b.b-b.t;
        float dx=Math.abs(a.l+a.r-b.l-b.r)/2/Math.min(x,w);
        float dy=Math.abs(a.t+a.b-b.t-b.b)/2/Math.min(y,h);
        if(dx>(lateral?.44f:.24f)||dy>.20f||x/w<.72f||w/x<.72f||y/h<.74f||h/y<.74f)return Float.MAX_VALUE;
        return dx+dy+.4f*(Math.abs(x-w)/Math.max(x,w)+Math.abs(y-h)/Math.max(y,h));
    }
    void pair(Vision.Box[] next){pair(next,false);}
    void pair(Vision.Box[] next,boolean lateral){
        frame=next;total=Math.min(LIMIT,next.length);
        Arrays.fill(taken,false);Arrays.fill(assigned,-1);
        for(int i=0;i<total;i++){
            Vision.Box b=next[i];int k=-1;float first=99,second=99;
            if(b.crowded)continue;
            for(int j=0;j<LIMIT;j++){
                if(prior[j]==null||prior[j].crowded)continue;
                float d=distance(prior[j],b,lateral);
                if(d<first){second=first;first=d;k=j;}else if(d<second)second=d;
            }
            if(k<0||second-first<.16f||taken[k])continue;
            // Require a unique match in the reverse direction as well.
            boolean unique=true;
            for(int q=0;q<total;q++)if(q!=i&&distance(prior[k],next[q],lateral)<first+.16f)unique=false;
            if(unique){taken[k]=true;assigned[i]=k;}
        }
        for(int j=0;j<LIMIT;j++)if(!taken[j]){prior[j]=null;tracks[j].clear();}
        for(int i=0;i<total;i++){
            if(assigned[i]<0)for(int j=0;j<LIMIT;j++)if(!taken[j]){taken[j]=true;assigned[i]=j;break;}
            prior[assigned[i]]=next[i];
        }
    }
    Vision.Box update(Vision v,Vision.Box[] next,byte[] data,int mask,int roster,int me,
                      long start,boolean light,long now,boolean glare,Signals signals){
        if(next==null||next.length==0||now<next[0].stamp||now-next[0].stamp>280){
            reset();return null;
        }
        if(lastTime>=0&&(now-lastTime>280||now<=lastTime||
                (start<0)!=(previousStart<0)||Math.abs(start-previousStart)>105))reset();
        lastTime=now;previousStart=start;
        if(frame!=next)pair(next,!light);
        int seen=0,dup=0;
        for(int i=0;i<total;i++){
            Vision.Box b=next[i];Tracker tr=tracks[assigned[i]];
            tr.glare=glare;
            Vision.Box hit=tr.track(v,b,data,mask,roster,me,start<0?-1:now-start,light,now);
            result[i]=hit;
            if(hit==null||hit.id<0)continue;
            if(!signals.confirms(hit.id,tr.matched,tr.firstSeen,now)){
                hit.id=Tracker.WAIT;continue;
            }
            int bit=1<<hit.id;
            dup|=seen&bit;seen|=bit;
        }
        if(dup!=0)for(int i=0;i<total;i++){
            Vision.Box b=result[i];
            if(b!=null&&b.id>=0&&(dup&(1<<b.id))!=0){
                b.id=Tracker.CONFLICT;tracks[assigned[i]].clear();
            }
        }
        Vision.Box best=total==0?null:result[0];
        if(best!=null)best.people=best.otherPossible?Math.max(2,total):total;
        return best;
    }
    /** Per-device confirmations of the command accepted by the rear camera, not proof of optical output. */
    static final class Signals {
        private final long[] slots=new long[6],times=new long[6];
        private final int[] phase=new int[6];
        Signals(){reset();}
        synchronized void reset(){Arrays.fill(slots,-1);Arrays.fill(times,-1);}
        synchronized void record(int who,long slot,int when,long now){
            if(who<0||who>=6||slot<0||slot<=slots[who]||when<0||when>=Tracker.ON)return;
            slots[who]=slot;phase[who]=when;times[who]=now;
        }
        synchronized boolean confirms(int who,long slot,int rise,long now){
            return who>=0&&who<6&&slot>=0&&slots[who]==slot&&times[who]>=0&&
                now>=times[who]&&now-times[who]<5300&&rise>=phase[who]-120&&rise<=phase[who]+300;
        }
    }
}
