package id.pijar.game;

/** Lightweight motion game. No position, orientation or raw accelerometer sample is transmitted. */
final class Escape {
    static final int STEPS=14, TAPS=6, TIME=14000, MIN_GAP=850;
    long started,stepAt,tapAt;
    int steps,taps;
    float gravity;
    boolean peak;
    void reset(long t){
        started=t;stepAt=t;tapAt=t-MIN_GAP;steps=taps=0;gravity=9.81f;peak=false;
    }
    boolean motion(long t,float x,float y,float z){
        float m=(float)Math.sqrt(x*x+y*y+z*z);
        float d=m-gravity;gravity+=.10f*d;
        if(d<.32f)peak=false;
        if(d<1.24f||m>22||peak||t-stepAt<285||steps>=STEPS)return false;
        peak=true;stepAt=t;steps++;return true;
    }
    boolean tap(long t,int side){
        if(t-tapAt<MIN_GAP||side!=(taps&1)||taps>=TAPS)return false;
        tapAt=t;taps++;return true;
    }
}
