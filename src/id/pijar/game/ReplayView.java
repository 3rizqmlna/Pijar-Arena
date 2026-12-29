package id.pijar.game;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/** Tap to pause, drag horizontally to seek. No input frames are retained by the View. */
final class ReplayView extends View {
    private final FieldKit.Replay data;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int[] COLOR={0xff89cdff,0xffff9580,0xffae9aff,0xffffcb61,0xff58e5ce,0xffff8aca};
    private final float unit;
    private int frame;
    private long last;
    private boolean playing=true,dragged;
    private float down;
    ReplayView(Context c,FieldKit.Replay data){
        super(c);this.data=data;unit=getResources().getDisplayMetrics().density;
        setContentDescription("Peta relatif, ketuk untuk jeda dan geser untuk mencari waktu");
        setClickable(true);setMinimumHeight((int)(240*unit));
    }
    @Override protected void onMeasure(int width,int height){
        setMeasuredDimension(MeasureSpec.getSize(width),resolveSize((int)(370*unit),height));
    }
    @Override public boolean performClick(){
        super.performClick();playing=!playing;
        if(playing&&frame>=data.frames.size()-1)frame=0;
        last=0;invalidate();return true;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(data.frames.isEmpty())return false;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:down=e.getX();dragged=false;return true;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(e.getX()-down)>5*unit)dragged=true;
                if(dragged){
                    playing=false;
                    frame=Math.max(0,Math.min(data.frames.size()-1,Math.round(e.getX()*(data.frames.size()-1)/getWidth())));
                    invalidate();
                }return true;
            case MotionEvent.ACTION_UP:if(!dragged)performClick();return true;
            default:return true;
        }
    }
    @Override protected void onDraw(Canvas c){
        c.drawColor(0xff0b192b);
        int n=data.frames.size();if(n<2||frame>=n)return;
        long t=android.os.SystemClock.uptimeMillis();
        if(playing&&last>0&&t-last>=80){frame++;if(frame>=n-1){frame=n-1;playing=false;}last=t;}
        if(last==0)last=t;
        float x=getWidth()/2f,y=getHeight()/2f-5*unit;
        float span=Math.max(4*unit,Math.min(x-24*unit,y-29*unit)),scale=span/data.extent;
        p.setStrokeWidth(unit);p.setColor(0xff253956);
        for(int i=-4;i<=4;i++){float z=i*span/4;c.drawLine(x-span,y+z,x+span,y+z,p);c.drawLine(x+z,y-span,x+z,y+span,p);}
        p.setTextSize(12*unit);p.setTextAlign(Paint.Align.CENTER);p.setColor(Color.WHITE);
        c.drawText((playing?"Jeda":"Putar")+"    •    "+data.frames.get(frame)[12]/1000+" dtk    •    ±"+data.extent+" m",x,17*unit,p);
        for(int i=0;i<6;i++){
            int k=2*i;p.setStrokeWidth(2*unit);
            for(int j=Math.max(1,frame-11);j<=frame;j++){
                int[] a=data.frames.get(j-1),b=data.frames.get(j);
                if(a[k]==FieldKit.Replay.NONE||b[k]==FieldKit.Replay.NONE||b[12]-a[12]>1250)continue;
                p.setColor(COLOR[i]);p.setAlpha(180-(frame-j)*13);
                c.drawLine(x+a[k]*scale,y-a[k+1]*scale,x+b[k]*scale,y-b[k+1]*scale,p);
            }
            int[] row=data.frames.get(frame);if(row[k]==FieldKit.Replay.NONE)continue;
            float px=x+row[k]*scale,py=y-row[k+1]*scale;
            p.setColor(COLOR[i]);c.drawCircle(px,py,10*unit,p);p.setColor(0xff04142c);
            c.drawText("P"+(i+1),px,py+4*unit,p);
        }
        p.setColor(0xff92d0ff);p.setStrokeWidth(3*unit);
        c.drawLine(0,getHeight()-24*unit,getWidth()*frame/(n-1f),getHeight()-24*unit,p);
        c.drawText("Ketuk untuk "+(playing?"jeda":"putar")+"   •   Geser untuk mencari",x,getHeight()-7*unit,p);
        if(playing)postInvalidateDelayed(85);
    }
}
