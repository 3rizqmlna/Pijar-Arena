package id.pijar.game;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import static id.pijar.game.Room.*;

/** Outdoor rules use the host clock and fresh grid reports. Never accept a score from a client. */
final class FieldGame {
    final Match m;
    final Map state=new Map();
    final long[] revenge=new long[6],window=new long[6],scan=new long[6],fake=new long[6],strike=new long[6],
        emp=new long[6],baseUntil=new long[6],dwell=new long[6],away=new long[6];
    final int[] at=new int[6],sx=new int[6],sy=new int[6],fx=new int[6],fy=new int[6];
    long next,send,point,drop,lock;
    int loot=-1,hillPeriod;
    final long[] planted=new long[6],marked=new long[6];
    final int[] mineX=new int[6],mineY=new int[6],inside=new int[6];
    boolean plant(int i,long t){
        if(!fresh(i,t)||range(i,0,0)>state.safe||planted[i]>0&&t-planted[i]<30000)return false;
        planted[i]=t;inside[i]=0;mineX[i]=sx[i];mineY[i]=sy[i];
        m.players[i].onEvent("PLANTED");return true;
    }
    void mark(int i,long t){
        if(!split(m.mode)||!fresh(i,t)||marked[i]>0&&t-marked[i]<8000||range(i,0,0)>state.safe)return;
        marked[i]=t;
        for(int j=0;j<6;j++)if(m.players[j]!=null&&m.sideOf(j)==m.sideOf(i))
            m.players[j].onEvent("MARK "+i+" "+sx[i]+" "+sy[i]);
    }
    void mines(int available,long t){
        for(int a=0;a<6;a++){
            if(planted[a]<=0)continue;
            if(t-planted[a]>30000||m.players[a]==null){planted[a]=0;continue;}
            if(t-planted[a]<2200)continue;
            int present=0;
            for(int j=0;j<6;j++)if(j!=a&&(available&1<<j)!=0&&m.hostile(a,j)&&
                   m.guard[j]<=t&&m.clear[j]<=t&&m.shield[j]<=t&&range(j,mineX[a],mineY[a])<=4.5){
                present|=1<<j;
                if((inside[a]&1<<j)!=0&&m.fieldGrid.stamp[j]>planted[a]+2200){
                    planted[a]=0;m.damage(a,j,26,t);break;
                }
            }
            inside[a]=present;
        }
    }
    static final class Map {
        // Positions are in metres relative to admin's starting point. +Y = north.
        int x,y,r,safe,scale=1000,carrier=-1,armed,loot=-1,bonus=-1,out,base,danger,cast,ghost,hunter,boost;
        int[] zone={-1,-1,-1},tx=new int[6],ty=new int[6],hx=new int[6],hy=new int[6];
        long stamp;
        int px(int j){return j==0?-r*55/100:j==1?r*55/100:j<4?0:(int)Math.round(r*.54*Math.cos((j-4)*Math.PI/3+.4));}
        int py(int j){return j==3?r*55/100:j<4?0:(int)Math.round(r*.54*Math.sin((j-4)*Math.PI/3+.4));}
        int east(int cell){return (int)Math.round(Daylight.STEP*scale*.001*Daylight.delta(cell,x));}
        int north(int cell){return (int)Math.round(Daylight.STEP*Daylight.delta(cell,y));}
        void reset(){stamp=0;r=0;}
        String packet(){
            StringBuilder b=new StringBuilder("MAP");
            for(int v:new int[]{x,y,r,safe,scale,carrier,armed,loot,bonus,out,base,danger,cast,ghost,hunter,boost,zone[0],zone[1],zone[2]})b.append(' ').append(v);
            for(int i=0;i<6;i++)b.append(' ').append(tx[i]).append(' ').append(ty[i]).append(' ').append(hx[i]).append(' ').append(hy[i]);
            return b.toString();
        }
        void read(String[] a,long t){
            if(a.length!=44)return;
            int[] v=new int[43];for(int i=0;i<v.length;i++)v[i]=Integer.parseInt(a[1+i]);
            x=v[0];y=v[1];r=v[2];safe=v[3];scale=v[4];carrier=v[5];armed=v[6];loot=v[7];bonus=v[8];out=v[9];base=v[10];
            danger=v[11];cast=v[12];ghost=v[13];hunter=v[14];boost=v[15];
            for(int i=0;i<3;i++)zone[i]=v[16+i];
            for(int i=0;i<6;i++){int k=19+i*4;tx[i]=v[k];ty[i]=v[k+1];hx[i]=v[k+2];hy[i]=v[k+3];}
            stamp=t;
        }
    }
    FieldGame(Match match){
        m=match;state.x=m.fieldGrid.x[0];state.y=m.fieldGrid.y[0];state.scale=m.gridWidth;
        state.safe=state.r=radius(m.spot);
        if(m.mode==SPY)m.roles=m.pick(m.roster);
        if(m.mode==SCAVENGE||m.mode==SUPPLY||m.mode==MOVING)state.loot=random(-1,-1);
        next=m.start;point=next+1000;drop=next+18000;
        Arrays.fill(at,-1);
    }
    int random(int except,int other){
        int n;do{n=4+ThreadLocalRandom.current().nextInt(6);}while(n==except||n==other);return n;
    }
    double range(int i,int x,int y){return Math.hypot(sx[i]-x,sy[i]-y);}
    boolean fresh(int i,long t){
        Daylight.Grid g=m.fieldGrid;
        if(i<0||i>=6||m.players[i]==null||!g.fresh(i,t)||t-g.stamp[i]>2200||g.unstable[i]>g.stamp[i]||g.err[i]>65)return false;
        sx[i]=state.east(g.x[i]);sy[i]=state.north(g.y[i]);return true;
    }
    int base(int i){return m.mode==SPY?3:m.mode==SCAVENGE?2:m.sideOf(i);}
    boolean near(int i,int j){return j>=0&&range(i,state.px(j),state.py(j))<=5.4;}
    boolean stay(int i,int j,long t){
        if(!near(i,j)){at[i]=-1;return false;}
        if(at[i]!=j){at[i]=j;dwell[i]=t;return false;}
        return t-dwell[i]>=1100&&m.fieldGrid.stamp[i]>dwell[i];
    }
    boolean cast(int i,int k,int d,long t){
        if(!fresh(i,t))return false;
        switch(k){
        case 27:
            if(!fresh(d,t)||!m.valid(i,d)||m.shield[d]>t||m.concealed(d,t)||m.smoke[i]>t||m.blind[i]>t||m.jam[i]>t||m.start+m.duration-t<=8000)return false;
            state.tx[i]=sx[d];state.ty[i]=sy[d];strike[i]=t+8000;break;
        case 28:emp[i]=t+5000;break;
        case 29:fake[i]=t+7000;state.hx[i]=sx[i];state.hy[i]=sy[i];break;
        case 30:scan[i]=t+5000;break;
        case 31:
            if(!split(m.mode)||window[i]<=t)return false;
            revenge[i]=t+6000;window[i]=0;break;
        default:return false;
        }
        send=0;return true;
    }
    void down(int i,long t){
        if(state.carrier==i)state.carrier=-1;
        state.armed&=~(1<<i);at[i]=-1;revenge[i]=scan[i]=emp[i]=0;
        baseUntil[i]=t+m.respawn+16000;
        if(split(m.mode))for(int a=0;a<6;a++)if(i!=a&&m.players[a]!=null&&!m.hostile(i,a)){
            window[a]=t+10000;
            if(m.ability[a]==31&&m.skills)m.players[a].onEvent("AVENGE");
        }
    }
    void resume(long gap){
        for(long[] a:new long[][]{revenge,window,scan,fake,strike,emp,baseUntil,dwell,away,marked,planted})for(int i=0;i<6;i++)if(a[i]!=0)a[i]+=gap;
        next+=gap;point+=gap;drop+=gap;lock+=gap;
    }
    void score(int i,int s){
        m.goals[i]++;m.contribution[i]+=40;m.scores[i]+=40;if(m.mode!=SCAVENGE)m.homeScore[s]++;
        m.broadcast("SCORED "+i);at[i]=-1;
    }
    void map(long t){
        if(t<send)return;send=t+420;
        state.hunter=state.ghost=state.boost=state.cast=0;
        for(int i=0;i<6;i++)if(m.players[i]!=null){
            if(scan[i]>t||m.job(i,6)&&t>=m.start&&(t-m.start)%20000<2000)state.hunter|=1<<i;
            if(fake[i]>t)state.ghost|=1<<i;
            if(revenge[i]>t)state.boost|=1<<i;
            if(strike[i]>t)state.cast|=1<<i;
        }
        m.broadcast(state.packet());
    }
    void tick(long t){
        if(t<next||t>=m.start+m.duration)return;next=t+150;
        int mode=m.mode,ok=0;
        state.out=state.base=state.danger=0;
        state.safe=state.r-(int)(state.r*.24*Math.max(0,(t-m.start)*2.0/m.duration-1));
        if(t>=drop){state.bonus=random(state.loot,state.bonus);drop=t+24000;}
        for(int i=0;i<6;i++){
            if(m.players[i]==null||!m.active(i))continue;
            boolean good=fresh(i,t);
            if(baseUntil[i]>t){
                if(good&&near(i,base(i)))baseUntil[i]=0;
                else{state.base|=1<<i;m.shield[i]=Math.max(m.shield[i],t+450);}
            }
            if(!good||m.shield[i]>t){at[i]=-1;continue;}
            if(range(i,0,0)>state.safe){
                state.out|=1<<i;at[i]=-1;
                if(away[i]==0)away[i]=t;
                if(t-away[i]>=4000){m.hp[i]=Math.max(1,m.hp[i]-6);away[i]=t-2000;}
                continue;
            }
            away[i]=0;ok|=1<<i;
            if(near(i,state.bonus)){m.gift(i);state.bonus=-1;m.players[i].onEvent("CRATE");}
        }
        for(int a=0;a<6;a++)if(m.players[a]!=null){
            for(int j=0;j<6;j++)if((ok&1<<j)!=0&&m.hostile(a,j)&&m.guard[j]<=t&&m.clear[j]<=t){
                if(emp[a]>t&&(ok&1<<a)!=0&&range(j,sx[a],sy[a])<10)m.mute[j]=Math.max(m.mute[j],Math.min(emp[a],t+450));
                if(strike[a]>0&&range(j,state.tx[a],state.ty[a])<=8){
                    if(t<strike[a])state.danger|=1<<j;
                    else if(m.shield[j]<=t)m.damage(a,j,38,t);
                }
            }
            if(strike[a]<=t)strike[a]=0;
        }
        for(int i=0;i<6;i++)if(m.shield[i]>t||!m.active(i))ok&=~(1<<i);
        mines(ok,t);
        for(int i=0;i<6;i++)if(m.shield[i]>t||!m.active(i))ok&=~(1<<i);
        if(state.carrier>=0&&m.players[state.carrier]==null)state.carrier=-1;
        if(mode==MOVING){
            int period=(int)((t-m.start)/20000);
            if(period!=hillPeriod){hillPeriod=period;state.loot=random(state.loot,state.bonus);point=t+1000;}
            if(t<point)return;
            int sides=0,occupy=0;
            for(int i=0;i<6;i++)if((ok&1<<i)!=0&&near(i,state.loot)){
                sides|=1<<m.sideOf(i);occupy|=1<<i;
            }
            if(sides==1||sides==2){
                m.homeScore[sides-1]++;
                for(int i=0;i<6;i++)if((occupy&1<<i)!=0){m.goals[i]++;m.contribution[i]++;}
            }
            point=t+1000;return;
        }
        if(mode==DOM){
            for(int z=0;z<3;z++){
                int sides=0,occupy=0;
                for(int i=0;i<6;i++)if((ok&1<<i)!=0&&near(i,z)){sides|=1<<m.sideOf(i);occupy|=1<<i;}
                state.zone[z]=sides==1?0:sides==2?1:-1;
                if(t>=point&&state.zone[z]>=0){
                    m.homeScore[state.zone[z]]++;
                    for(int i=0;i<6;i++)if((occupy&1<<i)!=0){m.goals[i]++;m.contribution[i]++;}
                }
            }
            if(t>=point)point=t+1000;
            return;
        }
        for(int i=0;i<6;i++)if((ok&1<<i)!=0){
            int s=m.sideOf(i),bit=1<<i;
            boolean carrying=(state.armed&bit)!=0;
            if(mode==SUPPLY&&stay(i,carrying?s:state.loot,t)){
                state.armed^=bit;at[i]=-1;
                if(carrying)score(i,s);else state.loot=random(state.loot,state.bonus);
            }else if(mode==FLAG&&stay(i,carrying?s:1-s,t)){
                state.armed^=bit;if(carrying)score(i,s);
            }else if(mode==ESCORT&&(m.vips&bit)!=0){
                if(!carrying&&stay(i,s,t))state.armed|=bit;
                else if(carrying&&stay(i,1-s,t)){
                    for(int j=0;j<6;j++)if(j!=i&&(ok&1<<j)!=0&&!m.hostile(i,j)&&range(i,sx[j],sy[j])<=8){
                        score(i,s);m.contribution[j]+=30;state.armed&=~bit;break;
                    }
                }
            }else if(mode==EXTRACT&&t>=lock){
                if(state.carrier<0&&stay(i,2,t))state.carrier=i;
                else if(state.carrier==i&&stay(i,s,t)){score(i,s);state.carrier=-1;lock=t+3500;}
            }else if(mode==SCAVENGE&&stay(i,state.loot,t)){
                score(i,s);state.loot=random(state.loot,state.bonus);
            }else if(mode==SPY&&m.roles==bit&&stay(i,carrying?3:2,t)){
                if(carrying)score(i,1);else state.armed|=bit;
            }
        }
    }
    boolean finished(long t){
        int mode=m.mode;
        if(mode==SPY){
            if(m.homeScore[1]>0||(m.mask()&~m.roles)==0){m.winner=1;return true;}
            if(t>=m.start+m.duration||(m.mask()&m.roles)==0){m.winner=0;return true;}
            return false;
        }
        if(t<m.start+m.duration)return false;
        int best=-1;m.winner=-1;
        for(int i=0;i<(mode==SCAVENGE?6:2);i++){
            if(mode==SCAVENGE&&m.players[i]==null)continue;
            int score=mode==SCAVENGE?m.goals[i]:m.homeScore[i];
            if(score>best){m.winner=i;best=score;}else if(score==best)m.winner=-1;
        }
        return true;
    }
}
