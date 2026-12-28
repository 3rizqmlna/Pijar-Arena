package id.pijar.game;
import android.graphics.Canvas;

/** Layered ink, walnut and blued steel illustrations for the catalogue and camera. */
final class Illustration {
    static final int K=0xff181c1a,S=0xff3f4846,M=0xff79817a,H=0xffb5b7a8,
      W=0xff824626,D=0xff4a291b,L=0xffb7753e,B=0xffdcad61,O=0xff956637;
    final Arena v;
    Illustration(Arena arena){v=arena;}
    void poly(int col,float... xy){v.polygon(col,xy);}
    void bar(float x,float y,float r,float b,float z,int col){v.box(x,y,r,b,z,col);}
    void ln(float x,float y,float X,float Y,int col,float thick){v.edge(x,y,X,Y,col,thick);}
    void dot(float x,float y,float r,int col){v.circle(x,y,r,col,0);}
    void pin(float x,float y){dot(x,y,3,K);dot(x,y,2,B);ln(x-1,y+1,x+1,y-1,D,.7f);}
    void pipe(float x,float X,float y,float r){
        bar(x,y-r,X,y+r,1,K);bar(x+1,y-r+1,X-1,y+r*.32f,.6f,S);
        ln(x+2,y-r+2,X-2,y-r+2,M,1.3f);
        bar(x,y-r-1,x+6,y+r+1,1,K);ln(x+2,y-r,x+2,y+1,M,1.3f);
    }
    void sight(float x,float y){
        poly(K,x-5,y,x-3,y-7,x+2,y-7,x+6,y);
        ln(x-1,y-7,x-1,y-5,B,2);
    }
    void grip(float x,float y,float length){
        Canvas g=v.g;g.save();g.translate(x,y);
        poly(K,-4,0,28,-4,49,length-1,42,length+4,10,length+2,13,length-6,2,12);
        poly(D,1,3,26,1,43,length-3,17,length-1);
        poly(W,4,5,24,4,38,length-5,18,length-4);
        ln(6,7,20,length-5,L,1.4f);
        for(int j=0;j<7;j++){
            float a=11+j*(length-22)/7;ln(6+a*.31f,a+4,22+a*.3f,a-3,D,1.25f);
        }
        pin(15,10);pin(28,length-10);
        g.restore();
    }
    void stock(int n){
        boolean raised=n==6;
        poly(K,20,-9,66,-9,90,1,118,raised?-8:2,169,5,174,51,166,55,85,25,63,27,34,15);
        poly(D,23,-7,65,-7,90,4,121,raised?-5:5,165,7,168,50,86,22,63,25,33,13);
        poly(W,33,-6,62,-5,90,6,122,raised?-4:7,163,8,166,45,84,19,62,23,35,10);
        poly(L,77,5,90,6,122,raised?-4:7,162,8,162,13,121,10,94,11);
        for(int j=0;j<5;j++)ln(94+j*10,13+j*2.5f,161,18+j*5,j%2==0?D:0xff9a6038,1.1f);
        ln(164,7,168,49,O,2.5f);ln(168,7,172,48,K,3);
        pin(68,11);pin(153,29);
    }
    void action(float x,float y,float r,float b,boolean gold){
        bar(x,y,r,b,4,K);bar(x+2,y+2,r-2,b-3,3,gold?O:S);
        bar(x+3,y+3,r-3,y+8,1,gold?B:M);
        ln(x+5,y+3,r-6,y+3,gold?0xffffda91:H,1.6f);
        ln(x+4,b-5,r-5,b-5,gold?D:K,1.5f);
        pin(x+8,b-11);pin(r-10,b-11);
    }
    void trigger(float x,float y,boolean lever){
        v.outline(x-17,y-6,x+20,y+18,10,K,3.4f);
        v.arc(x+8,y+4,8,102,107,O,3);
        if(lever)v.outline(x-16,y-6,x+48,y+23,14,D,3.6f);
    }
    void display(int n,float x,float y,float width,float height){
        Canvas g=v.g;g.save();g.translate(x,y);
        boolean hand=n<2;
        float scale=hand?Math.min(width/220,height/150):Math.min(width/365,height/(n==6||n==9?136:120));
        g.scale(scale,scale);g.rotate(hand?-9:-7);
        if(hand){
            g.translate(-2,-13);
            if(n==0){
                trigger(5,9,false);grip(24,8,66);
                poly(K,-71,-25,58,-25,66,-14,60,0,71,16,18,20,6,8,-65,6);
                action(-79,-30,59,-1,false);sight(-69,-29);sight(45,-29);
                bar(-73,-17,-6,-12,2,K);bar(-72,-15,-10,-14,1,M);
                for(int j=0;j<8;j++)ln(20+j*4,-24,14+j*4,-6,K,2);
                ln(-56,1,55,1,M,2);pin(34,10);
            }else{
                trigger(9,12,false);grip(30,9,65);pipe(-97,-8,-13,9);
                bar(-82,-5,-14,2,1,S);sight(-90,-21);
                poly(K,-19,-27,42,-27,68,-7,62,17,26,19,-8,12,-23,0);
                poly(O,32,-19,46,-14,62,-4,59,13,30,14);
                ln(44,-19,57,-32,K,6);ln(54,-32,61,-32,M,3);
                action(-21,-31,32,13,false);
                for(int j=0;j<3;j++){bar(-14,-24+j*11,24,-18+j*11,3,K);ln(-10,-18+j*11,20,-18+j*11,M,1);}
                pin(46,1);ln(-52,-23,-29,-23,B,1.3f);
            }
            g.restore();return;
        }
        boolean auto=n==5||n==7||n==9;
        g.translate(0,auto?-8:0);
        stock(n);trigger(27,11,n==3);
        float end=n==5?-132:n==2?-155:-179;
        pipe(end,6,-8,n==4?9:6);sight(end+12,n==4?-16:-13);
        if(n==3||n==4||n==8)pipe(n==4?end:-146,2,4,n==4?6:5);
        if(n==5||n==9)for(int i=0;i<(n==5?13:22);i++)ln(end+19+i*4,-15,end+19+i*4,-2,S,2.6f);
        if(auto){grip(46,13,39);}
        if(n==5){
            dot(-13,28,28,K);dot(-13,28,23,S);v.circle(-13,28,16,M,1.8f);dot(-13,28,6,K);pin(-13,28);
            grip(-77,0,39);
        }else if(n==7){
            poly(K,-31,9,-3,12,-8,40,-22,57,-53,48,-39,36);
            poly(S,-28,11,-6,12,-11,39,-24,53,-45,47,-36,36);
            for(int i=0;i<4;i++)ln(-25+5*i,17,-37+5*i,44,K,2);
        }else if(n==9){
            bar(-49,9,-2,58,3,K);bar(-45,13,-5,54,1,0xff586043);
            for(int i=0;i<4;i++)ln(-40+i*10,19,-40+i*10,47,0xff353e2d,3);
            ln(-110,0,-134,36,K,4);ln(-110,0,-97,38,K,4);bar(-113,-2,-105,6,1,B);
        }else if(n==2){
            poly(K,-25,12,-1,10,-3,39,-26,39);bar(-22,14,-6,35,1,S);
        }
        float l=n==8?-130:n==6?-95:n==4?-88:n==9?-84:-109;
        if(n!=5){
            float r=n==8?-57:-13;
            poly(K,l,-4,r,-5,r,14,l+12,14,l,7);
            poly(W,l+3,-2,r-2,-3,r-2,11,l+12,11,l+2,6);
            ln(l+6,1,r-5,1,L,2.5f);
            ln(l+14,7,r-9,7,D,1.2f);
            if(n==8)for(int i=0;i<11;i++)ln(l+10+i*5,-2,l+11+i*5,10,D,2);
            else{bar(l+12,-5,l+17,14,1,S);pin(l+25,6);}
        }
        boolean brass=n==3||n==4;
        action(-35,-19,55,16,brass);
        bar(-16,-9,26,3,3,K);ln(-12,-7,18,-7,M,2);
        ln(10,0,33,9,H,3.6f);dot(33,9,5,K);dot(32,8,3,brass?B:M);
        sight(39,-18);
        if(n==6){
            bar(-19,-36,-12,-18,1,K);bar(30,-36,37,-18,1,K);
            pipe(-55,66,-36,7);bar(-65,-48,-35,-24,2,K);bar(-62,-45,-39,-40,1,M);
            bar(49,-45,72,-27,2,S);bar(64,-45,68,-27,1,O);
            bar(6,-49,17,-40,1,K);dot(11,-36,7,M);pin(11,-36);
        }
        g.restore();
    }
    void weapon(int n,float x,float y,float scale,float kick){
        Canvas g=v.g;g.save();g.translate(x,y+kick*9);g.scale(scale,scale);
        boolean hand=n<2,wide=n==4,scope=n==6;
        float a=hand?15:wide?24:11;
        poly(K,-a,2,-a-7,51,-50,115,-79,185,79,185,50,115,a+7,51,a,2);
        if(!scope){bar(-3,-9,3,4,1,K);bar(-1.7f,-8,1.7f,-5,.8f,B);}
        for(int side=-1;side<=1;side+=2){
            g.save();g.scale(side,1);
            if(!hand){
                poly(D,a+2,32,a+10,40,63,131,86,184,57,184,18,82);
                poly(W,a+3,35,a+9,40,54,124,60,149,27,91);
                ln(a+6,41,47,113,L,2);
                if(n==8)for(int k=0;k<6;k++)ln(a+6+k*2,45+5*k,a+10+k*2,44+5*k,K,2);
            }
            poly(S,0,1,a-2,2,a+4,56,26,93,0,80);
            poly(M,1,2,a-4,2,a-2,45,1,42);
            ln(a-2,4,a+2,51,H,1.5f);
            if(wide){poly(K,0,2,2,3,3,51,0,52);ln(12,3,15,52,H,3);}
            if(n==5||n==9)for(int j=0;j<6;j++)ln(0,7+6*j,12+j*.4f,7+6*j,K,3);
            poly(K,0,47,23,47,38,90,46,162,0,176);
            poly(n==3?O:S,0,50,21,49,31,80,0,80);
            poly(n==3?B:M,0,51,18,51,21,58,0,58);
            poly(n==4||n==3?O:W,29,79,39,88,62,151,42,159);
            ln(33,85,47,139,L,2);
            if(n==1){
                dot(23,78,23,K);dot(23,78,19,S);dot(29,73,8,K);pin(29,73);pin(18,88);
            }
            if(hand){bar(8,38,24,53,2,K);bar(13,39,18,43,1,B);}
            g.restore();
        }
        bar(-28,74,28,143,4,K);bar(-24,79,24,134,3,S);
        for(int j=0;j<4;j++)ln(-17,90+8*j,17,90+8*j,K,3);
        if(scope){
            dot(0,42,43,K);v.circle(0,42,39,M,2);dot(0,42,33,0xff283c37);
            v.arc(0,42,28,214,92,0xff749282,4);v.target(0,42,18,B);
            bar(-7,-8,7,3,1,K);bar(39,36,50,48,2,K);
        }else if(n>=2&&!wide){v.arc(0,49,13,139,262,K,4);dot(0,48,2,B);}
        g.restore();
    }
}
