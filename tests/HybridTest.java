package id.pijar.game;
import java.util.*;
import static id.pijar.game.MatchTest.ensure;
public final class HybridTest {
 public static void main(String[] args)throws Exception{
    String k=Relay.invite(4);
    String[] joined=Nearby.decode(Nearby.invitation("192.168.43.1",k));
    ensure(joined!=null&&joined[1].equals(k)&&joined[0].equals("192.168.43.1"));
    ensure(Nearby.invitation("8.8.8.8",k).equals(k));
    ensure(Nearby.decode(Nearby.PREFIX+"192.168.43.1#"+k)!=null);
    for(String value:new String[]{"8.8.8.8","127.0.0.1","169.254.169.254","0.0.0.0","192.168.01.1","10.1.1.256","192.168.43.255","example.com","172.32.0.1"})
        ensure(Nearby.decode(Nearby.PREFIX+value+"#"+k)==null);
    ensure(Nearby.decode(Nearby.PREFIX+"192.168.1.1#"+Relay.invite(3))==null);
    boolean live=args.length>0;
    if(live){
        String p=System.getenv("HTTPS_PROXY");
        if(p!=null&&!p.isEmpty()){java.net.URI u=java.net.URI.create(p);System.setProperty("https.proxyHost",u.getHost());System.setProperty("https.proxyPort",""+u.getPort());}
    }
    try(OnlineTest.Hub hub=live?null:new OnlineTest.Hub()){
        PingRun.Node a=new PingRun.Node(),b=new PingRun.Node(),c=new PingRun.Node();
        try{
            Relay.Path main=new Relay.Path(4,0,live?new WebRelay():new Mqtt("localhost",hub.server.getLocalPort()));
            Relay.Path near=new Relay.Path(5,0,new Nearby("127.0.0.1"));
            a.room.shortcut=true;a.room.localTest=true;
            a.room.internet(true,null,new Relay(main),4);
            String[] invite=a.next("ROOM 0 ",33000).split(" ");
            ensure(invite.length==5&&invite[4].equals("127.0.0.1"));
            b.room.internet(false,invite[2],new Relay(main,near),-1);
            b.next("PATH 5 ",5000);b.next("ROOM 1",5000);a.next("S 0 3 ",5000);
            System.out.println("QR shortcut selected and authenticated. No real Wi-Fi used.");
            int[] timings=new int[12];
            for(int i=0;i<timings.length;i++){
                long sent=Room.now();b.room.send("PINGCAL "+sent);b.next("CAL "+sent+" ",3000);
                timings[i]=(int)(Room.now()-sent);Thread.sleep(64);
            }
            Arrays.sort(timings);System.out.println("Loopback only, 12 RTT samples, median "+(timings[5]+timings[6])/2.0+" ms");
            c.room.internet(false,invite[2],new Relay(main),-1);c.next("ROOM 2",22000);
            b.next("S 0 7 ",6000);c.next("S 0 7 ",6000);
            PingRun.Node[] all={a,b,c};
            for(int i=0;i<3;i++)all[i].room.send("G "+(i==2?505:490)+" "+(i==1?515:500)+" 25 "+Daylight.phase(Room.now()));
            for(int i=0;i<3;i++)a.next("GRID ",4500);
            c.room.send("TEST 1 73");b.next("CHECK 2 73",7000);
            b.room.send("ANSWER 2 73 1");c.next("CHECKED 1 73 1",7000);
            a.room.link.nearby.close();b.next("LINKDOWN",4000);b.next("PATH 4 ",19000);b.next("ROOM 1",6000);
            b.room.send("PINGCAL 912");b.next("CAL 912 ",6500);
            ensure(a.room.match.mask()==7);
            System.out.println("PASS: mixed three-client room, aim receipt, forced local loss and slot recovery via "+(live?"public HTTPS":"local TLS"));
        }finally{a.room.close();b.room.close();c.room.close();}
    }
 }
}
