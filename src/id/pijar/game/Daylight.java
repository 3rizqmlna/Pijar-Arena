package id.pijar.game;
import java.util.Arrays;

/** A small repeating grid for a single field. No absolute GPS coordinates in packets.
 * The same 1000 cells repeat every 0.01 degree. Players must be on the same field.
 * All times in this class are in the host's monotonic clock, except the local heading buffer. */
final class Daylight {
    static final int EDGE=1000,MAXAGE=3400,MAXERR=85;
    static final double STEP=1.113195;
    static int cell(double v){return (int)Math.floorMod(Math.round(v*100000),1000L);}
    static int delta(int v,int u){return Math.floorMod(v-u+EDGE/2,EDGE)-EDGE/2;}
    static double wrap(double a){return a-360*Math.floor((a+180)/360);}
    static int phase(long t){return (int)Math.floorMod(t,100000L);}
    static long expand(int n,long now){return now+Math.floorMod(n-phase(now)+50000,100000)-50000;}
    static boolean sane(int x,int y,int err,long stamp,long now){
        return x>=0&&x<EDGE&&y>=0&&y<EDGE&&err>=1&&err<=MAXERR&&stamp>=0&&stamp<=now+220&&now-stamp<=MAXAGE;
    }
    static class Grid{
        final int[] x=new int[6],y=new int[6],err=new int[6];
        final long[] stamp=new long[6],unstable=new long[6];
        final double[] vx=new double[6],vy=new double[6],dx=new double[6],dy=new double[6];
        // Interpolate the latest pair of fixes to the timestamp of the image.
        final int[] oldX=new int[6],oldY=new int[6];
        final long[] previous=new long[6];
        double motion(int k,long at,boolean east){
            long dt=stamp[k]-previous[k];
            if(at<stamp[k]&&previous[k]>=0&&dt>=250&&dt<=2300&&at>=previous[k]&&unstable[k]<=stamp[k]){
                int shift=east?delta(x[k],oldX[k]):delta(y[k],oldY[k]);
                return shift*(at-stamp[k])/(double)dt;
            }
            return lead(k,at)*(east?vx[k]:vy[k]);
        }
        double lead(int k,long at){return Math.min(.80,Math.max(0,(at-stamp[k])*.001));}
        Grid(){clear();}
        void clear(){for(int k=0;k<6;k++)forget(k);Arrays.fill(stamp,-1);Arrays.fill(x,0);Arrays.fill(y,0);Arrays.fill(err,0);}
        void forget(int k){previous[k]=-1;oldX[k]=oldY[k]=0;unstable[k]=0;vx[k]=vy[k]=dx[k]=dy[k]=0;stamp[k]=-1;x[k]=y[k]=err[k]=0;}
        boolean put(int k,int u,int v,int radius,long at,long now){
            if(k<0||k>=6||stamp[k]>=at||!sane(u,v,radius,at,now))return false;
            double dt=(at-stamp[k])*.001,ax=delta(u,x[k]),ay=delta(v,y[k]);
            double length=Math.hypot(ax,ay),speed=length/dt;
            // Demand two coherent steps. Never project isolated jitter or an old track.
            if(stamp[k]>=0&&dt<2.6&&length*STEP>8*dt+1.5+.10*(err[k]+radius))unstable[k]=at+1450;
            boolean ok=stamp[k]>=0&&dt>=.32&&dt<=2.25&&speed<=6&&speed>=.65&&at>=unstable[k];
            boolean follows=ok&&(ax*dx[k]+ay*dy[k])>.72*length*Math.hypot(dx[k],dy[k]);
            vx[k]=follows?.55*ax/dt+.35*dx[k]:0;vy[k]=follows?.55*ay/dt+.35*dy[k]:0;
            dx[k]=ok?ax/dt:0;dy[k]=ok?ay/dt:0;
            previous[k]=stamp[k];oldX[k]=x[k];oldY[k]=y[k];
            x[k]=u;y[k]=v;err[k]=radius;stamp[k]=at;return true;
        }
        boolean fresh(int k,long t){return k>=0&&k<6&&stamp[k]>=0&&stamp[k]<=t+220&&t-stamp[k]<=MAXAGE;}
        int missing(int mask,long t){
            for(int i=0;i<6;i++)if((mask&1<<i)!=0&&!fresh(i,t))return i;
            return -1;
        }
    }
    // ENU world, rear camera along -Z. Sensor and HUD callbacks run on the UI thread.
    final Ground ground=new Ground();
    static final class Ground {
        static final double HEIGHT=1.45, NEAR=.20;
        final float[] rotation=new float[9];
        long stamp=-1;
        double declination,fx,rx,ry,rz,ux,uy,uz,ax,ay,az;
        void sample(float[] m,double dec,double error,long t){
            if(t<stamp)return;
            if(!(error>=0&&error<=22)||!Double.isFinite(dec)){stamp=-1;return;}
            for(int i=0;i<9;i++)if(!Float.isFinite(m[i])){stamp=-1;return;}
            System.arraycopy(m,0,rotation,0,9);declination=dec;stamp=t;
        }
        boolean prepare(long now,int screen,double bias,double vfov,double ratio,double width,double height,int zoom){
            if(stamp<0||now-stamp>250||stamp>now+100||screen<0||screen%90!=0
                ||!(vfov>=16&&vfov<=110&&ratio>0&&width>0&&height>0&&zoom>0))return false;
            fx=Math.max(height,width/ratio)*zoom/(2*Math.tan(Math.toRadians(vfov*.5)));
            double yaw=Math.toRadians(declination+bias),co=Math.cos(yaw),si=Math.sin(yaw);
            double a=Math.toRadians(screen),cs=Math.cos(a),sn=Math.sin(a);
            float[] m=rotation;
            double xe=m[0]*co+m[3]*si,xn=m[3]*co-m[0]*si;
            double ye=m[1]*co+m[4]*si,yn=m[4]*co-m[1]*si;
            rx=xe*cs+ye*sn;ry=xn*cs+yn*sn;rz=m[6]*cs+m[7]*sn;
            ux=ye*cs-xe*sn;uy=yn*cs-xn*sn;uz=m[7]*cs-m[6]*sn;
            ax=-m[2]*co-m[5]*si;ay=m[2]*si-m[5]*co;az=-m[8];
            return true;
        }
        // Clip a ground segment in camera space before the perspective divide.
        boolean segment(double e,double n,double E,double N,float[] xy){
            double z=e*ax+n*ay-HEIGHT*az,Z=E*ax+N*ay-HEIGHT*az;
            if(z<NEAR&&Z<NEAR)return false;
            if(z<NEAR){
                double f=(NEAR-z)/(Z-z);e+=(E-e)*f;n+=(N-n)*f;z=NEAR;
            }else if(Z<NEAR){
                double f=(NEAR-Z)/(z-Z);E+=(e-E)*f;N+=(n-N)*f;Z=NEAR;
            }
            xy[0]=(float)(fx*(e*rx+n*ry-HEIGHT*rz)/z);
            xy[1]=(float)(fx*(HEIGHT*uz-e*ux-n*uy)/z);
            xy[2]=(float)(fx*(E*rx+N*ry-HEIGHT*rz)/Z);
            xy[3]=(float)(fx*(HEIGHT*uz-E*ux-N*uy)/Z);
            return true;
        }
    }
    final Grid grid=new Grid();
    int u,v,err;
    double cos=1,aspect=1;
    long fix=-1,lastTx=-1;
    boolean enabled;
    // Local, per-room, confirmed samples. Colour can veto but never nominate a target.
    static class Shirts {
        final int[] hue={-1,-1,-1,-1,-1,-1};
        void clear(){java.util.Arrays.fill(hue,-1);}
        int check(int id,int mask,int sample){
            if(id<0||id>=6||sample<0||hue[id]<0)return 0;
            int own=distance(sample,hue[id]);
            boolean agrees=own<=1;int matches=0;
            for(int i=0;i<6;i++)if(i!=id&&(mask&(1<<i))!=0&&hue[i]>=0&&distance(sample,hue[i])<=1)matches++;
            if(agrees&&matches==0)return 1;
            if(own>=3&&matches==1)return -1;
            return 0;
        }
        int distance(int a,int b){int d=Math.abs(a-b);return Math.min(d,12-d);}
    }
    final Shirts shirts=new Shirts();
    String hint="Aktifkan GPS";
    long headingAt=-1;
    final double[] az=new double[40],accuracy=new double[40];
    final long[] when=new long[40];
    int n,quality,samplesCal,anchor=-1,calRound;
    long calStamp,calFix=-1;double bias,calSum,calMin,calMax;boolean calibrated;
    double frameError;
    double frameHeading(long stamp,long t){
        double x=0,y=0,err=0,weight=0;int count=0;
        long closest=Long.MAX_VALUE,oldest=Long.MAX_VALUE,newest=-1;
        for(int i=0;i<Math.min(n,when.length);i++){
            long distance=Math.abs(when[i]-stamp);
            if(distance>115||when[i]>t+80)continue;
            double w=1.0/(1.0+distance*distance/1600.0);
            x+=Math.sin(Math.toRadians(az[i]))*w;y+=Math.cos(Math.toRadians(az[i]))*w;
            err+=w*accuracy[i];weight+=w;count++;
            closest=Math.min(closest,distance);oldest=Math.min(oldest,when[i]);newest=Math.max(newest,when[i]);
        }
        if(count<2||oldest==newest||closest>75||Math.hypot(x,y)<.997*weight)return Double.NaN;
        double angle=Math.toDegrees(Math.atan2(x,y));
        if(Math.abs(wrap(az[(n-1)%when.length]-angle))>5.5)return Double.NaN;
        frameError=err/weight;
        return angle;
    }
    double offsetOf(Vision.Box b,float fov,int zoom){
        return fov>=20&&fov<=110?Math.toDegrees(Math.atan((b.l+b.r-1)*aspect*Math.tan(Math.toRadians(fov*.5))/Math.max(1,zoom))):0;
    }
    void startCal(int serial,int target){
        if(serial==calRound)return;
        calRound=serial;anchor=target;calibrated=false;bias=calSum=0;samplesCal=0;calMin=90;calMax=-90;calFix=-1;
    }
    // During calibration each guest aims at the host, the host aims at one designated peer.
    // Match only an isolated, centred body and bound any correction by 8 degrees.
    void sample(int me,int mask,Vision.Box b,long t,long offset){sample(me,mask,b,t,offset,0,1);}
    void sample(int me,int mask,Vision.Box b,long t,long offset,float fov,int zoom){
        int k=anchor;long now=t+offset;
        if(calibrated||k<0||k==me||n<3||grid.missing(mask,now)>=0||!device(t).isEmpty()||
           grid.stamp[k]==calFix||t-calStamp<320||b==null||!b.steady||!b.onTarget()||b.crowded||
           b.confidence<.65||b.stamp>t||t-b.stamp>215||Math.abs(b.l+b.r-1)>.30*(b.r-b.l))return;
        double east=STEP*cos*delta(grid.x[k],grid.x[me]),north=STEP*delta(grid.y[k],grid.y[me]);
        double bearing=Math.toDegrees(Math.atan2(east,north)),d=Math.hypot(east,north);
        if(d<12||d>48||d<.20*(grid.err[me]+grid.err[k])||grid.unstable[k]>grid.stamp[k]||grid.unstable[me]>grid.stamp[me])return;
        for(int i=0;i<6;i++)if(i!=me&&i!=k&&(mask&1<<i)!=0){
            double a=Math.toDegrees(Math.atan2(cos*delta(grid.x[i],grid.x[me]),delta(grid.y[i],grid.y[me])));
            if(Math.abs(wrap(bearing-a))<32)return;
        }
        double ray=frameHeading(b.stamp,t);
        if(!Double.isFinite(ray)||frameError>17)return;
        double c=wrap(bearing-ray-offsetOf(b,fov,zoom));
        if(Math.abs(c)>12||Math.abs(wrap(az[(n-1)%when.length]-az[(n-3)%when.length]))>3)return;
        if(Math.max(c,calMax)-Math.min(c,calMin)>5){calSum=samplesCal=0;calMin=90;calMax=-90;}
        calMax=Math.max(calMax,c);calMin=Math.min(calMin,c);
        calSum+=c;samplesCal++;calStamp=t;calFix=grid.stamp[k];
        if(samplesCal>=5){bias=Math.max(-8,Math.min(8,calSum/samplesCal));calibrated=true;resetAim("Arah dikalibrasi");}
    }
    double facing(){return n>0?wrap(az[(n-1)%when.length]+bias):0;}

    private int pending=-1,hits;
    private Vision.Box last;
    private long lastLock=-1;
    void clear(){
        ground.stamp=-1;enabled=false;bias=0;calibrated=false;anchor=-1;calRound=0;grid.clear();fix=headingAt=lastTx=-1;u=v=err=n=0;cos=1;
        resetAim("Aktifkan GPS");
    }
    void locate(double lat,double lon,float error,long at){
        if(!enabled||at<=fix||!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>77||Math.abs(lon)>180||!(error>0&&error<100000))return;
        cos=Math.cos(Math.toRadians(lat));u=cell(lon);v=cell(lat);
        err=Math.max(1,(int)Math.ceil(error*10));fix=at;
    }
    // Android's rotation matrix maps device coordinates to east, north, up.
    // The back camera looks along negative device Z regardless of display rotation.
    static double bearing(float[] m,double declination){
        double east=-m[2],north=-m[5];
        return Math.hypot(east,north)<.69?Double.NaN:wrap(Math.toDegrees(Math.atan2(east,north))+declination);
    }
    void heading(double degrees,double error,long t){
        if(!enabled||t<headingAt)return;
        if(!Double.isFinite(degrees)||!(error>=0&&error<=22)){
            n=0;headingAt=-1;resetAim("Periksa kompas");return;
        }
        int k=n++%when.length;
        az[k]=degrees;accuracy[k]=Math.max(4,error);
        when[k]=headingAt=t;
    }
    String device(long t){
        if(!enabled)return "Aktifkan GPS";
        if(fix<0||t-fix>MAXAGE||fix>t+100)return "Mencari GPS…";
        if(err>MAXERR)return "GPS ±"+Math.round(err/10f)+" m • Tunggu";
        if(headingAt<0||t-headingAt>600)return "Periksa kompas";
        return "";
    }
    String meter(long t){
        String s=device(t);
        return s.isEmpty()?"GPS ±"+Math.max(1,Math.round(err/10f))+" m":s;
    }
    String packet(long t,long offset){
        if(!enabled||fix==lastTx||fix<0||t-fix>MAXAGE-300||err>MAXERR)return null;
        lastTx=fix;
        return "G "+u+" "+v+" "+err+" "+phase(fix+offset);
    }
    int resetAim(String message){quality=0;hint=message;last=null;pending=-1;hits=0;lastLock=-1;return -1;}
    // Check every other participant, including friends, before attaching any ID.
    int aim(int me,int mask,Vision.Box b,long t,long offset,float fov,int zoom){
        String bad=device(t);
        if(!bad.isEmpty())return resetAim(bad);
        if(me<0||me>=6||(mask&1<<me)==0||Integer.bitCount(mask)<2)return resetAim("Menunggu pemain");
        long now=t+offset;
        if(!grid.fresh(me,now))return resetAim("Tunggu GPS P"+(me+1));
        if(b==null||!b.onTarget()||!b.steady||b.confidence<.52f||t-b.stamp>275||b.stamp>t)
            return resetAim("Bidik satu tubuh");
        if(b.crowded)return resetAim("Pemain bertumpuk");
        double direction=frameHeading(b.stamp,t);
        if(!Double.isFinite(direction))return resetAim("Stabilkan HP");
        double compass=frameError;
        if(compass>18&&!calibrated)return resetAim("Kalibrasi kompas");
        direction+=bias+offsetOf(b,fov,zoom);
        int merit=0;
        int candidate=-1;
        boolean uncertain=false;
        int closestOther=-1;
        double bestMargin=Double.MAX_VALUE;
        // Rough visual range, used only as a veto for gross mismatches. Never assign a
        // distant player just because their estimated height matches the box.
        double visual=0;
        if(fov>=20&&fov<=110&&b.t>.023&&b.b<.977)
            visual=.85*Math.max(1,zoom)/((b.b-b.t)*Math.tan(Math.toRadians(fov*.5)));
        for(int k=0;k<6;k++){
            if(k==me||(mask&1<<k)==0)continue;
            double east=STEP*cos*delta(grid.x[k],grid.x[me]),north=STEP*delta(grid.y[k],grid.y[me]);
            if(grid.unstable[k]>grid.stamp[k]||grid.unstable[me]>grid.stamp[me])return resetAim("Posisi GPS meloncat");
            double uncorrected=Math.toDegrees(Math.atan2(east,north));
            // A delayed bystander can only veto the lock, never become a target.
            // Expand uncertainty with elapsed time and a conservative sprint allowance.
            if(!grid.fresh(k,now)){
                long age=now-grid.stamp[k];
                double range=Math.hypot(east,north);
                double uncertainty=.1*(grid.err[me]+grid.err[k])+1.6+
                    .008*(Math.max(0,now-grid.stamp[me])+Math.max(0,age));
                double separation=Math.abs(wrap(uncorrected-direction));
                if(grid.stamp[k]<0||age<0||age>5500||range<=uncertainty||
                   separation<=Math.toDegrees(Math.asin(uncertainty/range))+Math.max(25,compass+15))
                    return resetAim("Tunggu GPS P"+(k+1));
                continue;
            }
            long at=b.stamp+offset;
            east+=STEP*cos*(grid.motion(k,at,true)-grid.motion(me,at,true));
            north+=STEP*(grid.motion(k,at,false)-grid.motion(me,at,false));
            double d=Math.hypot(east,north);
            double radius=.1*Math.hypot(grid.err[me],grid.err[k])+.8+Math.max(0,now-Math.min(grid.stamp[k],grid.stamp[me]))*.0012;
            if(d<Math.max(3.6,radius*1.08))return resetAim("Beri jarak dari P"+(k+1));
            double span=Math.toDegrees(Math.asin(Math.min(1,radius/d)));
            double diff=Math.abs(wrap(Math.toDegrees(Math.atan2(east,north))-direction));
            double raw=Math.abs(wrap(uncorrected-direction)),outer=Math.max(17,Math.hypot(span,compass)+8);
            if(Math.min(raw,diff)>outer){
                double margin=Math.min(raw,diff)-outer;
                if(margin<bestMargin){bestMargin=margin;closestOther=k;}
                continue;
            }
            if(Math.abs(raw-diff)>13||Math.abs(wrap(uncorrected-Math.toDegrees(Math.atan2(east,north))))>14)return resetAim("Tunggu arah stabil");
            if(diff>outer){uncertain=true;continue;}
            if(d>70||diff>Math.min(21,Math.hypot(span,compass)+4)||
                (visual>0&&(visual*2.1+radius<d||visual*.46-radius>d))){
                uncertain=true;continue;
            }
            if(candidate>=0)return resetAim("P"+(candidate+1)+" & P"+(k+1)+" segaris");
            if(now-grid.stamp[k]>2250||now-grid.stamp[me]>2250)return resetAim("Tunggu GPS baru");
            if(diff>Math.min(16,Math.hypot(span,compass)*.85+1.5))return resetAim("Arah belum pasti");
            if(span>39)return resetAim("Beri jarak dari P"+(k+1));
            merit=(int)Math.round(100*b.confidence-1.25*diff-.25*span-.25*compass-.003*Math.max(0,now-grid.stamp[k]));
            if(merit<26)return resetAim("Sinyal lemah");
            candidate=k;
        }
        if(uncertain)return resetAim("Arah belum jelas");
        if(candidate<0)return resetAim("Arahkan ke pemain");
        if(closestOther>=0&&bestMargin<Math.min(6,compass*.50))return resetAim("Pisahkan dari P"+(closestOther+1));
        if(last!=null&&last.stamp>b.stamp)return resetAim("Tunggu kamera");
        if(last!=null&&last.track==b.track&&b.track!=0&&pending>=0&&pending!=candidate)
            return resetAim("Target berubah • Bidik ulang");
        if(last==null||last.track!=b.track||last.refined!=b.refined||lastLock<0||b.stamp-last.stamp>260||t-lastLock>280||pending!=candidate||Focus.distance(last,b,true)==Float.MAX_VALUE){
            pending=candidate;hits=0;last=null;
        }
        if(last==null||last.stamp!=b.stamp)hits++;
        last=b;lastLock=t;
        quality=Math.max(1,Math.min(4,merit/20));if(hits<(b.refined||merit<45||compass>13?3:2)){hint="Memastikan arah…";return -1;}
        hint="P"+(candidate+1);return candidate;
    }
}
