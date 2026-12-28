package id.pijar.game;
import java.util.*;
import static id.pijar.game.MatchTest.ensure;

public class TenTest {
    final List<String> log=new ArrayList<>();
    Room.Match m;
    void fresh(int game,int perk,int other,boolean walk){
        log.clear();m=new Room.Match(log::add);
        for(int i=1;i<4;i++)m.add(s->{});
        m.command(0,"SET "+game+" 60000 1 1 1 "+(walk?1:0),5);
        ensure(m.mode==game);
        for(int i=0;i<4;i++)m.command(i,"LREADY 0 00"+(i==0?perk:other)+" 1",10);
        ensure(m.ready==15&&m.ability[0]==perk);
        m.command(0,"START",1000);ensure(m.stage==1&&m.roster==15);
    }
    void ko(int i,int j,long t){m.hp[j]=5;m.command(i,"SHOT "+j,t);}
    void run(){
        fresh(3,9,0,false);
        ensure(m.roles==1&&m.valid(0,1)&&!m.valid(1,2));
        ko(0,1,4200);ensure(m.roles==3&&m.hp[1]==100&&!m.valid(0,1));
        ko(1,2,6800);ko(0,3,7400);ensure(m.winner==1&&m.stage==2);
        fresh(3,0,0,false);m.cycle(64000);ensure(m.winner==0);
        fresh(4,0,0,false);ensure(m.vips==3&&m.limit==1);
        ko(0,3,4100);ensure(m.stage==1&&m.fallen[3]>4100);
        for(int t=4300;t<=9300;t+=250)m.command(1,"HELP 3",t);
        ensure(m.hp[3]==45&&m.saves[1]==1&&m.lives[3]==1);
        ko(0,3,12300);ensure(m.fallen[3]==0);ko(0,1,13200);ensure(m.stage==2&&m.winner==0);
        fresh(1,0,0,false);ko(0,3,4500);m.command(0,"HELP 3",4610);
        m.command(1,"HELP 3",4800);m.command(1,"HELP 3",10000);ensure(m.hp[3]==0);
        m.command(1,"STOP",10200);for(int t=10300;t<=15400;t+=250)m.command(1,"HELP 3",t);
        ensure(m.hp[3]==45&&m.saves[1]==1&&m.saves[0]==0);
        fresh(5,7,0,false);ensure(m.bag[0]==9&&m.limit==1);
        m.command(0,"CAST",4400);ensure(m.bag[0]==9);
        ko(0,3,4800);ko(1,2,5100);ko(0,1,5600);ensure(m.winner==0&&m.stage==2);
        fresh(6,0,0,false);
        for(int i=0;i<10;i++){ko(0,1,4200+3000*i);ensure(m.kit[0]==Math.min(9,i+1));}
        ensure(m.stage==2&&m.winner==0&&m.frags[0]==10);
        fresh(7,0,0,false);ko(0,1,4600);ensure(m.bounty==0);
        ko(2,0,5200);ensure(m.scores[2]==72&&m.bounty==2);m.cycle(64001);ensure(m.winner==2);
        fresh(8,0,0,false);m.command(0,"SHOT 1",12000);ensure(m.hp[1]==100);
        ko(0,1,14200);ko(0,2,15200);ko(0,3,16000);ensure(m.stage==2&&m.winner==1);
        fresh(8,0,0,false);ko(1,0,15000);ensure(m.hp[0]==100);m.cycle(64000);ensure(m.winner==0);
        fresh(1,9,0,false);m.command(0,"CAST",4400);m.command(1,"SHOT 0",4600);ensure(m.hp[0]==100&&m.ghost[0]==7400);
        m.command(0,"SHOT 1",5000);ensure(m.ghost[0]==0&&m.hp[1]==80);
        fresh(1,10,0,false);m.command(0,"CAST",4500);m.command(1,"SHOT 0",4600);ensure(m.hp[0]==80&&m.hp[1]==94);
        fresh(1,11,9,false);m.command(0,"CAST",4300);m.command(1,"CAST",4600);ensure(m.ghost[1]==0&&m.mute[1]==8300&&m.mute[2]==0);
        fresh(1,12,0,false);ko(1,0,4600);ensure(m.hp[0]==1&&m.spent==1);m.command(1,"SHOT 0",5000);ensure(m.hp[0]==0);
        fresh(1,13,0,false);m.hp[0]=70;m.command(0,"CAST",4500);m.command(0,"SHOT 1",4700);ensure(m.hp[0]==75);
        fresh(1,14,0,false);m.command(0,"CAST 1",4600);m.command(1,"SHOT 0",5000);ensure(m.hp[0]==100&&m.reload[1]>5000);
        fresh(1,15,0,false);m.hp[2]=44;m.command(0,"CAST 2",4600);ensure(m.hp[2]==76);
        fresh(1,16,0,false);m.command(0,"CAST 1",4700);ensure(m.castAt[0]>4700&&m.until[1]==0);
        fresh(1,13,0,true);m.command(0,"CAST",4500);ensure(m.energy[0]==70);
        m.command(0,"STEP 5",6000);ensure(m.feet[0]==5&&m.energy[0]==95);m.command(0,"SWERVE",6200);
        m.command(1,"SHOT 0",6300);ensure(m.hp[0]==100);m.command(0,"SWERVE",6900);m.command(1,"SHOT 0",7000);ensure(m.hp[0]==80);
        m.armor[0]=34000;m.command(1,"SHOT 0",30000);ensure(m.hp[0]==60);
        m.command(0,"SHOT 1",31000);ko(2,1,31500);ensure(m.assists[0]==1&&m.hits[0]==1&&m.shots[0]==1);
        m.cycle(65000);ensure(log.stream().anyMatch(x->x.startsWith("STATS ")));
        for(String line:log)ensure(line.length()<512&&line.matches("[A-Z]+( [0-9-]+){0,80}"));
        System.out.println("Six modes, 8 abilities, revive, assist, evasive movement, anti-camp, stamina, statistics and wire format OK");
    }
    public static void main(String[] args){new TenTest().run();}
}
