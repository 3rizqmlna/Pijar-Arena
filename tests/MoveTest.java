package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
public final class MoveTest {
    public static void main(String[] args){
        Trail t=new Trail();t.reset();t.change(0);
        int n=0;
        for(int i=0;i<200;i++)if(t.foot(500+i*20,0,0,9.81f))n++;
        ensure(n==0);
        for(int i=0;i<300;i++)if(t.foot(4500+20*i,0,0,9.81f+2.1f*(float)Math.sin(.08*Math.PI*i)))n++;
        ensure(n==12);t.steps=6;t.change(19999);ensure(t.steps==6);t.change(20000);ensure(t.steps==0&&t.goal()==8);
        for(int mode=0;mode<3;mode++){
            Room.Match m=EffectsTest.game(mode,0,false);
            m.command(0,"WALK 0",6000);ensure(m.walked[0]==-1);
            Room.Match g=new Room.Match(s->{});g.add(s->{});
            g.command(1,"SET 1 60000 0 0 0 1",25);ensure(!g.walking);
            g.command(0,"SET "+mode+" 60000 0 0 0 1",28);ensure(g.walking);
            for(int i=0;i<2;i++)g.command(i,"READY 0 000 1",30);
            g.command(0,"START",40);ensure(g.stage==1);
            g.command(1,"SHOT 0",3150);g.command(0,"WALK 0",3300);ensure(g.hp[0]==80);
            g.command(0,"WALK 0",6200);g.command(0,"WALK 0",6300);ensure(g.hp[0]==92);
            g.command(1,"WALK 0",6450);ensure(g.armor[1]==10450);
            g.command(1,"USE 1 0",6500);g.command(0,"AIR",7100);ensure(g.smoke[0]>7100);
            g.command(0,"AIR",8300);ensure(g.smoke[0]==0);
            g.command(0,"WALK 1",25200);ensure(g.armor[0]==0);g.command(0,"WALK 1",27000);ensure(g.armor[0]==31000);
            g.command(1,"WALK 2",47800);ensure(g.bag[1]==15);
            g.command(1,"WALK 3",64000);ensure(g.walked[1]==2);
        }
        Deck a=new Deck(),b=new Deck();
        for(int i=0;i<Deck.KEYS.length;i++){
            Deck.Key k=a.keys[i];
            k.size=60+i*5;k.alpha=10+i*4;k.layout(650,360,20,170,38,28);k.move(i*50,i*28);
        }
        b.load(a.pack());
        for(Deck.Key k:b.keys){
            k.layout(390,675,0,0,74,21);
            ensure(k.x>=k.hw&&k.y>=k.hh&&k.x+k.hw<=390&&k.y+k.hh<=675);
            ensure(k.alpha==a.keys[k.id].alpha&&k.size==a.keys[k.id].size);
            ensure(b.hit(k.x,k.y,k)==k);
        }
        b.reset();ensure(b.get("fire").alpha==100&&a.get("fire").alpha==10);
        System.out.println("23 independent HUD controls, normalized bounds, profiles, synthetic walking, smoke, timed awards in three modes OK");
    }
}
