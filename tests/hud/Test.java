package id.pijar.game;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
class Safe {static void get(View view,Rect r){}}
class Rect{int left,right,top,bottom;}
class MainActivity {
    int gunIndex=6,choice=0,orient=0;
    int zoom=1,bag=15,skill=0,grenade=0,healthKit=0;
    int[] healing=new int[6],incomingType=new int[6];
    long throwAt=-10000,burstAt=-10000; int throwKind,throwTarget=-1;
    long cooldown=0,medAt=-9000,blastAt=-9000,lastUse=-9000;
    boolean skills=true,preparing,blastBlocked,failed;
    long[] stockAt=new long[4],jamEnd=new long[6],smokeEnd=new long[6],armorEnd=new long[6],clearEnd=new long[6],guardEnd=new long[6],fuseEnd=new long[6];
    MainActivity arms=this;
    boolean smoke(){return smokeEnd[0]>time();}boolean jammed(){return jamEnd[0]>time();}
    boolean impaired(){return smoke()||jammed()||blind();}boolean guarded(int i){return guardEnd[i]>time();}
    boolean enabled(){return screen==Screen.PRACTICE||skills&&!hazard();}
    void submit(int gun,float t,float k,float r,float d){}
    static String[] SKILL=Room.SKILL;
    boolean lock=false;
    long tick=2517;
    // Shared with the renderer.
    final Deck[] layouts={new Deck(),new Deck()};
    final Trail trail=new Trail();
    boolean walking,draftWalking,noSensor,editHud;
    long practiceStart,lastWalkRequest;
    int elapsedWalk(){return (int)(screen==Screen.PRACTICE?time()-practiceStart:duration-left());}
    boolean mission(){return screen==Screen.PRACTICE||screen==Screen.BATTLE&&walking;}
    int mode,limit,duration=60000,revision,aimed=-1,winner=-1,roster;
    int draftMode,draftLife,draftDuration;
    int opacity=35,brightness=100,buttonSize=100,sight;
    boolean leftHand,showLabels=true,showWeapon=true;
    final long[] blindEnd=new long[6],stallEnd=new long[6];
    long trainingRocket,deathUntil;
    int killer=-1;
    boolean blind(){return blindEnd[me()]>time();}
    boolean stalled(){return stallEnd[id]>time();}
    boolean defeated(){
        return screen==Screen.BATTLE&&(out()||safe[me()]>0||time()<deathUntil)||
               screen==Screen.RESULTS&&time()<deathUntil;
    }
    boolean identifying,editing,tuning,draftSkills;
    final int[] lives=new int[6],ko=new int[6],teamKo=new int[2],teamScore=new int[2];
    int slot(int i){return Room.slot(mode,i);}
    int me(){return slot(id);}
    boolean out(){return screen==Screen.BATTLE&&hp[me()]<=0;}
    boolean strictDuel,draftDuel,online=true,consent,lit;
    long nextSync;
    final Tracker.Sync sync=new Tracker.Sync();
    boolean needsLight(){return strictDuel||Integer.bitCount(mask)>2;}
    boolean linked(){return consent&&sync.valid(time())&&time()-lastSnapshot<1350&&feed.hasLamp;}
    boolean available(){return feed.hasLamp&&!feed.failedLamp;}
    final Escape escape=new Escape();
    Vision.Box aimBox;
    long rocketEnd;
    int rocketFrom=-1;
    boolean dodged;
    boolean incoming(){return rocketEnd>time();}
    boolean duel(){return !strictDuel&&Integer.bitCount(roster)==2&&roster==mask;}
    boolean friend(){return aimed>=0&&aimed!=id&&!Room.enemy(mode,id,aimed);}
    boolean canTarget(int k){return k>=0&&k<6&&(mask&(1<<k))!=0&&Room.enemy(mode,id,k)&&hp[slot(k)]>0;}
    int other(){return screen==Screen.PRACTICE?1:canTarget(aimed)?slot(aimed):me();}
    boolean centered(){return aimBox!=null&&aimBox.confidence>0&&aimBox.onTarget()&&!aimBox.crowded;}
    void refreshAim(){
        int prior=aimed;
        aimed=-1;
        Vision.Box b=feed.target;
        aimBox=feed.live&&b!=null&&time()-b.stamp<350?b:null;
        if(screen!=Screen.BATTLE)return;
        if(centered()&&b.steady){
            int k=duel()?Integer.numberOfTrailingZeros(mask&~(1<<id)):linked()?b.id:Tracker.NONE;
            if(k>=0&&k<6&&k!=id&&(mask&(1<<k))!=0)aimed=k;
        }
        if(prior>=0&&prior!=aimed)trigger=false;
    }
    boolean winnerIsMe(){return winner==(mode==Room.FFA?id:id&1);}
    String player(int k){return "P"+(k+1);}
    boolean choosing=false;
    Gun gun(){return Gun.ALL[gunIndex];}
    boolean nearHuman(){return lock;}
    enum Screen{HOME, GUIDE,SCAN, CONNECT, ROOM, BATTLE,RESULTS,PRACTICE}
    Screen screen;long lastShot=-10000,toastEnd,flash,lastDamage,feedback,charging,lastSnapshot=2331;
    boolean muted,background,destroyed,trigger;
    int id,mask=3,ready=2,personal=170,clip=4,tagValue;
    int[] score={170,70,130,215,10,110},hp={80,60,38,62,0,100},safe=new int[6];String notice="",detectorError="",address="192.168.43.124",pin="1234";
    String[] addresses={"",""};
    long time(){return tick;}
    Assets getAssets(){return new Assets();}
    void vibrate(int x){}void sound(String s){}void persistDeck(){}void act(String s){}
    boolean inPlay(){return screen==Screen.PRACTICE||screen==Screen.BATTLE;}void play(){}boolean cameraHealthy(){return true;}
    boolean canStart(){return teamsOk()&&ready==mask;}
    boolean onHuman(){return lock;}
    long leftInFilm=102000;long left(){return leftInFilm;}
    int screenAngle=0;MainActivity feed=this;boolean live=true,hasLamp=true,failedLamp=false;float frameFov=40,imageRatio=.5625f;
    int luma=124;Vision.Box target=new Vision.Box(.3f,.29f,.74f,.71f,.8f,2500);
    com.google.zxing.common.BitMatrix qr=Code.generate(address,pin);
}
class MotionEvent{
    static final int ACTION_DOWN=0,ACTION_MOVE=2,ACTION_UP=1,ACTION_POINTER_UP=6,ACTION_CANCEL=3;
    float x,y;int action;
    MotionEvent(int a,float x,float y){action=a;this.x=x;this.y=y;}
    int getActionIndex(){return 0;}int getActionMasked(){return action;}int getPointerId(int i){return 0;}
    int findPointerIndex(int i){return 0;}float getX(int i){return x;}float getY(int i){return y;}
}
class View{
    public boolean onTouchEvent(MotionEvent m){return true;}void invalidate(){}
    static int width=390,height=842;
    View(Object a){}void setClickable(boolean b){}void setFocusable(boolean b){}void setContentDescription(String d){}void postInvalidateDelayed(int d){}protected void onDraw(Canvas g){}
    int getWidth(){return width;}int getHeight(){return height;}
}
class RectF{float x,y,w,h;void set(float x,float y,float r,float b){this.x=x;this.y=y;w=r-x;h=b-y;}void setEmpty(){x=y=w=h=0;}boolean contains(float l,float t){return l>=x&&l<x+w&&t>=y&&t<y+h;}}
class Path extends Path2D.Float {void rewind(){reset();}void close(){closePath();}}
class Typeface{static final int NORMAL=0;Font f=new Font("SansSerif",0,12);static Typeface create(String font,int s){return new Typeface();}static Typeface createFromAsset(Object a,String n){Typeface f=new Typeface();try{f.f=Font.createFont(0,new File("assets/"+n));}catch(Exception e){throw new RuntimeException(e);}return f;}}
class Shader{enum TileMode{CLAMP} java.awt.Paint p;}
class RadialGradient extends Shader{RadialGradient(float x,float y,float r,int a,int b,TileMode m){p=new RadialGradientPaint(x,y,r,new float[]{0,1},new Color[]{new Color(a,true),new Color(b,true)});}}
class LinearGradient extends Shader{LinearGradient(float x,float y,float r,float b,int a,int c,TileMode m){p=new GradientPaint(x,y,new Color(a,true),r,b,new Color(c,true));}}
class Paint{
    enum Style{STROKE,FILL} enum Cap{ROUND} enum Join{ROUND} enum Align{CENTER,LEFT,RIGHT}
    static final int ANTI_ALIAS_FLAG=1;java.awt.Paint px;Typeface f;Font font;Align al;float sz=10,line;
    Paint(int i){}void setShadowLayer(float t,int x,int y,int c){}void clearShadowLayer(){}
    void setShader(Shader s){if(s!=null)px=s.p;}void setColor(int i){px=new Color(i,true);}
    void setStrokeWidth(float i){line=i;}void setStrokeJoin(Join j){}void setStrokeCap(Cap c){}void setStyle(Style s){}
    void setTextAlign(Align a){al=a;}void setTypeface(Typeface t){f=t;}
    void setTextSize(float s){font=f.f.deriveFont(s);sz=s;}
    void setFilterBitmap(boolean b){}
    float measureText(String s){return (float)font.getStringBounds(s,new java.awt.font.FontRenderContext(null,true,true)).getWidth();}
    float ascent(){return -.93f*sz;}float descent(){return .24f*sz;}
}
class Assets{InputStream open(String name)throws IOException{return new FileInputStream("assets/"+name);}}
class Bitmap{BufferedImage img;}
class BitmapFactory{static Bitmap decodeStream(InputStream s)throws IOException{Bitmap b=new Bitmap();b.img=ImageIO.read(s);return b;}}
class Canvas{
    // Procedural practice field solely for desktop HUD tests, never packaged in the APK.
    static BufferedImage field;
    static void landscape(MainActivity a,int frame){
        a.frameFov=55;a.imageRatio=16f/9;a.screenAngle=90;
        double t=frame*.05;
        double pitch=Math.toRadians(18+12*(.5-.5*Math.cos(t*1.05)));
        double yaw=Math.toRadians(-90+14*Math.sin(t*1.2));
        double co=Math.cos(yaw),si=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch);
        float[] rot={(float)(-si*sp),(float)co,(float)(-si*cp),
                     (float)(-co*sp),(float)-si,(float)(-co*cp),
                     (float)-cp,0,(float)sp};
        a.day.ground.sample(rot,0,4,a.tick);
        int w=View.width,h=View.height;
        if(field==null)field=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        double f=Math.max(h,w/(double)a.imageRatio)*.5/Math.tan(Math.toRadians(a.frameFov*.5));
        double offset=Math.max(0,Math.min(6,(frame-30)/10.))*Daylight.STEP;
        int[] rgb=((java.awt.image.DataBufferInt)field.getRaster().getDataBuffer()).getData();
        for(int y=0;y<h;y++){
            double v=(y-h*.5)/f,down=sp+v*cp,forward=cp-v*sp;
            for(int x=0;x<w;x++){
                double u=(x-w*.5)/f;
                int shade;
                if(down<.035){
                    shade=down<.005?0xffc6e2e8:0xff496556;
                }else{
                    double k=1.45/down,e=offset+(forward*si+u*co)*k,n=(forward*co-u*si)*k;
                    int hash=((int)Math.floor(e*63)*713819)^(73471*(int)Math.floor(n*64));
                    int grain=((hash^(hash>>>11))&15)-7;
                    double d=Math.abs(Math.hypot(e+3,n+2)-3.2);
                    boolean stripe=d<.037||Math.abs(e+3)<.04||Math.abs(n+6)<.05||Math.abs(n-6)<.05;
                    int b=grain+(((int)Math.floor(e/2.5)&1)*10)+(int)Math.min(33,k*1.65);
                    shade=stripe?0xffced9c7:0xff000000|((42+b)<<16)|((93+b)<<8)|(59+b);
                }
                rgb[y*w+x]=shade;
            }
        }
    }

    void drawBitmap(Bitmap b,Object unused,RectF r,Paint p){g.drawImage(b.img,(int)r.x,(int)r.y,(int)r.w,(int)r.h,null);}
    Graphics2D g;Stack<AffineTransform> stack=new Stack<>();Canvas(BufferedImage img){g=img.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);drawColor(0xff858a8c);if(field!=null)g.drawImage(field,0,0,null);}
    void save(){stack.push(g.getTransform());}void restore(){g.setTransform(stack.pop());}void scale(float x,float y){g.scale(x,y);}void translate(float x,float y){g.translate(x,y);}void rotate(float r){g.rotate(Math.toRadians(r));}
    void drawColor(int c){g.setColor(new Color(c,true));g.fillRect(-3000,-3000,6000,6000);}
    void draw(Shape s,Paint p){g.setPaint(p.px);if(p.line>0){g.setStroke(new BasicStroke(p.line,1,1));g.draw(s);}else g.fill(s);}
    void drawLine(float x,float y,float r,float b,Paint p){draw(new Line2D.Float(x,y,r,b),p);}
    void drawRoundRect(float x,float y,float r,float b,float z,float a,Paint p){draw(new RoundRectangle2D.Float(x,y,r-x,b-y,z*2,2*a),p);}
    void drawRect(float x,float y,float r,float b,Paint p){drawRoundRect(x,y,r,b,0,0,p);}
    void drawCircle(float x,float y,float r,Paint p){draw(new Ellipse2D.Float(x-r,y-r,r*2,r*2),p);}
    void drawArc(RectF r,float a,float sw,boolean b,Paint p){draw(new Arc2D.Float(r.x,r.y,r.w,r.h,-a,-sw,0),p);}
    void drawPath(Path path,Paint p){draw(path,p);}
    void drawText(String s,float x,float y,Paint p){g.setPaint(p.px);g.setFont(p.font);g.drawString(s,x-p.measureText(s)*(p.al==Paint.Align.LEFT?0:p.al==Paint.Align.CENTER?.5f:1f),y);}
    void drawBitmap(com.google.zxing.common.BitMatrix m,Object unused,RectF r,Paint p){int n=m.getWidth();BufferedImage b=new BufferedImage(n,n,1);for(int j=0;j<n;j++)for(int i=0;i<n;i++)b.setRGB(i,j,m.get(i,j)?0xff071219:0xffffffff);g.drawImage(b,(int)r.x,(int)r.y,(int)r.w,(int)r.h,null);}
}
class Test{
 // A binary mask ignores hue. Identical outlines in different colours must fail.
 static BitSet sightMask(Arena arena,int state,boolean scope,boolean reference){
    BufferedImage img=new BufferedImage(80,80,BufferedImage.TYPE_INT_RGB);
    arena.g=new Canvas(img);arena.g.drawColor(0xff000000);
    arena.c=arena.cy=40;
    if(!reference)arena.battleSight(state,16,scope);
    else if(scope){
        arena.circle(40,40,3.1f,Arena.INK2,0);
        arena.circle(40,40,2.3f,arena.aimColor(state),0);
    }else arena.reticle(arena.a.sight,40,40,16,arena.aimColor(state));
    BitSet pixels=new BitSet();
    for(int y=0;y<80;y++)for(int x=0;x<80;x++)if((img.getRGB(x,y)&0xffffff)!=0)pixels.set(y*80+x);
    arena.g.g.dispose();
    return pixels;
 }
 static void testSights(){
    MainActivity a=new MainActivity();Arena ar=new Arena(a);
    if(a.aimShapes)throw new AssertionError("Shapes must be opt-in");
    for(boolean scope:new boolean[]{false,true})for(int style=0;style<4;style++){
        a.sight=style;
        Set<BitSet> shapes=new HashSet<>();
        for(int state:new int[]{MainActivity.AIM_NONE,MainActivity.AIM_READY,MainActivity.AIM_WAIT,
                MainActivity.AIM_FRIEND,MainActivity.AIM_SHIELD}){
            a.aimShapes=false;
            BitSet original=sightMask(ar,state,scope,true);
            if(!original.equals(sightMask(ar,state,scope,false)))throw new AssertionError("Original sight changed");
            a.aimShapes=true;
            BitSet shape=sightMask(ar,state,scope,false);
            if(state==MainActivity.AIM_NONE){
                if(!original.equals(shape))throw new AssertionError("Idle sight changed");
            }else if(!shape.get(40*80+40)||!shapes.add(shape))throw new AssertionError("Missing centre or duplicate shape");
        }
    }
    System.out.println("Opt-in sights: four distinct silhouettes, centre, idle and original styles with and without scope OK");
 }
 public static void main(String[] args)throws Exception{
    testSights();
    MainActivity a=new MainActivity();Arena arena=new Arena(a);
    a.screen=MainActivity.Screen.HOME;
    if(args.length>0&&args[0].equals("gps")){
      View.width=960;View.height=480;a.showWeapon=true;a.screen=MainActivity.Screen.BATTLE;
      a.roster=a.mask=7;a.mode=1;a.strictDuel=false;a.day.enabled=true;
      a.id=1;a.dayOffset=0;a.hp[0]=a.hp[1]=100;a.aimed=0;
      Room.Match host=new Room.Match(s->{});
      host.add(s->{});host.add(s->{});
      host.command(0,"SET 1 90000 3 1 0",10);
      for(int p=0;p<3;p++){
        host.command(p,"G 400 100 23 100",100);
        host.command(p,"DREADY 0 005 "+host.revision,100);
      }
      host.command(0,"START",200);
      if(host.stage!=1)throw new AssertionError("GPS match");
      new File("tmp/gps").mkdirs();
      for(int i=0;i<132;i++){
        a.tick=10000+i*50;a.lastSnapshot=a.tick;
        a.leftInFilm=49000-i*50;a.clockAt=a.day.fix=a.tick;a.day.heading(0,6,a.tick);a.day.err=23;
        if(i%10==0){
          int x=400+Math.max(0,Math.min(6,i/10-3));
          host.command(1,"G "+x+" 100 23 "+a.tick,a.tick);
          host.command(0,"G 385 100 23 "+a.tick,a.tick);
          a.day.grid.put(1,x,100,23,a.tick,a.tick);
        }
        if(i==8)host.command(0,"USE 0 1",a.tick);
        host.cycle(a.tick);
        a.zones[0]=host.zones[0];
        a.hp[0]=host.hp[0];a.hp[1]=host.hp[1];
        if(i==108){
          if(a.zones[0]!=null||a.hp[1]!=100)throw new AssertionError("escape");
          a.notice="Di luar area bom";a.toastEnd=17000;
        }
        if(i==9&&a.zones[0]==null)throw new AssertionError("launch");
        Canvas.landscape(a,i);
        BufferedImage frame=draw(arena,"checkGPS");
        ImageIO.write(frame,"png",new File("tmp/gps/"+String.format("%03d",i)+".png"));
      }
      return;
    }
    if(args.length>0&&args[0].equals("throw")){
      View.width=960;View.height=480;a.showWeapon=true;a.screen=MainActivity.Screen.PRACTICE;
      new File("tmp/throw").mkdirs();
      for(int i=0;i<180;i++){
        a.tick=5000+i*1000/30;a.throwAt=a.lastUse=5250+i/60*2000;
        a.throwKind=a.grenade=i/60;
        if(a.tick<a.throwAt)a.throwAt=a.lastUse=-10000;
        a.fuseEnd[1]=a.throwAt+Room.FUSE;
        boolean hit=a.tick>=a.fuseEnd[1]&&a.throwAt>=0;
        a.throwTarget=hit||a.throwAt<0?-1:1;a.burstAt=hit?a.fuseEnd[1]:-10000;
        a.hp[0]=100;a.hp[1]=100-(hit?Room.bombPower(a.grenade):0);
        BufferedImage frame=draw(arena,"checkThrow");
        ImageIO.write(frame,"png",new File("tmp/throw/"+String.format("%03d",i)+".png"));
      }
      return;
    }
    if(args.length>0&&args[0].equals("intro")){
      View.width=1280;View.height=720;arena.intro=true;arena.introAt=3000;
      new File("tmp/frames").mkdirs();
      for(int i=0;i<104;i++){
        a.tick=3000+i*1000/30;BufferedImage frame=draw(arena,"checkIntro");
        if(arena.intro!=(i<81))throw new AssertionError("intro timing");
        ImageIO.write(frame,"png",new File("tmp/frames/"+String.format("%03d",i)+".png"));
      }
      return;
    }
    View.width=800;View.height=360;arena.intro=true;arena.introAt=700;
    draw(arena,"INTRO");arena.onTouchEvent(new MotionEvent(0,120,110));
    if(arena.intro)throw new AssertionError("skip intro");
    a.opacity=0;if((arena.panel(0xff081628)>>>24)!=0)throw new AssertionError("clear panel");
    a.opacity=10;if((arena.panel(0xff081628)>>>24)!=25)throw new AssertionError("panel alpha");
    a.limit=a.draftLife=5;a.mode=a.draftMode=2;a.winner=3;a.mask=a.roster=63;a.consent=true;a.sync.start=1000;a.sync.last=2500;a.pin="AY4GBNW62UYF9PQ7";a.qr=Code.generate("ONLINE",a.pin);a.duration=a.draftDuration=180000;a.draftSkills=true;
    a.ko[0]=2;a.ko[1]=1;a.ko[2]=2;a.ko[3]=3;a.ko[4]=0;a.ko[5]=1;
    java.util.Arrays.fill(a.lives,3);a.teamKo[0]=4;a.teamKo[1]=5;a.teamScore[0]=310;a.teamScore[1]=395;
    for(int[] size:new int[][]{{390,675},{390,866},{650,360},{800,360},{720,540}}){
      View.width=size[0];View.height=size[1];
      for(MainActivity.Screen type:MainActivity.Screen.values()){
        a.screen=type;a.choosing=false;
        a.gunIndex=6;
        draw(arena,type.name());
      }
      a.online=false;a.screen=MainActivity.Screen.HOME;draw(arena,"LOCAL");a.online=true; a.screen=MainActivity.Screen.ROOM;a.editing=true;draw(arena,"RULES");a.editing=false;
      a.identifying=true;draw(arena,"SIGNAL");
      a.mode=1;a.strictDuel=true;a.target.steady=true;a.target.id=1;a.seenLamp=1;a.calLight=true;a.lastSignal=2500;draw(arena,"LOCKID");
      a.strictDuel=false;a.calLight=false;a.mask=7;a.day.enabled=true;a.day.fix=a.day.headingAt=a.clockAt=2500;a.day.err=31;
      for(int k=0;k<3;k++)a.day.grid.put(k,k*15,0,31,2500,2500);
      a.resetPing();
      for(int ms:new int[]{78,91,104,73,52,90,189,147,88,58,82,64,109,89,111,72,68,77})a.recordPing(ms,1);
      a.calCount=4;a.calStamp=a.tick;a.roundTrip=35;draw(arena,"DAY");
      if(arena.areas.get("aimTest1").w<=0)throw new AssertionError("No daylight trial target");
      a.id=1;a.seenLamp=0;a.asker=0;a.askEnd=a.tick+8000;draw(arena,"ASK");
      if(arena.areas.get("trialYes").w<=0||arena.areas.get("trialNo").w<=0||arena.areas.get("doneID").w>0)throw new AssertionError("Trial prompt touch leak");
      a.id=0;a.seenLamp=1;a.asker=-1;a.calCount=0;a.roundTrip=-1;
      a.reportEnd=a.tick+2000;a.report="P2  •  Lawan mengonfirmasi bidikan.";draw(arena,"ACK");a.reportEnd=0;
      a.day.clear();a.seenLamp=-1;a.identifying=false;
      a.serverUsed=0;a.serverPort=443;
      a.id=0;a.skill=3;a.openKitTab(0);a.mode=Room.RELAY;a.mask=15;a.ready=6;a.options=3;a.job=0;a.tool=4;a.linkStamp=a.tick;for(int q=1;q<6;q++)a.latency[q]=28+q*6;a.uses=1;a.walking=true;
      a.mask=1;a.ready=0;draw(arena,"EMPTY");a.mask=15;a.ready=6;draw(arena,"LOBI");a.nearbyAddress="192.168.43.1";a.inviting=true;draw(arena,"FASTINVITE");a.inviting=false;a.nearbyAddress="";a.pictureGuide=true;draw(arena,"STEPS");a.pictureGuide=false;a.ready=15;draw(arena,"MULAI");a.ready=6;a.details=true;draw(arena,"INFO");a.details=false;a.id=2;draw(arena,"GUEST");a.id=0;
      a.inviting=true;draw(arena,"UNDANG");a.online=false;a.refPin="123456";draw(arena,"WASIT");a.inviting=false;
      a.hasRef=true;a.details=true;draw(arena,"IZIN");a.details=false;a.online=true;a.hasRef=false;
      a.editing=true;a.tab=0;
      for(int k=0;k<Room.MODES.length;k++){
        a.draftMode=k;a.category=Room.category(k);draw(arena,"checkMode"+k);
        a.editing=false;a.mode=k;a.details=true;draw(arena,"checkDetails"+k);a.details=false;
        a.mask=63;draw(arena,"checkLobby"+k);a.editing=true;
      }
      a.editing=false;a.preparing=true;
      for(int k=0;k<Room.SKILL.length;k++){
          a.mode=k>=27?Room.FLAG:Room.TDM;a.skill=k;a.openKitTab(0);draw(arena,"checkSkill"+k);
      }
      for(int t=1;t<4;t++){
          a.openKitTab(t);
          for(int k=0;k<(t==2?Room.JOB.length:7);k++){a.kitAction("peek"+k);draw(arena,"checkItem"+t+"_"+k);}
      }
      a.mode=Room.TDM;a.mask=63;a.ready=1;a.skills=false;a.openKitTab(0);a.kitAction("group0");draw(arena,"NO_SKILL");
      a.skills=true;a.ready=0;a.preparing=false;a.mode=Room.RELAY;a.mask=15;a.ready=6;a.skill=3;
      a.editing=true;a.draftMode=9;a.dRed=42;a.dOpt=3;a.dBombs=1;a.dEvents=127;a.dRespawn=2200;a.dRate=100;a.dSeries=3;a.category=2;
      for(a.tab=0;a.tab<5;a.tab++)draw(arena,"PANEL"+a.tab);
      a.tab=0;a.category=4;a.draftMode=23;draw(arena,"BARU");a.category=3;a.draftMode=17;draw(arena,"LAPANGAN");a.tab=1;draw(arena,"RADIUS");
      a.tab=2;a.draftMode=10;draw(arena,"ATURTIM");a.tab=0;a.category=1;a.editing=false;
      a.outdoor=true;draw(arena,"OUTDOOR");a.outdoor=false;
      a.preparing=true;a.openKitTab(2);draw(arena,"FIELDKIT");a.openKitTab(3);draw(arena,"TACTIC");
      a.openKitTab(1);draw(arena,"ITEMS");a.preparing=false;
      a.screen=MainActivity.Screen.RESULTS;a.medals=true;draw(arena,"MEDALS");a.medals=false;
      a.screen=MainActivity.Screen.BATTLE;a.progress[0]=5;a.carrier[1]=1;draw(arena,"RELAY");a.mode=10;draw(arena,"HILL");a.paused=true;draw(arena,"PAUSE");a.paused=false;
      a.mode=17;a.strictDuel=false;a.radar.r=a.radar.safe=20;a.radar.stamp=a.time();a.day.enabled=true;a.day.heading(45,8,a.time());
      a.day.grid.put(0,995,2,20,a.time(),a.time());a.day.grid.put(2,999,996,20,a.time(),a.time());a.walking=false;
      draw(arena,"RADAR");a.radar.reset();a.day.clear();a.mode=9;a.hot=0;draw(arena,"HOT");a.hot=-1;a.mode=a.draftMode=2;a.mask=63;a.ready=2;a.options=0;a.walking=false;a.screen=MainActivity.Screen.ROOM;
      a.preparing=true;a.mode=17;a.skill=30;a.openKitTab(0);draw(arena,"GEAR4");a.mode=2;a.skill=0;a.openKitTab(0);a.kitAction("group4");a.kitAction("peek31");draw(arena,"GEAR3");a.preparing=false;
      a.preparing=true;a.skill=11;a.openKitTab(0);draw(arena,"GEAR2");a.preparing=false;a.kitPage=0;
      a.mode=Room.VIP;a.vips=3;a.screen=MainActivity.Screen.BATTLE;a.assistTarget=2;a.aidStart=-500;
      a.walking=true;a.energy=85;a.trail.change(3500);a.trail.steps=2;a.headlineEvent(0,3,1,0);draw(arena,"VIP");a.assistTarget=-1;a.walking=false;
      a.mode=Room.HUNT;a.roles=1;a.leftInFilm=a.duration-2000;draw(arena,"HUNT");a.leftInFilm=102000;
      a.mode=Room.ZOMBIE;a.roles=5;draw(arena,"ZOMBIE");
      a.mode=Room.BOUNTY;a.bounty=2;draw(arena,"BOUNTY");a.mode=Room.FFA;a.screen=MainActivity.Screen.ROOM;
      a.streakEnd=0;Arrays.fill(a.newsAt,0);
      a.mode=1;draw(arena,"TEAM");a.screen=MainActivity.Screen.BATTLE;draw(arena,"TDM");
      a.aimBox=a.target;a.aimed=2;draw(arena,"FRIEND");a.aimed=1;a.lock=true;a.skill=3;draw(arena,"ENEMY");
      a.escape.reset(900);a.escape.steps=3;a.escape.taps=1;a.rocketFrom=1;a.rocketEnd=14900;
      draw(arena,"MISSILE");a.screen=MainActivity.Screen.PRACTICE;draw(arena,"MISSILE2");a.screen=MainActivity.Screen.BATTLE;
      a.rocketEnd=0;
      if(a.showImpact)throw new AssertionError("Hit info must default off");
      a.showImpact=true;a.impactBy=1;a.impactGun=7;a.lastDamage=a.lastSnapshot=a.time();
      a.leftInFilm=a.duration-5000;draw(arena,"IMPACT");a.leftInFilm=102000;
      a.safe[a.me()]=1300;a.killer=1;a.deathUntil=a.time()+1300;draw(arena,"IMPACTKO");
      a.deathUntil=0;a.safe[a.me()]=0;a.showImpact=false;a.clearImpact();a.lastDamage=-10000;
      a.leftHand=true;a.sight=3;a.buttonSize=110;a.showWeapon=a.showLabels=false;a.skill=5;draw(arena,"CUSTOM");
      a.stallEnd[a.id]=a.time()+2100;draw(arena,"MACET");a.stallEnd[a.id]=0;
      a.blindEnd[a.me()]=a.time()+1700;draw(arena,"GELAP");a.blindEnd[a.me()]=0;
      a.safe[a.me()]=1500;a.killer=1;a.deathUntil=a.time()+1550;draw(arena,"DEAD");a.deathUntil=0;a.safe[a.me()]=0;
      int health=a.hp[a.me()];a.hp[a.me()]=0;draw(arena,"KO");a.hp[a.me()]=health;
      a.leftHand=false;a.sight=0;a.buttonSize=100;a.showWeapon=a.showLabels=true;
      a.aimed=-1;a.aimBox=null;a.lock=false;a.tuning=true;draw(arena,"DISPLAY");
      if(!arena.areas.containsKey("aimShapes")||arena.areas.get("aimShapes").w<=0)throw new AssertionError("Shape toggle");
      a.aimShapes=true;draw(arena,"checkShapes");a.aimShapes=false;a.tuning=false;
      a.editHud=true;a.id=-1;a.screen=MainActivity.Screen.HOME;
      draw(arena,"EDITOR");
      Deck deck=arena.deck;Deck.Key fire=deck.get("fire");
      float factor=arena.s;
      float toX=arena.w*.71f,toY=arena.h*.66f;
      arena.onTouchEvent(new MotionEvent(0,fire.x*factor,fire.y*factor));
      arena.onTouchEvent(new MotionEvent(2,toX*factor,toY*factor));
      draw(arena,"DRAG");
      arena.onTouchEvent(new MotionEvent(1,toX*factor,toY*factor));
      if(Math.abs(fire.x-toX)>1||Math.abs(fire.y-toY)>1||a.trigger)throw new AssertionError("Mismatch");
      arena.editAction("grow");arena.editAction("fade");arena.editAction("fade");draw(arena,"MOVED");
      if(fire.alpha!=80||fire.size!=110||deck.get("reload").alpha!=100)throw new AssertionError();
      arena.editAction("profile");draw(arena,"EDITP");arena.editAction("resetAll");arena.editAction("profile");draw(arena,"EDITR");arena.editAction("saveLayout");
      a.id=0;a.screen=MainActivity.Screen.BATTLE;a.walking=true;a.trail.change(20100);a.trail.steps=4;draw(arena,"WALK");a.walking=false;
      a.screen=MainActivity.Screen.RESULTS;a.winner=1;draw(arena,"TEAMEND");a.winner=3;
      a.mode=2;a.preparing=true;a.screen=MainActivity.Screen.ROOM;a.grenade=1;a.healthKit=1;a.skill=3;a.openKitTab(0);draw(arena,"GEAR");a.kitAction("peek6");draw(arena,"USE");a.preparing=false;
      a.screen=MainActivity.Screen.BATTLE;a.zoom=2;draw(arena,"OPTIC");a.zoom=1;
      a.id=1;a.screen=MainActivity.Screen.ROOM;a.skills=false;draw(arena,"GUEST");
      a.id=0;a.screen=MainActivity.Screen.BATTLE;draw(arena,"OFF");
      if(arena.areas.get("cast").w>0)throw new AssertionError("Skill visible while disabled");
      a.skills=true;
      a.screen=MainActivity.Screen.HOME;a.choosing=true;a.choice=7;draw(arena,"PICK");
      a.screen=MainActivity.Screen.HOME;a.choosing=false;a.gunIndex=6;draw(arena,"SCOPE");
    }
    System.out.println("5 sizes, lobby, all 28 modes, 32 skills, 22 gear entries, 23 controls, disabled states, touchscreen bounds and spacing OK");
    View.width=800;View.height=360;
    BufferedImage grid=new BufferedImage(1000,840,1);
    for(int i=0;i<10;i++){
      a.screen=MainActivity.Screen.HOME;a.gunIndex=i;a.choice=i;a.choosing=true;
      BufferedImage c=draw(arena,"KIT"+i);grid.getGraphics().drawImage(c,(i%3)*330,(i/3)*207,(i%3)*330+330,(i/3)*207+206,404,72,778,274,null);
    }
    ImageIO.write(grid,"png",new File("tmp/kit.png"));
 }
 static BufferedImage draw(Arena ar,String key)throws Exception{
    BufferedImage c=new BufferedImage(View.width,View.height,1);ar.onDraw(new Canvas(c));
    for(java.util.Map.Entry<String,RectF> e:ar.areas.entrySet()){
        RectF r=e.getValue(); if(r.w==0)continue;
        if(r.x<0||r.y<0||r.x+r.w>ar.w+.5||r.y+r.h>ar.h+.5)throw new Exception("Out "+key+" "+e.getKey());
        for(java.util.Map.Entry<String,RectF> e2:ar.areas.entrySet()){
          RectF q=e2.getValue();if(q==r||q.w==0)continue;
          if(Math.min(q.x+q.w,r.x+r.w)>Math.max(q.x,r.x)+.1&&Math.min(q.y+q.h,r.y+r.h)>Math.max(q.y,r.y)+.1)
          throw new Exception("Overlap "+key+" "+e.getKey()+" "+e2.getKey());
        }
    }
    String name="tmp/"+View.width+"-"+View.height+"-"+key+".png";
    if(!key.startsWith("check"))ImageIO.write(c,"png",new File(name));
    return c;
 }
}
