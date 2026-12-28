package id.pijar.game;

/** One optional walking task per 20 s window. No location API or raw samples on the wire. */
final class Trail {
    static final int PERIOD=20000, MIN_STEP=310;
    static final int[] GOALS={6,8,10};
    static final String[] AWARD={"+12 HP","Benteng 4 dtk","Pasok 1 alat"};
    int window=-1,steps,air;
    boolean sent,done,clearing,high;
    long last,started,previous;
    float base;
    int goal(){return target(window);}
    static int target(int j){return GOALS[Math.max(0,j)%3];}
    void reset(){steps=air=0;window=-1;sent=done=clearing=false;pause();}
    void pause(){previous=started=last=0;high=false;base=9.81f;}
    void change(int elapsed){
        int n=elapsed/PERIOD;
        if(window!=n){window=n;steps=0;sent=done=false;}
    }
    boolean foot(long t,float x,float y,float z){
        float m=(float)Math.sqrt(x*x+y*y+z*z);
        if(previous==0||t-previous>550){pause();previous=t;return false;}
        if(t<=previous)return false;
        float weight=Math.min(.36f,(t-previous)*.004f);
        previous=t;
        float d=m-base;base+=weight*d;
        if(m<4||m>20){high=false;started=0;return false;}
        if(d>1.08f&&!high){high=true;started=t;}
        if(!high||d>.08f)return false;
        high=false;
        long width=t-started;
        if(width<32||width>390||t-last<MIN_STEP)return false;
        last=t;return true;
    }
    static String reward(int kind){
        return kind==0?"Pulih  •  Hingga +12 HP":kind==1?"Benteng  •  4 detik":"Pasok  •  Satu alat kembali";
    }
}
