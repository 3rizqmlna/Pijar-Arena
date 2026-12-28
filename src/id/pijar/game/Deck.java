package id.pijar.game;
/** Position is normalized to the playable viewport inside cutouts. Positions and percentages are local. */
final class Deck {
    static final String[] KEYS={"fire","reload","scope","cast","gear0","gear1","gear2","gear3","silent","display","back","dodge0","dodge1","ammo","trail","retry","armory","prep","trial","pause","tactic","goal","radar"};
    static final String[] LABEL={"Tembak","Isi ulang","Scope","Skill","Bom","Asap","Tameng","Medis","Suara","Pengaturan","Keluar","Hindar kiri","Hindar kanan","Amunisi","Misi langkah","Status bidikan","Ganti senjata","Skill & item","Uji rudal","Jeda","Alat taktis","Tujuan","Peta arena"};
    static final int PRACTICE=16;
    static final class Key {
        final int id;
        float u=-1,v=-1,x,y,hw,hh,baseX,baseY,w,h;
        int size=100,alpha=100;
        boolean visible,conflict;
        Key(int i){id=i;}
        float scale(){return size*.01f;}
        void clear(){u=v=-1;size=alpha=100;}
        void layout(float width,float height,float cx,float cy,float halfW,float halfH){
            w=width;h=height;baseX=cx;baseY=cy;
            hw=Math.max(19,halfW*scale());hh=Math.max(19,halfH*scale());
            x=clamp(u<0?cx:u*w,hw+2,w-hw-2);y=clamp(v<0?cy:v*h,hh+2,h-hh-2);
            visible=true;
        }
        void move(float xx,float yy){
            u=clamp(xx,hw+2,w-hw-2)/w;v=clamp(yy,hh+2,h-hh-2)/h;
        }
        boolean contains(float xx,float yy){return visible&&Math.abs(x-xx)<=hw&&Math.abs(y-yy)<=hh;}
        float distance(float xx,float yy){
            float dx=(x-xx)/hw,dy=(y-yy)/hh;return dx*dx+dy*dy;
        }
        boolean overlaps(Key o){
            if(!visible||!o.visible)return false;
            float dx=Math.min(x+hw,o.x+o.hw)-Math.max(x-hw,o.x-o.hw);
            float dy=Math.min(y+hh,o.y+o.hh)-Math.max(y-hh,o.y-o.hh);
            return dx>0&&dy>0&&dx*dy>Math.min(hw*hh,o.hw*o.hh)*1.25f;
        }
    }
    final Key[] keys=new Key[KEYS.length];
    Deck(){for(int i=0;i<keys.length;i++)keys[i]=new Key(i);}
    static float clamp(float v,float min,float max){return Math.min(max,Math.max(min,v));}
    Key get(String id){for(int n=0;n<KEYS.length;n++)if(KEYS[n].equals(id))return keys[n];return null;}
    void frame(){for(Key k:keys)k.visible=k.conflict=false;}
    void reset(){for(Key k:keys)k.clear();}
    int conflicts(){
        int n=0;
        for(Key k:keys)k.conflict=false;
        for(int i=0;i<keys.length;i++)for(int j=i+1;j<keys.length;j++){
            Key a=keys[i],b=keys[j];
            if(a.overlaps(b)){n++;a.conflict=b.conflict=true;}
        }
        return n;
    }
    Key hit(float x,float y,Key selected){
        if(selected!=null&&selected.contains(x,y))return selected;
        Key pick=null;
        for(Key k:keys)if(k.contains(x,y)&&(pick==null||k.distance(x,y)<pick.distance(x,y)))pick=k;
        return pick;
    }
    String pack(){
        StringBuilder b=new StringBuilder();
        for(Key k:keys)b.append(Math.round(k.u*10000)).append(',').append(Math.round(k.v*10000)).append(',').append(k.size).append(',').append(k.alpha).append('|');
        return b.toString();
    }
    void load(String s){
        reset();if(s==null||s.isEmpty())return;
        String[] rows=s.split("[|]");
        for(int n=0;n<keys.length&&n<rows.length;n++){
            Key k=keys[n];
            try{
                String[] cols=rows[n].split(",");
                k.u=clamp(Integer.parseInt(cols[0])/10000f,-1,1);
                k.v=clamp(Integer.parseInt(cols[1])/10000f,-1,1);
                k.size=Math.max(60,Math.min(170,Integer.parseInt(cols[2])));
                k.alpha=Math.max(10,Math.min(100,Integer.parseInt(cols[3])));
            }catch(RuntimeException e){k.clear();}
        }
    }
}
