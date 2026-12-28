package id.pijar.game;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.hardware.Camera;
import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorEvent;
import android.hardware.SensorManager;
import android.os.*;
import android.view.*;
import org.tensorflow.lite.Interpreter;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings("deprecation")
final class CameraFeed extends TextureView implements TextureView.SurfaceTextureListener {
    interface Listener {
        void cameraProblem(String s);
        void codeRead(String ip,String pin);
        void cameraReady();
        void signal(long elapsed);
    }
    private final Listener ui;
    private final HandlerThread capture=new HandlerThread("PijarCamera");
    private final HandlerThread inference=new HandlerThread("PijarVision");
    private final Handler devices,worker;
    private final AtomicBoolean busy=new AtomicBoolean();
    volatile boolean sun=true,eco;volatile int luma;private int meter=-1;
    volatile int desiredWidth=1280,detection=1;
    volatile Vision.Box target;
    final Focus.Signals signals=new Focus.Signals();
    volatile long sweepUntil;
    private final SensorManager motion;
    private final SensorEventListener turning=new SensorEventListener(){
        public void onAccuracyChanged(Sensor sensor,int accuracy){}
        public void onSensorChanged(SensorEvent e){
            float x=e.values[0],y=e.values[1],z=e.values[2];
            if(x*x+y*y+.3f*z*z>1.15f*1.15f){
                sweepUntil=SystemClock.uptimeMillis()+100;
                target=null;detected=null;
            }
        }
    };
    static final class Detection {
        final Vision view;final Vision.Box[] box;final Roster roster;final int generation;
        Detection(Vision v,Vision.Box[] b,Roster r,int gen){view=v;box=b;roster=r;generation=gen;}
    }
    volatile Detection detected;
    static final class Roster {
        final int mask,all,me;final boolean light;
        Roster(int mask,int all,int me,boolean light){this.mask=mask;this.all=all;this.me=me;this.light=light;}
    }
    volatile Roster roster=new Roster(0,0,-1,false);
    volatile long matchStart=-1;
    volatile boolean hasLamp,failedLamp;
    private boolean lit;
    void roster(int mask,int all,int me,boolean light){
        roster=new Roster(mask,all,me,light);signals.reset();target=null;detected=null;matchStart=-1;lamp(false);
    }
    void lamp(boolean on){
        if(on&&(!hasLamp||failedLamp))return;
        int request=generation;
        devices.post(()->{
            if(camera==null||request!=generation||lit==on)return;
            final Roster emitting=roster;
            long elapsed=SystemClock.uptimeMillis()-matchStart;
            if(on&&!Tracker.emit(emitting.me,emitting.all,elapsed))return;
            if(on&&(!roster.light||!live||matchStart<0||failedLamp))return;
            try{
                Camera.Parameters p=camera.getParameters();
                p.setFlashMode(on?Camera.Parameters.FLASH_MODE_TORCH:Camera.Parameters.FLASH_MODE_OFF);
                camera.setParameters(p);lit=on;
                if(on)post(()->{
                    if(request==generation&&roster==emitting&&matchStart>=0&&live)ui.signal(elapsed);
                });
                if(on)devices.postDelayed(()->{if(request==generation&&lit)lamp(false);},460);
            }catch(RuntimeException failure){
                hasLamp=false;failedLamp=true;
                if(!on){
                    releaseDevice();post(()->ui.cameraProblem("Senter gagal dimatikan. Buka ulang kamera."));
                }
            }
        });
    }
    volatile boolean live,analyze,scanning,modelReady;
    volatile long analyzedAt,frameAt;
    volatile float frameFov=0;volatile float imageRatio=.5625f;
    private boolean wanted,destroyed;
    private volatile int generation;
    private Camera camera;
    private Interpreter runner;
    private ByteBuffer model;
    private final ByteBuffer pixels=ByteBuffer.allocateDirect(320*320*3).order(ByteOrder.nativeOrder());
    private final float[][][] boxes=new float[1][25][4];
    private final float[][] labels=new float[1][25], scores=new float[1][25];
    private final float[] count=new float[1];
    private final Map<Integer,Object> outputs=new HashMap<>();
    private final QRCodeReader reader=new QRCodeReader();
    private int rotation;
    volatile int screenAngle=-1;
    volatile int zoom=1;
    void magnify(int scale){
        if(scale==zoom)return;
        zoom=scale;target=null;updateScale();
    }
    private int angle(){return getDisplay()==null?0:getDisplay().getRotation()*90;}
    void adjustRotation(){
        if(!wanted||destroyed||!isAvailable())return;
        if(screenAngle!=angle())open();else updateScale();
    }
    CameraFeed(Context context,Listener callbacks){
        super(context);ui=callbacks;motion=(SensorManager)context.getSystemService(Context.SENSOR_SERVICE);
        capture.start();inference.start();
        devices=new Handler(capture.getLooper());worker=new Handler(inference.getLooper());
        outputs.put(0,boxes);outputs.put(1,labels);outputs.put(2,scores);outputs.put(3,count);
        setSurfaceTextureListener(this);
    }
    private void init()throws IOException {
        if(runner!=null)return;
        try(AssetFileDescriptor fd=getContext().getAssets().openFd("detect.tflite");
            FileInputStream is=new FileInputStream(fd.getFileDescriptor())){
            model=is.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),fd.getDeclaredLength());
        }
        runner=new Interpreter(model,new Interpreter.Options().setNumThreads(3));
        runner.allocateTensors();
        modelReady=true;
    }
    void start(){
        if(wanted||destroyed)return;wanted=true;
        if(isAvailable())open();
    }
    void stop(){
        wanted=false;generation++;clear();devices.post(this::releaseDevice);
    }
    private void clear(){
        live=false;target=null;detected=null;analyzedAt=frameAt=0;
    }
    private void releaseDevice(){
        if(motion!=null)motion.unregisterListener(turning);
        Camera c=camera;camera=null;lit=false;hasLamp=false;
        if(c!=null){
            try{c.setPreviewCallbackWithBuffer(null);c.stopPreview();}catch(RuntimeException ignored){}
            try{c.release();}catch(RuntimeException ignored){}
        }
    }
    void shutdown(){
        destroyed=true;stop();
        worker.post(()->{if(runner!=null)runner.close();runner=null;model=null;inference.quitSafely();});
        devices.post(()->capture.quitSafely());
    }
    void updateScale(){
        int w=getWidth(),h=getHeight();if(w==0||h==0)return;
        float role=imageRatio*h/w;
        Matrix matrix=new Matrix();matrix.setScale(zoom*Math.max(1,role),zoom*Math.max(1,1/role),w*.5f,h*.5f);
        setTransform(matrix);
    }
    @Override public void onSurfaceTextureAvailable(SurfaceTexture st,int w,int h){if(wanted&&!destroyed)open();}
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st,int w,int h){adjustRotation();}
    @Override public void onSurfaceTextureUpdated(SurfaceTexture st){}
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st){
        generation++;clear();devices.post(this::releaseDevice);return true;
    }
    private void open(){
        final int gen=++generation;
        final SurfaceTexture output=getSurfaceTexture();
        if(output==null||!wanted)return;
        final int screen=angle();screenAngle=screen;
        clear();
        devices.post(()->{
            if(gen!=generation)return;
            releaseDevice();
            try{
                int id=-1;Camera.CameraInfo ci=new Camera.CameraInfo();
                for(int i=0;i<Camera.getNumberOfCameras();i++){
                    Camera.getCameraInfo(i,ci);if(ci.facing==Camera.CameraInfo.CAMERA_FACING_BACK){id=i;break;}
                }
                if(id<0)throw new IOException("rear camera absent");
                Camera c=Camera.open(id);camera=c;
                if(gen!=generation){releaseDevice();return;}
                rotation=(ci.orientation-screen+360)%360;
                Camera.Parameters par=c.getParameters();
                Camera.Size chosen=par.getPreviewSize();double least=999;
                for(Camera.Size s:par.getSupportedPreviewSizes()){
                    double cost=2*Math.abs(Math.log(s.width/(double)desiredWidth))+4*Math.abs(s.width/(double)s.height-16.0/9);
                    if(cost<least){chosen=s;least=cost;}
                }
                par.setPreviewSize(chosen.width,chosen.height);par.setPreviewFormat(ImageFormat.NV21);
                List<String> focus=par.getSupportedFocusModes();
                if(focus!=null&&focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))par.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
                else if(focus!=null&&focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO))par.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO);
                List<String> flash=par.getSupportedFlashModes();
                hasLamp=flash!=null&&flash.contains(Camera.Parameters.FLASH_MODE_TORCH)&&flash.contains(Camera.Parameters.FLASH_MODE_OFF);
                if(hasLamp)par.setFlashMode(Camera.Parameters.FLASH_MODE_OFF);
                c.setParameters(par);c.setDisplayOrientation(rotation);
                Camera.Parameters currentParams=c.getParameters();Camera.Size res=currentParams.getPreviewSize();
                try{frameFov=Vision.verticalAngle(currentParams.getHorizontalViewAngle(),currentParams.getVerticalViewAngle(),res.width,res.height,rotation);}catch(RuntimeException unavailable){frameFov=0;}
                Vision v=new Vision(res.width,res.height,rotation);
                final int rot=rotation;
                final Vision[] crops={v,null,null};
                Focus tracker=new Focus();final Roster[] last={null};final int[] lastZoom={0};final long[] lastSample={0};
                imageRatio=rotation%180==0?res.width/(float)res.height:res.height/(float)res.width;
                post(()->{if(gen==generation)updateScale();});
                c.setPreviewTexture(output);
                c.setErrorCallback((error,src)->{if(gen==generation)post(()->{if(gen==generation)ui.cameraProblem("Koneksi kamera terputus.");});});
                for(int i=0;i<3;i++)c.addCallbackBuffer(new byte[res.width*res.height*3/2]);
                c.setPreviewCallbackWithBuffer((data,source)->{
                    if(data==null||gen!=generation||source!=camera)return;
                    long now=SystemClock.uptimeMillis();frameAt=now;
                    if(data.length>=res.width*res.height){
                        int sum=0;
                        for(int gy=1;gy<32;gy+=2)for(int gx=1;gx<48;gx+=2)
                            sum+=data[(gy*res.height/32)*res.width+gx*res.width/48]&255;
                        luma=sum/384;meter=meter<0?luma:(3*meter+luma+2)/4;
                    }
                    if(!live){live=true;post(()->{if(gen==generation)ui.cameraReady();});}
                    boolean qr=scanning;
                    Roster state=roster;int z=zoom;long start=matchStart;
                    Detection d=detected;
                    if(!qr&&now<sweepUntil){target=null;tracker.reset();}
                    if(!qr&&analyze&&d!=null&&now>=sweepUntil&&d.generation==gen&&d.roster==state&&d.view.zoom==z&&now-lastSample[0]>=45){
                        if(last[0]!=state||lastZoom[0]!=z){tracker.reset();last[0]=state;lastZoom[0]=z;}
                        lastSample[0]=now;
                        Vision.Box current=tracker.update(d.view,d.box,data,state.mask,state.all,state.me,start,state.light,now,luma>=155,signals);
                        if(gen==generation&&z==zoom&&roster==state)target=current;
                    }
                    if((!qr&&!analyze)||now-analyzedAt<(qr?135:eco||detection==0?108:detection==2?48:64)||!busy.compareAndSet(false,true)){
                        try{source.addCallbackBuffer(data);}catch(RuntimeException ignored){}
                        return;
                    }
                    final int lightLevel=state.light||!sun||meter<0?128:meter;
                    worker.post(()->{
                        try{
                            if(gen!=generation)return;
                            if(qr){scan(data,v,gen);}
                            else{
                                init();
                                int k=z==4?2:z==2?1:0;
                                if(crops[k]==null)crops[k]=new Vision(v.width,v.height,rot,z);
                                Vision view=crops[k];
                                view.convert(data,pixels,lightLevel);runner.runForMultipleInputsOutputs(new Object[]{pixels},outputs);
                                Vision.Box[] found=view.people(boxes[0],labels[0],scores[0],(int)count[0],now);
                                if(z==1&&!state.light&&!eco&&detection>0&&state.me>=0&&Vision.openCenter(found)&&
                                   SystemClock.uptimeMillis()-now<94&&now>=sweepUntil){
                                    if(crops[1]==null)crops[1]=new Vision(v.width,v.height,rot,2);
                                    Vision crop=crops[1];crop.convert(data,pixels,lightLevel);
                                    runner.runForMultipleInputsOutputs(new Object[]{pixels},outputs);
                                    Vision.Box[] refined=Vision.refine(found,crop.people(boxes[0],labels[0],scores[0],(int)count[0],now));
                                    if(refined.length>0&&refined[0].refined&&view.blocksCrop(refined[0]))
                                        refined[0].crowded=true;
                                    found=refined;
                                }
                                if(state.me>=0)for(Vision.Box person:found)
                                    if(person.onTarget())person.shirt=view.shirt(data,person);
                                if(gen==generation&&z==zoom&&roster==state&&now>=sweepUntil)detected=new Detection(view,found,state,gen);
                            }
                            if(gen==generation)analyzedAt=now;
                        }catch(Exception|LinkageError e){
                            analyze=false;scanning=false;
                            post(()->{if(gen==generation)ui.cameraProblem("Detektor gagal dimuat. Coba buka ulang game.");});
                        }finally{
                            busy.set(false);
                            devices.post(()->{if(gen==generation&&source==camera)try{source.addCallbackBuffer(data);}catch(RuntimeException ignored){}});
                        }
                    });
                });
                c.startPreview();
                if(motion!=null&&analyze){
                    Sensor gyro=motion.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
                    if(gyro!=null)motion.registerListener(turning,gyro,SensorManager.SENSOR_DELAY_GAME,devices);
                }
            }catch(Exception e){
                releaseDevice();post(()->{if(gen==generation)ui.cameraProblem("Tidak bisa membuka kamera belakang. Tutup aplikasi lain yang memakai kamera.");});
            }
        });
    }
    private void scan(byte[] data,Vision v,int gen){
        int span=Math.min(v.width,v.height);
        try{
            PlanarYUVLuminanceSource image=new PlanarYUVLuminanceSource(data,v.width,v.height,(v.width-span)/2,(v.height-span)/2,span,span,false);
            Result r=reader.decode(new BinaryBitmap(new HybridBinarizer(image)));
            String decoded=r.getText();
            if(decoded.startsWith("PIJAR11@")||decoded.startsWith("PIJAR1B@")||decoded.startsWith("PIJAR1C@")){
                post(()->{if(gen==generation&&scanning)ui.codeRead("OLD","");});return;
            }
            String[] nearby=Nearby.decode(decoded);
            if(nearby!=null){
                post(()->{if(gen==generation&&scanning)ui.codeRead("NEAR/"+nearby[0],nearby[1]);});return;
            }
            if(decoded.startsWith("PIJAR1D@ONLINE#")&&Online.valid(decoded.substring(15))){
                post(()->{if(gen==generation&&scanning)ui.codeRead("ONLINE",decoded.substring(15));});return;
            }
            if(!decoded.matches("PIJAR1D@([0-9]{1,3}\\.){3}[0-9]{1,3}#[0-9]{4}"))return;
            String[] fields=decoded.substring(8).split("#");
            post(()->{if(gen==generation&&scanning){ui.codeRead(fields[0],fields[1]);}});
        }catch(ReaderException|IllegalArgumentException ignored){}finally{reader.reset();}
    }
}
