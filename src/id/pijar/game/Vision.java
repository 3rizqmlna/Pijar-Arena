package id.pijar.game;
import java.nio.ByteBuffer;
/** Convert NV21 straight into a square RGB tensor, keeping the sensor aspect ratio. */
final class Vision {
    static final int N=320;
    static final float MIN_CONFIDENCE=.46f;
    private final int[] index=new int[N*N],chroma=new int[N*N];
    final int width,height,rot,zoom;
    final float padX,padY;
    final int sizeX,sizeY;
    Vision(int w,int h,int rot){this(w,h,rot,1);}
    Vision(int w,int h,int rot,int zoom){
        width=w;height=h;this.rot=rot;this.zoom=zoom;
        int rw=(rot%180==0?w:h),rh=(rot%180==0?h:w);
        float scale=(float)N/Math.max(rw,rh);
        sizeX=Math.round(rw*scale);sizeY=Math.round(rh*scale);
        padX=(N-sizeX)/2;padY=(N-sizeY)/2;
        java.util.Arrays.fill(index,-1);
        for(int j=0;j<sizeY;j++)for(int i=0;i<sizeX;i++){
            int u=(int)((i+.5f)*rw/sizeX),v=(int)((j+.5f)*rh/sizeY);
            if(zoom>1){
                u=(int)(rw*.5+(u+.5-rw*.5)/zoom);
                v=(int)(rh*.5+(v+.5-rh*.5)/zoom);
            }
            int x=u,y=v;
            if(rot==90){x=v;y=h-1-u;}
            if(rot==180){x=w-1-u;y=h-1-v;}
            if(rot==270){x=w-1-v;y=u;}
            int k=(j+(int)padY)*N+i+(int)padX;
            index[k]=y*w+x;chroma[k]=w*h+(y/2)*w+(x&~1);
        }
    }
    static byte clip(int c){return (byte)(c>255?255:(c<0?0:c));}
    // Inference-thread scratch. Weak detections can veto a crop but cannot acquire a player.
    private Box[] uncertain=Focus.EMPTY;
    boolean blocksCrop(Box refined){
        for(Box weak:uncertain){
            if(!Focus.clash(weak,refined))continue;
            if(Focus.distance(weak,refined,true)==Float.MAX_VALUE)return true;
        }
        return false;
    }
    private final int[] tone=new int[256];
    void convert(byte[] nv,ByteBuffer result){convert(nv,result,128);}
    // Preserve blacks, whites and chroma. Only adjust midtones for the person detector.
    void convert(byte[] nv,ByteBuffer result,int meter){
        int lift=Math.max(-21,Math.min(26,(128-meter)/3));
        for(int i=0;i<256;i++){
            int v=Math.max(0,i-16);
            tone[i]=298*(v+lift*v*Math.max(0,219-v)/11990)+128;
        }
        result.rewind();
        for(int j=0;j<index.length;j++){
            int loc=index[j];
            if(loc<0){result.put((byte)127).put((byte)127).put((byte)127);continue;}
            int y=tone[nv[loc]&255], off=chroma[j];
            int v=(nv[off]&255)-128,u=(nv[off+1]&255)-128;
            result.put(clip((y+409*v)>>8)).put(clip((y-100*u-208*v)>>8)).put(clip((y+516*u)>>8));
        }
        result.rewind();
    }
    // 49 samples of the central upper torso, using the same zoom/rotation as the detector.
    // Only a coarse hue bin leaves this method. Grey, dark, clipped or mixed patches abstain.
    int shirt(byte[] nv,Box b){
        float w=b.r-b.l,h=b.b-b.t;
        if(b.crowded||b.confidence<.60f||w*sizeX<15||h*sizeY<33||b.t<.012f||b.b>.988f)return -1;
        double sx=0,sy=0;int n=0;
        for(int i=0;i<7;i++)for(int j=0;j<7;j++){
            int x=(int)(padX+(b.l+w*(.31f+i*.063f))*sizeX);
            int y=(int)(padY+(b.t+h*(.26f+j*.04f))*sizeY);
            int p=y*N+x;
            if(p<0||p>=index.length||index[p]<0||chroma[p]+1>=nv.length)continue;
            int light=nv[index[p]]&255;
            if(light<38||light>225)continue;
            int v=(nv[chroma[p]]&255)-128,u=(nv[chroma[p]+1]&255)-128;
            double radius=Math.sqrt(v*v+u*u);if(radius<25)continue;
            sx+=u/radius;sy+=v/radius;n++;
        }
        if(n<31||Math.hypot(sx,sy)<.91*n)return -1;
        return ((int)Math.round(Math.atan2(sy,sx)*6/Math.PI)+12)%12;
    }
    static class Box {
        int shirt=-1,consensus=-1;
        long track;
        boolean sameObservation(Box b){
            return b!=null&&stamp==b.stamp&&track==b.track&&refined==b.refined&&
                b.steady&&!b.crowded&&b.onTarget();
        }
        final float l,t,r,b,confidence;
        final long stamp;
        int id=Tracker.NONE,people=1;boolean crowded,steady,refined,otherPossible;
        Box(float l,float t,float r,float b,float score,long stamp){
            this.l=Math.max(0,l);this.t=Math.max(0,t);
            this.r=Math.min(1,r);this.b=Math.min(1,b);confidence=score;this.stamp=stamp;
        }
        boolean onTarget(){
            // The reticle must sit within the middle of the detected silhouette.
            float x=(.5f-l)/(r-l),y=(.5f-t)/(b-t);
            return b-t>(refined?.083f:.14f)&&r-l>(refined?.021f:.042f)&&x>=.13f&&x<=.87f&&y>=.1f&&y<=.89f;
        }
    }
    // Preserve full-frame bystanders when we refine a distant central player.
    static boolean openCenter(Box[] wide){
        if(wide.length>=Focus.LIMIT)return false;
        for(Box b:wide)if(b.onTarget()||b.l<.576f&&b.r>.424f&&b.t<.68f&&b.b>.32f)return false;
        return true;
    }
    static Box[] refine(Box[] wide,Box[] crop){
        if(crop.length==0||!openCenter(wide)||!crop[0].onTarget()||crop[0].crowded||crop[0].confidence<.57f)return wide;
        Box[] out=new Box[Focus.LIMIT];int size=0;
        for(Box b:crop){
            Box m=new Box(.25f+.5f*b.l,.25f+.5f*b.t,.25f+.5f*b.r,.25f+.5f*b.b,b.confidence,b.stamp);
            m.crowded=b.crowded;m.refined=true;m.otherPossible=b.otherPossible;
            if(size>0&&Focus.clash(out[0],m))return wide;
            if(size<out.length)out[size++]=m;
        }
        if(!out[0].onTarget())return wide;
        for(Box b:wide){
            if(Focus.clash(b,out[0]))return wide;
            if(size<out.length)out[size++]=b;
        }
        return java.util.Arrays.copyOf(out,size);
    }
    static float verticalAngle(float h,float v,int width,int height,int rotation){
        if(width<=0||height<=0||!(h>=24&&h<=120&&v>=16&&v<=110))return 0;
        double x=Math.tan(Math.toRadians(h*.5)),y=Math.tan(Math.toRadians(v*.5));
        double ratio=width/(double)height;
        return (float)Math.toDegrees(2*Math.atan(rotation%180==0?Math.min(y,x/ratio):Math.min(x,y*ratio)));
    }
    Box select(float[][] boxes,float[] labels,float[] confidence,int n,long stamp){
        Box[] all=people(boxes,labels,confidence,n,stamp);
        return all.length==0?null:all[0];
    }
    // Keep all plausible silhouettes, including weak overlaps that must veto a shot.
    Box[] people(float[][] boxes,float[] labels,float[] confidence,int n,long stamp){
        uncertain=Focus.EMPTY;
        int cap=Math.min(Math.min(n,boxes.length),Math.min(labels.length,confidence.length));
        if(cap<=0)return Focus.EMPTY;
        Box[] all=new Box[cap];int size=0;
        for(int i=0;i<cap;i++){
            if(labels[i]!=0||!(confidence[i]>=.34f&&confidence[i]<=1f))continue;
            float[] f=boxes[i];
            if(f==null||f.length<4)continue;
            Box b=new Box((N*f[1]-padX)/sizeX,(N*f[0]-padY)/sizeY,(N*f[3]-padX)/sizeX,(N*f[2]-padY)/sizeY,confidence[i],stamp);
            if(!(b.b-b.t>=.11f&&b.r-b.l>=.032f))continue;
            for(int j=0;j<size;j++)if(Focus.clash(b,all[j]))b.crowded=all[j].crowded=true;
            all[size++]=b;
        }
        int len=0;float[] scores=new float[Focus.LIMIT];Box[] out=new Box[Focus.LIMIT];
        for(int i=0;i<size;i++){
            Box b=all[i];if(b.confidence<MIN_CONFIDENCE||b.b-b.t<.12f||b.r-b.l<.035f)continue;
            float val=(b.onTarget()?4:0)+.6f*b.confidence-Math.abs(b.l+b.r-1)-.45f*Math.abs(b.t+b.b-1);
            int j=len;
            while(j>0&&scores[j-1]<val){
                if(j<Focus.LIMIT){scores[j]=scores[j-1];out[j]=out[j-1];}
                j--;
            }
            if(j<Focus.LIMIT){out[j]=b;scores[j]=val;len=Math.min(Focus.LIMIT,len+1);}
        }
        int blocked=0;
        for(int i=0;i<size;i++){
            Box b=all[i];
            if(len>0&&b!=out[0]&&b.confidence>=.39f)out[0].otherPossible=true;
            if(b.confidence<MIN_CONFIDENCE||b.b-b.t<.12f||b.r-b.l<.035f)all[blocked++]=b;
        }
        if(blocked>0)uncertain=java.util.Arrays.copyOf(all,blocked);
        return java.util.Arrays.copyOf(out,len);
    }
}
