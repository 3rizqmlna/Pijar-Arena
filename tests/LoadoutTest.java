package id.pijar.game;
import static id.pijar.game.MatchTest.*;
/** Exercise weapon choice over the actual TCP protocol in both directions. */
public final class LoadoutTest {
    public static void main(String[] args)throws Exception{
        for(int index=0;index<10;index+=2){
            Player a=new Player(),b=new Player();
            try{
                a.room.host("127.0.0.1");
                String pin=a.next("ROOM 0 ").split(" ")[2];b.room.join("127.0.0.1",pin);b.next("ROOM 1");
                a.room.send("READY "+index);b.room.send("READY "+(index+1));
                a.next("S 0 3 3 ");a.room.send("START");b.next("S 1 ");
                Thread.sleep(3090);
                a.room.send("SHOT 1");b.room.send("SHOT 0");
                int alpha=Gun.ALL[index].power,beta=Gun.ALL[index+1].power;
                for(Player who:new Player[]{a,b}){
                    boolean ok=false;
                    for(int j=0;j<40&&!ok;j++){
                        String[] s=who.next("S 1 ").split(" ");
                        ok=Integer.parseInt(s[5])==alpha/2 && Integer.parseInt(s[8])==beta/2 &&
                           Integer.parseInt(s[6])==100-beta && Integer.parseInt(s[9])==100-alpha &&
                           s[5].equals(s[11]) && s[8].equals(s[12]);
                    }
                    ensure(ok);
                }
                System.out.println("TCP checked "+Gun.ALL[index].name+" vs "+Gun.ALL[index+1].name);
            }finally{a.room.close();b.room.close();}
        }
    }
}
