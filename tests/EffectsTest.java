package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
import java.util.*;
public final class EffectsTest {
    static Room.Match game(int mode, int perk,boolean on){
        Room.Match m=new Room.Match(s->{});
        for(int i=1;i<6;i++)m.add(s->{});
        m.command(0,"SET "+mode+" 90000 3 "+(on?1:0)+" 1",10);
        for(int i=0;i<6;i++)m.command(i,"LREADY 0 00"+(i==1?2:perk)+" 1",25);
        m.command(0,"START",40);ensure(m.stage==1&&m.ability[0]==perk);return m;
    }
    public static void main(String[] args){
        for(int mode=0;mode<3;mode++){
            for(int type=0;type<3;type++)for(int who=0;who<6;who++){
                Room.Match m=game(mode,5,true);m.bomb[who]=type;
                int them=who^1;
                m.mirror[m.slot(them)]=8000;m.mirrorOwner[m.slot(them)]=them;
                m.command(who,"USE 0 "+who,3200);m.command(who,"USE 1 "+who,3300);
                if(mode!=2){int ally=(who+2)%6;m.command(who,"USE 0 "+ally,3400);m.command(who,"USE 1 "+ally,3500);}
                ensure(m.bag[who]==15);m.command(who,"USE 0 "+them,3600);m.cycle(5060);
                ensure(m.hp[m.slot(who)]==100&&m.hp[m.slot(them)]==100-Room.bombPower(type));
                m.command(who,"USE 1 "+them,5100);ensure(m.smoke[m.slot(who)]==0&&m.smoke[m.slot(them)]>5100);
            }
            Room.Match m=game(mode,5,true);
            m.command(0,"CAST",3200);
            for(int j=0;j<6;j++)ensure((m.blind[m.slot(j)]>3200)==Room.enemy(mode,0,j));
            m.command(1,"SHOT 0",3600);m.command(1,"USE 0 0",3700);ensure(m.hp[0]==100&&m.fuse[0]==0);
            m.command(1,"CAST",3800);ensure(m.blind[1]==0);m.command(1,"SHOT 0",4000);ensure(m.hp[0]==80);
            m=game(mode,5,true);
            m.mirror[1]=8000;m.mirrorOwner[1]=1;
            m.damage(0,1,40,3800);
            ensure(m.hp[0]==88&&m.hp[1]==60);
            m=game(mode,6,true);m.command(0,"CAST 0",3500);ensure(m.stall[0]==0&&m.castAt[0]==0);
            m.command(0,"CAST 3",3600);ensure(m.stall[3]==6600&&m.stall[1]==0);
            m.command(3,"SHOT 0",3650);ensure(m.rounds[3]==12&&m.hp[0]==100);
            m.command(3,"SHOT 0",6650);ensure(m.hp[0]==80);
            m=game(mode,7,true);m.command(0,"CAST",3300);ensure(m.castAt[0]==0);
            m.command(0,"USE 2",3400);m.command(0,"CAST",3500);ensure(m.bag[0]==15);
            m=game(mode,8,true);m.ability[1]=3;m.command(1,"CAST 0",3500);m.command(1,"USE 0 0",3600);
            m.command(0,"CAST",3900);ensure(m.until[0]==0&&m.fuse[0]==0&&m.castAt[0]>3900);m.cycle(20000);ensure(m.hp[0]==100);
            m=game(mode,5,false);m.command(0,"CAST",3200);ensure(m.blind[1]==0&&m.castAt[0]==0);
            m=game(mode,5,true);m.command(0,"CAST",3200);m.hp[1]=10;m.command(0,"SHOT 1",3650);
            ensure(m.lives[1]==2&&m.blind[1]==0&&m.shield[1]==3650+Room.RESPAWN);
        }
        System.out.println("54 grenade/thrower combinations, allies, smoke, 4 skills, KO cleanup and immunity OK");
    }
}
