package id.pijar.game;

import android.graphics.*;
import android.view.*;
import java.util.*;
import static id.pijar.game.MainActivity.Screen.*;

final class Arena extends View {
    static final int INK=0xff101d33, INK2=0xff080f1e, IVORY=0xffedf5ff, SKY=0xff83c5ff, SLATE=0xff274c79, BRICK=0xff274d7a,
            PAPER=0xffd8e8f8, SOFT=0xffb5cbdf, LEATHER=0xff2e557b, HAIR=0x66365473,
            WHITE=0xffffffff, BLUE=0xff83c5ff, RED=0xffff8b82, LOCK=0xffffcb69;
    static final float RAD=.0174532925f;
    final MainActivity a;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    final RectF rect=new RectF();
    final Typeface bold,heavy,regular=Typeface.create("sans-serif",Typeface.NORMAL);
    final Map<String,RectF> areas=new LinkedHashMap<>();
    Canvas g;
    int active=-1;
    String down="";
    float s=1,w,h,c,cy,t;
    long now;
    boolean intro;
    long introAt=-1;
    static final int INTRO_MS=2700;
    private float ease(float v){v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);}
    // A hand-drawn station mark, timed from the first rendered frame.
    private void developer(float sec){
        g.drawColor(0xff030710);
        float on=ease(sec/.55f),join=ease((sec-.15f)/.68f),type=ease((sec-.68f)/.44f);
        float sub=ease((sec-.90f)/.42f),flash=(float)Math.exp(-30*(sec-1.07)*(sec-1.07));
        float y=cy-38+10*(1-type);
        light(c,y,192,alpha(0xff1251a4,.21f*on+.16f*flash));
        for(int i=0;i<58;i++){
            float dx=(float)Math.cos(i*2.4)*(96+i*5),dy=(float)Math.sin(i*2.4)*(85+i*3);
            float drift=sec*1.7f;
            if(Math.abs(dx)<135&&dy>0&&dy<139)continue;
            circle(c+dx+drift,cy+dy,.45f+.18f*(i%3),alpha(0xffbfddff,on*(.26f+.18f*(float)Math.sin(i+sec*2))),0);
        }
        g.save();g.translate(c,y);
        float z=.84f+.16f*join+.03f*flash;g.scale(z,z);
        float split=68*(1-join);
        g.save();g.translate(split,-split*.36f);
        polygon(alpha(0xfff3f9ff,on),-32,-16,-12,-41,44,-41,31,-24,-6,-24,-13,-15,20,-15,5,2,-34,2);
        polygon(alpha(0xffbadcff,on),-34,2,-32,-16,-13,-15,-26,2);
        g.restore();
        g.save();g.translate(-split,split*.36f);
        polygon(alpha(0xff419dff,on),-44,41,-31,24,6,24,13,15,-20,15,-5,-2,34,-2,32,16,12,41);
        polygon(alpha(0xff2265d2,on),34,-2,32,16,13,15,26,-2);
        edge(-30,24,6,24,alpha(0xff9addff,on),1);
        g.restore();
        float progress=ease(sec/1.19f),a0=-.56f+6.28318f*(1-progress),px=0,py=0;
        for(int i=44;i>=0;i--){
            float u=i/44f,ang=a0+u*(3.6f-1.9f*progress);
            float xx=72*(float)Math.cos(ang),yy=26*(float)Math.sin(ang);
            float x=xx*.94f+yy*.342f,hy=-xx*.342f+yy*.94f;
            if(i<44)edge(px,py,x,hy,alpha(0xff54bdff,on*(1-u)*.85f),.45f+1.45f*(1-u));
            px=x;py=hy;
        }
        float r=6+4*flash;
        light(px,py,25+9*flash,alpha(0xff41b6ff,.62f*on));
        polygon(alpha(WHITE,on),px,py-r,px+1.6f,py-1.6f,px+r,py,px+1.6f,py+1.6f,px,py+r,px-1.6f,py+1.6f,px-r,py,px-1.6f,py-1.6f);
        g.restore();
        mid("SANSGAME",c,cy+44+9*(1-type),35,alpha(WHITE,type),bold,258);
        mid("S  T  A  T  I  O  N",c,cy+73,14,alpha(0xff8fcaff,sub),bold,124);
        for(int k:new int[]{-1,1})edge(c+65*k,cy+73,c+(65+28*sub)*k,cy+73,alpha(0xff488fe2,sub),1);
        if(sec>2.32f)g.drawColor(alpha(0xff030710,ease((sec-2.32f)/.38f)));
    }
    boolean land;
    float ox,oy;
    final Illustration art=new Illustration(this);
    final Rect inset=new Rect();
    final Path lines=new Path();
    boolean laid;
    final String[] sides={"BIRU","MERAH"};
    int team(int i){return i==0?BLUE:RED;}

    Bitmap fieldArt;
    Arena(MainActivity m){
        super(m);a=m;
        try(java.io.InputStream stream=m.getAssets().open("lapangan.jpg")){
            fieldArt=BitmapFactory.decodeStream(stream);
        }catch(java.io.IOException ignored){}
        heavy=Typeface.createFromAsset(m.getAssets(),"title.ttf");
        bold=Typeface.createFromAsset(m.getAssets(),"bold.ttf");
        setClickable(true);setFocusable(true);setContentDescription("Pijar Arena");
    }
    // Each draw is paired with the same transform for input. Content is never mirrored.
    Deck deck;
    Deck.Key current;
    int selected,dragId=-1;
    float offX,offY;
    boolean folding,practiceTab,rocketTab,wasEditing;
    
    void begin(String key,float x,float y,float hx,float hy){
        current=deck.get(key);
        current.layout(w,h,x,y,hx,hy);
        float z=current.scale();
        g.save();g.translate(current.x,current.y);g.scale(z,z);g.translate(-x,-y);
    }
    void end(){
        g.restore();current=null;
    }
    void mini(String name,float x,float y){
        begin(name,x,y,22,22);small(name,x,y);end();
    }
    void tool(String name,String title,float x,float y,float bw,float bh){
        begin(name,x,y,bw/2,bh/2);button(name,title,x,y,bw,bh,3);end();
    }
    void trailBadge(boolean demo){
        if(!a.editHud&&(!a.mission()||a.blind()||a.incoming()||a.elapsedWalk()<0))return;
        Trail v=a.trail;
        int stage=a.editHud?0:Math.max(0,v.window);
        int elapsed=a.editHud?6200:Math.max(0,a.elapsedWalk()),secs=(Trail.PERIOD-elapsed%Trail.PERIOD+999)/1000;
        float x=land?hand((236+w-151)/2):c,y=land?h-39:cy+133;
        int amount=a.editHud?3:v.steps,total=Trail.target(stage);
        boolean done=!a.editHud&&v.done;
        boolean clear=!a.editHud&&a.smoke();
        if(clear){amount=Math.min(4,v.air);total=4;done=false;}
        boolean off=a.noSensor&&!a.editHud;
        String line1=off?"Sensor tidak tersedia":done?"Misi selesai":(amount+" / "+total+" langkah");
        String line2=off?"Gerak nonaktif":clear?"Keluar dari asap":done?"Misi baru dalam "+secs+" dtk":Trail.AWARD[stage%3]+"   •   "+secs+" dtk";
        if(!demo&&!a.editHud&&!off&&!clear){
            line1+="   •   "+a.energy+" SP";
            if(a.idle>=15)line2=a.idle>=20?"Diam  •  Pertahanan turun":"Bergerak dalam "+(20-a.idle)+" dtk";
            else if(done)line2=a.evadeReady>now?"Elak  •  "+tenths(a.evadeReady-now)+" dtk":"Elak siap  •  Langkah samping";
        }
        begin("trail",x,y,87,23);
        box(x-87,y-22,x+87,y+22,11,0xe80c1d35);
        outline(x-87,y-22,x+87,y+22,11,0x859fc8ff,1);
        int col=done?SKY:IVORY;
        circle(x-63,y,14,0x706787ab,2.4f);
        if(!off)arc(x-63,y,14,-90,360f*amount/total,SKY,2.6f);
        if(done){edge(x-69,y,x-65,y+4,col,2);edge(x-65,y+4,x-57,y-5,col,2);}
        else for(int i=-1;i<=1;i+=2){
            float fx=x-63+i*3.5f,fy=y-i*2;
            box(fx-2,fy-4,fx+2,fy+2,1.8f,col);circle(fx,fy+4.5f,1.5f,col,0);
        }
        mid(line1,x+14,y-8,13.6f,col,bold,130);
        mid(line2,x+14,y+8,11.6f,IVORY,regular,130);
        end();
    }
    void startEditor(){
        selected=0;dragId=-1;folding=false;practiceTab=a.screen==PRACTICE;rocketTab=false;
    }
    void selectNext(int delta){
        for(int n=0;n<deck.keys.length;n++){
            selected=(selected+deck.keys.length+delta)%deck.keys.length;
            if(deck.keys[selected].visible)break;
        }
    }
    void editAction(String id){
        Deck.Key pick=deck.keys[selected];
        switch(id){
            case "fold":folding=!folding;break;
            case "previous":selectNext(-1);break;
            case "following":selectNext(1);break;
            case "reduce":pick.size=Math.max(60,pick.size-10);break;
            case "grow":pick.size=Math.min(170,pick.size+10);break;
            case "fade":pick.alpha=Math.max(10,pick.alpha-10);break;
            case "opaque":pick.alpha=Math.min(100,pick.alpha+10);break;
            case "resetOne":pick.clear();break;
            case "profile":
                if(practiceTab){practiceTab=false;rocketTab=true;selected=11;}
                else if(rocketTab){rocketTab=false;selected=0;}
                else{practiceTab=true;selected=16;}
                break;
            case "resetAll":deck.reset();break;
            case "saveLayout":a.editHud=false;a.tuning=false;break;
        }
        a.persistDeck();clearTouch();a.sound("tick");invalidate();
    }
    boolean editTouch(int action,int pointer,float x,float y){
        if(action==MotionEvent.ACTION_CANCEL){dragId=-1;clearTouch();invalidate();return true;}
        if(action==MotionEvent.ACTION_DOWN){
            down="";active=pointer;dragId=-1;
            for(Map.Entry<String,RectF> item:areas.entrySet())if(item.getValue().contains(x,y)){down=item.getKey();break;}
            if(down.isEmpty()){
                Deck.Key k=deck.hit(x,y,deck.keys[selected]);
                if(k!=null){
                    dragId=selected=k.id;offX=x-k.x;offY=y-k.y;
                }else folding=!folding;
            }
            invalidate();return true;
        }
        if(active!=pointer)return true;
        boolean release=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP;
        if(dragId>=0&&(action==MotionEvent.ACTION_MOVE||release)){
            deck.keys[dragId].move(x-offX,y-offY);
            if(release){
                dragId=-1;active=-1;folding=false;a.persistDeck();a.vibrate(12);
            }
        }else if(release){
            String k=down;active=-1;down="";
            if(!k.isEmpty()&&areas.containsKey(k)&&areas.get(k).contains(x,y))editAction(k);
        }
        invalidate();return true;
    }
    void editor(){
        g.drawColor(0xff081426);
        for(float x=c%30;x<w;x+=30)edge(x,0,x,h,0x182d649b,.85f);
        for(float y=cy%30;y<h;y+=30)edge(0,y,w,y,0x182d649b,.85f);
        edge(c,0,c,h,0x5a578bb9,1);edge(0,cy,w,cy,0x5a578bb9,1);
        light(c,cy,Math.min(w,h)*.61f,0x283367a3);
        reticle(a.sight,c,cy,20,WHITE);
        drawingHud=true;
        if(practiceTab){
            mini("back",w-36,36);mini("silent",36,36);mini("display",land?w-83:w-36,land?36:98);
            tool("armory",a.gun().name+"   /   Ganti",c,land?58:73,203,37);
        }else{
            mini("back",w-36,land?35:102);mini("silent",36,land?35:102);mini("display",83,land?35:102);
            mid("BIRU    •    100 HP          02:00          100 HP    •    MERAH",c,land?33:40,14,SOFT,bold,w-(land?240:50));
        }
        controls(false);equipment(practiceTab,0);fieldControls(practiceTab);
        if(!rocketTab&&!practiceTab)radar();
        if(rocketTab)escapePanel();else trailBadge(practiceTab);
        float y=cy-(land?71:99);
        begin("retry",c,y,86,17);
        box(c-86,y-14,c+86,y+14,9,0xdf0c1c33);
        mid("Status bidikan",c,y,13,WHITE,bold,158);end();
        drawingHud=false;
        int conflicts=deck.conflicts();
        for(Deck.Key k:deck.keys)if(k.visible){
            int col=k.conflict?RED:k.id==selected?SKY:0x796b94b8;
            float l=k.x-k.hw,u=k.y-k.hh,r=k.x+k.hw,b=k.y+k.hh;
            outline(l,u,r,b,8,col,k.id==selected?2:1);
            if(k.id==selected){
                brackets(l,u,r,b,8,k.conflict?RED:SKY,2.4f);
                for(float xx:new float[]{l,r})for(float yy:new float[]{u,b})circle(xx,yy,3,WHITE,0);
            }
        }
        for(RectF f:areas.values())f.setEmpty();
        Deck.Key pick=deck.keys[selected];
        if(dragId>=0){
            float m=Deck.clamp(pick.x,80,w-80),ty=pick.y>cy?24:h-24;
            box(m-78,ty-16,m+78,ty+16,9,INK);
            mid(Deck.LABEL[selected]+"    "+Math.round(100*pick.x/w)+"%, "+Math.round(100*pick.y/h)+"%",m,ty,13,SKY,bold,144);
            return;
        }
        if(folding){
            button("fold","Edit tombol",c,pick.y>cy?27:h-27,114,39,0);return;
        }
        float ww=land?300:332,x=land?(pick.x>c?14:w-ww-14):c-ww/2,top=land?cy-128:pick.y>cy?18:h-274;
        box(x,top,x+ww,top+256,15,0xfd0b1b31);
        outline(x,top,x+ww,top+256,15,0xff49749d,1.2f);
        float l=x+12,r=x+ww-12,mid=x+ww/2,span=ww-24;
        left("SUSUN TOMBOL",l,top+22,14,SKY,bold,100);
        button("profile",rocketTab?"Rudal  ›":practiceTab?"Latihan  ›":"Tanding  ›",r-90,top+22,94,32,3);
        button("fold","−",r-17,top+22,34,32,3);
        button("previous","‹",l+20,top+64,40,37,3);
        button("following","›",r-20,top+64,40,37,3);
        mid(Deck.LABEL[selected],mid,top+62,18,WHITE,bold,ww-117);
        step("reduce","grow","Ukuran",pick.size+"%",l,top+108,span,true);
        step("fade","opaque","Opasitas",pick.alpha+"%",l,top+152,span,true);
        mid(conflicts>0?"Bingkai merah menandai tumpang tindih":"Geser tombol  •  Ketuk area kosong untuk lipat",mid,top+190,12,conflicts>0?RED:SOFT,regular,ww-14);
        float unit=(span-12)/3;
        button("resetOne","Reset ini",l+unit/2,top+226,unit,39,3);
        button("resetAll","Reset layar",mid,top+226,unit,39,3);
        button("saveLayout","Selesai",r-unit/2,top+226,unit,39,0);
    }
    boolean drawingHud;
    int panel(int color){
        int opacity=a.opacity;
        return (color&0xffffff)|((opacity*255/100)<<24);
    }
    void ink(int color,float line){
        if(drawingHud){
            if(line==0)switch(color){
                case 0x7206152b:case 0x802b71b0:case 0x4e101e33:case 0xda192843:
                case 0xa2091d38:case 0xd009182a:case 0xac0b192c:case 0xe90c2138:
                case 0xe8091729:case 0x950b233d:case 0xe60e213a:case 0xd1142a47:case 0xe80c1d35:case 0xb8080d19:
                case 0xdd091324:case 0xe00d1e37:case 0xdf0f213a:case 0xe60b1d38:case 0xe0101f35:
                case 0xe7172338:case 0xf1193e6b:case 0xdf0c1c33:case 0xe809182c:
                    color=panel(color);break;
                case SKY:case LOCK:
                    break;
            }
            int k=a.brightness;
            if(k!=100)color=(color&0xff000000)|(((color>>16&255)*k/100)<<16)|(((color>>8&255)*k/100)<<8)|((color&255)*k/100);
        }
        if(current!=null)color=(color&0xffffff)|((((color>>>24)*current.alpha)/100)<<24);
        p.setShader(null);p.setColor(color);
        p.setStyle(line>0?Paint.Style.STROKE:Paint.Style.FILL);
        p.setStrokeWidth(line);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    int alpha(int color,float amount){return (color&0xffffff)|((int)(Math.max(0,Math.min(1,amount))*255)<<24);}
    void box(float x,float y,float r,float b,float z,int col){
        ink(col,0);g.drawRoundRect(x,y,r,b,z,z,p);
    }
    void outline(float x,float y,float r,float b,float z,int col,float line){
        ink(col,line);g.drawRoundRect(x,y,r,b,z,z,p);
    }
    void edge(float x,float y,float X,float Y,int color,float stroke){
        ink(color,stroke);g.drawLine(x,y,X,Y,p);
    }
    void circle(float x,float y,float radius,int color,float stroke){
        ink(color,stroke);g.drawCircle(x,y,radius,p);
    }
    void arc(float x,float y,float radius,float start,float span,int col,float stroke){
        ink(col,stroke);rect.set(x-radius,y-radius,x+radius,y+radius);g.drawArc(rect,start,span,false,p);
    }
    void light(float x,float y,float radius,int col){
        ink(WHITE,0);p.setShader(new RadialGradient(x,y,radius,col,col&0xffffff,Shader.TileMode.CLAMP));
        g.drawCircle(x,y,radius,p);p.setShader(null);
    }
    void fade(float y,float Y,int top,int bottom){
        ink(WHITE,0);p.setShader(new LinearGradient(0,y,0,Y,top,bottom,Shader.TileMode.CLAMP));
        g.drawRect(0,y,w,Y,p);p.setShader(null);
    }
    void polygon(int color,float... points){
        ink(color,0);path.rewind();path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);path.close();g.drawPath(path,p);
    }
    void text(String txt,float x,float y,float size,int color,Typeface face,Paint.Align align,float max){
        ink(color,0);if(drawingHud)p.setShadowLayer(a.sunlit()?3.4f:2.5f,0,1,current==null?0xff020917:alpha(0xff020917,current.alpha*.0098f));p.setTextAlign(align);p.setTypeface(face);p.setTextSize(size);
        float px=p.measureText(txt);if(px>max)p.setTextSize(size*max/px);
        g.drawText(txt,x,y-(p.ascent()+p.descent())*.5f,p);if(drawingHud)p.clearShadowLayer();
    }
    void label(String msg,float x,float y,float size,int col){text(msg,x,y,size,col,bold,Paint.Align.CENTER,w-42);}
    void body(String msg,float y){text(msg,c,y,15.5f,SOFT,regular,Paint.Align.CENTER,w-44);}
    void headline(String msg,float y,float size){text(msg,c,y,size,IVORY,heavy,Paint.Align.CENTER,w-44);}
    void zone(String name,float x,float y,float r,float b){
        RectF area=areas.get(name);if(area==null){area=new RectF();areas.put(name,area);}
        if(current==null)area.set(x,y,r,b);
        else area.set(current.x-current.hw,current.y-current.hh,current.x+current.hw,current.y+current.hh);
    }
    void clearTouch(){dragId=-1;active=-1;down="";a.trigger=false;for(RectF r:areas.values())r.setEmpty();}
    @Override public boolean onTouchEvent(MotionEvent e){
        int i=e.getActionIndex(),action=e.getActionMasked();
        if(intro){if(action==MotionEvent.ACTION_DOWN){intro=false;clearTouch();invalidate();}return true;}
        if(action==MotionEvent.ACTION_MOVE&&active>=0){i=e.findPointerIndex(active);if(i<0)return true;}
        float x=(e.getX(i)-ox)/s,y=(e.getY(i)-oy)/s;
        if(a.editHud&&deck!=null)return editTouch(action,e.getPointerId(i),x,y);
        if(action==MotionEvent.ACTION_CANCEL){active=-1;a.trigger=false;down="";return true;}
        if(action==MotionEvent.ACTION_DOWN){
            down="";active=e.getPointerId(i);
            float least=Float.MAX_VALUE;
            for(Map.Entry<String,RectF> item:areas.entrySet())if(item.getValue().contains(x,y)){
                Deck.Key k=deck==null?null:deck.get(item.getKey());
                float d=k!=null&&k.visible?k.distance(x,y):0;
                if(d<least){down=item.getKey();least=d;}
            }
            if(down.equals("fire")){a.trigger=true;a.play();}
            invalidate();return true;
        }
        if(e.getPointerId(i)!=active)return true;
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
            String k=down;down="";active=-1;a.trigger=false;
            if(!k.isEmpty()&&areas.containsKey(k)&&areas.get(k).contains(x,y)&&!k.equals("fire"))a.act(k);
            invalidate();
        }
        return true;
    }
    long sampledAt;
    int counted,actualFPS;
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);g=canvas;now=a.time();t=now%240000L*.001f;
        counted++;
        if(now-sampledAt>=1000){
            actualFPS=Math.round(1000f*counted/(now-sampledAt));sampledAt=now;counted=0;
        }
        Safe.get(this,inset);
        // Symmetric margins keep the optical center aligned with the center of the viewfinder.
        ox=Math.max(inset.left,inset.right);oy=Math.max(inset.top,inset.bottom);
        float vw=getWidth()-2*ox,vh=getHeight()-2*oy;
        land=vw>vh;
        s=land?Math.min(vw/650f,vh/360f):Math.min(vw/390f,vh/675f);
        if(s<=0)return;
        w=vw/s;h=vh/s;c=w/2;cy=h/2;
        canvas.save();canvas.translate(ox,oy);canvas.scale(s,s);
        for(RectF r:areas.values())r.setEmpty();
        if(intro&&a.screen==HOME){
            if(introAt<0)introAt=now;
            if(now-introAt<INTRO_MS){
                developer((now-introAt)*.001f);canvas.restore();
                if(!a.background&&!a.destroyed)postInvalidateDelayed(16);
                return;
            }
        }
        intro=false;
        a.play();
        deck=a.layouts[land?1:0];deck.frame();
        if(a.editHud&&!wasEditing)startEditor();
        wasEditing=a.editHud;
        if(a.paused&&a.screen==BATTLE)showPause();
        else if(a.defeated())death();
        else if(a.outdoor)outdoors();
        else if(a.editHud)editor();
        else if(a.identifying)identityMenu();
        else if(a.editing)settings();
        else if(a.preparing)kitMenu();
        else if(a.choosing)armory();
        else switch(a.screen){
            case HOME:home();break;
            case GUIDE:guide();break;
            case SCAN:scan();break;
            case CONNECT:connecting();break;
            case ROOM:lobby();break;
            case PRACTICE:case BATTLE:round();break;
            case RESULTS:result();break;
        }
        if(a.screen==ROOM&&a.asker>=0){
            for(RectF area:areas.values())area.setEmpty();
            trialPrompt();
        }else if(!a.defeated()&&!a.outdoor&&!a.paused&&a.tuning){for(RectF area:areas.values())area.setEmpty();displaySettings();}
        else if(!a.editHud&&!a.defeated()&&(!a.inPlay()||!a.blind())&&a.toastEnd>now&&!a.paused){
            boolean hud=a.inPlay()&&!a.preparing&&!a.choosing;
            float y=hud?cy+(land?56:80):cy;
            float half=hud?Math.min(142,c-85):173;
            box(c-half,y-16,c+half,y+16,9,hud?0x99081428:0xf30e1a30);
            if(hud)outline(c-half,y-16,c+half,y+16,9,0x74cceaff,1);
            text(a.notice,c,y,14,WHITE,regular,Paint.Align.CENTER,half*2-16);
        }
        canvas.restore();
        if(!a.background&&!a.destroyed)postInvalidateDelayed((a.editHud||a.inPlay()&&!a.choosing)?a.stepDelay():a.screen==RESULTS&&now-a.resultTime<1350?22:a.identifying||a.screen==SCAN||a.screen==CONNECT?40:145);
    }
    void mid(String str,float x,float y,float size,int col,Typeface f,float max){
        text(str,x,y,size,col,f,Paint.Align.CENTER,max);
    }
    void left(String str,float x,float y,float size,int col,Typeface f,float max){
        text(str,x,y,size,col,f,Paint.Align.LEFT,max);
    }
    void right(String str,float x,float y,float size,int col,Typeface f,float max){
        text(str,x,y,size,col,f,Paint.Align.RIGHT,max);
    }
    void star(float x,float y,float r,int col){
        ink(col,0);path.rewind();
        for(int i=0;i<10;i++){
            float rr=i%2==0?r:r*.43f,u=(i*36-90)*RAD;
            float xx=x+(float)Math.cos(u)*rr,yy=y+(float)Math.sin(u)*rr;
            if(i==0)path.moveTo(xx,yy);else path.lineTo(xx,yy);
        }
        path.close();g.drawPath(path,p);
    }
    void emblem(float x,float y,float sz){
        g.save();g.translate(x,y);g.scale(sz/54,sz/54);
        circle(0,0,54,0xff07121a,0);circle(0,0,54,0x665a8dcc,2);g.translate(-54,-54);
        polygon(0xff24dbc7,13,84,38,24,46,24,21,84);
        polygon(0xffcbff47,27,84,52,24,85,24,92,35,80,61,56,61,62,47,70,47,74,38,62,38,43,84);
        polygon(WHITE,55,70,85,70,80,84,49,84);g.restore();
    }
    void background(){
        g.drawColor(INK);
        fade(0,h,0x7319375f,0x8e030819);
        if(!laid){
            laid=true;
            for(int i=0;i<47;i++){
                float rx=i*11+27,ry=rx*.85f;
                for(int k=0;k<=100;k++){
                    float u=k*.06283185f;
                    float drift=(float)(.095*Math.sin(u*5+i*.04)+.065*Math.cos(3*u)+.038*Math.cos(7*u+i*.18));
                    float x=(float)Math.cos(u)*rx*(1+drift),y=(float)Math.sin(u)*ry*(1+drift);
                    if(k==0)lines.moveTo(x,y);else lines.lineTo(x,y);
                }
            }
        }
        ink(0x1575a5d6,.8f);
        g.save();g.translate(w*.83f,h*.32f);g.rotate(-30);g.drawPath(lines,p);g.restore();
        g.save();g.translate(-54,h*.96f);g.rotate(41);g.drawPath(lines,p);g.restore();
        edge(19,10,w-19,10,0x4e78a9da,1);edge(19,h-10,w-19,h-10,0x4e78a9da,1);
    }
    void target(float x,float y,float r,int col){
        circle(x,y,r*.7f,col,1.7f);circle(x,y,1.9f,col,0);
        for(int i=-1;i<=1;i+=2){edge(x+i*r*.48f,y,x+i*r,y,col,1.8f);edge(x,y+i*r*.48f,x,y+i*r,col,1.8f);}
    }
    void arrow(float x,float y,int d,int col){
        edge(x-d*3,y-7,x+d*4,y,col,2.4f);edge(x+d*4,y,x-d*3,y+7,col,2.4f);
    }
    void small(String act,float x,float y){
        int col=IVORY;
        circle(x,y,19,down.equals(act)?SLATE:0xe60e213a,0);
        circle(x,y,19,0xa2a2c9ef,1);
        zone(act,x-22,y-22,x+22,y+22);
        if(act.equals("back")){edge(x-5,y-5,x+5,y+5,col,2);edge(x-5,y+5,x+5,y-5,col,2);}
        if(act.equals("pause"))for(int j=-1;j<2;j+=2)edge(x+j*4,y-6,x+j*4,y+6,LOCK,3);
        if(act.equals("guide"))mid("?",x,y,19,col,heavy,24);
        if(act.equals("display")){
            circle(x,y,5.5f,col,1.8f);
            for(int j=0;j<8;j++){
                float u=(float)Math.cos(j*.785398),v=(float)Math.sin(j*.785398);
                edge(x+u*9,y+v*9,x+u*12,y+v*12,col,1.8f);
            }
        }
        if(act.equals("silent")){
            polygon(col,x-10,y-3,x-6,y-3,x,y-8,x,y+8,x-6,y+3,x-10,y+3);
            if(a.muted){edge(x+4,y-3,x+10,y+3,col,1.7f);edge(x+4,y+3,x+10,y-3,col,1.7f);}
            else{arc(x-3,y,9,-40,80,col,1.6f);arc(x-3,y,13,-40,80,col,1.6f);}
        }
        if(act.equals("orient")){
            float rx=a.orient==2?5:9,ry=a.orient==2?9:5;
            outline(x-rx,y-ry,x+rx,y+ry,2,col,1.6f);
            if(a.orient==0){arc(x,y,12,202,89,SKY,1.6f);polygon(SKY,x+1,y-15,x+8,y-10,x+1,y-8);}
            else circle(x+rx-2.5f,y,1,SKY,0);
        }
    }
    void button(String act,String str,float x,float y,float width,float height,int mode){
        // center, height, type: sky, paper, navy, secondary, unavailable.
        boolean hit=down.equals(act);
        int color=mode==0?SKY:mode==1?PAPER:mode==2?INK:mode==3?0xd1142a47:0xff273b55;
        int fg=mode<2?INK:mode==4?0xff90a9c5:IVORY;
        float l=x-width/2,r=x+width/2,top=y-height/2,bottom=y+height/2;
        box(l,top+3,r,bottom+3,7,0x48140e09);
        box(l,top,r,bottom,7,color);
        if(hit)box(l,top,r,bottom,7,0x335f3414);
        outline(l+.6f,top+.6f,r-.6f,bottom-.6f,7,mode<2?0x93fff3cf:0x7694cafa,1);
        boolean icon=act.equals("host")||act.equals("scan")||act.equals("practice");
        if(icon){
            float xx=l+27;
            if(act.equals("host")){edge(xx-8,y,xx+8,y,fg,2.5f);edge(xx,y-8,xx,y+8,fg,2.5f);}
            if(act.equals("scan")){brackets(xx-9,y-9,xx+9,y+9,5,fg,2);edge(xx-8,y,xx+8,y,fg,1.7f);}
            if(act.equals("practice"))target(xx,y,12,SKY);
            edge(xx+21,y-11,xx+21,y+11,mode<2?0x50142647:0x63c2dfff,1);
        }
        mid(str,x+(icon?15:0),y,Math.min(18,height*.394f),fg,bold,width-(icon?72:act.startsWith("perk")?5:20));
        if(mode!=4)zone(act,l,top,r,bottom);
    }
    void titlebar(String name){
        mid(name,c,38,22,IVORY,heavy,w-135);small("back",w-38,38);
        emblem(39,38,19);
    }
    String num(int i){return i<10?"0"+i:""+i;}
    void sheet(float x,float y,float ww,float hh){
        box(x,y+5,x+ww,y+hh+5,9,0x600a0e09);
        box(x,y,x+ww,y+hh,9,PAPER);
        outline(x+5,y+5,x+ww-5,y+hh-5,6,0x863a69a4,1);
        for(int d=0;d<2;d++)for(int k=0;k<2;k++){
            float u=x+12+d*(ww-24),v=y+12+k*(hh-24);
            circle(u,v,2,HAIR,0);
        }
    }
    void showcase(float x,float y,float ww,float hh,int n,boolean full){
        sheet(x,y,ww,hh);
        float m=x+ww/2;
        Gun gun=Gun.ALL[n];
        float fy=y+hh;
        if(full){
            left("SENJATA PILIHAN",x+23,y+24,12,BRICK,bold,ww*.55f);
            right(num(n+1)+"   /   10",x+ww-23,y+24,13,LEATHER,bold,ww*.29f);
        }
        float iy=full?y+35:y+11,ib=fy-(full?108:115),hy=(iy+ib)/2;
        if(!full&&hh<220){ib=fy-100;hy=(iy+ib)/2;}
        float aw=ww-(full?92:47);
        for(int j=0;j<3;j++)circle(m,hy,(ib-iy)*(.22f+.11f*j),0x20396394,1);
        edge(m-aw*.44f,hy,m+aw*.44f,hy,0x23325c89,.8f);
        art.display(n,m,hy,aw,ib-iy);
        if(full){
            for(int i=0;i<2;i++){
                float cx=i==0?x+26:x+ww-26;
                String key=i==0?"prev":"next";
                if(down.equals(key))circle(cx,hy,18,0x2d2d5786,0);
                circle(cx,hy,16,0x8a2c5c8f,1.1f);arrow(cx,hy,2*i-1,INK);
                zone(key,cx-22,hy-24,cx+22,hy+24);
            }
            mid(gun.name,m,fy-94,23,INK,heavy,ww-40);
            mid(gun.capacity+" peluru    •    "+gun.power+" daya    •    "+(60000/gun.interval)+" / menit",m,fy-65,13.4f,LEATHER,regular,ww-35);
            button("armory","Pilih senjata",m,fy-32,ww-42,40,2);
        }else{
            float base=ib+13;
            mid(gun.name,m,base,20,INK,heavy,ww-34);
            mid(gun.tip,m,base+24,13,LEATHER,regular,ww-31);
            edge(x+17,base+40,x+ww-17,base+40,HAIR,1);
            String[] names={"DAYA","PELURU","PER MENIT","ISI ULANG"};
            String[] val={""+gun.power,""+gun.capacity,""+(60000/gun.interval),String.format(Locale.ROOT,"%.1f dtk",gun.load/1000f).replace('.',',')};
            for(int i=0;i<4;i++){
                float unit=(ww-25)/4,xx=x+12.5f+unit*(i+.5f);
                mid(val[i],xx,base+57,17,INK,bold,unit-6);
                mid(names[i],xx,base+75,10.5f,BRICK,bold,unit-6);
            }
        }
    }
    void home(){
        background();
        emblem(47,47,26);
        left("PIJAR ARENA",85,41,land?30:26,IVORY,heavy,w-246);
        left("13.2    /    KARIER +   LV "+a.level+"   ›",86,63,11.5f,SKY,bold,w-245);
        zone("profile",17,17,Math.min(w-163,271),76);
        small("orient",w-131,47);small("silent",w-85,47);small("guide",w-39,47);
        float x=land?w*.219f:c,bw=land?w*.375f:w-48;
        float start=land?h*.5f-30:h-191;
        float space=land?Math.min(65,h*.163f):63;
        if(land)showcase(w*.44f,87,w*.56f-24,h-111,a.gunIndex,true);
        else showcase(22,91,w-44,h-383,a.gunIndex,true);
        float yy=start-(land?52:55),unit=(bw-6)/2;
        box(x-bw/2,yy-21,x+bw/2,yy+21,10,0xdd071528);
        outline(x-bw/2,yy-21,x+bw/2,yy+21,10,0x667faddd,1);
        for(int i=0;i<2;i++){
            float xx=x+(i==0?-1:1)*(unit*.5f);
            boolean selected=a.online==(i==0);
            if(selected){
                box(xx-unit/2,yy-18,xx+unit/2,yy+18,8,0xff254773);
                outline(xx-unit/2,yy-18,xx+unit/2,yy+18,8,0xc693ceff,1);
            }
            float cx=xx-unit*.31f;
            int col=selected?WHITE:SOFT;
            if(i==0){
                circle(cx,yy,8,col,1.3f);edge(cx-8,yy,cx+8,yy,col,1);
                arc(cx-5,yy,9,-57,114,col,1);arc(cx+5,yy,9,123,114,col,1);
            }else{
                arc(cx,yy+6,13,225,90,col,1.5f);arc(cx,yy+6,8,225,90,col,1.5f);circle(cx,yy+5,2,col,0);
            }
            mid(i==0?"Online":"Wi-Fi lokal",xx+10,yy,15,col,bold,unit-35);
            zone(i==0?"online":"local",xx-unit/2,yy-21,xx+unit/2,yy+21);
        }
        button("host",a.online?"Buat ruang online":"Buat ruang lokal",x,start,bw,space-11,0);
        button("scan",a.online?"Gabung dengan QR":"Pindai QR teman",x,start+space,bw,space-11,1);
        button("practice","Coba kamera",x-28,start+2*space,bw-56,space-11,3);
        small("display",x+bw/2-23,start+2*space);
        if(a.online){
            float sy=land?h-32:h-20;
            float joint=x+.10f*bw;
            box(x-bw/2,sy-16,joint-4,sy+16,8,0xd5193352);
            mid(a.routeChoice(),x-bw*.20f-2,sy,13,ICE,bold,.60f*bw-16);
            zone("server",x-bw/2,sy-18,joint-4,sy+18);
            box(joint+4,sy-16,x+bw/2,sy+16,8,0xff214b7d);
            mid("Uji online",x+bw*.30f+2,sy,14,WHITE,bold,.40f*bw-17);
            zone("probe",joint+4,sy-18,x+bw/2,sy+18);
        }else button("watch13","Masuk sebagai wasit   /   Wi-Fi lokal",x,land?h-32:h-20,bw,32,3);
    }
    void armory(){
        background();titlebar("Pilih senjata");
        float x=land?w*.5f+4:19,y=land?72:66,ww=land?w-x-20:w-38;
        float ch=land?h-158:Math.min(270,h*.344f);
        showcase(x,y,ww,ch,a.choice,false);
        box(x+ww-91,y+6,x+ww-6,y+32,7,0xed102947);
        mid("Putar 3D",x+ww-48,y+19,13,IVORY,bold,75);
        zone("rotate13",x+ww-99,y,x+ww,y+39);
        float lx=land?18:19,ly=land?72:y+ch+14,lw=land?x-lx-14:w-38;
        float cw=(lw-8)/2,rh=((land?h-23:h-86)-ly+7)/5;
        for(int i=0;i<Gun.ALL.length;i++){
            float l=lx+(cw+8)*(i/5),top=ly+(i%5)*rh,hh=rh-7;
            boolean sel=i==a.choice;
            box(l,top,l+cw,top+hh,6,sel?SKY:0xff1f3a5b);
            outline(l,top,l+cw,top+hh,6,sel?IVORY:0x7187a9c9,1);
            mid(num(i+1),l+18,top+hh/2,12,sel?LEATHER:SKY,bold,22);
            left(a.screen==ROOM&&a.blocked(i)?"Dilarang":Gun.ALL[i].name,l+36,top+hh/2,Math.min(16,hh*.42f),sel?INK:IVORY,bold,cw-43);
            zone("pick"+i,l,top,l+cw,top+hh);
        }
        float preview=Math.min(107,ww*.34f);
        button("preview",a.muted?"Dibisukan":"Coba suara",x+preview/2,h-49,preview,48,a.muted?4:3);
        button("equip","Pakai "+Gun.ALL[a.choice].name,x+preview+(ww-preview+8)/2,h-49,ww-preview-8,48,a.screen==ROOM&&a.blocked(a.choice)?4:0);
    }
    void guide(){
        background();titlebar("Cara main");
        String[][] tips={
            {"Masuk satu ruang","Pilih Online atau Wi-Fi lokal.","Satu HP membuat ruang. Teman","memindai QR atau mengetik kode."},
            {"Aturan ronde","Admin mengatur mode, waktu,","nyawa dan skill. Pilih senjata","lalu tekan Saya siap."},
            {"Bidikan otomatis","Grup dan mode Lapangan perlu","GPS presisi. Di Kalibrasi, admin","bisa memulai uji 30 detik."},
            {"Uji bidik bergantian","Di Kalibrasi, bidik satu teman.","Ketuk Uji bidik. Minta teman","menjawab di HP yang dituju."}
        };
        for(int i=0;i<4;i++){
            float ww=land?c:w,x=land?(i%2)*ww:0,y=land?87+(i/2)*(h-145)/2:100+i*(h-225)/4;
            mid(num(i+1),x+35,y,16,SKY,bold,29);
            left(tips[i][0],x+60,y,16,IVORY,heavy,ww-76);
            for(int j=1;j<4;j++)left(tips[i][j],x+60,y+4+j*20,14.5f,SOFT,regular,ww-79);
        }
        mid("Pilih tempat lapang dan pribadi. Jangan berlari.",c,h-(land?62:94),13.5f,SKY,regular,w-37);
        button("tools","Panduan bidikan",c,h-(land?31:48),234,land?33:48,1);
    }
    void brackets(float l,float y,float r,float b,float len,int col,float size){
        for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2){
            float x=i>0?l:r,z=j>0?y:b;
            edge(x,z,x+i*len,z,col,size);edge(x,z,x,z+j*len,col,size);
        }
    }
    void scan(){
        float dim=Math.min(w*(land?.43f:.73f),h*(land?.58f:.48f)),y=cy;
        float l=c-dim/2,r=c+dim/2,u=y-dim/2,b=y+dim/2;
        int tint=0xbc091528;
        box(-ox/s,-oy/s,w+ox/s,u,0,tint);box(-ox/s,b,w+ox/s,h+oy/s,0,tint);
        box(-ox/s,u,l,b,0,tint);box(r,u,w+ox/s,b,0,tint);
        brackets(l,u,r,b,28,SKY,4);
        float bar=y+dim*.46f*(float)Math.sin(t*2f);edge(l+4,bar,r-4,bar,SKY,1.5f);
        small("back",w-37,37);
        mid(a.online?"Pindai QR online":"Pindai QR lokal",c,u-(land?36:49),land?20:23,IVORY,heavy,w-135);
        button("manual",a.online?"Masukkan kode ruang":"Masukkan IP dan PIN",c,b+(land?37:65),Math.min(289,w-48),44,0);
    }
    void connecting(){
        background();arc(c,cy-53,26,t*208,245,SKY,3.5f);
        headline(!a.testStage.isEmpty()?a.testStage:!a.online?"Menyambung ke Wi-Fi…":a.serverUsed<0?"Menguji koneksi…":a.opening?"Membuka ruang…":"Menghubungi admin…",cy+2,21);
        if(a.online)mid(a.testStage.contains("lobi")||a.testStage.contains("admin baru")?"Memulai ruang baru":!a.testStage.isEmpty()?"2 koneksi di HP ini    /    "+(a.serverPick<0?"Otomatis":Relay.NAMES[a.serverPick]):a.serverUsed>=0?a.routeText():!a.opening?"Mengikuti server pada undangan":a.serverPick<0?"Pijar HTTPS   •   3 jalur MQTT":Relay.NAMES[a.serverPick],c,cy+34,14,ICE,bold,w-40);
        button("home","Batal",c,cy+87,205,44,1);
    }
    String stock(int n){return n==0?"Tanpa batas":n+" nyawa";}
    void step(String key1,String key2,String name,String value,float x,float y,float ww,boolean enabled){
        left(name,x,y,15,IVORY,bold,ww-199);
        float r=x+ww;
        button(key1,"−",r-159,y,40,38,enabled?3:4);
        button(key2,"+",r-20,y,40,38,enabled?3:4);
        mid(value,r-89.5f,y,16,enabled?SKY:SOFT,bold,90);
    }
    void toggle(String key,String name,boolean on,float x,float y,float ww){
        left(name,x,y,15,IVORY,bold,ww-110);
        right(on?"ON":"OFF",x+ww-62,y,14,on?SKY:SOFT,bold,46);
        box(x+ww-50,y-12,x+ww,y+12,12,on?SKY:SLATE);
        circle(x+ww-(on?13:37),y,9,on?INK:IVORY,0);
        zone(key,x,y-21,x+ww,y+21);
    }
    void unavailableRow(String name,String why,float x,float y,float width){
        left(name,x+2,y,14.5f,0xff8ea8c1,bold,width*.49f);
        right(why,x+width-4,y,13,SOFT,regular,width*.5f);
    }
    void choose(String key,String title,String value,float x,float y,float width){
        box(x,y-19,x+width,y+19,8,TILE);
        left(title,x+12,y,14.5f,WHITE,bold,width*.57f);
        right(value,x+width-28,y,14,ICE,bold,width*.38f-8);arrow(x+width-13,y,1,SKY);
        zone(key,x,y-19,x+width,y+19);
    }
    void settings(){
        int m=a.draftMode;
        mast("Atur ronde","ADMIN    /    "+Room.SHORT[m].toUpperCase(Locale.ROOT));
        button("explain",a.tab==0?"Cara main":"Panduan",w-119,34,102,37,3);
        float x=20,ww=w-40;
        String[] names={"Mode","Ronde","Tim","Event","Senjata"};
        tabs("tab",names,a.tab,5,x,86,ww);
        float col=land?(ww-19)/2:ww,r=land?c+9.5f:x,y=134,y2=land?y:334;
        boolean teams=Room.split(m),restricted=m==Room.HOT||m==Room.TRAITOR||m==Room.CONTRACT||m==Room.CHAMBER;
        if(a.tab==0){
            filters("category",Room.CATEGORIES,a.category,x,132,col);
            int[] list=Room.GROUPS[a.category];
            float step=land?Math.min(67,(h-214)/3):57;
            for(int i=0;i<list.length;i++){
                int k=list[i];
                String display=k==Room.TDM||k==Room.FFA||k==Room.VIP||k==Room.ROYAL||k==Room.ZOMBIE||k==Room.BOUNTY?Room.MODES[k]:Room.SHORT[k];
                option("mode"+k,display,x+(i%2)*(col+6)/2,157+(i/2)*step,(col-6)/2,step-7,k==m,a.mode==k,false);
            }
            float top=land?117:342,height=land?Math.min(118,73+(h-360)*.28f):Math.min(175,97+(h-675)*.28f);
            landscape(r,top,col,height,m);
            left(Room.minimum(m)+"–6 PEMAIN    /    "+(Room.outdoor(m)?"GPS":Room.solo(m)?"SOLO":Room.special(m)?"PERAN":"TIM"),r+14,top+height*.28f,12,ICE,bold,col*.68f);
            left(Room.MODES[m],r+14,top+height*.66f,20,WHITE,heavy,col*.75f);
            paragraph(Handbook.WIN[m],r+3,top+height+20,col-6,14,IVORY,land?4:5);
            String allowance=Room.timer(a.draftDuration)+"     •     "+livesFor(m,Room.stock(m,a.draftLife));
            mid(allowance,r+col/2,h-(land?77:110),13.5f,SKY,bold,col);
        }else if(a.tab==1){
            step("shorten","extend","Durasi",Room.timer(a.draftDuration),x,y,col,true);
            step("fewer","more","Nyawa",stock(Room.stock(a.draftMode,a.draftLife)),x,y+44,col,!Room.fixed(a.draftMode));
            if(restricted)mid("Skill dan misi mati di mode ini.",x+col/2,y+110,15,FOG,bold,col);
            else{
                toggle("skills","Skill pemain",a.draftSkills,x,y+88,col);
                toggle("walking","Misi langkah",a.draftWalking,x,y+132,col);
            }
            if(Room.outdoor(a.draftMode))choose("spot","Radius arena",Room.radius(a.dSpot)+" m",r,y2,col);
            else choose("strict","Pengenalan",a.draftDuel?"Senter":(a.dOpt&16)!=0?"Siang + GPS":"Siang",r,y2,col);
            choose("series","Turnamen",a.dSeries==1?"1 ronde":"Best of "+a.dSeries,r,y2+44,col);
            choose("respawn","Waktu respawn",tenths(a.dRespawn)+" dtk",r,y2+88,col);
            if(restricted||!a.draftSkills)unavailableRow("Jeda skill","Skill nonaktif",r,y2+132,col);
            else choose("cd","Jeda skill",a.dRate+"%",r,y2+132,col);
        }else if(a.tab==2){
            if(m==Room.CHAMBER)unavailableRow("Class pemain","Tanpa class",x,y,col);
            else toggle("flag1","Class pemain",(a.dOpt&1)!=0,x,y,col);
            if(teams){
            if((a.dOpt&1)!=0)toggle("flag8","Class unik per tim",(a.dOpt&8)!=0,x,y+44,col);
            else unavailableRow("Class unik per tim","Class nonaktif",x,y+44,col);
            toggle("flag4","Friendly fire",(a.dOpt&4)!=0,x,y+88,col);
            if(a.draftMode==Room.HILL)choose("spot","Zona",Room.FIELD[a.dSpot],x,y+132,col);
            else mid("Biru muda = Biru   •   Gelap = Merah",x+col/2,y+132,13,SOFT,regular,col);
            for(int i=0;i<6;i++){
                float l=r+(i%2)*(col+6)/2;
                int team=Room.side(a.dRed,i);
                button("side"+i,a.player(i)+"   /   "+sides[team],l+(col-6)/4,y2+(i/2)*44,(col-6)/2,37,(a.mask&(1<<i))==0?4:team==0?0:3);
            }
            button("mix","Acak tim",r+col*.25f-2,y2+132,col/2-5,38,1);
            button("std","Reset",r+col*.75f+2,y2+132,col/2-5,38,3);
            }else{
                left("Pembagian pemain",x,y+58,16,ICE,bold,col);
                left(a.draftMode==Room.CLASSIC?"Nomor ganjil Biru, genap Merah.":Room.solo(a.draftMode)?"Semua bermain sendiri.":"Peran dibagikan saat mulai.",x,y+90,15,WHITE,regular,col);
                box(r,y2-18,r+col,y2+121,10,TILE);
                left("Tim manual tersedia di",r+15,y2+10,15,ICE,bold,col-30);
                left("TDM, VIP, Hill, Estafet",r+15,y2+50,18,WHITE,heavy,col-30);
                left("dan 6 mode tim GPS.",r+15,y2+82,18,WHITE,heavy,col-30);
            }
        }else if(a.tab==3){
            if(m==Room.CHAMBER||m==Room.DARK)unavailableRow("Event acak",m==Room.DARK?"Blackout berkala":"Nonaktif",x,y,col);
            else toggle("flag2","Event acak",(a.dOpt&2)!=0,x,y,col);
            for(int i=0;i<7;i++){
                float ex=i<3?x:r,ey=i<3?y+(i+1)*44:y2+(i-3)*44;
                String lock=m==Room.DARK||m==Room.CHAMBER?"Aturan tetap":(a.dOpt&2)==0?"Event nonaktif":restricted&&i!=3?"Khusus Blackout":
                        i==1&&m==Room.GUN?"Gun Game":i==1&&(a.dBanned&1)!=0?"Pistol dilarang":
                        i==5&&Room.outdoor(m)?"Di luar Lapangan":i==6&&!a.draftSkills?"Skill nonaktif":"";
                if(!lock.isEmpty())unavailableRow(Room.EVENT[i],lock,ex,ey,col);
                else toggle("event"+i,Room.EVENT[i],(a.dEvents&(1<<i))!=0,ex,ey,col);
            }
        }else{
            float unit=(ww+6)/(land?5:2);
            for(int i=0;i<10;i++){
                int n=land?5:2;
                button("ban"+i,Gun.ALL[i].name,x+(i%n+.5f)*unit-3,y+(i/n)*46,unit-6,39,m==Room.GUN||m==Room.CHAMBER?4:(a.dBanned&(1<<i))!=0?3:0);
            }
            float at=land?y+100:y+249;
            if(restricted||m==Room.ROYAL)unavailableRow("Bom per pemain",restricted?"Tanpa bom":"1 bom",x,at,col);
            else choose("bombs","Bom per pemain",a.dBombs+" unit",x,at,col);
            mid(m==Room.CHAMBER?"Pistol saja. Satu peluru.":m==Room.GUN?"Gun Game memakai semua senjata.":"Biru muda berarti diizinkan.",r+col/2,land?at:at+50,13,SOFT,regular,col);
        }
        String hint=a.tab==2&&teams?"Ketuk nomor untuk pindah tim.":a.tab==3?(m==Room.DARK?"Blackout 6 dtk tiap 20 dtk.":m==Room.CHAMBER?"Tanpa event acak.":(a.dOpt&2)==0?"Aktifkan Event acak untuk memilih.":restricted?"Mode ini hanya memakai Blackout.":a.dEvents==0?"Belum ada event yang dipilih.":"Event acak setiap 45–60 detik."):a.tab==0?(Integer.bitCount(a.mask)<Room.minimum(m)?"Perlu "+(Room.minimum(m)-Integer.bitCount(a.mask))+" pemain lagi.":Room.outdoor(m)?"Semua HP perlu GPS presisi.":"Ketuk Cara main untuk melihat tips."):"Perubahan membatalkan status siap.";
        mid(hint,land?x+col/2:c,h-(land?36:85),13,FOG,regular,col);
        button("saveRules","Terapkan",r+col/2,h-36,col,43,0);
    }
    void outdoors(){
        mast("Mode luar ruangan","PENGATURAN HP INI");
        float col=land?c-30:w-40,l=20,r=land?c+10:l,y=land?102:116,z=land?102:337;
        toggle("sun","Kontras otomatis",a.sun,l,y,col);
        choose("quality","Efek grafis",new String[]{"Rendah","Sedang","Tinggi"}[a.quality],l,y+54,col);
        choose("fps","Target layar",a.fps+" FPS",l,y+108,col);
        toggle("eco","Hemat baterai",a.eco,l,y+162,col);
        choose("commentary","Komentator",new String[]{"Pria","Wanita","Mati"}[a.commentary],r,z,col);
        button("testMotion",a.calMotion?"Mengukur…":"Kalibrasi gerak",r+col/2,z+58,col,43,a.calMotion?4:1);
        mid(a.calMotion?"Langkahkan kaki di tempat selama 3,5 dtk.":"Pegang HP seperti saat bermain, lalu jalan di tempat.",r+col/2,z+98,13,WHITE,regular,col);
        button("sensor13","Kamera "+new String[]{"480p","720p","1080p"}[a.cameraDetail]+"   /   Deteksi "+new String[]{"hemat","seimbang","cepat"}[a.detectorDetail],r+col/2,z+137,col,38,3);
        mid(a.thermal?"HP panas • Hemat otomatis":a.eco?"Hemat aktif • Batas 24 FPS":"Gerak "+Math.round(100*a.baseline)+"%   •   Kamera saat dibuka lagi",r+col/2,z+176,12,SOFT,regular,col);
        button("fieldBack","Selesai",c,h-39,Math.min(w-40,342),44,0);
    }
    float hand(float x){return a.leftHand?w-x:x;}
    int aimColor(int state){
        switch(state){
            case MainActivity.AIM_READY:return RED;
            case MainActivity.AIM_FRIEND:return SKY;
            case MainActivity.AIM_SHIELD:return 0xffce8aff;
            case MainActivity.AIM_WAIT:return 0xffffce48;
            default:return WHITE;
        }
    }
    // Status changes only the outline. The centre stays at the existing aim point.
    void battleSight(int state,float d,boolean scoped){
        int col=aimColor(state);
        if(a.aimShapes&&state!=MainActivity.AIM_NONE){
            statusSight(state,Math.max(14,Math.min(24,d)),col);
        }else if(scoped){
            circle(c,cy,3.1f,INK2,0);circle(c,cy,2.3f,col,0);
        }else reticle(a.sight,c,cy,d,col);
    }
    void statusSight(int state,float r,int col){
        for(int pass=0;pass<2;pass++){
            int k=pass==0?0xe7091021:col;
            float stroke=pass==0?5:2.4f;
            switch(state){
                case MainActivity.AIM_READY:
                    for(int side=-1;side<=1;side+=2){
                        edge(c,cy-r,c+side*r,cy,k,stroke);
                        edge(c+side*r,cy,c,cy+r,k,stroke);
                    }
                    break;
                case MainActivity.AIM_WAIT:
                    for(int j=0;j<4;j++)arc(c,cy,r,15+j*90,60,k,stroke);
                    break;
                case MainActivity.AIM_FRIEND:
                    for(int j=0;j<2;j++){
                        float y=cy-r*(1-j*.52f);
                        edge(c-r*.85f,y+r*.48f,c,y,k,stroke);
                        edge(c,y,c+r*.85f,y+r*.48f,k,stroke);
                    }
                    break;
                case MainActivity.AIM_SHIELD:
                    for(int side=-1;side<=1;side+=2){
                        float x=c+side*r*.82f;
                        edge(c,cy-r,x,cy-r*.68f,k,stroke);
                        edge(x,cy-r*.68f,x,cy+r*.34f,k,stroke);
                        edge(x,cy+r*.34f,c,cy+r,k,stroke);
                    }
                    break;
            }
            circle(c,cy,pass==0?3.6f:2.1f,k,0);
        }
    }
    void reticle(int style,float x,float y,float d,int col){
        for(int i=0;i<2;i++){
            int k=i==0?0xe7091021:col;
            float z=i==0?4.5f:2;
            if(style==0){
                circle(x,y,d,k,z);target(x,y,i==0?11:9,k);
            }else if(style==1){
                for(int n=-1;n<=1;n+=2){
                    edge(x+5*n,y,x+d*n,y,k,z);edge(x,y+n*5,x,y+d*n,k,z);
                }
            }else if(style==3)brackets(x-d,y-d,x+d,y+d,d*.4f,k,z);
            if(style!=0)circle(x,y,(style==2?3.5f:1.7f)+(1-i)*1.8f,k,0);
        }
    }
    void displaySettings(){
        float width=Math.min(land?686:440,w-28),height=land?332:544;
        float x=c-width/2,y=cy-height/2,l=x+18,ww=land?(width-64)/2:width-36,r=land?c+14:l;
        box(x,y,x+width,y+height,18,0xfa09162b);
        outline(x,y,x+width,y+height,18,0xb36189b7,1.3f);
        button("cueBuzz",a.cueBuzz?"Getar aktif":"Getar mati",x+width/2-13,y+27,Math.min(150,width-246),35,a.cueBuzz?0:3);
        button("presets","Preset",l+42,y+27,84,35,3);
        button("quiet",a.quiet?"Tembak pelan":"Suara normal",x+width-71,y+27,114,35,a.quiet?0:3);
        float ty=y+(land?70:83),gap=land?48:52;
        step("thin","solid","Opasitas panel",a.opacity+"%",l,ty,ww,true);
        step("dark","bright","Kecerahan",a.brightness+"%",l,ty+gap,ww,true);
        step("smaller","bigger","Ukuran tombol",a.buttonSize+"%",l,ty+2*gap,ww,true);
        if(land)edge(c,ty-15,c,ty+2*gap+15,0x546089b9,1);
        else{edge(l,ty+gap*2+31,l+ww,ty+gap*2+31,0x546089b9,1);ty+=gap*3+10;}
        toggle("hand","Tembak di kiri",a.leftHand,r,ty,ww);
        toggle("labels","Label tombol",a.showLabels,r,ty+gap,ww);
        toggle("model","Model senjata",a.showWeapon,r,ty+2*gap,ww);
        float by=y+height-(land?114:130),full=width-36,unit=(full-(land?130:86))/4;
        float shapeWidth=full-4*unit-6;
        button("aimShapes","",l+shapeWidth/2,by,shapeWidth,42,a.aimShapes?0:3);
        int shapeInk=a.aimShapes?INK:IVORY;
        mid("Bentuk",l+shapeWidth/2,by-8,13,shapeInk,bold,shapeWidth-6);
        mid(a.aimShapes?"AKTIF":"MATI",l+shapeWidth/2,by+8,11,shapeInk,bold,shapeWidth-6);
        for(int j=0;j<4;j++){
            float center=x+width-18-(3.5f-j)*unit;
            boolean sel=j==a.sight;
            box(center-unit/2+4,by-21,center+unit/2-4,by+21,9,sel?0xff244a73:0xff142740);
            if(sel)outline(center-unit/2+4,by-21,center+unit/2-4,by+21,9,SKY,1.5f);
            reticle(j,center,by,13,sel?SKY:IVORY);
            zone("sight"+j,center-unit/2+2,by-21,center+unit/2-2,by+21);
        }
        float third=full/3;
        button("outdoor","Grafis & suara",l+third*.5f,y+height-74,third-5,28,3);
        button("pingGraph",a.showPing?"Ping aktif":"Ping mati",l+third*1.5f,y+height-74,third-5,28,a.showPing?0:3);
        button("impact",a.showImpact?"Info kena ON":"Info kena OFF",l+third*2.5f,y+height-74,third-5,28,a.showImpact?0:3);
        button("defaults","Reset",l+full*.12f,y+height-36,full*.24f-5,44,3);
        button("arrange","Susun tombol",l+full*.47f,y+height-36,full*.46f-7,44,0);
        button("finishDisplay","Selesai",l+full*.85f,y+height-36,full*.30f-5,44,1);
    }
    void trialPrompt(){
        float span=Math.min(w-32,422),l=c-span/2,r=c+span/2;
        box(0,0,w,h,0,0xc3030c18);
        box(l,cy-109,r,cy+109,15,DEEP);
        outline(l,cy-109,r,cy+109,15,RIM,1.5f);
        target(l+30,cy-80,11,SKY);
        left("UJI BIDIK    /    KAMU "+a.player(a.id),l+52,cy-80,13,SKY,bold,span-134);
        right(Math.max(0,(a.askEnd-now+999)/1000)+" dtk",r-20,cy-80,13,ICE,bold,64);
        edge(l+20,cy-59,r-20,cy-59,RIM,1);
        mid("Apakah "+a.player(a.asker)+" membidikmu?",c,cy-28,23,WHITE,heavy,span-38);
        mid("Lihat siapa yang mengarahkan kamera.",c,cy+2,15,IVORY,regular,span-34);
        mid("Nyawa dan skor tetap sama.",c,cy+24,14,FOG,regular,span-34);
        float unit=(span-42)/2;
        button("trialNo","Bukan saya",l+16+unit/2,cy+69,unit,46,3);
        button("trialYes","Ya, benar",r-16-unit/2,cy+69,unit,46,0);
    }
    void identityMenu(){
        // The reticle and inference both use the true optical center, even in portrait.
        float yy=cy,rx=land?Math.min(w*.145f,(h-166)*.4f):Math.min(c-43,cy-202),ry=rx*1.02f;
        Vision.Box sight=a.feed.target;
        boolean field=a.daylight();
        boolean good=a.seesBody()&&(field||a.needsLight()||sight.people==1);
        int dest=a.trialTarget();
        boolean valid=good&&dest>=0;
        int dial=valid?(a.mode==Room.CLASSIC||Room.split(a.mode)||Room.solo(a.mode)?a.rival(dest)?LOCK:SKY:ICE):good?ICE:WHITE;
        box(0,0,w,66,0,0xed081426);
        titlebar("Kalibrasi kamera");
        brackets(c-rx,yy-ry,c+rx,yy+ry,19,dial,2.5f);
        reticle(a.sight,c,yy,19,dial);
        float width=land?Math.min((w-2*rx-45)/2,207):w-48;
        String[] key={"01    TUBUH",field?"02    LOKASI":"02    CAHAYA","03    IDENTITAS","04    KONEKSI"};
        String body=sight!=null&&sight.crowded?"Pemain bertumpuk":sight!=null&&!field&&!a.needsLight()&&sight.people>1?"Lebih dari satu":good?"Stabil  •  "+Math.round(100*sight.confidence)+"%":a.cameraHealthy()?"Bidik satu pemain":"Menyiapkan kamera";
        String[] status={body,field?a.dayStatus():a.lightLevel(),
            field?(valid?a.trialName(dest):a.day.hint):
            !a.needsLight()?(valid?a.player(dest)+"  •  Duel":"Duel tanpa senter"):!a.available()?"Senter tak tersedia":!a.calLight?"Uji belum aktif":
            valid?a.trialName(dest):
            sight!=null&&sight.id==Tracker.CONFLICT?"Ada pantulan":sight!=null&&sight.id==Tracker.WAIT?"Cek sinyal HP":"Menunggu sinyal",a.ping()};
        for(int j=0;j<4;j++){
            float x=land?(j<2?16:w-width-16):24,y=land?yy+(j%2==0?-39:39):j<2?101+51*j:h-165+51*(j-2);
            box(x,y-23,x+width,y+(land?34:23),9,0xe30c1e37);
            if(j==3&&a.showPing&&a.pingCount>0&&now-a.netAge<4300){
                if(land){
                    left("PING",x+12,y-7,12,SKY,bold,39);
                    spark(x+55,y-7,width-68,16);
                }else spark(x+12,y,width*.35f,20);
            }else left(key[j],x+12,y+(land?-6:0),12,SKY,bold,land?width-24:width*.39f);
            int col=j==2&&valid?dial:WHITE;
            if(land)left(status[j],x+12,y+16,14,col,bold,width-24);
            else right(status[j],x+width-12,y,14,col,bold,width*.54f);
        }
        boolean align=field&&a.id==0&&a.day.enabled;
        int n=2+(field||a.needsLight()?1:0)+(align?1:0);
        float unit=Math.min(186,(w-20)/n),x=c-unit*(n-1)/2;
        boolean pending=a.waiting>=0;
        box(0,h-79,w,h,0,0xee071322);
        String hint=pending?"Menunggu jawaban "+a.player(a.waiting)+"  •  "+Math.max(0,(a.waitEnd-now+999)/1000)+" dtk":
            now<a.reportEnd?a.report:
            field&&a.alignUntil>now?a.alignHint():
            field&&a.dayGood()&&a.missingGPS()>=0?"Menunggu GPS presisi "+a.player(a.missingGPS())+"…":
            valid?(field||a.needsLight()?"Cek nomor pemain, lalu minta konfirmasi.":"Duel menganggap satu tubuh sebagai lawan."):
            field?a.alignHint():a.needsLight()?"Uji senter di semua HP. Bidik dada.":Integer.bitCount(a.mask)<2?"Tunggu teman bergabung untuk uji bidik.":"Arahkan kamera ke satu pemain saja.";
        mid(hint,c,h-65,13,pending||now<a.reportEnd?SKY:IVORY,bold,w-22);
        if(field){
            button("testGPS",a.day.enabled?"Matikan GPS":"Aktifkan GPS",x,h-31,unit-7,40,pending?4:a.day.enabled?3:1);x+=unit;
        }
        if(align){
            button("align",a.alignUntil>now?"Berjalan…":"Uji 30 dtk",x,h-31,unit-7,40,a.alignUntil>now||pending?4:1);x+=unit;
        }
        if(a.needsLight()){
            button("testLamp",a.calLight?"Matikan uji":"Uji senter",x,h-31,unit-7,40,a.available()&&!pending?3:4);x+=unit;
        }
        button("aimTest"+dest,pending?"Menunggu":valid?"Uji bidik "+a.player(dest):"Tanpa kunci",x,h-31,unit-7,40,!pending&&now>=a.trialNext?0:4);
        button("doneID","Kembali",x+unit,h-31,unit-7,40,1);
    }
    static final int DEEP=0xff081425,TILE=0xff172c45,RIM=0xff315073,ICE=0xff98d7ff,FOG=0xffadcae3;
    final String[] bombName={"Bom","EMP","Tembus"};
    void mast(String title,String sub){
        g.drawColor(DEEP);
        fade(0,h,0x63152e4d,0x00091424);
        emblem(37,34,20);
        left(title,69,26,21,IVORY,heavy,w-(a.screen==ROOM?245:155));
        left(sub,69,49,12,ICE,bold,w-(a.screen==ROOM?245:155));
        small("back",w-38,34);
    }
    void pine(float x,float y,float d,int color){
        edge(x,y,x,y-d*.73f,color,Math.max(1,d*.044f));
        for(int j=0;j<4;j++){
            float top=y-d+j*d*.175f,wide=d*(.11f+j*.038f);
            polygon(color,x,top,x+wide,top+d*.37f,x+.04f*d,top+d*.34f,x,top+d*.39f,x-wide,top+d*.37f);
        }
    }
    void landscape(float x,float y,float ww,float hh,int m){
        int theme=Room.category(m);
        int sky=theme==3?0xff1859a1:theme==0?0xff3f8ebc:theme==1?0xff425ba2:0xff735a86;
        int low=theme==3?0xffffd7a9:theme==0?0xffb5daec:theme==1?0xfff2b18b:0xffffc889;
        box(x,y,x+ww,y+hh,14,0xff142e52);
        g.save();g.translate(x,y);g.scale(ww/360f,hh/148f);
        ink(WHITE,0);p.setShader(new LinearGradient(0,0,0,116,sky,low,Shader.TileMode.CLAMP));
        g.drawRect(109,1,358,122,p);p.setShader(null);
        light(296,48,57,0x73fff0c9);circle(296,48,20,0xffffedbc,0);
        for(int i=0;i<4;i++){
            int a=216+i*28;
            edge(a,33+8*(i%2),a+22,33+8*(i%2),0x52fcf4db,1.5f);
        }
        polygon(0xff527795,113,103,206,60,233,68,261,41,282,74,310,68,357,39,357,133,113,133);
        polygon(0xff385d80,166,112,226,82,248,85,261,41,282,74,295,84,338,64,357,76,357,126);
        polygon(0xff82afc0,238,64,261,41,269,54,259,50,253,60,253,54);
        polygon(0xff244261,127,106,210,88,234,100,265,83,293,103,331,80,357,86,357,137,127,137);
        for(int i=0;i<16;i++)pine(175+i*12,106-i%3*4,11+i*29%25,0xff1d3a51);
        polygon(0xff152b43,122,130,245,101,297,113,356,88,356,137,346,146,122,146);
        polygon(0xff0a1c31,132,112,225,120,260,97,293,92,322,109,349,114,349,145,133,145);
        for(int i=0;i<5;i++)pine(305+i*10,124+i%3*4,18+i*7,0xff0a1c31);
        edge(280,94,280,45,IVORY,1.7f);
        polygon(LOCK,281,45,305,49,297,54,304,61,281,57);
        ink(WHITE,0);p.setShader(new LinearGradient(132,0,294,0,0xff102a49,0x00102a49,Shader.TileMode.CLAMP));
        g.drawRect(108,0,295,148,p);p.setShader(null);
        box(2,1,111,146,11,0xff102a49);
        g.restore();
        outline(x+.5f,y+.5f,x+ww-.5f,y+hh-.5f,13,0x804e7394,1);
    }
    void checkmark(float x,float y,int col){
        edge(x-4,y,x-1,y+3,col,1.9f);edge(x-1,y+3,x+5,y-4,col,1.9f);
    }
    void locker(String action,String label,String value,float x,float y,float ww,float hh,int kind,boolean enabled){
        box(x,y,x+ww,y+hh,9,enabled?TILE:0xff132337);
        outline(x,y,x+ww,y+hh,9,enabled?RIM:0xff233b51,1);
        int col=enabled?ICE:0xff8499af;
        float b=x+20,m=y+hh/2;
        if(kind==0)target(b,m,11,col);
        if(kind==1){outline(b-9,m-7,b+9,m+9,3,col,1.6f);outline(b-4,m-10,b+4,m-7,1,col,1.3f);edge(b-4,m+1,b+4,m+1,col,2);edge(b,m-3,b,m+5,col,2);}
        if(kind==2)star(b,m,11,col);
        if(kind==3){brackets(b-9,m-9,b+9,m+9,6,col,1.6f);circle(b,m,4,col,1.4f);}
        left(label,x+37,m-9,11.5f,col,bold,ww-54);left(value,x+37,m+8,15,enabled?IVORY:SOFT,bold,ww-54);
        if(enabled){arrow(x+ww-12,m,1,FOG);zone(action,x,y,x+ww,y+hh);}
    }
    // Headings use the same geometry as interactive zones. Wrap body copy before scaling text.
    float paragraph(String msg,float x,float y,float width,float size,int color,int lines){
        p.setTypeface(regular);p.setTextSize(size);
        int first=0;
        for(int n=0;n<lines&&first<msg.length();n++){
            int end=msg.length();
            if(n+1<lines)while(end>first&&p.measureText(msg.substring(first,end))>width){
                int at=msg.lastIndexOf(' ',end-1);
                if(at<=first)break;
                end=at;
            }
            left(msg.substring(first,end),x,y,size,color,regular,width);
            first=end+1;y+=size*1.32f;
        }
        return y;
    }
    void tabs(String key,String[] titles,int sel,int count,float x,float y,float width){
        float unit=width/count;
        box(x,y-20,x+width,y+20,10,0xff101f35);
        for(int i=0;i<count;i++){
            boolean active=i==sel;
            float l=x+unit*i;
            if(active||down.equals(key+i))box(l+2,y-18,l+unit-2,y+18,8,active?0xff24496f:SLATE);
            mid(titles[i],l+unit/2,y-1,15,active?WHITE:FOG,bold,unit-9);
            if(active)box(l+unit*.32f,y+16,l+unit*.68f,y+19,2,SKY);
            zone(key+i,l,y-21,l+unit,y+21);
        }
    }
    void filters(String key,String[] list,int sel,float x,float y,float width){
        float cell=(width+4)/list.length;
        for(int i=0;i<list.length;i++){
            float l=x+i*cell;
            if(i==sel)box(l,y-16,l+cell-4,y+16,7,SKY);
            else if(down.equals(key+i))box(l,y-16,l+cell-4,y+16,7,TILE);
            mid(list[i],l+cell/2-2,y,14,i==sel?DEEP:FOG,bold,cell-7);
            zone(key+i,l,y-19,l+cell-4,y+19);
        }
    }
    void option(String action,String name,float x,float top,float width,float height,boolean selected,boolean used,boolean locked){
        int col=selected?ICE:locked?0xff859cb4:IVORY;
        box(x,top,x+width,top+height,8,selected?0xff163c60:down.equals(action)?SLATE:TILE);
        if(selected)outline(x+.65f,top+.65f,x+width-.65f,top+height-.65f,8,SKY,1.3f);
        float m=top+height/2;
        if(used){circle(x+16,m,7,ICE,0);checkmark(x+16,m,DEEP);}
        else if(locked){
            outline(x+11,m-1,x+20,m+6,2,col,1.3f);
            arc(x+15.5f,m-1,3.3f,180,180,col,1.3f);
        }
        left(name,x+(used||locked?29:13),m,15,col,bold,width-(used||locked?36:20));
        zone(action,x,top,x+width,top+height);
    }
    String livesFor(int mode,int lives){
        return mode==Room.HUNT?"Pelari 1 nyawa":lives==0?"Nyawa tak terbatas":lives+" nyawa";
    }
    void stepSketch(int step,float x,float y,float scale){
        g.save();g.translate(x,y);g.scale(scale,scale);
        circle(0,0,42,0xff1a3a5b,0);circle(0,0,50,0x554e83b8,1);
        if(step==0){
            box(-26,-40,26,40,8,INK2);outline(-26,-40,26,40,8,SKY,1.8f);
            box(-21,-26,21,17,2,WHITE);
            for(int i=0;i<3;i++){
                float l=i==1?4:-16,t=i==2?-2:-21;
                outline(l,t,l+11,t+11,.6f,INK2,2.5f);box(l+3,t+3,l+8,t+8,0,INK2);
            }
            box(3,-3,9,5,0,INK2);box(9,5,15,10,0,INK2);box(12,-3,17,2,0,INK2);box(-7,27,7,30,2,SKY);
            brackets(-39,-31,39,22,12,LOCK,2);
        }else if(step==1){
            polygon(0x933775b3,0,24,-41,-25,41,-25);
            edge(-36,-19,0,24,SKY,1.5f);edge(36,-19,0,24,SKY,1.5f);
            for(int i=-1;i<=1;i++){
                float tx=i*36,ty=i==0?23:-19;
                polygon(i==0?SKY:LOCK,tx-11,ty-6,tx,ty+10,tx+11,ty-6);
                circle(tx,ty-12,12,i==0?SKY:LOCK,0);circle(tx,ty-12,4,INK2,0);
            }
            mid("GPS",0,0,13,WHITE,bold,36);
        }else{
            box(-61,-34,61,34,9,INK2);outline(-61,-34,61,34,8,SKY,1.8f);
            box(-52,-28,52,28,4,0xff204564);circle(0,-12,8,0xffffca89,0);
            polygon(0xffff8748,-22,9,-11,-2,11,-2,22,9,16,14,12,10,12,27,-12,27,-12,10,-16,14);
            brackets(-30,-23,30,23,9,WHITE,2);target(0,8,8,WHITE);
            circle(49,27,13,SKY,0);checkmark(49,27,INK2);
        }
        g.restore();
    }
    void showSteps(){
        background();titlebar("3 langkah bermain");
        boolean gps=a.daylight();
        float gap=11,wide=land?(w-40-2*gap)/3:w-40,high=land?h-92:(h-92-2*gap)/3;
        for(int i=0;i<3;i++){
            float x=20+(land?i*(wide+gap):0),y=72+(land?0:i*(high+gap));
            box(x,y,x+wide,y+high,13,TILE);outline(x,y,x+wide,y+high,13,RIM,1);
            float bw=land?wide:wide*.37f;
            float artH=land?high*.48f:high;
            stepSketch(i,x+bw/2,y+artH/2,Math.min(1.35f,Math.min(bw/144,artH/118)));
            float tx=x+(land?15:bw+2),ty=y+(land?artH+11:high*.24f);
            float usable=x+wide-tx-13;
            left(i==0?"01    Masuk ruang":i==1?(gps?"02    Kalibrasi GPS":"02    Atur posisi"):"03    Uji bidik",tx,ty,17,ICE,bold,usable);
            String msg=i==0?"Admin ketuk + Undang. Teman pindai QR. Pakai satu hotspot untuk jalur lokal.":i==1?(gps?"Beri jarak 12–18 m. Izinkan lokasi presisi, lalu cek arah di Kalibrasi.":a.needsLight()?"Mode Senter memakai kedipan. Untuk siang hari, pilih mode tanpa senter.":"Pastikan hanya satu lawan di depan kamera. Jauhkan orang lain dari arena."):"Bidik satu teman dan minta konfirmasi. Warna baju membantu jika berbeda. Ulangi untuk tiap pemain.";
            paragraph(msg,tx,ty+27,usable,13.5f,IVORY,6);
        }
    }
    void lobby(){
        boolean host=a.id==0,me=(a.ready&(1<<a.id))!=0,can=a.canStart(),live=a.cameraHealthy();
        if(a.pictureGuide){showSteps();return;}
        if(a.inviting){invite();return;}
        if(a.details){modeDetail();return;}
        int online=Integer.bitCount(a.mask),ready=Integer.bitCount(a.ready&a.mask);
        boolean teamPlay=Room.split(a.mode)||a.mode==Room.CLASSIC;
        mast("Lobi arena",a.player(a.id)+(host?"  •  ADMIN":"  •  PEMAIN")+"    /    "+(a.online?(a.relinking?"MENYAMBUNG ULANG":"ONLINE"):"WI-FI LOKAL"));
        if(host)button("invite","+ Undang",w-119,34,102,38,3);
        else right(teamPlay?a.whoAmI():Room.solo(a.mode)?"SOLO":"PERAN ACAK",w-75,34,14,SKY,bold,103);
        float l=20,ww=land?(w-56)*.512f:w-40,r=land?ww+36:l,rw=land?w-r-20:ww;
        float base=69,hh=land?Math.min(204,137+(h-360)*.4f):Math.min(198,151+(h-675)*.22f);
        int m=a.mode;
        if(fieldArt==null)landscape(l,base,ww,hh,m);
        else{
            float crop=Math.min(ww,hh*1.74f),start=l+ww-crop;
            box(l,base,l+ww,base+hh,11,0xff0f2541);
            rect.set(start,base+1,l+ww-1,base+hh-1);
            ink(WHITE,0);p.setFilterBitmap(true);
            g.drawBitmap(fieldArt,null,rect,p);
            ink(WHITE,0);p.setShader(new LinearGradient(start+crop*.26f,0,start+crop*.80f,0,0xff0f2541,0x000f2541,Shader.TileMode.CLAMP));
            g.drawRect(start-1,base,start+crop,base+hh,p);p.setShader(null);
            outline(l,base,l+ww,base+hh,10,0x665e8cad,1);
        }
        left(Room.CATEGORIES[Room.category(m)].toUpperCase(Locale.ROOT)+"     /     "+Room.minimum(m)+"–6 PEMAIN",l+15,base+18,12,ICE,bold,ww*.62f);
        left(Room.MODES[m],l+14,base+hh*.32f,23,WHITE,heavy,ww*.72f);
        left(Room.timer(a.duration)+"     •     "+livesFor(m,a.limit)+(a.seriesLength>1?"    •    BO"+a.seriesLength:""),l+15,base+hh*.32f+24,13,IVORY,bold,ww*.72f);
        float by=base+hh-28;
        float guideWidth=Math.min(87,ww-260);
        if(host&&guideWidth>=55)button("steps","Fitur",l+ww-guideWidth/2-6,by,guideWidth,36,2);
        else{
            button("steps","Fitur",l+ww-48,base+22,82,30,2);
        }
        if(host)button("rules","Mode & aturan",l+76,by,126,36,1);
        else if(!land||online>4)paragraph(Room.GOAL[m],l+131,by-8,ww-143,12.5f,IVORY,2);
        button("details","Cara main",l+(host?198:67),by,106,36,3);
        float top=land?base:base+hh+15;
        left("Pemain",r,top+10,18,WHITE,heavy,rw*.47f);
        right(ready+" dari "+online+" siap",r+rw-1,top+10,14,ICE,bold,rw*.5f);
        float ph=land?Math.min(62,42+(h-360)*.19f):Math.min(62,41+(h-675)*.15f);
        float grid=top+31,cell=(rw-7)/2;
        int n=0;
        for(int i=0;i<6;i++)if((a.mask&1<<i)!=0){
            boolean ok=(a.ready&1<<i)!=0;
            float b=r+(n%2)*(cell+7),y=grid+(n/2)*(ph+6),z=y+ph/2;n++;
            box(b,y,b+cell,y+ph,8,i==a.id?0xff1b3857:0xff132841);
            if(i==a.id)outline(b+.5f,y+.5f,b+cell-.5f,y+ph-.5f,8,0xff5482ae,1);
            int col=teamPlay?team(a.colorSide(i)):ICE;
            circle(b+20,z,12,col,0);mid(a.player(i),b+20,z,12,INK2,bold,21);
            left(i==a.id?"Kamu":i==0?"Admin":"Pemain "+(i+1),b+39,z-7,13.5f,IVORY,bold,cell-73);
            String ping=i==0?"Admin":a.latency[i]<0?"Cek sinyal":a.latency[i]+" ms";
            left((teamPlay?(a.colorSide(i)==0?"Biru":"Merah")+(i==0&&!host?"":"  •  "):"")+(i==0&&!host?(teamPlay?"":"Pembuat ruang"):ping),b+39,z+8,11.5f,a.latency[i]>330?RED:FOG,regular,cell-52);
            if(ok){circle(b+cell-16,z-5,8,ICE,0);checkmark(b+cell-16,z-5,DEEP);}
            else circle(b+cell-16,z-5,6,0xff7891ab,1.3f);
        }
        float gridEnd=grid+(Math.max(1,(n+1)/2))*(ph+6)-6;
        if(n<2){
            float b=r+cell+7;
            outline(b,grid,b+cell,grid+ph,8,RIM,1);
            mid(host?"+  Undang teman":"Menunggu…",b+cell/2,grid+ph/2,14,SKY,bold,cell-12);
            if(host)zone("extraInvite",b,grid,b+cell,grid+ph);
        }
        float start=land?base+hh+19:gridEnd+17;
        float sy=start+18,col=(ww-8)/2;
        float th=Math.min(70,(h-sy-(land?22:113))/2);
        left("Persiapanmu",l,start,16,IVORY,heavy,ww*.55f);
        right(a.gearLocked()?"Pilihan terkunci":a.hazard()?"Tanpa item":a.enabled()?"Skill aktif":"Skill nonaktif",l+ww,start,12.5f,FOG,bold,ww*.44f);
        locker("armory","SENJATA",m==Room.CHAMBER?"Pistol • 1 peluru":m==Room.GUN?"Bergilir":a.blocked(a.gunIndex)?"Ganti senjata":a.gun().name,l,sy,col,th,0,!a.gearLocked()&&m!=Room.GUN&&m!=Room.CHAMBER);
        locker("prep","SKILL & ITEM",a.hazard()?"Lihat panduan":a.enabled()?(a.perkAllowed(a.skill)?Room.SKILL[a.skill]:"Ganti skill"):bombName[a.grenade],l+col+8,sy,col,th,1,true);
        locker("fieldKit","CLASS & ALAT",a.opt(1)&&a.mode!=Room.CHAMBER?Room.JOB[a.job]:a.hazard()||m==Room.ROYAL?"Lihat panduan":Room.TOOL[a.tool],l,sy+th+7,col,th,2,true);
        locker("identity","KALIBRASI",!live?"Menyiapkan…":a.checkedMask!=0&&(!a.daylight()||a.dayGood())?"Uji bidik "+Integer.bitCount(a.checkedMask)+"/"+(online-1):a.daylight()?a.dayStatus():a.needsLight()?"Uji senter":online<2?"Cek kamera":"Duel kamera",l+col+8,sy+th+7,col,th,3,true);
        float y=h-39;
        String msg;
        if(!a.detectorError.isEmpty())msg="Kamera terputus. Ketuk untuk ulangi.";
        else if(a.relinking)msg="Menyambung ulang ke ruang…";
        else if(!live)msg="Menyiapkan kamera…";
        else if(online<Room.minimum(m))msg=(host?"Undang ":"Tunggu ")+(Room.minimum(m)-online)+" pemain lagi untuk mode ini.";
        else if(!a.teamsOk())msg=host?"Buka Tim dan lengkapi kedua kubu.":"Tunggu admin menyeimbangkan tim.";
        else if(can&&host&&!a.linksReady())msg=a.waitLink();
        else if(can)msg=host?(Room.outdoor(m)?"Mulai di pusat area aman  •  Radius "+Room.radius(a.spot)+" m":"Semua siap. Periksa area sebelum mulai."):"Semua siap. Menunggu admin memulai.";
        else if(me&&a.daylight()&&a.missingGPS()>=0)msg="Menunggu GPS presisi "+a.player(a.missingGPS())+"…";
        else if(me&&ready<online)msg="Menunggu "+(online-ready)+" pemain lain siap.";
        else if(me)msg="Menunggu pembaruan dari admin.";
        else if(a.blocked(a.gunIndex))msg="Ganti senjata yang dibatasi admin.";
        else if(a.enabled()&&!a.perkAllowed(a.skill))msg="Pilih skill yang sesuai dengan mode ini.";
        else if(a.daylight())msg=!a.day.enabled?"Buka Kalibrasi untuk cek GPS dan arah.":!a.dayGood()?a.dayStatus():a.dayPending?"Menyimpan…":"GPS siap. Cek bidikan di Kalibrasi.";
        else msg=online>=2&&a.checkedMask==0?"Coba Uji bidik di Kalibrasi sebelum siap.":"Cek perlengkapanmu, lalu tekan Saya siap.";
        if(land&&gridEnd+59<y-64){
            float zz=(gridEnd+y-69)/2;
            edge(r,zz-25,r+rw,zz-25,RIM,1);
            left("TUJUAN",r,zz-9,12,ICE,bold,rw);
            paragraph(Room.GOAL[m],r,zz+10,rw,13.5f,IVORY,2);
        }
        mid(msg,r+rw/2,y-42,13.5f,SKY,regular,rw);
        if(!a.detectorError.isEmpty())zone("retry",r,y-58,r+rw,y-26);
        if(can&&host){
            button("ready","Batal siap",r+rw*.174f,y,rw*.348f-6,45,3);
            button("start","Mulai ronde",r+rw*.674f,y,rw*.65f-4,45,live&&a.linksReady()?0:4);
        }else button("ready",me?"Batalkan siap":a.dayPending?"Batal menunggu":a.daylight()&&!a.day.enabled?"Aktifkan GPS & siap":"Saya siap",r+rw/2,y,rw,45,live||me?me?3:0:4);
    }
    void invite(){
        mast("Undang teman",a.online?"ONLINE    /    "+a.routeText():"WI-FI LOKAL    /    SATU JARINGAN");
        if(!a.online)button("ref13",a.refPin.isEmpty()?"Aktifkan wasit":"PIN "+a.refPin+" ×",w-119,34,105,38,3);
        float side=land?w*.25f:c,b=land?h-20:h*.56f;
        float size=Math.min(land?w*.4f:w-50,Math.min(326,b-81)),y=(72+b)/2;
        if(a.qr!=null){rect.set(side-size/2,y-size/2,side+size/2,y+size/2);ink(WHITE,0);p.setFilterBitmap(false);g.drawBitmap(a.qr,null,rect,p);}
        boolean fast=a.online&&!a.nearbyAddress.isEmpty();
        float m=land?w*.736f:c,ww=land?w*.43f:w-40,z=land?cy-(fast?68:37):b+36;
        mid("Pindai QR dengan HP teman",m,z,19,IVORY,heavy,ww);
        mid(a.online?"Ketuk kode untuk menyalin":"Atau masukkan kode ini secara manual",m,z+32,14,SOFT,regular,ww);
        mid(a.online?Online.format(a.pin):a.address+"   •   PIN "+a.pin,m,z+79,22,SKY,bold,ww);
        if(a.online){
            float yCopy=land?z+79:z+112;
            if(land)zone("copy",m-ww/2,yCopy-19,m+ww/2,yCopy+19);
            else zone("copy",m-ww/2,z+58,m+ww/2,z+100);
        }
        if(fast){
            button("copyNear","Salin undangan Wi-Fi cepat",m,z+127,Math.min(ww,265),36,3);
            mid("Berisi kode + IP lokal • Hanya untuk teman",m,z+161,12,SOFT,regular,ww);
        }
        if(!a.online&&a.addresses.length>1)button("ip","Ganti alamat IP",m,z+119,ww*.78f,36,3);
        button("inviteDone","Kembali ke lobi",m,h-44,ww,42,0);
    }
    void modeDetail(){
        int m=a.mode;
        mast(Room.MODES[m],"CARA MAIN     /     "+Room.minimum(m)+"–6 PEMAIN");
        if(!a.online&&a.hasRef)button("allow13",(a.refConsents&1<<a.id)!=0?"Peta wasit ON":"Peta wasit OFF",w-119,34,105,38,3);
        float x=20,ww=land?c-30:w-40,r=land?c+10:x,y=land?86:95,dy=land?Math.min(141,h*.30f):133;
        String party=Room.solo(m)?"Solo":Room.special(m)?"Peran acak":"Dua tim";
        left("CARA MENANG",x,y,14,ICE,bold,ww);
        paragraph(Handbook.WIN[m],x,y+25,ww,15,IVORY,4);
        left("SAAT BERMAIN",x,y+dy,14,ICE,bold,ww);
        paragraph(Handbook.TIP[m],x,y+dy+25,ww,14.5f,IVORY,4);
        float b=land?y:y+dy+135;
        box(r,b-13,r+ww,b+195,12,0xff112843);
        left("ATURAN RUANG",r+14,b+8,13,ICE,bold,ww*.5f);
        right(party,r+ww-14,b+8,13,SKY,bold,ww*.4f);
        edge(r+14,b+26,r+ww-14,b+26,RIM,1);
        left(Room.timer(a.duration)+"     •     "+livesFor(m,a.limit)+(a.seriesLength>1?"    •    BO"+a.seriesLength:""),r+14,b+47,16,WHITE,bold,ww-28);
        left("Skill "+(a.enabled()?"aktif":"mati")+"     •     Class "+(a.opt(1)&&m!=Room.CHAMBER?"aktif":"mati")+"     •     Event "+(m==Room.DARK?"berkala":m!=Room.CHAMBER&&a.opt(2)&&a.events!=0?"aktif":"mati"),r+14,b+75,14,IVORY,regular,ww-28);
        left(a.daylight()?"KAMERA + GPS":a.needsLight()?"KAMERA + SENTER":"DUEL KAMERA",r+14,b+110,13,ICE,bold,ww-28);
        paragraph(Room.outdoor(m)?"Aktifkan GPS presisi. Radius "+Room.radius(a.spot)+" m dari admin saat mulai. Diam sejenak di tiap tujuan.":a.daylight()?"Buka Kalibrasi. Aktifkan GPS presisi di semua HP, berdiri menyebar dan cek arah bidikan.":a.needsLight()?"Pegang HP di depan dada. Hindari mata. Minta admin memilih Siang jika peka terhadap kedipan.":"Hanya satu tubuh di tengah. Gunakan area tanpa orang lain. Mulai tiga pemain dibutuhkan GPS.",r+14,b+132,ww-28,13.5f,WHITE,4);
        button("details","Kembali ke lobi",r+ww/2,h-36,ww,42,0);
    }
    static final String[] BOOK={"Skill","Item","Class","Alat taktis"};
    static final String[] ITEMS={"Bom","EMP","Tembus","Medis","Regenerasi","Asap","Tameng"};
    static final String[] ITEM_TIP={
        "Daya 40. Dengan GPS, zona 5 m meledak setelah 5 dtk. Tanpa GPS, 1,45 dtk. Tameng bisa menahannya.",
        "Daya 14. Ganggu bidikan 1,4 detik. Dengan GPS, zona 5 m meledak setelah 5 dtk. Tanpa GPS, 1,45 dtk.",
        "Daya 22. Lewati tameng item. Dengan GPS, zona 5 m meledak setelah 5 dtk. Tanpa GPS, 1,45 dtk.",
        "Pulihkan hingga 40 HP seketika. Gunakan setelah HP berkurang.",
        "Pulihkan 10 HP tiap detik hingga 6 detik. Efek berhenti ketika HP habis atau penuh.",
        "Bidik satu lawan. Asap menutupi pandangan selama 4 detik dan menghalangi kuncian baru.",
        "Lindungi diri dari tembakan, bom biasa dan EMP selama 3 detik. Bom Tembus tetap masuk."};
    String itemSlot(int k){return k<3?"Bom":k<5?"Medis":k==5?"Asap":"Tameng";}
    static String seconds(int ms){
        return ms%1000==0?ms/1000+"":String.format(Locale.ROOT,"%.2f",ms/1000f).replaceAll("0$","").replace('.',',');
    }
    void kitMenu(){
        int page=a.bookTab,k=a.preview;
        boolean skill=page==0,item=page==1,job=page==2,demo=a.screen==PRACTICE;
        String[] list=skill?Room.SKILL:item?ITEMS:job?Room.JOB:Room.TOOL;
        String carrying=skill?(a.enabled()?Room.SKILL[a.skill]:"Skill nonaktif"):item?(a.hazard()&&!demo?"Tanpa item":ITEMS[a.grenade]+" + "+ITEMS[a.healthKit+3]):job?(a.opt(1)&&a.mode!=Room.CHAMBER?Room.JOB[a.job]:"Class nonaktif"):a.hazard()||a.mode==Room.ROYAL?"Tanpa alat":Room.TOOL[a.tool];
        mast("Perlengkapan","DIPAKAI    /    "+carrying);
        float x=20,wide=w-40,col=land?(wide-18)*.535f:wide,r=land?x+col+18:x,rw=w-r-20;
        tabs("bookTab",BOOK,page,demo?2:4,x,86,wide);
        if(skill)filters("group",Handbook.GROUP,a.kitPage,x,132,col);
        else left(item?"Pilih satu bom dan satu obat":job?"Bonus otomatis selama ronde":"Pilih satu alat untuk dibawa",x+3,132,14,ICE,bold,col-6);
        int count=skill?Handbook.PICKS[a.kitPage].length:list.length;
        float unit=(col+7)/2,step=land?Math.min(63,(h-164)/4):Math.min(61,(h-476)/4);
        boolean blocked=false;
        for(int i=0;i<count;i++){
            int idx=skill?Handbook.PICKS[a.kitPage][i]:i;
            boolean has=skill?a.skill==idx:item?idx==a.grenade||idx==a.healthKit+3:job?a.job==idx:a.tool==idx;
            boolean lock=skill?!a.enabled()||!a.perkAllowed(idx)||demo&&(idx==15||idx==19||idx==26):item?!demo&&(a.hazard()||idx>=5&&a.mode==Room.ROYAL):job?!a.opt(1)||a.mode==Room.CHAMBER:a.hazard()||a.mode==Room.ROYAL||!a.toolAllowed(idx);
            if(idx==k)blocked=lock;
            option("peek"+idx,list[idx],x+i%2*unit,157+i/2*step,unit-7,step-7,k==idx,has&&!lock,lock);
        }
        float top=land?118:157+4*step+7;
        float bottom=h-72;
        box(r,top,r+rw,bottom,12,0xff112843);
        float bx=r+14,textW=rw-28;
        String kind=skill?Handbook.target(k):item?"Slot "+itemSlot(k):job?"Bonus class":k==5?"Bidik rekan":k==3||k==4?"Diri sendiri":"Bidik lawan";
        String limit=skill?(Handbook.passive(k)?"Pasif":k==26?"1× per ronde":"Jeda "+seconds(demo?6500:Room.castDelay(k,a.rate))+" dtk"):item?(k>=5?"Bawaan":k<3?((demo||a.mode==Room.ROYAL?1:a.bombs)+"× per ronde"):"1× per ronde"):job?"Pasif":(a.opt(1)&&a.job==5?"2× per ronde":"1× per ronde");
        left(kind,bx,top+18,13,ICE,bold,textW*.55f);
        right(limit,r+rw-14,top+18,13,ICE,bold,textW*.44f);
        left(list[k],bx,top+45,21,WHITE,heavy,textW);
        float descTop=top+72;
        String body=skill?Room.HELP[k]:item?ITEM_TIP[k]:job?Handbook.JOB[k]:Handbook.TOOL[k];
        float end=paragraph(body,bx,descTop,textW,14,IVORY,skill?2:4);
        if(skill)paragraph(Handbook.USE[k],bx,end+5,textW,13,FOG,(bottom-end>87)?4:3);
        if(!skill)paragraph(item?(k<3?"Tombol 1. Mengganti jenis bom saja.":k<5?"Tombol 4. Mengganti obat saja.":"Slot ini terisi otomatis di mode biasa."):job?"Bonus bekerja tanpa menekan tombol tambahan.":"Ketuk tombol alat di layar saat bertanding.",bx,end+6,textW,13,FOG,2);
        String why=a.unavailable();
        if(why.isEmpty()&&a.equippedNow())why="Sedang dipakai";
        boolean ok=why.isEmpty();
        float y=h-36;
        if(land){
            String tip=blocked||a.gearLocked()&&!why.isEmpty()||!ok&&!a.equippedNow()?why:skill&&!Handbook.passive(k)&&!demo&&(a.walking||k==23)?"Biaya "+(k==23?40:30)+" stamina":ok?"Tekan Pakai untuk menyimpan.":"Ketuk nama lain untuk membandingkan.";
            left(tip,r,y-20,12.5f,blocked?LOCK:FOG,bold,rw);
            button("donekit","Selesai",r+rw*.186f,y+9,rw*.372f-4,36,3);
            button("applyKit",ok?"Pakai "+list[k]:blocked?"Terkunci":a.gearLocked()?"Hanya baca":k>=5&&item?"Bawaan":"Dipakai",r+rw*.69f,y+9,rw*.62f,36,ok?0:4);
        }else{
            String tip=ok?(skill&&!Handbook.passive(k)&&(a.walking||k==23)&&!demo?"Biaya "+(k==23?40:30)+" stamina":"Tekan Pakai untuk menyimpan pilihan."):why;
            left(tip,bx,bottom-22,13,blocked?LOCK:ICE,bold,textW);
            button("donekit","Selesai",x+wide*.18f,y,wide*.36f-4,44,3);
            button("applyKit",ok?"Pakai "+list[k]:blocked?"Terkunci":a.gearLocked()?"Hanya baca":k>=5&&item?"Bawaan":"Dipakai",x+wide*.68f+3,y,wide*.64f-6,44,ok?0:4);
        }
    }
    void result(){
        if(a.medals){awards();return;}
        background();
        int mvp=a.mvp(),count=Math.max(1,Integer.bitCount(a.roster));
        float width=Math.min(w-36,846),l=c-width/2,r=l+width;
        String win=a.winner<0?"Seri":a.teamTitle(a.winner)+" menang";
        String mine=a.winner<0?"SERI":a.winnerIsMe()?"MENANG":"KALAH";
        float base=land?31:77,dy=land?Math.min(43,(h-180)/6):Math.min(58,(h-332)/6);
        left(win,l,base,land?24:25,IVORY,heavy,width*.67f);
        left(Room.MODES[a.mode]+"    /    "+mine+(a.mode==Room.TRAITOR&&a.roles!=0?"    /    Penyusup "+a.player(Integer.numberOfTrailingZeros(a.roles)):""),l,base+26,13,SKY,bold,width*.71f);
        if(mvp>=0){
            float phase=Math.min(1,Math.max(0,(now-a.resultTime)/1350f));
            float sx=r-(land?103:76);
            if(phase<1){
                for(int j=0;j<12;j++){
                    double ang=j*Math.PI/6+phase*.22;
                    float dist=12+phase*21;
                    circle(sx+(float)Math.cos(ang)*dist,base+7+(float)Math.sin(ang)*dist,
                        2.5f*(1-phase),j%2==0?SKY:IVORY,0);
                }
            }
            star(sx,base+7,(land?12:9)*(1+.31f*(float)Math.sin(phase*Math.PI)),LOCK);
            right("MVP   "+a.player(mvp),r,base+7,land?19:16,LOCK,heavy,land?85:63);
        }
        float y=base+(land?54:88);
        float[] xs={.017f,.242f,.364f,.496f,.637f,.746f,.846f,.979f};
        String[] cols={"PEMAIN","POIN","KO","AKUR.","DMG","AST","REV","LANGKAH"};
        for(int k=0;k<8;k++){
            if(k==0)left(cols[0],l+width*xs[0],y,12,SOFT,bold,width*.14f);
            else right(cols[k],l+width*xs[k],y,land?12:10,SOFT,bold,width*(xs[k]-xs[k-1])-(k==1?width*.115f:4));
        }
        int rank=0;
        for(int i=0;i<6;i++)if((a.roster&(1<<i))!=0){
            int[] v=a.figures[i];float yy=y+dy*(++rank);
            box(l,yy-dy*.45f,r,yy+dy*.45f,6,i==mvp?0xff2d405d:i==a.id?0xff203d60:0xdf112640);
            if(i==mvp)outline(l,yy-dy*.45f,r,yy+dy*.45f,6,0xb2e9c589,1);
            String[] values={a.player(i)+(i==a.id?" •":""),""+v[7],""+v[0],v[1]==0?"—":Math.round(100f*v[2]/v[1])+"%",""+v[3],""+v[4],""+v[6],""+v[5]};
            int col=i==mvp?LOCK:i==a.id?SKY:WHITE;
            left(values[0],l+width*xs[0],yy,16,(a.mask&(1<<i))!=0?col:SOFT,bold,width*.116f);
            for(int k=1;k<8;k++)right(values[k],l+width*xs[k],yy,land?15:14,k==1?col:IVORY,k<=2?bold:regular,width*(xs[k]-xs[k-1])-(k==1?width*.115f:5));
        }
        float gap=(h-61-(y+dy*(count+.52f)))*.5f;
        String summary="•  Kamu      DMG  Kerusakan      AST  Assist      REV  Revive";
        if(a.seriesLength>1){
            String score="";for(int i=0;i<6;i++)if(a.wins[i]>0)score+="    "+a.teamTitle(i)+"  "+a.wins[i];
            summary=a.seriesWinner>=0?a.teamTitle(a.seriesWinner)+" memenangi turnamen":"Best of "+a.seriesLength+"    /   "+a.gameNo+" ronde"+score;
        }else if(a.mode==Room.SCAVENGE)summary="Paket terkumpul   •   "+a.objectives[a.id];
        else if(a.mode==Room.HILL||a.mode==Room.RELAY||Room.outdoor(a.mode)&&Room.split(a.mode))summary="Biru   "+a.pointsField[0]+"    /    "+a.pointsField[1]+"   Merah";
        mid(summary,c,y+dy*(count+.52f)+gap,12.5f,SOFT,regular,width);
        float bw=width/4,by=h-(land?32:45);
        button("home","Menu",l+bw*.5f,by,bw-6,43,3);
        button("medals","Gelar",l+bw*1.5f,by,bw-6,43,1);
        button("share","Laporan",l+bw*2.5f,by,bw-6,43,3);
        if(a.id==0)button("again",a.seriesWinner>=0?"Seri baru":"Main lagi",l+bw*3.5f,by,bw-6,43,0);
        else mid("Tunggu admin",l+bw*3.5f,by,14,SKY,bold,bw-4);
    }
    void hud(boolean demo,int me){
        if(demo){
            mini("back",w-36,36);mini("silent",36,36);mini("display",land?w-83:w-36,land?36:98);
            mid("LATIHAN    •    "+a.personal+" POIN    /    KAMU "+a.hp[0]+" HP    /    TARGET "+a.hp[1]+" HP",c,land?23:30,15,IVORY,bold,w-(land?316:129));
            tool("armory",a.gun().name+"   /   Ganti",c,land?58:73,203,37);
        }else{
            boolean special=Room.special(a.mode),solo=Room.solo(a.mode)||special,classic=a.mode==Room.CLASSIC;
            float yy=land?33:39,sw=land?Math.min(165,c-159):c-57;
            boolean hide=a.event==3||a.has(16)||a.mode==Room.TRAITOR;int dest=a.blind()||hide?me:a.other();
            box(c-40,yy-22,c+40,yy+22,8,0xe80c1d35);
            outline(c-40,yy-22,c+40,yy+22,8,0xa3a1cdff,1);
            mid(Room.timer(Math.min(a.left(),a.duration)),c,yy-4,21,a.left()<10000?RED:IVORY,bold,69);
            mid(Room.SHORT[a.mode].toUpperCase(Locale.ROOT),c,yy+12,10,SKY,bold,60);
            for(int i=0;i<2;i++){
                int k=i==0?me:dest,col=solo?(i==0?SKY:RED):team(a.colorSide(k));float l=i==0?c-48-sw:c+48,r=l+sw;
                if(i==1&&hide){mid("INFO TERSEMBUNYI",l+sw/2,yy,12,SOFT,bold,sw);continue;}
                if(i==1&&dest==me){
                    if(classic){k=1-me;col=team(k);}
                    else{
                        left(a.mode==Room.BOUNTY&&a.bounty>=0?"BURONAN":solo?"LAWAN":"TIM LAWAN",l,yy-10,12,SOFT,bold,sw-49);
                        right(a.mode==Room.BOUNTY&&a.bounty>=0?a.player(a.bounty):solo?"—":a.mode==Room.HILL||a.mode==Room.RELAY||Room.outdoor(a.mode)&&Room.split(a.mode)?a.pointsField[1-a.mySide()]+" pt":a.teamKo[1-a.mySide()]+" KO",r,yy-10,14,IVORY,bold,46);
                        edge(l,yy+6,r,yy+6,0x76e4efff,1);
                        mid("Bidik untuk melihat HP",l+sw/2,yy+21,11,WHITE,regular,sw);continue;
                    }
                }
                String who=classic?sides[k]:(i==0?"KAMU  ":"LAWAN  ")+a.player(k);
                if(special||a.mode==Room.VIP)who=(a.mode==Room.TRAITOR?a.whoAmI():a.mode==Room.VIP&&Room.side(a.vips,k)==0?sides[a.colorSide(k)]:Room.role(a.mode,a.roles,a.vips,k))+" "+a.player(k);
                String total=a.mode==Room.CROWN?a.objectives[k]+" dtk":a.mode==Room.SCAVENGE?a.objectives[k]+" pt":a.mode==Room.HILL||a.mode==Room.RELAY||Room.outdoor(a.mode)&&Room.split(a.mode)?a.pointsField[a.colorSide(k)]+" pt":a.mode==Room.HOT?a.lives[k]+"×":a.mode==Room.BOUNTY?a.score[k]+" pt":classic?""+a.score[k]:(solo?"":"TIM ")+(solo?a.ko[k]:a.teamKo[a.colorSide(k)])+" KO";
                left(who,l,yy-10,13,col,bold,sw-(a.mode==Room.TDM?71:54));
                if(a.event!=3&&!a.has(16))right(total,r,yy-11,a.mode==Room.TDM?14:17,WHITE,bold,a.mode==Room.TDM?68:52);
                box(l,yy+3,r,yy+11,3,0xb8080d19);
                float pct=sw*Math.min(1,a.hp[k]/(float)a.maxHP(k));
                box(i==0?l:r-pct,yy+3,i==0?l+pct:r,yy+11,2,a.safe[k]>0?IVORY:col);
                String hp=a.hp[k]==0?"GUGUR":a.safe[k]>0?"PERISAI":a.hp[k]+" HP";
                mid(hp+"  •  "+(a.limit>0&&a.lives[k]>0?a.lives[k]+" nyawa":"∞"),l+sw/2,yy+23,12.5f,WHITE,bold,sw);
            }
            mini("back",w-36,land?35:102);mini("silent",36,land?35:102);mini("display",83,land?35:102);
        }
    }
    void escapePanel(){
        Escape e=a.escape;
        long remaining=a.rocketEnd-now;
        float m=land?hand((236+w-151)/2):c,y=land?h-39:177,ww=land?Math.min(250,w-397):246;
        float v=ww*.5f;
        if(!a.editHud)box(m-v,y-50,m+v,y-23,9,0x7206152b);
        if(!a.editHud)mid(a.dodged?"Menunggu hasil…":e.steps+" / 14 langkah   atau   "+e.taps+" / 6 ketukan",m,y-36,13,WHITE,bold,ww-14);
        for(int i=0;i<2;i++){
            float x=m+(i==0?-1:1)*v*.5f;
            boolean next=a.editHud||!a.dodged&&i==(e.taps&1);
            begin("dodge"+i,x,y,v*.5f-3,22);
            float progress=Math.min(1,(float)(now-e.tapAt)/Escape.MIN_GAP);
            box(x-v*.5f+5,y-20,x+v*.5f-5,y+18,8,next?0x802b71b0:0x4e101e33);
            outline(x-v*.5f+5,y-20,x+v*.5f-5,y+18,8,next?SKY:0x67accfff,next?1.8f:1);
            mid((i==0?"‹   KIRI":"KANAN   ›"),x,y-1,15,next?WHITE:SOFT,bold,v-18);
            if(next){
                float start=x-v*.5f+12;
                edge(start,y+12,start+(v-24)*progress,y+12,SKY,2);
                if(progress>=1)zone("dodge"+i,x-v*.5f+3,y-22,x+v*.5f-3,y+21);
            }
            end();
        }
    }
    void skull(float x,float y,float size){
        g.save();g.translate(x,y);g.scale(size,size);
        int bone=0xffe8f1ff,black=0xff000000;
        circle(0,-10,34,bone,0);
        polygon(bone,-34,-10,34,-10,32,6,28,10,30,21,19,25,17,30,-17,30,-19,25,-30,21,-28,10,-32,6);
        for(int i=-2;i<=2;i++)box(i*7-2.7f,27,i*7+2.7f,40-Math.abs(i)*1.55f,1.6f,bone);
        for(int i=-1;i<=1;i+=2){
            g.save();g.scale(i,1);
            polygon(black,6,2,25,-5,26,3,23,10,13,13,7,10,5,6);
            circle(15,5,7,black,0);
            polygon(black,0,11,5,21,4,24,0,22,-.5f,21);
            g.restore();
        }
        polygon(black,5,-43,1,-33,7,-34,2,-23,4,-31,-3,-30,0,-44);
        g.restore();
    }
    void death(){
        if(a.screen==BATTLE&&Room.outdoor(a.mode)&&now>a.deathUntil&&a.hp[a.me()]>0){
            radar();box(c-127,cy-18,c+127,cy+18,10,0xbd08182e);
            mid("Kembali ke markas • Ikuti peta",c,cy,14,IVORY,bold,244);
            small("back",w-36,37);button("pause","Jeda",53,37,72,37,3);return;
        }
        g.drawColor(0xff000000);
        int m=a.me();boolean gone=a.hp[m]<=0;
        long remain=Math.max(0,Math.max(a.deathUntil-now,a.safe[m]-(now-a.lastSnapshot)));
        float y=cy-(land?53:72),rad=land?67:79;
        circle(c,y,rad,0xff262d3b,2);
        if(!gone)arc(c,y,rad,-90,360*Math.min(1,remain/(float)a.respawn),SKY,3);
        else for(int k=0;k<4;k++)arc(c,y,rad,45+k*90-9,18,RED,2);
        skull(c,y+2,rad/65);
        float base=y+rad+32;
        mid("KAMU GUGUR",c,base,29,IVORY,heavy,w-38);
        mid(a.killerText()+a.personal+" poin",c,base+32,15,SOFT,regular,w-42);
        String text=gone?(a.screen==RESULTS?"NYAWA HABIS":"NYAWA HABIS    /    MENUNGGU HASIL"):
            "BANGKIT DALAM   "+tenths(remain)+" DTK";
        if(a.savable())text="Hadapkan HP ke rekan   •   Revive "+((a.canSaveUntil-now+999)/1000)+" dtk";
        if(!gone&&a.killer<0&&a.hp[m]==45)text="DISELAMATKAN    /    "+tenths(remain)+" DTK";
        if(a.returnNeed>=0&&a.screen==BATTLE)text="Second Chance   •   "+a.returnNeed+" langkah di tempat";
        if(a.confirmSelf())text="Tetap diam   •   Menunggu konfirmasi";
        mid(text,c,base+71,15,a.savable()?SKY:gone?RED:SKY,bold,w-44);
        if(a.screen==BATTLE){mid("Tetap di tempat sampai pandangan kembali.",c,base+97,13,FOG,regular,w-80);small("back",w-36,37);button("pause","Jeda",53,37,72,37,3);}
    }
    void blackout(int me){
        g.drawColor(0xff060d18);
        float y=cy-7;
        light(c,y,109,0x3924517d);
        arc(c,y+13,31,213,114,SKY,2.5f);arc(c,y-13,31,33,114,SKY,2.5f);
        circle(c,y,8,IVORY,2);
        edge(c-23,y-23,c+23,y+23,INK2,7);edge(c-23,y-23,c+23,y+23,IVORY,2.5f);
        mid("GELAP    /    "+tenths(a.blindEnd[me]-now)+" dtk",c,y+43,16,IVORY,bold,187);
    }
    void controls(boolean locked){
        Gun gun=a.gun();
        float fy=h-(land?78:88),x=hand(w-(land?80:70)),scale=a.buttonSize*.01f,r=(land?43:46)*scale;
        boolean jam=!a.editHud&&(a.stalled()||a.blind());
        begin("fire",x,fy,r+11,r+22);
        circle(x,fy,r+4,0xdd091324,0);circle(x,fy,r+2,IVORY,1.4f);
        circle(x,fy,r-(a.trigger?9:4),alpha(locked?LOCK:SKY,a.trigger?.24f:a.opacity*.0015f),0);
        arc(x,fy,r-3,204,108,0xafffffff,1);
        target(x,fy,21*scale,jam?RED:locked?LOCK:IVORY);
        if(jam)edge(x-17,fy+17,x+17,fy-17,RED,3);
        if(a.showLabels||jam)mid(!a.editHud&&a.stalled()?"MACET":"TEMBAK",x,fy+r+17,13,WHITE,bold,94);
        if(!jam)zone("fire",x-r-13,fy-r-12,x+r+13,fy+r+26);
        end();
        x=hand(land?68:61);
        begin("reload",x,fy,46*scale,r+25);
        circle(x,fy,35*scale,0xe00d1e37,0);circle(x,fy,35*scale,IVORY,1.4f);
        if(a.charging>0)arc(x,fy,35*scale,-90,Math.min(360,(now-a.charging)*360/Math.max(1,a.reloadMs())),SKY,4);
        arc(x,fy,14,-78,285,IVORY,2.3f);
        polygon(IVORY,x-17,fy-14,x-6,fy-16,x-10,fy-5);
        zone("reload",x-48*scale,fy-45*scale,x+48*scale,fy+51*scale);
        if(a.showLabels)mid("ISI ULANG",x,fy+r+17,13,WHITE,bold,92);
        end();
        float mx=land?hand(171):c,yy=land?fy+7:h-53;
        begin("ammo",mx,yy,land?50:60,32);
        box(mx-(land?50:60),yy-32,mx+(land?50:60),yy+27,7,0xdf0f213a);
        if(!a.editHud)zone("inspect",mx-45,yy-24,mx+48,yy+23);
        mid(gun.name,mx,yy-17,13,IVORY,bold,110);
        mid(a.event==2?"∞":a.charging>0?"•••":num(a.clip)+" / "+a.capacity(),mx,yy+7,23,a.clip<=2?RED:SKY,bold,108);
        end();
    }
    void vFlash(float x,float y,float scale,float k){
        light(x,y,43*scale,alpha(0xffffa73e,.82f*k));
        float z=k*scale;
        polygon(alpha(0xffffdd88,k),x-14*z,y+3,x-24*z,y-21*z,x-6*z,y-15*z,x,y-41*z,x+8*z,y-13*z,x+27*z,y-21*z,x+13*z,y+5);
        circle(x,y-6*z,9*z,alpha(WHITE,k),0);
    }
    String tenths(long ms){long x=Math.max(0,(ms+99)/100);return x/10+","+x%10;}
    final Pose flashPose=new Pose();
    final String[] gearLabel={"BOM","ASAP","TAMENG","MEDIS"};
    void gearIcon(int k,float x,float y,int col){
        switch(k){
            case 0:
                circle(x-1,y+2,7.5f,col,0);
                box(x-4,y-7,x+2,y-3,1,col);arc(x+4,y-7,4,176,176,col,2);
                star(x+10,y-6,3.7f,col);
                edge(x-5,y+1,x-3,y-1,INK,1.6f);break;
            case 1:
                circle(x-7,y+3,5,col,0);circle(x+6,y+2,6,col,0);
                circle(x-2,y-1,7,col,0);
                box(x-7,y+3,x+6,y+8,1,col);
                arc(x+6,y-6,4,240,111,col,1.6f);break;
            case 2:
                polygon(col,x-9,y-6,x,y-10,x+9,y-6,x+7,y+5,x,y+11,x-7,y+5);
                polygon(INK,x,y-7,x+6,y-4,x+5,y+3,x,y+7);break;
            case 3:
                box(x-11,y-6,x+11,y+9,3,col);outline(x-5,y-10,x+5,y-4,2,col,1.8f);
                edge(x-4,y+1.5f,x+4,y+1.5f,INK,2.6f);edge(x,y-2.5f,x,y+5.5f,INK,2.6f);break;
        }
    }
    void equipment(boolean demo,int me){
        for(int k=0;k<4;k++){
            float x=hand(land?41+61*(k%2):37);
            float y=land?h-249+63*(k/2):cy-99+k*61;
            boolean ok=a.editHud||(a.bag&(1<<k))!=0;
            int col=!ok?0xffa3aec0:k==3?0xffa0d5ff:k==0?0xffffb29d:SKY;
            String key="gear"+k;
            begin(key,x,y,28,28);
            box(x-26,y-25,x+26,y+26,9,down.equals(key)?SLATE:0xe60b1d38);
            outline(x-26,y-25,x+26,y+26,9,ok?0x97b0d7ff:0x557f90a8,1);
            if(ok||!demo)gearIcon(k,x,a.showLabels?y-6:y,col);
            else mid(""+Math.max(1,(a.stockAt[k]-now+999)/1000),x,a.showLabels?y-7:y,16,SOFT,bold,42);
            if(a.showLabels)mid(k==0?bombName[a.grenade].toUpperCase(Locale.ROOT):k==3&&a.healthKit==1?"REGEN":gearLabel[k],x,y+13,11.6f,col,bold,47);
            if(k==0&&a.extraBomb>0&&!demo)mid("×"+(1+a.extraBomb),x+15,y-16,11,WHITE,bold,21);
            if(!ok&&!demo)edge(x-13,y+4,x+13,y-17,RED,1.7f);
            if(ok||demo)zone(key,x-28,y-28,x+28,y+28);end();
        }
        if(a.editHud||a.gunIndex==6){
            float x=hand(w-(land?79:41)),y=land?h-183:cy-39;
            begin("scope",x,y,35,35);
            int col=a.zoom>1?SKY:IVORY;
            circle(x,y,31,0xe0101f35,0);circle(x,y,31,col,1.6f);
            mid(a.zoom+"×",x,a.showLabels?y-7:y,19,col,bold,45);
            if(a.showLabels)mid("SCOPE",x,y+12,11,col,bold,46);
            zone("scope",x-35,y-35,x+35,y+35);end();
        }
        if(a.editHud||a.enabled()){
            float sx=hand(w-(land?79:45)),sy=land?h-264:cy+42;
            begin("cast",sx,sy,38,26);
            long wait=a.editHud?0:Math.max(a.silenceUntil,a.cooldown)-now;
            String title=wait>0?tenths(wait)+" dtk":MainActivity.SKILL[a.skill];
            box(sx-36,sy-24,sx+36,sy+24,10,wait>0?0xe7172338:0xf1193e6b);
            outline(sx-36,sy-24,sx+36,sy+24,10,wait>0?SOFT:SKY,1.3f);
            if(a.showLabels)mid(a.silenceUntil>now?"EMP":a.skillPassive()?((a.spent&(1<<a.id))!=0?"HABIS":"PASIF"):"SKILL",sx,sy-10,10.5f,SOFT,bold,60);
            mid(title,sx,a.showLabels?sy+8:sy,15,wait>0?SOFT:SKY,bold,62);
            if(a.editHud||(a.silenceUntil<=now||a.skill==22)&&!a.skillPassive())zone("cast",sx-38,sy-26,sx+38,sy+26);end();
        }
        if(demo){
            float y=land?36:124;
            float x=land?110:c-59;
            if(a.editHud||land||!a.incoming())tool("prep","Skill & item",x,y,land?82:111,land?38:35);
            if(a.editHud||!a.incoming())tool("trial","Uji rudal",land?c+158:c+59,land?58:y,land?97:111,land?37:35);
        }
    }
    void optic(){
        float radius=Math.min(w*.406f,h*.42f);
        float cover=(float)Math.hypot(getWidth()/s,getHeight()/s)*.52f;
        circle(c,cy,(cover+radius)*.5f,0xeb040815,cover-radius+1);
        circle(c,cy,radius,0xff181913,10);
        circle(c,cy,radius+4.5f,0xff9f8862,1.5f);
        circle(c,cy,radius-4,0x84645941,1.5f);
        circle(c,cy,radius-8,0x3e081426,9);
        int ink=0xff11130e;
        for(int i=-1;i<=1;i+=2){
            edge(c+i*radius,cy,c+i*5,cy,ink,1.3f);
            edge(c,cy+i*radius,c,cy+i*5,ink,1.3f);
            edge(c+i*(radius-4),cy,c+i*radius*.54f,cy,ink,4.6f);
            if(i==1)edge(c,cy+radius-5,c,cy+radius*.54f,ink,4.6f);
            for(int j=1;j<=5;j++){
                float off=i*j*radius*.099f,sz=j%2==0?4:2.6f;
                edge(c+off,cy-sz,c+off,cy+sz,ink,1.2f);
                edge(c-sz,cy+off,c+sz,cy+off,ink,1.2f);
            }
        }
        battleSight(a.aimState(),16,true);
    }
    // Cosmetic only. USE starts the motion; BLAST remains authoritative.
    final float[] projected=new float[4];
    static final int DASHES=64;
    static final double[] ringE=new double[DASHES*2],ringN=new double[DASHES*2];
    static {
        for(int i=0;i<DASHES*2;i++){
            double a=2*Math.PI*((i/2)+(i%2)*.60)/DASHES;
            ringE[i]=Room.Zone.RADIUS*Math.sin(a);
            ringN[i]=Room.Zone.RADIUS*Math.cos(a);
        }
    }
    void groundZones(){
        if(!a.daylight()||!a.feed.live||a.editHud||a.paused||a.out()||a.blind()||!a.clockGood())return;
        long clock=now+a.dayOffset;
        Daylight.Grid grid=a.day.grid;
        if(!a.day.enabled||a.day.fix<0||now-a.day.fix>1500||!Room.Zone.usable(grid,a.id,clock))return;
        Daylight.Ground camera=a.day.ground;
        boolean ready=false;
        for(Room.Zone z:a.zones){
            if(z==null||z.end<=clock||z.source!=a.id&&!a.rival(z.source))continue;
            if(!ready){
                if(!camera.prepare(now,a.feed.screenAngle,a.day.bias,a.feed.frameFov,a.feed.imageRatio,
                        getWidth()/s,getHeight()/s,a.zoom))return;
                ready=true;
            }
            double east=-z.east(grid,a.id),north=-z.north(grid,a.id);
            double range=Math.hypot(east,north);
            boolean inside=range<=Room.Zone.RADIUS;
            int hue=z.source==a.id?0xff70ceff:Math.abs(range-Room.Zone.RADIUS)<=a.zoneError()?0xffffce73:inside?0xffff523c:0xff43f5b0;
            float weight=(float)Math.max(2,Math.min(5,24/Math.max(1,range)));
            if(z.end-clock<1200)weight+=.65f*(1+(float)Math.sin((z.end-clock)*.018));
            for(int i=0;i<ringE.length;i+=2){
                if(z.source==a.id&&i%4!=0)continue;
                if(!camera.segment(east+ringE[i],north+ringN[i],east+ringE[i+1],north+ringN[i+1],projected))continue;
                float x=c+projected[0],y=cy+projected[1],X=c+projected[2],Y=cy+projected[3];
                if(Math.max(x,X)<-6||Math.min(x,X)>w+6||Math.max(y,Y)<-6||Math.min(y,Y)>h+6)continue;
                edge(x,y,X,Y,0xd4111c28,weight+2.6f);
                edge(x,y,X,Y,hue,weight);
            }
        }
    }
    // The inset uses camera-relative directions only when the escape arrow is reliable.
    void zoneRadar(){
        if(!a.daylight()||a.editHud||a.paused||a.out()||a.blind())return;
        long clock=now+a.dayOffset;
        Room.Zone show=a.radarZone(clock);
        Daylight.Grid grid=a.day.grid;
        if(show==null)return;
        boolean own=show.source==a.id;
        int p=own?show.mark:a.id;
        boolean good=a.day.enabled&&a.clockGood()&&Room.Zone.usable(grid,p,clock)&&grid.stamp[p]<=clock&&(a.mask&(1<<p))!=0;
        double dist=good?show.meters(grid,p):0;
        boolean danger=good&&dist<=Room.Zone.RADIUS;
        boolean uncertain=!own&&good&&Math.abs(dist-Room.Zone.RADIUS)<=a.zoneError();
        double angle=!own&&danger?a.exitAngle(show,now):Double.NaN;
        boolean arrow=Double.isFinite(angle);
        int hue=!good||uncertain?0xffffce73:danger?0xffff805e:0xff66f1bf;
        float x=hand(land?c+Math.min((c-120)*.56f,134):c),y=land?cy:cy+100;
        float scale=land?Math.min(1,(c-145)/165f):.82f;
        g.save();g.translate(x,y);g.scale(scale,scale);
        box(-58,-68,58,68,13,0xec0b182b);
        mid(own?"TARGET / "+Room.Zone.RADIUS+" m":!good?"CEK GPS":danger?(uncertain?"BATAS GPS":"KELUAR"):uncertain?"DEKAT BATAS":"SUDAH KELUAR",0,-51,11,WHITE,bold,106);
        circle(0,-6,31,0x553c526c,0);
        for(int i=0;i<22;i++)arc(0,-6,31,i*360f/22,9,hue,2);
        edge(-4,-6,4,-6,WHITE,1);edge(0,-10,0,-2,WHITE,1);
        if(good){
            float ratio=(float)(Math.min(34,dist*31/Room.Zone.RADIUS)/Math.max(.001,dist));
            float px=(float)show.east(grid,p)*ratio,py=-6-(float)show.north(grid,p)*ratio;
            if(arrow){
                g.save();g.translate(0,-6);g.rotate((float)angle);
                float pos=(float)(dist*31/Room.Zone.RADIUS);
                circle(0,-pos,5,INK2,0);circle(0,-pos,3,WHITE,0);
                edge(0,-pos,0,-37,WHITE,2);
                edge(-6,-30,0,-37,WHITE,3);edge(6,-30,0,-37,WHITE,3);
                g.restore();
            }else{
                circle(px,py,6,INK2,0);circle(px,py,4.4f,WHITE,0);
                mid("U ↑",42,-28,10,WHITE,bold,26);
            }
        }
        String info=!good?"GPS LEMAH":own?(danger?"DALAM ":"LUAR ")+tenths(Math.round(dist*10)*100)+" m":
            danger?"~"+tenths(((long)((Room.Zone.RADIUS-dist)*10)+1)*100)+" m lagi":
            uncertain?"GPS ±"+tenths(grid.err[p]*100)+" m":"Di luar zona";
        mid(info,0,45,12,hue,bold,108);
        mid("LEDAK   "+tenths(show.end-clock)+" dtk",0,61,10,WHITE,bold,104);
        g.restore();
    }
    void throwFx(){
        float m=now-a.throwAt;
        if(m<0||a.out()||a.editHud||a.paused)return;
        float side=Math.min(w,h),size=side/390f;
        float lift=Pose.ease(0,160,m),snap=Pose.ease(160,320,m);
        float x=c+side*(.28f-.055f*lift-.105f*snap);
        float y=h+side*.19f-(h-cy+side*.09f)*lift-side*.065f*snap;
        int color=a.throwKind==1?0xff4ddfff:a.throwKind==2?0xfff276ff:0xffffa336;
        float ground=cy+side*.115f;
        float flash=(now-a.burstAt)/330f;
        if(flash>=0&&flash<1){
            float fit=1-flash;
            light(c,ground,side*(.05f+.13f*flash),alpha(color,.65f*fit));
            circle(c,ground,side*(.02f+.12f*flash),alpha(color,fit),2*fit+1);
            for(int j=0;j<(a.eco?6:14);j++){
                float angle=j*2.4f,r=side*(.04f+.13f*flash);
                float dx=(float)Math.cos(angle)*r,dy=(float)Math.sin(angle)*r*.78f;
                edge(c+dx*.7f,ground+dy*.7f,c+dx,ground+dy,alpha(color,fit),2);
            }
        }
        if(a.throwTarget<0||m>Room.FUSE+500||a.daylight()&&m>=910)return;
        long end=a.daylight()?a.throwAt+Room.Zone.DELAY:a.fuseEnd[a.throwTarget];
        if(end<=a.throwAt)end=a.throwAt+Room.FUSE;
        long left=end-now;
        if(left<=0)return;
        int landMs=910;
        boolean landed=m>=landMs;
        float radius=side*.132f,ry=radius*.43f;
        int hue=landed?0xffff734c:color;
        int count=a.daylight()?0:a.eco?16:26;
        for(int i=0;i<count;i++){
            double angle=2*Math.PI*i/count,next=angle+3.8/count;
            float x0=c+radius*(float)Math.cos(angle),y0=ground+ry*(float)Math.sin(angle);
            float x1=c+radius*(float)Math.cos(next),y1=ground+ry*(float)Math.sin(next);
            edge(x0,y0,x1,y1,0xb8121b2e,3.8f);
            edge(x0,y0,x1,y1,hue,1.9f);
        }
        float label=ground+ry+16;
        box(c-55,label-11,c+55,label+11,10,0xee101a27);
        mid((landed?"LEDAK  ":"JATUH  ")+tenths(landed?left:Math.min(left,landMs-(long)m))+" dtk",c,label+4,11,hue,bold,99);
        if(landed){
            float bounce=(m-landMs)/185;
            float rise=bounce<1?size*8*4*bounce*(1-bounce):0;
            circle(c,ground-rise,8*size,0xff111c2b,0);
            circle(c,ground-rise,7*size,color,1.5f);
            circle(c,ground-rise,3*size,left%180<90?WHITE:hue,0);
            return;
        }
        float u=Math.max(0,(m-320)/(landMs-320f));
        float bx=c+(x-c)*(1-u),by=ground+(y-ground)*(1-u)-side*.74f*u*(1-u);
        float z=size*(1-.69f*u)/(1+1.4f*u*(1-u));
        if(m<590&&a.showWeapon){
            float back=Pose.ease(320,590,m);
            g.save();g.translate(x+side*.17f*back,y+(h-cy+side*.12f)*back);
            g.scale(size,size);g.rotate(17*lift-40*snap+32*back);
            int dark=0xff101a27;
            edge(10,38,60,230,dark,56);edge(12,40,62,230,0xff324355,45);
            edge(24,82,60,221,0xff465d6a,10);
            box(-14,38,43,68,6,dark);box(-10,43,39,58,3,0xff35495c);
            box(-5,47,17,51,2,color);
            box(-19,-7,35,43,13,0xff1c2b39);
            for(int i=0;i<4;i++){
                float open=Pose.ease(270,350,m);
                float px=24-i*9,py=-18+i*8;
                edge(px,14,px+open*(17-11*i),py-36*open,dark,13);
                edge(px,14,px+open*(17-11*i),py-36*open,0xff496074,9);
            }
            g.restore();
        }
        if(u>0&&!a.eco){
            for(int j=1;j<=6;j++){
                float v=Math.max(0,u-j*.014f);
                circle(c+(x-c)*(1-v),ground+(y-ground)*(1-v)-side*.74f*v*(1-v),
                    z*(10-j),alpha(color,(7-j)*.1f),0);
            }
        }
        g.save();g.translate(bx,by);g.scale(z,z);g.rotate(-22+38*snap+470*u);
        int shell=0xff172332;
        circle(13,-29,7,0xffbacbd0,2);
        box(-9,-33,10,-14,3,shell);box(-14,-35,12,-29,2,0xff8499a3);
        box(-22,-23,22,27,13,shell);box(-19,-20,17,23,10,0xff465760);
        box(-15,-18,-9,21,3,0xff73868a);
        for(int i=-1;i<=1;i++)edge(-19,i*11,18,i*11,shell,3);
        box(-21,-5,20,5,2,color);box(-16,-4,-8,-1,1,0xfffff8e1);
        edge(-13,-32,-24,-12,0xffa8b8c2,4);
        if(m<320&&a.showWeapon){
            edge(25,19,1,11,0xff101927,16);edge(25,18,2,10,0xff566b79,11);
            edge(22,15,10,11,0xff819298,2);
        }
        g.restore();
    }
    void effects(int me,boolean demo){
        float smoke=(a.smokeEnd[me]-now)/1000f;
        if(smoke>0){
            float alpha=Math.max(0,Math.min(1,Math.min(smoke*1.65f,(4.01f-smoke)*2.3f)));
            box(0,0,w,h,0,alpha(0xffa5a9a1,alpha*.36f));
            for(int j=0;j<(a.saving()?4:6+a.effectsLevel()*8);j++){
                float x=c+w*.4f*(float)Math.cos(j*9.71+t*(.34+.033*j));
                float y=cy+h*.3f*(float)Math.sin(t*.88+j*5.33);
                light(x,y,Math.max(w,h)*(.19f+j%4*.032f),alpha(j%3==0?0xffaeb6af:0xffeef0e5,alpha*.64f));
            }
        }
        float elapsed=(now-a.blastAt)/590f;
        if(elapsed>=0&&elapsed<1){
            float u=1-elapsed;
            int color=a.blastBlocked?BLUE:SKY;
            light(c,cy,95+elapsed*86,alpha(color,u*.72f));
            circle(c,cy,19+149*elapsed,alpha(color,u*.86f),3*u+1);
            for(int j=0;j<(a.saving()?8:12+a.effectsLevel()*17);j++){
                float rad=RAD*137.5f*j,mag=25+(1-u*u)*(58+j%9*13);
                float co=(float)Math.cos(rad),si=(float)Math.sin(rad);
                float x=c+mag*co,y=cy+mag*si+elapsed*elapsed*56;
                edge(x,y,x+co*13*u,y+si*13*u,alpha(color,.9f*u),1.6f);
            }
        }
        if(a.guarded(me)||a.armorEnd[me]>now||now-a.medAt<755){
            int col=now-a.medAt<755?LOCK:BLUE;
            fade(0,70,alpha(col,.55f),col&0xffffff);
            fade(h-64,h,col&0xffffff,alpha(col,.55f));
            brackets(6,6,w-6,h-6,30,col,3);
        }
    }
    void showPause(){
        g.drawColor(DEEP);
        mid("Ronde dijeda",c,cy-85,30,IVORY,heavy,w-34);
        mid("Berhenti bergerak. Periksa area di sekitar.",c,cy-39,16,SKY,regular,w-44);
        if(a.id==0){
            button("resume","Lanjutkan semua",c,cy+21,288,48,0);
            button("abort","Akhiri ronde",c,cy+80,288,44,3);
        }else mid("Menunggu admin melanjutkan",c,cy+24,17,WHITE,bold,w-40);
        small("back",w-36,36);
    }
    void fieldControls(boolean demo){
        if(!demo){
            float x=land?w-86:w-83,y=land?35:102;
            begin("pause",x,y,21,21);
            circle(x,y,18,0xda192843,0);circle(x,y,18,LOCK,1.2f);
            for(int j=-1;j<2;j+=2)edge(x+j*4,y-6,x+j*4,y+6,LOCK,3);
            zone("pause",x-21,y-21,x+21,y+21);end();
        }
        if(!demo&&(a.editHud||!a.hazard()&&a.mode!=Room.ROYAL)){
            float l=land?hand(181):hand(47),z=land?h-245:cy+138;
            begin("tactic",l,z,34,23);
            box(l-32,z-20,l+32,z+20,8,0xe60b1d38);outline(l-32,z-20,l+32,z+20,8,a.uses>0?SKY:SOFT,1);
            mid(Room.TOOL[a.tool],l,z-6,12,IVORY,bold,57);
            mid("× "+a.uses,l,z+9,11,SKY,bold,58);
            if(a.uses>0||a.editHud)zone("tactic",l-34,z-22,l+34,z+22);end();
        }
        if(!demo&&(a.editHud||a.mode==Room.HILL||a.mode==Room.RELAY||a.mode==Room.CONFIRM||Room.outdoor(a.mode)&&Room.split(a.mode))){
            float l=land?hand(181):hand(w-51),z=land?h-184:cy+138;
            tool("goal",Room.outdoor(a.mode)?"Tandai":a.mode==Room.RELAY?"Oper":a.mode==Room.CONFIRM?"Konfirmasi":"Kuasai",l,z,80,40);
        }
    }
    void radar(){
        FieldGame.Map m=a.radar;
        boolean preview=a.editHud;
        if(!preview&&(m.r<10||now-m.stamp>2400||a.has(16)||a.blind()||a.event==3))return;
        float r=land?32:34,x=hand(land?181:w-52),y=land?h-179:177;
        if(a.defeated()){x=c;y=cy-86;}
        begin("radar",x,y+7,r+2,r+12);
        if(preview){
            circle(x,y,r,0x950b233d,0);circle(x,y,r,ICE,1.5f);
            mid("PETA",x,y,14,IVORY,bold,59);mid("± 8 m",x,y+r+10,11,WHITE,bold,63);end();return;
        }
        int mode=a.mode,id=a.id,bit=1<<id,side=a.mySide();boolean armed=(m.armed&bit)!=0;
        boolean back=(m.base&bit)!=0;
        int dest=back?mode==Room.SPY?3:mode==Room.SCAVENGE?2:side:
            mode==Room.SUPPLY?(armed?side:m.loot):mode==Room.MOVING?m.loot:
            mode==Room.FLAG?armed?side:1-side:mode==Room.ESCORT?(m.armed&a.members(side))!=0?1-side:side:
            mode==Room.EXTRACT?m.carrier<0?2:m.carrier==id?side:-1:mode==Room.SCAVENGE?m.loot:
            mode==Room.SPY?(m.armed!=0?3:2):-1;
        float q=(r-4)/m.r;
        circle(x,y,r,0xa2091d38,0);circle(x,y,r,0x9096cdff,1.3f);
        edge(x-r+3,y,x+r-3,y,0x4585b2e2,1);edge(x,y-r+3,x,y+r-3,0x4585b2e2,1);
        circle(x,y,q*m.safe,0x9bffffff,1);
        mid("U",x,y-r,10,WHITE,bold,15);
        for(int j=0;j<10;j++){
            boolean bonus=j==m.bonus,goal=j==dest,zone=mode==Room.DOM&&j<3;
            if(!bonus&&!goal&&!zone&&!(j<2&&Room.split(mode)))continue;
            float px=x+m.px(j)*q,py=y-m.py(j)*q;
            int col=bonus?0xffffba58:zone?m.zone[j]<0?WHITE:team(m.zone[j]):j<2?team(j):LOCK;
            circle(px,py,6.4f,col,0);
            mid(bonus?"+":zone?new String[]{"A","B","C"}[j]:j==0?"B":j==1?"M":"★",px,py,10,INK,bold,12);
            if(goal)circle(px,py,9.4f,WHITE,1.5f);
        }
        if(now<a.markUntil){
            float ax=x+q*a.markX,ay=y-q*a.markY;
            circle(ax,ay,9,SKY,2);mid("!",ax,ay,12,WHITE,bold,14);
        }
        Daylight.Grid grid=a.day.grid;
        for(int j=0;j<6;j++){
            if((m.cast&1<<j)!=0)circle(x+q*m.tx[j],y-q*m.ty[j],8*q,RED,1.6f);
            if((m.ghost&1<<j)!=0&&a.rival(j))circle(x+q*m.hx[j],y-q*m.hy[j],3.4f,RED,0);
            if((a.mask&1<<j)==0||!grid.fresh(j,now+a.dayOffset))continue;
            float dx=m.east(grid.x[j]),dy=m.north(grid.y[j]),f=(float)Math.min(q,(r-3)/Math.max(1,Math.hypot(dx,dy)));
            float px=x+dx*f,py=y-dy*f;
            if(j==id){
                g.save();g.translate(px,py);g.rotate((float)a.day.facing());
                polygon(WHITE,0,-8,5,6,0,4,-5,6);g.restore();
            }else if(!a.rival(j)||((m.hunter&bit)!=0&&!a.isGhost(j))){
                circle(px,py,4.1f,INK,0);circle(px,py,3.2f,a.rival(j)?RED:SKY,0);
            }
        }
        if(dest>=0&&grid.fresh(id,now+a.dayOffset)){
            int meters=(int)Math.round(Math.hypot(m.px(dest)-m.east(grid.x[id]),m.py(dest)-m.north(grid.y[id])));
            box(x-36,y+r+2,x+36,y+r+19,6,0x99091b32);
            mid(meters<6?"Tahan posisi":"± "+meters+" m",x,y+r+10,11,IVORY,bold,69);
        }
        end();
    }
    String objective(){
        FieldGame.Map m=a.radar;int bit=1<<a.id;
        if(m.r==0||now-m.stamp>2400)return "Sinkronisasi peta…";
        if((m.danger&bit)!=0)return "Air Strike • Keluar lingkaran";
        if((m.out&bit)!=0)return "Di luar zona • Kembali";
        if((m.base&bit)!=0)return "Kembali ke markas";
        if(a.day.err>65)return "Tunggu GPS lebih presisi";
        if((m.boost&bit)!=0)return "Revenge • Daya +25%";
        if((m.hunter&bit)!=0)return "Pemindaian • Cek peta";
        switch(a.mode){
        case Room.MOVING:return "Kuasai titik • "+a.pointsField[0]+" – "+a.pointsField[1]+"   /   "+(20-Math.max(0,a.duration-a.left())/1000%20)+" dtk";
        case Room.SUPPLY:return ((m.armed&bit)!=0?"Pulang ke markas":"Ambil paket")+" • "+a.pointsField[0]+" – "+a.pointsField[1];
        case Room.FLAG:return (m.armed&bit)!=0?"Bawa bendera pulang":"Rebut bendera lawan";
        case Room.DOM:return "Jaga A, B, C   •   "+a.pointsField[0]+" – "+a.pointsField[1];
        case Room.ESCORT:return (a.vips&bit)!=0?(m.armed&bit)!=0?"VIP • Ke markas lawan":"VIP • Ke markas sendiri":"Kawal VIP dalam 8 m";
        case Room.EXTRACT:return m.carrier<0?"Ambil koper di tengah":m.carrier==a.id?"Kembalikan koper":"Koper • "+a.player(m.carrier);
        case Room.SPY:return (a.roles&bit)!=0?m.armed==0?"Agen • Ke pusat":"Agen • Ke utara":"Penjaga • Cegat agen";
        default:return "Ambil paket • "+a.objectives[a.id]+" dapat";
        }
    }

    void fieldNotices(int me){
        if(a.blind()||a.incoming()||a.assistTarget>=0)return;
        int side=a.mySide();boolean hidden=a.event==3||a.has(16);
        String txt="";
        if(Room.outdoor(a.mode))txt=objective();
        if(a.mode==Room.HOT)txt=(a.hot==a.id?"OPER BOM SEKARANG":a.hot<0?"SIAP":"BOM  •  "+a.player(a.hot))+"    "+tenths(a.burnEnd-now)+" dtk";
        if(a.mode==Room.RELAY)txt="Pijar  "+a.pointsField[0]+" – "+a.pointsField[1]+"    /    "+(a.carrier[side]==a.id?Math.min(8,a.progress[a.id])+" / 8"+(a.progress[a.id]>=8?"   •   Oper":" langkah"):a.carrier[side]>=0?"Pembawa "+a.player(a.carrier[side]):"Tunggu");
        if(a.mode==Room.HILL)txt=Room.FIELD[a.spot]+"   "+a.pointsField[0]+" – "+a.pointsField[1]+((a.zone&(1<<a.id))!=0?"   •   Aktif":"");
        if(a.mode==Room.CROWN)txt=(((a.roles>>a.id)&1)==1?"Kamu raksasa":"Rebut gelar dari "+a.player(Integer.numberOfTrailingZeros(a.roles)))+" • "+a.objectives[a.id]+" dtk";
        if(a.mode==Room.CHAMBER)txt=a.clip==0?"Tunggu peluru":"Satu peluru • Satu KO";
        if(a.mode==Room.CONFIRM)txt="Konfirmasi  "+a.objectives[a.id];
        if(a.mode==Room.TRAITOR||a.mode==Room.CONTRACT||a.mode==Room.BOSS||a.mode==Room.HORROR)txt=a.whoAmI();
        if(a.event>=0)txt=Room.EVENT[a.event]+"   •   "+tenths(a.eventEnd-now)+" dtk";
        if(a.event==4)txt="Suplai  •  6 langkah  /  "+tenths(a.eventEnd-now)+" dtk";
        if(a.has(16))txt="Jammer  •  Info disembunyikan";
        if(a.plates[a.id]>0&&txt.isEmpty())txt="Pelat   +"+a.plates[a.id];
        if(a.has(4)&&txt.isEmpty())txt="Reload cepat";
        if(a.has(32))txt="Guardian Angel";
        if(Room.outdoor(a.mode)&&((a.radar.danger|a.radar.out)&(1<<a.id))!=0)txt=objective();
        if(a.has(2))txt="Ranjau  •  Tetap diam";
        if(a.has(1))txt="Gas  •  Empat langkah di tempat";
        if(!txt.isEmpty()&&a.streakEnd<=now&&!(a.mode==Room.VIP&&a.event<0&&!a.has(16)&&!a.has(1)&&!a.has(2)&&!a.has(32)&&(a.vips&(1<<a.id))==0)){
            float y=land?76:105;
            box(c-89,y-12,c+89,y+12,9,0xd009182a);mid(txt,c,y,13,LOCK,bold,171);
        }
        if(!hidden&&a.showPing&&!a.editHud){
            float x=land?16:14,y=land?69:145;
            left(actualFPS+" FPS"+(a.batteryTemp<0?"":"  •  Bat "+a.batteryTemp/10+"°"),x,y+16,11,a.thermal?RED:IVORY,bold,109);
            boolean stale=a.relinking||a.pingMs<0||now-a.netAge>4300;
            if(stale){
                if(a.relinking||a.pingCount>0)left(a.relinking?"Sambung ulang":"Ping   —",x,y,12,LOCK,bold,94);
                return;
            }
            int col=pingColor((int)a.pingMs);
            String tag=a.id==0&&a.slowPeer>0?"P"+(a.slowPeer+1)+"  ":a.serverUsed==5?"LAN  ":"";
            left(tag+a.pingMs+" ms",x,y,12,col,bold,58);
            spark(x+62,y,44,13);
        }
    }
    int pingColor(int ms){return ms>320?RED:ms>150?LOCK:ICE;}
    void spark(float x,float y,float width,float height){
        int n=Math.min(a.historyMs.length,a.pingCount);
        if(n==0)return;
        int high=180;
        for(int i=0;i<n;i++)high=Math.max(high,a.historyMs[i]);
        float px=x,py=y;
        for(int i=0;i<n;i++){
            int v=a.historyMs[(a.pingCount-n+i)%a.historyMs.length];
            float xx=x+width*(a.historyMs.length-n+i)/(a.historyMs.length-1),yy=y+height*(.5f-v/(float)high);
            if(i>0){
                edge(px,py,xx,yy,0xca081322,3.2f);
                edge(px,py,xx,yy,pingColor(v),1.65f);
            }
            if(i==n-1){circle(xx,yy,3.2f,0xb6071023,0);circle(xx,yy,2.1f,pingColor(v),0);}
            px=xx;py=yy;
        }
    }
    void awards(){
        mast("Penghargaan",Room.MODES[a.mode].toUpperCase(Locale.ROOT));
        float col=(w-48)/2,dy=(h-156)/4;
        for(int i=0;i<8;i++){
            float x=20+(i%2)*(col+8),y=74+i/2*dy;
            int id=a.medal(i),colr=i==0?LOCK:SKY;
            box(x,y,x+col,y+dy-7,10,TILE);
            star(x+22,y+dy*.44f,10,colr);
            left(a.prize[i],x+43,y+dy*.44f-9,14.5f,colr,bold,col-53);
            left(id<0?"—":a.player(id)+"   /   "+a.metric(i,id),x+43,y+dy*.44f+10,14,WHITE,regular,col-53);
        }
        button("medals","Skor",c-(w-36)*.25f,h-39,(w-44)*.5f,42,3);
        button("share","Bagikan gambar",c+(w-36)*.25f,h-39,(w-44)*.5f,42,0);
    }
    void extraEffects(int me,boolean demo){
        long since=now-a.lastDamage;
        if(since>=0&&since<650){
            float k=1-since/650f;
            for(int j=0;j<16;j++){
                float x=10+j*31%39,y=h*(.08f+(j*37%83)/100f)+11*(1-k);
                if((j&1)!=0)x=w-x;
                circle(x,y,2+(j%5)*.78f,alpha(0xffb83433,k*.83f),0);
                circle(x-3,y-6,1.15f,alpha(0xffdb514e,k*.6f),0);
            }
        }
        if(a.hp[me]<=25&&a.hp[me]>0)outline(3,3,w-3,h-3,12,alpha(0xffcd3d42,.44f+.21f*(float)Math.cos(now*.0066)),6);
        if(a.zoom!=1||!a.showWeapon||a.effectsLevel()==0||a.saving())return;
        for(long shot:a.roundsAt){
            float age=(now-shot)*.001f;
            if(shot<=0||age<.03f||age>.57f)continue;
            float x=c+w*.105f+age*(w*.57f+shot%60),y=h*.795f-age*(432+shot%90)+age*age*1390;
            g.save();g.translate(x,y);g.rotate(shot%190+age*1160);
            box(-8,-3,8,3,1,0xff58351d);box(-7,-2,7,2,1,0xffd09647);
            edge(-7,-1,6,-1,0xffffe69e,1);edge(-5,-3,-5,3,0xff93641c,1.3f);g.restore();
        }
    }
    void roundNotices(boolean demo){
        if(a.blind()||a.incoming())return;
        if(!demo){
            float x=hand(land?80:69),base=land?h-143:Room.outdoor(a.mode)?264:147;
            for(int i=0;i<3;i++)if(a.event!=3&&!a.has(16)&&a.newsAt[i]>0&&now-a.newsAt[i]<4050){
                float y=base+i*21;
                box(x-55,y-9,x+55,y+9,6,0xac0b192c);
                mid(a.news[i],x,y,12,IVORY,bold,100);
            }
            String msg=a.streakEnd>now?(a.series==1?"FIRST BLOOD":a.series==2?"DOUBLE KILL":a.series==3?"TRIPLE KILL":a.series==4?"QUAD KILL":"PENTAKILL"):
                a.mode==Room.BOUNTY&&a.bounty==a.id?"KAMU BURONAN   +50":
                a.mode==Room.GUN?("SENJATA  "+(1+a.gunIndex)+" / 10"):
                a.mode==Room.VIP&&a.vips!=0&&(a.vips&(1<<a.id))==0?"LINDUNGI  "+a.player(Integer.numberOfTrailingZeros(a.vips&a.members(a.mySide()))):
                a.mode==Room.HUNT||a.mode==Room.ZOMBIE?"KAMU  •  "+a.meRole().toUpperCase(Locale.ROOT):"";
            if(!msg.isEmpty()&&(a.streakEnd>now||a.event<0&&!a.has(1)&&!a.has(2)&&!a.has(16)&&!a.has(32))){
                float y=land?76:104;
                box(c-80,y-12,c+80,y+11,8,0xc7111e32);
                mid(msg,c,y,13,LOCK,bold,152);
            }
        }
        if(a.assistTarget>=0){
            float f=Math.min(1,(now-a.aidStart)/(float)a.helpMs());
            arc(c,cy,35,-90,360*f,SKY,4);
            box(c-104,cy+42,c+104,cy+68,8,0xe90c2138);
            mid("Revive  "+a.player(a.assistTarget)+"   •   "+(int)(f*100)+"%   •   Tahan bidikan",c,cy+55,13,IVORY,bold,197);
        }
    }
    void huntWait(){
        long wait=Room.HIDE-Math.max(0,a.elapsedWalk());
        if(a.hunter())g.drawColor(INK2);
        else fade(0,h,0xae081529,0x8b0c1727);
        circle(c,cy-5,49,0xe50e2541,0);
        arc(c,cy-5,49,-90,360f*wait/Room.HIDE,SKY,3);
        mid(a.hunter()?"Kamu pemburu":"Cari tempat bersembunyi",c,cy-95,25,IVORY,heavy,w-60);
        mid(""+((wait+999)/1000),c,cy-5,49,WHITE,heavy,120);
        mid(a.hunter()?"Tunggu sampai pelari siap.":"Kamu pelari. Tetap perhatikan sekitar.",c,cy+88,16,WHITE,bold,w-48);
        small("back",w-36,36);mini("pause",w-87,36);
    }
    void round(){
        boolean demo=a.screen==PRACTICE,locked=a.onHuman(),camera=a.cameraHealthy();
        int me=a.me(),dest=a.other();long ms=a.left();
        boolean count=!demo&&ms>a.duration,scoped=a.zoom>1;
        if(!count&&a.duelLocked()){huntWait();return;}
        long elapsed=now-a.flash;
        float kick=Math.max(0,1-elapsed/158f),r=a.charging>0?Math.min(1,(now-a.charging)/(float)a.reloadMs()):0;
        float lower=Pose.window(0,.17f,.18f,.46f,(now-a.lastUse)/1000f);
        if(r<=0&&a.inspectAt>0&&now-a.inspectAt<1620)lower=-1-Pose.window(0,.34f,1.2f,1.62f,(now-a.inspectAt)/1000f);
        else if(now-a.swapAt<420)lower=Math.max(lower,1-Pose.ease(0,420,now-a.swapAt));
        else if(now-a.stepBob<a.stepSpan)lower+=(a.stepSpan<380?.062f:.038f)*(float)Math.sin(Math.PI*(now-a.stepBob)/a.stepSpan);
        if(!a.feed.live)g.drawColor(INK2);
        else groundZones();
        if(scoped){
            float q=a.instability()*9;
            g.save();g.translate(q*(float)Math.sin(t*6),q*(float)Math.cos(t*7));optic();g.restore();
        }
        else if(a.showWeapon){
            a.arms.submit(a.gunIndex,t,kick,r,lower);
            if(a.arms.failed&&!a.out()){
                g.save();g.translate(c,h-83);g.rotate(-52*Pose.window(0,.32f,.7f,1,r));
                art.weapon(a.gunIndex,-6,-28+r*23,.87f,kick);g.restore();
            }
            if(elapsed>=0&&elapsed<410&&a.gunIndex!=1&&a.gunIndex!=4){
                float dt=elapsed*.001f;
                g.save();g.translate(c+w*.15f+dt*380,h*.79f-dt*455+dt*dt*1170);g.rotate(41+dt*1220);
                box(-7,-2.4f,7,2.4f,1.25f,0xffac7229);box(-6,-1.8f,6,-.4f,1,0xffffe29b);
                edge(-5.6f,-3,-5.6f,3,0xffffd270,1.5f);g.restore();
            }
            if(elapsed<109){
                flashPose.set(getWidth(),getHeight(),a.gunIndex,t,kick,r,lower);
                vFlash((flashPose.muzzleX-ox)/s,(flashPose.muzzleY-oy)/s,.9f,1-elapsed/109f);
            }
        }
        throwFx();effects(me,demo);extraEffects(me,demo);zoneRadar();
        float top=land?100:153;
        if(a.opacity>0){
            fade(0,top,alpha(INK2,a.opacity*.008f),0x00040c1d);
            fade(h-(land?111:150),h,0x00050d1e,alpha(INK2,a.opacity*.005f));
        }
        if(now-a.lastDamage<385){
            int hit=alpha(0xffbf321e,.76f*(1-(now-a.lastDamage)/385f));
            fade(0,top,hit,hit&0xffffff);fade(h-top,h,hit&0xffffff,hit);
        }
        if(a.blind())blackout(me);
        drawingHud=true;
        hud(demo,me);
        if(!demo&&!scoped&&!count&&!a.incoming()&&Room.outdoor(a.mode))radar();
        Vision.Box b=a.aimBox;
        int sightState=scoped?MainActivity.AIM_NONE:a.aimState();
        if(a.event!=3&&b!=null&&(b.confidence>0||b.id>=0)&&!a.impaired()&&!scoped&&now-b.stamp<395&&!count&&r==0){
            float vw=getWidth()/s,vh=getHeight()/s;
            float bw=Math.max(vw,vh*a.feed.imageRatio),bh=Math.max(vh,vw/a.feed.imageRatio);
            float l=Math.max(14,c+(b.l-.5f)*bw),u=Math.max(land?82:149,cy+(b.t-.5f)*bh);
            float right=Math.min(w-14,c+(b.r-.5f)*bw),bt=Math.min(h-(land?74:162),cy+(b.b-.5f)*bh);
            if(right-l>20&&bt-u>27){
                brackets(l,u,right,bt,12,0xc5071328,4);
                brackets(l,u,right,bt,12,aimColor(sightState),2);
            }
        }
        if(count){
            circle(c,cy,41,0xe20b1f38,0);
            arc(c,cy,41,-90,(ms-a.duration)*.12f,SKY,3);
            label(""+(int)Math.ceil((ms-a.duration)/1000f),c,cy-1,49,IVORY);
        }else{
            if(!a.blind()&&!scoped&&r==0){
                float d=(a.gunIndex==6?19:a.gunIndex==4||a.gunIndex==8?29:23)+(locked&&a.event!=3?-4:0)+kick*5+a.instability()*9;
                battleSight(sightState,d,false);
            }
            if(!a.blind()&&now-a.feedback<400){
                float y=cy-11-(now-a.feedback)*.053f;
                box(c+31,y-14,c+85,y+14,8,0xe8091729);label("+"+a.tagValue,c+58,y,18,SKY);
            }
        }
        if(!demo&&a.aimDir>=0&&now-a.panAt<625&&!a.blind()&&a.event!=3&&!a.has(16)){
            arc(c,cy,47,210+45*a.aimDir,30,RED,4.1f);
        }
        long warn=a.fuseEnd[me]-now;
        boolean incoming=warn>0;
        String status=a.relinking&&!demo?"Menyambung ulang…":!a.detectorError.isEmpty()?"Kamera terputus • Ulangi":count?(a.daylight()?a.dayStatus():a.duel()?"Duel  •  Bidik tubuh":"Siapkan senter HP"):
         !demo&&now-a.lastSnapshot>1600?"Menunggu koneksi…":
         incoming?(a.incomingType[me]!=2&&a.guardEnd[me]>=a.fuseEnd[me]?"Bom • Terlindungi":bombName[a.incomingType[me]]+"!   "+tenths(warn)+" dtk"):
         a.blind()?"Berhenti  •  Pandangan gelap":
         a.decoy>now?"Rudal mendekat  •  "+tenths(a.decoy-now)+" dtk":
         a.stalled()?"Senjata macet   "+tenths(a.stallEnd[a.id]-now)+" dtk":
         demo&&a.fuseEnd[1]>now?"Bom ke target   "+tenths(a.fuseEnd[1]-now)+" dtk":
         demo&&a.blindEnd[1]>now?"Target terkena Gelap":
         demo&&a.stallEnd[1]>now?"Senjata target macet":
         demo&&a.jamEnd[1]>now?"Target terkena EMP":
         demo&&a.smokeEnd[1]>now?"Target terkena asap":
         demo&&a.trainingRocket>now?"Rudal ke target   "+tenths(a.trainingRocket-now)+" dtk":
         now-a.blastAt<590?(a.blastBlocked?"Ledakan ditahan":"Ledakan"):
         a.jammed()?"Gangguan EMP   "+tenths(a.jamEnd[me]-now)+" dtk":
         a.smoke()?"Tetap di tempat  •  Asap "+tenths(a.smokeEnd[me]-now)+" dtk":
         a.charging>0?"Isi ulang   "+Math.round(100*r)+"%":
         a.slipping>now?"Mengelak":
         a.silenceUntil>now?"EMP  •  Skill terkunci "+tenths(a.silenceUntil-now)+" dtk":
         a.guarded(me)?"Tameng   "+tenths(a.guardEnd[me]-now)+" dtk":
         a.armorEnd[me]>now?"Benteng   "+tenths(a.armorEnd[me]-now)+" dtk":
         a.clearEnd[me]>now?"Jernih   "+tenths(a.clearEnd[me]-now)+" dtk":
         a.healing[me]>0?"Regenerasi   "+a.healing[me]+" dtk":
         a.isGhost(a.id)?"Ghost  •  Tersembunyi":
         a.activeUntil>now&&(a.skill!=9||demo)?MainActivity.SKILL[a.skill]+"   "+tenths(a.activeUntil-now)+" dtk":
         a.sun&&a.feed.luma>211?"Silau • Cari tempat teduh":
         a.gunIndex==6&&a.instability()>.67f?"Stabilkan bidikan":
         a.gunIndex==6&&a.steadyEnd>now?"Posisi stabil":
         !demo&&a.mode==Room.HOT&&a.hot!=a.id?"Hindari bom":
         !demo&&a.mode==Room.CONTRACT&&a.aimed>=0&&a.aimed!=a.secret?"Bukan targetmu":
         !camera?"Menyiapkan detektor…":
         !demo&&a.event==3?"Blackout":
         b!=null&&b.crowded?"Pemain bertumpuk":
         b!=null&&a.duel()&&b.people>1?"Duel  •  Lebih dari satu":
         b!=null&&a.centered()&&!b.steady?"Stabilkan kamera":
         !demo&&a.daylight()&&!a.dayGood()?a.dayStatus():
         !demo&&a.needsLight()&&!a.available()?"Senter tidak tersedia":
         !demo&&a.needsLight()&&!a.linked()?"Menyinkronkan…":
         !a.centered()?"Bidik satu tubuh":
         demo?"Tubuh terdeteksi":
         a.assistTarget>=0?"Menolong  •  "+a.player(a.assistTarget):
         a.mode==Room.CONFIRM&&a.aimed>=0&&a.confirm[a.aimed]==a.id?"Bidik di 1×  •  Konfirmasi":
         a.friend()?"Kawan  •  "+a.player(a.aimed)+(a.opt(4)&&Room.split(a.mode)?"  /  Awas":a.mode==Room.VIP&&(a.vips&(1<<a.aimed))!=0?"  /  VIP":"  /  Aman"):
         a.aimed==a.id?"Identitas sendiri":
         a.aimed<0&&a.daylight()?a.day.hint:
         a.aimed<0?(b.id==Tracker.WAIT?"Cek sinyal HP…":b.id==Tracker.CONFLICT?"Cahaya tidak jelas":"Menunggu sinyal HP"):
         a.isGhost(a.aimed)?"Sinyal hilang":
         !a.canTarget(a.aimed)?"Sudah gugur":
         a.safe[dest]>0||a.guarded(dest)?"Lawan terlindungi":
         a.fuseEnd[dest]>now?"Bom dilempar":locked?"Lawan  •  "+a.player(a.aimed)+"  /  Terkunci":
         a.gunIndex==6?"Bidik tengah tubuh":"Di luar jangkauan";
        if(!demo&&!count&&!incoming&&!a.relinking&&a.detectorError.isEmpty()&&now-a.lastSnapshot<=1600
                &&a.decoy<=now&&!a.stalled()&&now-a.blastAt>=590){
            String detail=a.impactText();
            if(!detail.isEmpty())status=detail;
        }
        float sy=cy-(land?71:99);
        boolean rocket=a.incoming();
        if(rocket){
            status="RUDAL   "+a.player(a.rocketFrom)+"    /    "+tenths(a.rocketEnd-now)+" dtk";
            if(incoming)status+="    + BOM";
        }
        int accent=rocket||incoming||a.stalled()?RED:a.blind()||a.event==3?IVORY:a.friend()?SKY:locked?RED:IVORY;
        begin("retry",c,sy,86,17);
        box(c-86,sy-14,c+86,sy+14,9,rocket||incoming?0xaa6a2531:0xdf0c1c33);
        outline(c-86,sy-14,c+86,sy+14,9,alpha(accent,.59f),1);
        mid(status,c,sy,13,rocket||incoming?WHITE:accent,bold,159);
        if(rocket)edge(c-77,sy+10,c-77+154*(a.rocketEnd-now)/Escape.TIME,sy+10,RED,2);
        else if(r>0)box(c-77,sy+10,c-77+154*r,sy+12,1,SKY);
        if(!a.detectorError.isEmpty())zone("retry",c-86,sy-20,c+86,sy+20);
        if(!demo&&a.event!=3&&a.daylight()&&a.aimed>=0&&!a.blind()&&!a.smoke()&&!count)
            for(int j=0;j<4;j++)box(c-22+j*12,sy+18,c-13+j*12,sy+21,1,j<a.day.quality?accent:0x770a1120);
        if(!demo&&!a.blind()&&!a.duel()&&!count&&!a.incoming()&&a.linked()&&a.centered()&&a.aimed<0){
            long signalTime=now-a.sync.start;
            if(signalTime>=0){
                int n=Integer.bitCount(a.roster);
                for(int j=0;j<n;j++)circle(c+(j-(n-1)*.5f)*11,sy+21,2.6f,j==signalTime/Tracker.SLOT%n?SKY:0x99ffffff,0);
            }
        }
        end();
        if(!count){roundNotices(demo);if(demo||!a.hazard())trailBadge(demo);}
        controls(locked&&!count);if(demo||!a.hazard())equipment(demo,me);
        fieldControls(demo);
        if(!demo&&!count)fieldNotices(me);
        if(rocket)escapePanel();
        drawingHud=false;
    }
}
