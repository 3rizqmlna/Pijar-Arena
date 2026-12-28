package id.pijar.game;
import static id.pijar.game.MatchTest.*;
public class RelayTest {
    public static void main(String[] args)throws Exception{
        Relay.custom="localhost:"+args[0];
        String status=new LinkTest().run(3,Relay.routes(3),System.out::println);
        System.out.println(status);ensure(status.startsWith("OK"));
        Player a=new Player(),b=new Player(),c=new Player(),d=new Player(),e=new Player();
        try{
            a.room.internet(true,null,3);
            String code=a.next("ROOM 0 ").split(" ")[2];
            ensure(Relay.group(code)==3);
            b.room.internet(false,code);b.next("ROOM 1");
            c.room.internet(false,code);c.next("ROOM 2");a.next("S 0 7 ");
            b.room.send("LAT 71");c.room.send("LAT 91");a.next("LINK -1 71 91 ");
            a.room.send("ALIGN");b.next("ALIGN 1 1");c.next("ALIGN 1 1");
            ensure(a.room.link.handover());String key=b.next("TRANSFER 1 ").split(" ")[2];
            ensure(!key.equals(code)&&c.next("TRANSFER 1 ").endsWith(key));
            a.room.close();b.room.close();c.room.close();
            d.room.internet(true,key,3);ensure(d.next("ROOM 0 ").split(" ")[2].equals(key));
            e.room.internet(false,key);e.next("ROOM 1");d.next("S 0 3 ");
            System.out.println("Private relay loopback, ping, shared alignment and lobby transfer with key rotation OK");
        }finally{for(Player p:new Player[]{a,b,c,d,e})p.room.close();}
    }
}
