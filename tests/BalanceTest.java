package id.pijar.game;
import java.util.Random;
import static id.pijar.game.MatchTest.ensure;

public final class BalanceTest {
    public static void main(String[] args){
        for(int y=0;y<10;y++){
            Gun g=Gun.ALL[y];int hits=(99+g.power)/g.power,ttk=(hits-1)*g.interval;
            double dps=g.power*1000.0*g.capacity/((g.capacity-1)*g.interval+g.load);
            ensure(ttk>=960&&ttk<=1220&&hits<=g.capacity&&g.power<=60);
            System.out.printf(java.util.Locale.ROOT,"%-19s %4d ms   %4.1f DPS",g.name,ttk,dps);
            for(int pct:new int[]{100,80,60}){
                Random rnd=new Random(17);int total=0;
                for(int iter=0;iter<500;iter++){
                    int time=0,health=100,remain=g.capacity;
                    while(time<60000){
                        if(rnd.nextInt(100)<pct)health-=g.power;
                        boolean empty=--remain==0;
                        int delay=empty?g.load:g.interval;
                        if(empty)remain=g.capacity;
                        if(health<=0){total++;health=100;delay=Math.max(2200,delay);}
                        time+=delay;
                    }
                }
                System.out.printf(java.util.Locale.ROOT,"  %d%% %5.2f",pct,total/500.0);
            }
            System.out.println();
        }
    }
}
