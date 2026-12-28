package id.pijar.game;

/** Game balance shared between the display and the player hosting the room. */
final class Gun {
    static final Gun[] ALL={
        new Gun("Pistol",          12,20,280,1240,"Ringan dan serbaguna",   "shot0"),
        new Gun("Revolver",         6,36,565,1390,"Kuat dalam enam tembakan","shot1"),
        new Gun("Karabin",         15,26,380,1720,"Stabil di jarak sedang",  "shot2"),
        new Gun("Senapan tuas",     8,50,1080,1340,"Dua tembakan tepat",     "shot3"),
        new Gun("Laras kembar",     2,56,990,1280,"Sasaran harus cukup dekat","shot4"),
        new Gun("Submesin",        30,10,132,1720,"Rentetan paling cepat",  "shot5"),
        new Gun("Senapan bidik",    5,60,1130,1480,"Bidik tepat di tengah tubuh","shot6"),
        new Gun("Senapan otomatis",20,18,232,1940,"Tembakan beruntun",      "shot7"),
        new Gun("Senapan pompa",    6,38,530,1430,"Kuat dari jarak dekat",  "shot8"),
        new Gun("Senapan mesin",   40,14,170,3040,"Kapasitas terbesar",     "shot9")
    };
    final String name,tip,sound;
    final int capacity,power,interval,load;
    Gun(String title,int cap,int dmg,int ms,int recharge,String why,String fx){
        name=title;capacity=cap;power=dmg;interval=ms;load=recharge;tip=why;sound=fx;
    }
    static boolean valid(int i){return i>=0&&i<ALL.length;}
    static int points(int damage,boolean down){return damage/2+(down?20:0);}
    static boolean accepts(int i,Vision.Box b){
        if(b==null||!b.onTarget())return false;
        if(i==4||i==8)return b.b-b.t>=(i==4?.34f:.27f);
        if(i!=6)return true;
        float x=(.5f-b.l)/(b.r-b.l),y=(.5f-b.t)/(b.b-b.t);
        return x>.275f&&x<.725f&&y>.23f&&y<.77f;
    }
}
