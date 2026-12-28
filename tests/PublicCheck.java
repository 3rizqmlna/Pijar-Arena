package id.pijar.game;

/** Manual internet check using the very same room and transport classes as the APK.
 * No camera, location, login or persistent broker payload. Never runs under test.sh. */
public final class PublicCheck {
    public static void main(String[] args){
        int pick=-1;
        String proxy=System.getenv("HTTPS_PROXY");
        if(proxy!=null&&!proxy.isEmpty()){
            java.net.URI u=java.net.URI.create(proxy);
            System.setProperty("https.proxyHost",u.getHost());
            System.setProperty("https.proxyPort",String.valueOf(u.getPort()));
        }
        if(args.length>0){
            for(int i=0;i<5;i++)if(Relay.NAMES[i].equalsIgnoreCase(args[0]))pick=i;
            if(pick<0)throw new IllegalArgumentException("Eclipse, EMQX, Mosquitto, Pijar HTTPS");
        }
        String result=new LinkTest().run(pick,Relay.routes(),System.out::println);
        System.out.println(result);
        if(!result.startsWith("OK"))System.exit(1);
    }
}
