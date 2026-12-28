package id.pijar.game;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.opengl.*;
import android.os.*;
import android.view.TextureView;
import java.io.*;
import java.nio.*;
import static android.opengl.GLES20.*;
import static android.opengl.EGL14.*;

/** Transparent GL layer between the camera preview and Android Canvas controls. */
final class ArmView extends TextureView implements TextureView.SurfaceTextureListener {
    private final HandlerThread driver=new HandlerThread("PijarRenderer");
    private final Handler worker;
    private EGLDisplay display=EGL_NO_DISPLAY;
    private EGLContext context=EGL_NO_CONTEXT;
    private EGLSurface surface=EGL_NO_SURFACE;
    private final int[] buffers=new int[6],length=new int[6];
    volatile int skin;
    volatile boolean preview;
    volatile float azimuth=1.32f,tilt=.16f;
    private float pivotX,pivotY,pivotZ,span;
    private void measureModel(){
        float x=Float.MAX_VALUE,y=x,z=x,X=-x,Y=-x,Z=-x;
        for(int i=0;i<4;i++){
            Arms.Mesh mesh=loaded.group[i];
            for(int j=0;j<mesh.used;j+=7){
                float[] d=mesh.data;
                x=Math.min(x,d[j]);X=Math.max(X,d[j]);
                y=Math.min(y,d[j+1]);Y=Math.max(Y,d[j+1]);
                z=Math.min(z,d[j+2]);Z=Math.max(Z,d[j+2]);
            }
        }
        pivotX=(x+X)/2;pivotY=(y+Y)/2;pivotZ=(z+Z)/2;
        span=Math.max(1,(float)Math.sqrt((X-x)*(X-x)+(Y-y)*(Y-y)+(Z-z)*(Z-z)));
    }
    private void showroom(int w,int h){
        float aspect=w/(float)h;
        Matrix.orthoM(pose.lens,0,-span*.56f,span*.56f,-span*.56f/aspect,span*.56f/aspect,.1f,span*5);
        float[] root=pose.part[0];
        Matrix.setIdentityM(root,0);Matrix.translateM(root,0,0,0,-span*2);
        Matrix.rotateM(root,0,(float)Math.toDegrees(tilt),1,0,0);
        Matrix.rotateM(root,0,(float)Math.toDegrees(azimuth),0,1,0);
        Matrix.translateM(root,0,-pivotX,-pivotY,-pivotZ);
        for(int i=1;i<4;i++)System.arraycopy(root,0,pose.part[i],0,16);
    }
    private int shader,uPose,uLens,uFlash,uSkin;
    private Arms loaded;
    private final Pose pose=new Pose();
    private boolean dead,queued;
    private int width,height,index;
    private float tm,kick,progress,drop;
    private long lastFrame;
    volatile boolean ready,failed;
    ArmView(Context a){
        super(a);
        driver.start();worker=new Handler(driver.getLooper());
        setOpaque(false);setSurfaceTextureListener(this);
        setVisibility(INVISIBLE);
    }
    @Override public void onSurfaceTextureAvailable(SurfaceTexture texture,int w,int h){
        if(dead)return;
        failed=false;ready=false;
        worker.post(()->{
            release();
            try{
                display=eglGetDisplay(EGL_DEFAULT_DISPLAY);
                int[] v=new int[2];
                check(eglInitialize(display,v,0,v,1));
                int[] opts={EGL_SURFACE_TYPE,EGL_WINDOW_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,
                    EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_ALPHA_SIZE,8,EGL_DEPTH_SIZE,16,EGL_NONE};
                EGLConfig[] configs=new EGLConfig[1];
                check(eglChooseConfig(display,opts,0,configs,0,1,v,0)&&v[0]>0);
                context=eglCreateContext(display,configs[0],EGL_NO_CONTEXT,new int[]{EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE},0);
                check(context!=EGL_NO_CONTEXT);
                surface=eglCreateWindowSurface(display,configs[0],texture,new int[]{EGL_NONE},0);
                check(surface!=EGL_NO_SURFACE&&eglMakeCurrent(display,surface,surface,context));
                glClearColor(0,0,0,0);glClear(GL_COLOR_BUFFER_BIT);check(eglSwapBuffers(display,surface));
                shader=glCreateProgram();
                attach(GL_VERTEX_SHADER,"arms.vert");attach(GL_FRAGMENT_SHADER,"arms.frag");
                glBindAttribLocation(shader,0,"point");glBindAttribLocation(shader,1,"normal");glBindAttribLocation(shader,2,"material");
                glLinkProgram(shader);glGetProgramiv(shader,GL_LINK_STATUS,v,0);
                if(v[0]==0)throw new IOException(glGetProgramInfoLog(shader));
                glUseProgram(shader);glEnable(GL_DEPTH_TEST);
                glGenBuffers(6,buffers,0);
                for(int i=0;i<3;i++)glEnableVertexAttribArray(i);
                uPose=glGetUniformLocation(shader,"pose");uLens=glGetUniformLocation(shader,"lens");uFlash=glGetUniformLocation(shader,"flash");uSkin=glGetUniformLocation(shader,"skin");
                check(uPose>=0&&uLens>=0&&uFlash>=0);
                ready=true;android.util.Log.i("Pijar3D","GL layer ready");
            }catch(Exception ex){fault(ex);}
        });
    }
    private void fault(Exception ex){failed=true;android.util.Log.w("Pijar3D","GL unavailable",ex);release();}
    void check(boolean ok){if(!ok)throw new IllegalStateException("EGL "+eglGetError());}
    private void attach(int type,String name)throws IOException{
        StringBuilder s=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(getContext().getAssets().open(name),"UTF-8"))){
            for(String row;(row=r.readLine())!=null;)s.append(row).append('\n');
        }
        int sh=glCreateShader(type);glShaderSource(sh,s.toString());glCompileShader(sh);
        int[] ok=new int[1];glGetShaderiv(sh,GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0)throw new IOException(glGetShaderInfoLog(sh));
        glAttachShader(shader,sh);glDeleteShader(sh);
    }
    void load(int k){
        loaded=new Arms(k);if(preview)measureModel();
        for(int i=0;i<6;i++){
            Arms.Mesh m=loaded.group[i];length[i]=m.used/7;
            if(m.used==0)continue;
            FloatBuffer f=ByteBuffer.allocateDirect(m.used*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            f.put(m.data,0,m.used).position(0);
            glBindBuffer(GL_ARRAY_BUFFER,buffers[i]);glBufferData(GL_ARRAY_BUFFER,m.used*4,f,GL_STATIC_DRAW);
            m.data=null;
        }
        android.util.Log.i("Pijar3D","Model "+k+" ready");
    }
    // Never enqueue a backlog of frames, even on slow devices.
    volatile int delay=14;
    synchronized void submit(int k,float time,float recoil,float reload,float lower){
        if(dead||!ready||getWidth()<1||getHeight()<1)return;
        long t=SystemClock.uptimeMillis();
        if(t-lastFrame<delay&&reload==0&&recoil==0&&lower==0)return;
        lastFrame=t;index=k;tm=time;kick=recoil;progress=reload;drop=lower;width=getWidth();height=getHeight();
        if(!queued){queued=true;worker.post(draw);}
    }
    private final Runnable draw=()->{
        int k,w,h;float t,r,d,shot;
        synchronized(this){queued=false;k=index;t=tm;r=progress;d=drop;shot=kick;w=width;h=height;}
        if(!ready||surface==EGL_NO_SURFACE)return;
        try{
            if(loaded==null||loaded.id!=k)load(k);
            if(preview)showroom(w,h);else pose.set(w,h,loaded,t,shot,r,d);
            glViewport(0,0,w,h);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
            glUniform1f(uSkin,skin);glUniform1f(uFlash,shot);glUniformMatrix4fv(uLens,1,false,pose.lens,0);
            for(int i=0;i<(preview?4:6);i++)if(length[i]>0){
                glUniformMatrix4fv(uPose,1,false,pose.part[i],0);
                glBindBuffer(GL_ARRAY_BUFFER,buffers[i]);
                glVertexAttribPointer(0,3,GL_FLOAT,false,28,0);
                glVertexAttribPointer(1,3,GL_FLOAT,false,28,12);
                glVertexAttribPointer(2,1,GL_FLOAT,false,28,24);
                glDrawArrays(GL_TRIANGLES,0,length[i]);
            }
            check(glGetError()==GL_NO_ERROR);
            check(eglSwapBuffers(display,surface));
        }catch(Exception ex){fault(ex);}
    };
    private void release(){
        ready=false;loaded=null;
        if(display!=EGL_NO_DISPLAY){
            if(context!=EGL_NO_CONTEXT&&context.equals(eglGetCurrentContext())){
                glDeleteBuffers(6,buffers,0);
                if(shader!=0)glDeleteProgram(shader);
            }
            eglMakeCurrent(display,EGL_NO_SURFACE,EGL_NO_SURFACE,EGL_NO_CONTEXT);
            if(surface!=EGL_NO_SURFACE)eglDestroySurface(display,surface);
            if(context!=EGL_NO_CONTEXT)eglDestroyContext(display,context);
            eglTerminate(display);
        }
        shader=0;display=EGL_NO_DISPLAY;surface=EGL_NO_SURFACE;context=EGL_NO_CONTEXT;
    }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture t){
        ready=false;
        if(dead)return true;
        worker.post(()->{release();t.release();});return false;
    }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){lastFrame=0;}
    @Override public void onSurfaceTextureUpdated(SurfaceTexture t){}
    void shutdown(){dead=true;worker.post(()->{release();driver.quitSafely();});}
}
