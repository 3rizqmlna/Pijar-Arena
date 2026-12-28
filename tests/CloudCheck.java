package id.pijar.game;
import static id.pijar.game.MatchTest.*;
public final class CloudCheck {
    static void setup(String[] args){
        Relay.access=System.getenv("PIJAR_KEY");
        Relay.vercel="localhost";Relay.vercelPort=Integer.parseInt(args[0]);
        ensure(Relay.validAccess(Relay.access));
    }
    public static void main(String[] args)throws Exception{
        for(int id:new int[]{0,1,2,3,4,6})for(int i=0;i<32;i++)ensure(Relay.group(Relay.invite(id))==id);
        for(String bad:new String[]{"http://site.example","127.0.0.1","https://example.com?key=secret","https://user@website.xyz","no","..x.com","https://example.com/page"})
            ensure(Relay.domain(bad).isEmpty());
        ensure(Relay.domain("https://Tes-1.vercel.app/").equals("tes-1.vercel.app"));
        ensure(Relay.domain("wss://arena.example.org/api/ws").equals("arena.example.org"));
        ensure(!Relay.validAccess("abc"));
        ensure(!Relay.eligible(4,6,false)&&!Relay.eligible(6,-1,true)&&!Relay.eligible(6,3,false));
        ensure(LinkTest.stats(new long[]{59,57,60,62}).startsWith("Median 59,5 ms  •  Puncak 62 ms\n2 dari 4"));
        setup(args);
        String correct=Relay.access;
        Relay.access="invalid-access-credential";
        String bad=new LinkTest().run(6,Relay.routes(6),s->{});
        ensure(bad.endsWith("access"));Relay.access=correct;
        String check=new LinkTest().run(6,Relay.routes(6),System.out::println);
        System.out.println(check);ensure(check.startsWith("OK")&&check.contains("dari 12"));
        Player[] clients=new Player[6];for(int i=0;i<6;i++)clients[i]=new Player();
        try {
            clients[0].room.internet(true,null,6);
            String code=clients[0].next("ROOM 0 ").split(" ")[2];
            ensure(Relay.group(code)==6);
            for(int i=1;i<clients.length;i++){
                clients[i].room.internet(false,code);
                clients[i].next("ROOM "+i);
            }
            for(Player p:clients)p.next("S 0 63 ");
            for(int i=1;i<clients.length;i++)clients[i].room.send("PINGCAL "+(600+i));
            for(int i=1;i<clients.length;i++)clients[i].next("CAL "+(600+i)+" ");
            System.out.println("PASS: 6 WSS clients, domain validation, private routing, wrong key, 60 ms boundary, score recovery");
        }finally{for(Player p:clients)p.room.close();}
    }
}
