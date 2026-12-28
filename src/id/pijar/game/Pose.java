package id.pijar.game;
import static java.lang.Math.*;

/** Rigid part transforms and projection, shared by the GL render and the flash overlay. */
final class Pose {
    final float[][] part=new float[6][16];
    final float[] lens=new float[16];
    float muzzleX,muzzleY;
    static void move(float[] m,float x,float y,float z){
        for(int i=0;i<3;i++)m[i+12]+=x*m[i]+y*m[i+4]+z*m[i+8];
    }
    static void spin(float[] m,int axis,double a){
        int j=4*((axis+1)%3),k=4*((axis+2)%3);
        float c=(float)cos(a),s=(float)sin(a);
        for(int i=0;i<3;i++){
            float u=m[i+j],v=m[i+k];m[i+j]=c*u+s*v;m[i+k]=c*v-s*u;
        }
    }
    static float ease(float lo,float hi,float t){
        float x=min(1,max(0,(t-lo)/(hi-lo)));return x*x*(3-2*x);
    }
    static float window(float a,float b,float c,float d,float t){return ease(a,b,t)-ease(c,d,t);}
    void set(int w,int h,Arms model,float time,float kick,float r,float drop){set(w,h,model.id,time,kick,r,drop);}
    void set(int w,int h,int number,float time,float kick,float r,float drop){
        int n=number;float inspect=drop<0?-drop-1:0;if(drop<0)drop=0;
        float scale=min(h,w*1.07f),zScale=scale/h;
        boolean hand=n<2;
        lens[0]=scale*2/w;lens[5]=scale*2/h;lens[9]=.61f*(1-zScale);
        lens[10]=-1.0253165f;lens[11]=-1;lens[14]=-2.0253165f;
        float a=window(.01f,.29f,.72f,1,r),b=window(.18f,.42f,.54f,.75f,r);
        float reload=window(.68f,.775f,.785f,.891f,r);
        float sway=(float)sin(time*1.88f)*.038f;
        float[] root=part[0];
        java.util.Arrays.fill(root,0);
        root[0]=root[5]=root[10]=root[15]=1;
        float idleX=(hand?1.26f:2.58f)*(w<h?.77f:1);
        float idleY=hand?-3.26f:n==6?-4.91f:-4.35f;
        float idleZ=hand?-8.55f:-12.20f;
        root[12]=idleX+(hand?.34f:1.19f-idleX)*a+sway+.18f*kick;
        root[13]=idleY+((n==6?-1.56f:n==0?.09f:-1.13f)-idleY)*a+(float)cos(time*2.6f)*.043f+kick*.14f-drop*5.2f;
        root[14]=idleZ-(hand?4.15f:2.8f)*a+.72f*kick;
        spin(root,1,(hand?.19:.167)+a*(hand?.873:.798)+.012*sin(time*1.1));
        spin(root,0,(hand?.117:.086)+a*.060+kick*.135+drop*.26+.005*sin(time*2.02));
        spin(root,2,-.086-.374*a-.077*kick+.019*cos(time*1.37));
        root[13]+=inspect*(hand?2.26f:2.78f);root[14]-=inspect*2.4f;spin(root,1,inspect*.82f);spin(root,2,-inspect*.44f);
        for(int j=1;j<6;j++)System.arraycopy(root,0,part[j],0,16);
        float[] feed=part[1],slide=part[2],ammo=part[3];
        if(n==1){
            move(feed,-2.25f*b,.2f*b,.27f*b);spin(feed,2,b*1.9+ease(.33f,.69f,r)*Math.PI*2);
        }else if(n==4){
            float pivot=-2.45f;
            move(feed,0,-.59f,pivot);spin(feed,0,-.59*b);move(feed,0,.59f,-pivot);
            System.arraycopy(feed,0,ammo,0,16);
            move(ammo,0,0,1.78f*window(.31f,.50f,.55f,.718f,r));
        }else{
            if(n==3){
                move(feed,0,-1,0);spin(feed,0,.82*reload);move(feed,0,1,0);
            }else{
                move(feed,-.50f*b,-(n==0?2.42f:2.88f)*b,(float)sin(r*8)*b*.84f);
                spin(feed,0,b*.184);
            }
            if(n==3||n==8){
                float insert=window(.15f,.35f,.61f,.745f,r);
                move(ammo,-1.12f*insert,-2.38f*insert,1.69f*insert);
                spin(ammo,0,-.26*insert);
            }
            move(slide,0,0,(kick+reload)*(n==8?1.63f:n==0?.69f:1.13f));
        }
        boolean auto=n==5||n==7||n==9;
        float[] right=part[4],left=part[5];
        move(right, .25f, hand?-1.91f:auto?-1.98f:-1.159f,hand?1.36f:auto?.937f:2.738f);
        spin(right,0,-.344);
        spin(right,2,.166);
        float hold=window(.11f,.275f,.73f,.89f,r);
        float handoff=window(.0f,.101f,.107f,.232f,r)+window(.714f,.858f,.869f,1f,r);
        float rest=hand?-11f:-1.21f;
        float lower=n==0?-3.02f:n==1?-.81f:n==3||n==8?-2.975f:n==4?-.83f:n==6?-2.045f:n==2?-2.42f:-3.12f;
        float reach=hand?(n==0?1.51f:-.22f):n==4?-.98f:-1.67f;
        float deep=hand?-2:n==8?-6.79f:-5.89f;
        float pull=n==1||n==3||n==4||n==8?0:n==0?2.42f:2.83f;
        move(left,-.186f-b*(n==1?2.28f:n==4?1.08f:n==3||n==8?1.25f:.58f),
             rest+(lower-rest)*hold-pull*b-handoff*4.1f,
             deep+(reach-deep)*hold+(float)sin(r*8)*b*.57f);
        spin(left,0,-.11);
        spin(left,2,-.231);
        float[] muzzle=n==4?feed:root;
        float depth=-muzzle[14]+Arms.LENGTH[n]*muzzle[10];
        muzzleX=w*.5f+scale*(muzzle[12]-Arms.LENGTH[n]*muzzle[8])/depth;
        muzzleY=h*.5f+.305f*(h-scale)-scale*(muzzle[13]-Arms.LENGTH[n]*muzzle[9]+.12f)/depth;
    }
}
