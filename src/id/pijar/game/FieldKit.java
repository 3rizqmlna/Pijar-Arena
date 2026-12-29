package id.pijar.game;

import java.util.*;

/** In-memory tools for the arena. No Android services, file access or raw location history. */
final class FieldKit {
    static final String VERSION="13.2";
    static final class Network {
        private int[] ms=new int[32];
        private int fast,last,count;
        private long delta;
        void add(int n){
            if(n<0||n>30000)return;
            if(count==ms.length)ms=Arrays.copyOf(ms,count*2);
            if(count>0)delta+=Math.abs(n-last);
            if(n<60)fast++;
            ms[count++]=last=n;
        }
        String report(){
            if(count==0)return "Belum ada sampel ping";
            int[] sorted=Arrays.copyOf(ms,count);Arrays.sort(sorted);
            return "P95 "+sorted[(count*95-1)/100]+" ms  •  Jitter "+
                (count<2?"—":FieldLog.decimal((double)delta/(count-1))+" ms")+
                "\nDi bawah 60 ms   "+fast+"/"+count+"  ("+FieldLog.decimal(100.*fast/count)+"%)";
        }
    }
    static final class Aim {
        int yes,no,timeout,noLock,friendNo,observations;
        long total,begin=-1,locked=-1;
        int candidate=-1;
        void clearFrame(){begin=locked=-1;candidate=-1;}
        void observe(boolean centered,int k,long t){
            if(!centered){clearFrame();return;}
            if(begin<0)begin=t;
            if(k<0){candidate=-1;locked=-1;return;}
            if(k!=candidate){
                candidate=k;locked=t;
                total+=Math.max(0,t-begin);observations++;begin=t;
            }
        }
        String report(){
            int n=yes+no;
            return "Uji bidik   "+n+" jawaban"+(n==0?"":"  •  "+FieldLog.decimal(100.*yes/n)+"% benar")+
                "\nBenar "+yes+"   •   Ditolak "+no+"   •   Ditolak kawan "+friendNo+
                "\nTanpa kunci "+noLock+"   •   Tanpa balasan "+timeout+
                "\nRerata waktu kunci   "+(observations==0?"—":total/observations+" ms ("+observations+" kunci)");
        }
    }
    static final class Effects {
        long prior;
        int samples,slow,good;
        boolean reduced;
        void frame(long now,int fps){
            long elapsed=now-prior;prior=now;
            if(elapsed<9||elapsed>240)return;
            if(elapsed>Math.max(42,1900/fps))slow++;
            if(++samples<36)return;
            if(slow>=12){reduced=true;good=0;}
            else if(slow<=3){if(++good>=4)reduced=false;}
            else good=0;
            samples=slow=0;
        }
    }
    static final class Replay {
        // Up to 10 minutes at 2 Hz, in whole metres relative to the host at the first fix.
        static final int NONE=999;
        final ArrayList<int[]> frames=new ArrayList<>();
        long next;
        int x0,y0,extent=10;
        boolean allowed;
        void clear(){frames.clear();next=0;extent=10;x0=y0=0;allowed=false;}
        void capture(Daylight d,int mask,long now,int elapsed){
            if(!allowed||elapsed<0||elapsed<next||frames.size()>=1201)return;
            Daylight.Grid g=d.grid;
            if(frames.isEmpty()){
                if(!g.fresh(0,now))return;
                x0=g.x[0];y0=g.y[0];
            }
            int[] row=new int[13];Arrays.fill(row,NONE);row[12]=elapsed;
            for(int i=0;i<6;i++)if((mask&1<<i)!=0&&g.fresh(i,now)&&now-g.stamp[i]<=1800&&g.unstable[i]<=g.stamp[i]){
                int x=(int)Math.round(Daylight.delta(g.x[i],x0)*Daylight.STEP*d.cos);
                int y=(int)Math.round(Daylight.delta(g.y[i],y0)*Daylight.STEP);
                row[2*i]=x;row[2*i+1]=y;
                extent=Math.max(extent,Math.max(Math.abs(x),Math.abs(y))+3);
            }
            frames.add(row);next=elapsed+500;
        }
    }
    /** All players stay in the room. Each player teams up with everyone equally often. */
    static final class Cup {
        final int roster;
        final int[] teams,points=new int[6],margin=new int[6],outcomes;
        int played;
        Cup(int mask){
            int size=Integer.bitCount(mask);
            if((size!=4&&size!=6)||(mask&~63)!=0)throw new IllegalArgumentException();
            roster=mask;
            // Enumerate unique partitions. Each pair plays together four times in 3v3.
            teams=new int[size==4?4:11];outcomes=new int[teams.length];
            int j=0;
            for(int b=1;b<=63;b++)if((b&mask)==b&&(b&Integer.lowestOneBit(mask))!=0&&Integer.bitCount(b)==size/2)
                {teams[j]=j%2==0?mask^b:b;j++;}
        }
        boolean done(){return played==teams.length;}
        int red(){return done()?0:teams[played];}
        int[] ranking(){
            int[] ids=new int[Integer.bitCount(roster)];int n=0;
            for(int i=0;i<6;i++)if((roster&1<<i)!=0){
                int j=n++;
                while(j>0&&(points[ids[j-1]]<points[i]||
                     points[ids[j-1]]==points[i]&&margin[ids[j-1]]<margin[i])){
                    ids[j]=ids[j-1];j--;
                }
                ids[j]=i;
            }
            return ids;
        }
        void finish(int winner,int diff){
            if(done()||winner< -1||winner>1)return;
            int red=red();
            if(winner==-1&&played==teams.length-1)return;
            outcomes[played]=winner;
            for(int i=0;i<6;i++)if((roster&1<<i)!=0){
                int side=(red>>i)&1;
                points[i]+=winner<0?1:side==winner?3:0;
                margin[i]+=side==1?diff:-diff;
            }
            if(++played==teams.length-1){
                int[] ids=ranking();
                for(int j=0;j<ids.length;j++)if(j%4==1||j%4==2)teams[played]|=1<<ids[j];
                // Six-player final pairs ranks 2, 3, 6 against 1, 4, 5.
            }
        }
        String list(int mask){
            StringBuilder s=new StringBuilder();
            for(int j=0;j<6;j++)if((mask&1<<j)!=0)s.append("P").append(j+1).append(' ');
            return s.toString().trim();
        }
        String report(){
            StringBuilder s=new StringBuilder();
            if(done()){
                int r=teams[played-1];s.append("Juara   ").append(list(outcomes[played-1]==1?r:roster^r)).append("\n\n");
            }
            s.append("KLASEMEN   •   Poin dan selisih KO\n");
            for(int i:ranking())s.append("P").append(i+1).append("    ").append(points[i]).append(" pt    ").append(margin[i]>0?"+":"").append(margin[i]).append("\n");
            s.append("\nBAGAN   •   Biru  /  Merah\n");
            for(int j=0;j<teams.length;j++){
                int r=teams[j];s.append(j==played?"› ":"").append(j==teams.length-1?"Final":""+(j+1)).append("   ");
                if(r==0)s.append("Menunggu klasemen");
                else s.append(list(roster^r)).append("  /  ").append(list(r));
                if(j<played)s.append(outcomes[j]<0?"  Seri":outcomes[j]==0?"  ✓ Biru":"  ✓ Merah");
                s.append("\n");
            }
            return s.toString();
        }
    }
    static int[] rules(String text){
        if(text==null||text.length()>95||!text.matches("PA132(/[0-9]{1,6}){15}"))return null;
        String[] t=text.split("/");
        int[] v=new int[15];for(int i=0;i<v.length;i++)v[i]=Integer.parseInt(t[i+1]);
        if(!Room.validRules(v[0],v[1],v[2])||v[3]>1||v[4]>1||v[5]>1||v[6]>31||v[7]>127||
           v[8]<1||v[8]>3||v[9]>2||v[10]>2||!(v[11]==1||v[11]==3||v[11]==5)||
           v[12]>1022||v[13]>5||v[14]>63)return null;
        return v;
    }
}
