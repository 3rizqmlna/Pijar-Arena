package id.pijar.game;
import java.util.Arrays;

/** Display-only meshes in arbitrary art units. X across, Y up, -Z forward. */
final class Arms {
    static final int DARK=0,STEEL=1,NICKEL=2,GOLD=3,WOOD=4,RUBBER=5,GLASS=6,RED=7,WHITE=8,OLIVE=9;
    static final int BODY=0,FEED=1,SLIDE=2,SHELL=3;
    static final class Mesh {
        float[] data=new float[4096];int used;
        void vertex(float[] v,float x,float y,float z,int m){
            if(used+7>data.length)data=Arrays.copyOf(data,data.length*2);
            data[used++]=v[0];data[used++]=v[1];data[used++]=v[2];
            data[used++]=x;data[used++]=y;data[used++]=z;data[used++]=m;
        }
        void face(float[] a,float[] b,float[] c,int m){
            float u=b[0]-a[0],v=b[1]-a[1],w=b[2]-a[2],r=c[0]-a[0],s=c[1]-a[1],t=c[2]-a[2];
            float x=v*t-w*s,y=w*r-u*t,z=u*s-v*r;
            float div=(float)Math.sqrt(x*x+y*y+z*z);if(div<1e-8f)return;
            x/=div;y/=div;z/=div;
            vertex(a,x,y,z,m);vertex(b,x,y,z,m);vertex(c,x,y,z,m);
        }
    }
    final Mesh[] group={new Mesh(),new Mesh(),new Mesh(),new Mesh(),new Mesh(),new Mesh()};
    final int id;
    final float front;
    static final float[] LENGTH={4.4f,5.9f,11,13,12,8.7f,15,11.9f,12,14};
    Mesh dest=group[0];
    void part(int k){dest=group[k];}
    void bridge(float[][] a,float[][] b,int m){
        for(int i=0;i<a.length;i++){int j=(i+1)%a.length;
            dest.face(a[i],a[j],b[j],m);dest.face(a[i],b[j],b[i],m);}
    }
    void cap(float[][] a,boolean reverse,int m){
        for(int i=2;i<a.length;i++)dest.face(a[0],a[reverse?i:i-1],a[reverse?i-1:i],m);
    }
    float[][] cross(float x,float y,float z,float w,float h,float b){
        b=Math.max(.001f,Math.min(b,Math.min(w,h)*.88f));
        return new float[][]{{x-w+b,y-h,z},{x+w-b,y-h,z},{x+w,y-h+b,z},{x+w,y+h-b,z},
             {x+w-b,y+h,z},{x-w+b,y+h,z},{x-w,y+h-b,z},{x-w,y-h+b,z}};
    }
    void box(int m,float x,float y,float z,float w,float h,float d){
        float r=Math.min(.105f,Math.min(w,Math.min(h,d))*.19f);
        shape(m,x,y,z,w,h,d,r,0);
    }
    void shape(int m,float x,float y,float z,float w,float h,float d,float b,float slope){
        w*=.5f;h*=.5f;d*=.5f;b=Math.min(b,.65f*Math.min(d,Math.min(w,h)));
        float[][] a=cross(x,y,z-d,w-b*.48f,h-b*.48f,b*.6f);
        float[][] u=cross(x,y,z-d+b*.48f,w,h,b);
        float[][] v=cross(x,y+slope,z+d-b*.48f,w,h,b);
        float[][] e=cross(x,y+slope,z+d,w-b*.48f,h-b*.48f,b*.6f);
        cap(a,true,m);bridge(a,u,m);bridge(u,v,m);bridge(v,e,m);cap(e,false,m);
    }
    float[][] ring(float x,float y,float z,float r,float h,int ax,float offset,int n){
        float[][] a=new float[n][3];
        for(int i=0;i<n;i++){
            double angle=i*Math.PI*2/n;
            float cs=r*(float)Math.cos(angle),sn=h*(float)Math.sin(angle);
            float[] v=a[i];
            v[0]=x+(ax==0?offset:ax==1?sn:cs);
            v[1]=y+(ax==0?cs:ax==1?offset:sn);
            v[2]=z+(ax==0?sn:ax==1?cs:offset);
        }
        return a;
    }
    void cyl(int m,int ax,float x,float y,float z,float r,float d){
        int n=r>.44f?36:r>.14f?20:12;
        float b=Math.min(d*.23f,r*.088f);
        float[][] a=ring(x,y,z,r-b,r-b,ax,-d*.5f,n),e=ring(x,y,z,r-b,r-b,ax,d*.5f,n);
        float[][] u=ring(x,y,z,r,r,ax,-d*.5f+b,n),v=ring(x,y,z,r,r,ax,d*.5f-b,n);
        cap(a,true,m);bridge(a,u,m);bridge(u,v,m);bridge(v,e,m);cap(e,false,m);
    }
    void z(int m,float y,float p,float r,float len){cyl(m,2,0,y,p,r,len);}
    void tube(int m,float y,float a,float b,float r){z(m,y,(a+b)/2,r,b-a);}
    void pin(float x,float y,float z,int m){
        for(int i=-1;i<=1;i+=2){
            cyl(m,0,i*x,y,z,.094f,.07f);
            box(DARK,i*(x+.038f),y,z,.012f,.029f,.132f);
        }
    }
    void sight(float y,float p,boolean rear){
        box(DARK,0,y,p,.75f,.15f,.4f);
        if(rear)for(int i=-1;i<=1;i+=2){
            box(STEEL,i*.27f,y+.15f,p,.27f,.32f,.31f);
            cyl(WHITE,2,i*.238f,y+.16f,p+.16f,.047f,.025f);
        }else{
            box(STEEL,0,y+.17f,p,.13f,.37f,.23f);
            box(GOLD,0,y+.266f,p+.123f,.085f,.109f,.029f);
        }
    }
    void grip(float z,int mat){
        shape(DARK,0,-1.71f,z,1.17f,2.95f,1.43f,.25f,-.24f);
        shape(mat,0,-1.74f,z,1.21f,2.18f,1.26f,.22f,-.3f);
        for(int j=0;j<9;j++)box(0,0,-1.37f-j*.165f,z,1.224f,.027f,.72f);
        pin(.61f,-1.22f,z+.18f,GOLD);pin(.61f,-2.6f,z+.18f,GOLD);
        box(DARK,0,-3.3f,z,1.24f,.17f,1.63f);
        box(DARK,0,-1.1f,z-1.58f,.32f,.12f,1.94f);
        box(DARK,0,-.73f,z-2.45f,.32f,.75f,.14f);
        shape(GOLD,0,-.64f,z-1.31f,.23f,.63f,.21f,.06f,-.08f);
    }
    void stock(int mat){
        shape(mat,0,-.23f,3.2f,1.29f,1.24f,3.69f,.32f,-.64f);
        shape(mat,0,-.79f,6.15f,1.55f,2.25f,4.2f,.32f,-.52f);
        shape(RUBBER,0,-1.31f,8.36f,1.62f,2.27f,.28f,.12f,0);
        shape(GOLD,0,-1.3f,8.17f,1.55f,2.23f,.09f,.04f,0);
        for(int i=0;i<2;i++)pin(.78f,-1,5.06f+i*2.6f,GOLD);
        box(DARK,0,-.47f,2.1f,1.35f,1.18f,.38f);
        pin(.675f,-.325f,2.12f,GOLD);
    }
    void round(float x,float y,float p){
        cyl(GOLD,2,x,y,p,.157f,.82f);cyl(NICKEL,2,x,y,p-.47f,.135f,.2f);
        cyl(GOLD,2,x,y,p+.414f,.171f,.063f);
        cyl(DARK,2,x,y,p+.45f,.071f,.023f);
    }
    void magazine(float p,float len,boolean belt){
        int mat=belt?OLIVE:STEEL;
        float ww=belt?2.2f:1.08f,dd=belt?2.1f:1.34f;
        part(FEED);
        shape(mat,0,-len*.5f,p,ww,len,dd,.12f,-.1f);
        box(DARK,0,-len,p,ww+.09f,.19f,dd+.1f);
        for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j++)
            box(belt?DARK:NICKEL,i*ww/2,-len*.55f,p+.30f*j,.06f,len*.63f,.092f);
        round(-.165f,.033f,p);round(.165f,.06f,p);
        part(BODY);
    }
    void sidearm(){
        grip(1.3f,WOOD);
        shape(STEEL,0,-.42f,.39f,1.29f,.64f,4.52f,.151f,0);
        if(id==0){
            part(SLIDE);
            shape(STEEL,0,.23f,-.91f,1.34f,1.08f,6.74f,.204f,0);
            box(DARK,0,.77f,-.9f,.67f,.055f,5.95f);
            for(int i=0;i<10;i++){
                box(DARK,0,.21f,1.04f+i*.121f,1.37f,.62f,.057f);
                box(NICKEL,0,.18f,1.070f+i*.121f,1.364f,.61f,.02f);
            }
            box(NICKEL,-.25f,.695f,-.667f,.663f,.17f,1.56f);
            box(DARK,-.584f,.404f,-.67f,.217f,.52f,1.54f);
            sight(.822f,1.88f,true);sight(.8f,-4,false);
            z(DARK,.23f,2.48f,.22f,.17f);z(NICKEL,.23f,2.58f,.097f,.05f);
            part(FEED);box(STEEL,0,-2.11f,1.32f,.95f,2.72f,1.137f);
            box(NICKEL,0,-3.5f,1.32f,1.28f,.24f,1.59f);round(0,-.72f,1.3f);
            part(BODY);tube(NICKEL,.25f,-4.4f,-1.5f,.344f);
            box(GOLD,-.699f,-.26f,.01f,.1f,.15f,.83f);
        }else{
            tube(STEEL,.28f,-5.9f,-.7f,.44f);tube(NICKEL,-.22f,-5.25f,-1,.237f);
            box(STEEL,0,.76f,-3.66f,.33f,.22f,4.43f);
            box(GOLD,0,.974f,-.22f,.76f,.22f,3.06f);
            box(STEEL,0,.26f,1.52f,1.24f,1.48f,1.54f);
            box(NICKEL,0,.93f,2.32f,.24f,.68f,.53f);
            sight(1.05f,1.03f,true);sight(.91f,-5.67f,false);
            part(FEED);tube(STEEL,.075f,-1.54f,.863f,.925f);
            z(NICKEL,.075f,.866f,.91f,.097f);z(DARK,.075f,.96f,.226f,.112f);
            for(int i=0;i<6;i++){
                float x=(float)Math.cos(i*Math.PI/3),y=(float)Math.sin(i*Math.PI/3);
                cyl(DARK,2,x*.83f,.075f+y*.83f,-.53f,.139f,1.74f);
                cyl(GOLD,2,x*.58f,.075f+y*.58f,.926f,.19f,.086f);
                cyl(DARK,2,x*.58f,.075f+y*.58f,.981f,.069f,.035f);
            }
            part(BODY);
        }
        pin(.68f,-.44f,1.88f,GOLD);
    }
    void scope(){
        for(int i=-1;i<=1;i+=2){
            box(DARK,0,1.03f,1.62f*i,1.21f,.70f,.61f);
            z(DARK,1.68f,i*1.62f,.661f,.51f);
            z(NICKEL,1.68f,i*1.62f+.225f,.675f,.044f);
        }
        tube(STEEL,1.68f,-3.9f,3,.51f);
        z(DARK,1.68f,-3.57f,1.025f,2.03f);
        z(STEEL,1.68f,-2.49f,.778f,.44f);
        z(DARK,1.68f,2.538f,.868f,1.21f);
        for(int i=0;i<8;i++)z(STEEL,1.68f,2.35f+i*.087f,.917f,.052f);
        z(GOLD,1.68f,2.189f,.889f,.086f);z(STEEL,1.68f,3.12f,.996f,.25f);
        z(DARK,1.68f,3.249f,.92f,.15f);z(GLASS,1.68f,3.342f,.775f,.085f);
        cyl(STEEL,0,0,1.68f,0,.436f,1.86f);
        cyl(DARK,1,0,2.22f,0,.464f,.742f);
        for(int i=0;i<4;i++)cyl(NICKEL,1,0,2.23f+i*.089f,0,.47f,.033f);
        for(int j=-1;j<=1;j+=2)cyl(GOLD,0,j*.95f,1.68f,0,.175f,.06f);
    }
    void longarm(){
        boolean brass=id==3||id==4,auto=id==5||id==7||id==9;
        stock(id==9?RUBBER:WOOD);
        if(auto)grip(.96f,id==7?RUBBER:WOOD);
        else{box(DARK,0,-1.033f,.76f,.28f,.117f,2.2f);box(DARK,0,-.75f,-.296f,.27f,.61f,.14f);box(GOLD,0,-.65f,.84f,.17f,.555f,.21f);}
        shape(brass?GOLD:STEEL,0,.005f,-.35f,1.52f,1.553f,4.96f,.25f,0);
        shape(DARK,0,.749f,-.39f,.979f,.218f,4.68f,.086f,0);
        for(int j=-1;j<=1;j+=2){
            box(DARK,j*.759f,.248f,-.475f,.04f,.46f,2.52f);
            box(NICKEL,j*.784f,.117f,-.43f,.038f,.098f,2.16f);
            box(brass?WOOD:GOLD,j*.764f,-.367f,-.32f,.035f,.06f,3.87f);
        }
        pin(.765f,-.068f,-2.19f,brass?STEEL:GOLD);pin(.765f,-.083f,1.49f,brass?STEEL:GOLD);
        part(SLIDE);
        box(NICKEL,-.811f,.24f,-.36f,.16f,.29f,1.81f);
        cyl(STEEL,0,-1.001f,.22f,.064f,.129f,.636f);
        cyl(DARK,0,-1.37f,.22f,.064f,.222f,.36f);
        part(BODY);
        if(id==4)part(FEED);
        if(id==4){
            for(int i=-1;i<=1;i+=2){
                cyl(STEEL,2,i*.422f,.117f,-(front+2.58f)/2,.417f,front-2.58f);
                cyl(GOLD,2,i*.422f,.117f,-2.64f,.4f,.176f);
            }
            box(NICKEL,0,.503f,-(front+2.58f)/2,.193f,.086f,front-2.58f);
        }else{
            tube(STEEL,.149f,-front,-2.4f,id==9?.499f:.345f);
            z(DARK,.149f,-front+.279f,.417f,.699f);
            z(NICKEL,.149f,-front+.73f,.393f,.081f);
        }
        if(id!=9)sight(.548f,-front+.68f,false);
        if(id==3||id==8)tube(DARK,-.45f,-front+2,-2.5f,.255f);
        if(id==8)part(SLIDE);
        float p=id==8?-7.44f:-5.19f;
        shape(id==9?OLIVE:WOOD,0,-.335f,p,1.245f,.934f,id==8?3.95f:5.27f,.247f,0);
        if(id==8||id==9)for(int j=0;j<12;j++){
            float at=p-1.56f+j*.277f;
            shape(RUBBER,0,-.335f,at,1.284f,.949f,.080f,.037f,0);
        }
        else for(int i=-1;i<=1;i+=2)shape(STEEL,0,-.284f,p+2.12f*i,1.274f,1.027f,.21f,.09f,0);
        part(BODY);
        if(id==6)scope();
        else if(id!=4)sight(.855f,1.24f,true);
        if(id==3){
            part(FEED);box(STEEL,0,-1.305f,1.26f,.44f,.146f,2.79f);
            box(STEEL,0,-.943f,2.6f,.403f,.822f,.192f);part(BODY);
        }
        if(id==5||id==9){
            for(int j=0;j<(id==5?11:22);j++)z(DARK,.149f,-3.3f-j*.33f,.574f,.18f);
            box(STEEL,0,.901f,-.44f,1.279f,.194f,3.5f);
            for(int j=0;j<7;j++)box(DARK,0,1.04f,-1.76f+j*.44f,1.31f,.21f,.21f);
        }
        if(id==9){
            box(OLIVE,0,.613f,-1.224f,1.81f,.587f,3.025f);
            for(int i=0;i<5;i++)cyl(GOLD,2,-1.1f-.273f*i,.212f,-1.544f,.14f,1.1f);
        }
        if(id==5){
            part(FEED);
            cyl(DARK,2,0,-1.856f,-1.7f,1.574f,1.21f);
            cyl(STEEL,2,0,-1.856f,-1.073f,1.427f,.14f);
            cyl(DARK,2,0,-1.856f,-.977f,1.05f,.137f);
            cyl(GOLD,2,0,-1.856f,-.841f,.291f,.151f);part(BODY);
        }else if(id==2||id==6||id==7||id==9){
            magazine(-1.66f,id==2?2.22f:id==6?1.89f:id==7?3.45f:3.159f,id==9);
        }else if(id==8||id==3||id==4){
            part(SHELL);
            for(int j=-1;j<=1;j+=2){
                if(j==1&&id!=4)break;
                float x=id==4?j*.422f:0;
                cyl(id==3?GOLD:RED,2,x,.116f,-3.42f,.292f,1.337f);
                cyl(GOLD,2,x,.116f,-2.663f,.325f,.26f);cyl(STEEL,2,x,.116f,-2.515f,.077f,.03f);
            }
            part(BODY);
        }
    }
    void glove(boolean support){
        // A padded leather glove and a tapered canvas sleeve. Local origin inside palm.
        float side=support?-1:1;
        shape(RUBBER,.56f*side,-.11f,.11f,.99f,1.77f,1.96f,.45f,-.22f);
        shape(RUBBER,.17f*side,-.31f,.81f,1.33f,1.52f,1.2f,.48f,-.24f);
        shape(OLIVE,.84f*side,-.03f,.15f,.56f,1.24f,1.4f,.23f,-.25f);
        for(int j=0;j<4;j++){
            float y=.424f-j*.397f;
            float z=-.72f+.085f*j;
            float k=1-j*.033f;
            shape(RUBBER,.21f*side,y,z,1.49f*k,.433f,.609f,.189f,-.096f);
            shape(DARK,-.512f*side,y-.04f,z+.245f,.472f,.427f,.81f,.19f,.085f);
            shape(STEEL,-.627f*side,y-.02f,z+.223f,.226f,.265f,.482f,.108f,.048f);
            shape(DARK,.676f*side,y,z+.18f,.635f,.437f,.78f,.17f,-.193f);
        }
        shape(RUBBER,-.655f*side,.51f,.33f,.539f,.528f,1.46f,.236f,-.286f);
        shape(RUBBER,-.441f*side,.19f,.932f,.88f,.82f,.845f,.3f,-.24f);
        cyl(DARK,1,.375f*side,-1.027f,.694f,.864f,.556f);
        cyl(OLIVE,1,.375f*side,-1.401f,.694f,.969f,.38f);
        cyl(DARK,1,.375f*side,-1.461f,.694f,.993f,.124f);
        shape(OLIVE,.59f*side,-3.799f,1.11f,2.299f,4.71f,2.03f,.755f,-.84f);
        shape(OLIVE,.606f*side,-2.01f,.998f,2.36f,.833f,2.091f,.342f,-.457f);
        shape(OLIVE,.975f*side,-7.7f,1.65f,2.82f,5.29f,2.56f,.8f,-1.1f);
    }
    Arms(int i){
        id=i;front=LENGTH[i];
        if(i<2)sidearm();else longarm();
        part(4);glove(false);part(5);glove(true);
    }
}
