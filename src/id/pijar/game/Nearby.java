package id.pijar.game;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** An optional shortcut for an online room on one trusted local network.
 * The same encrypted envelopes and HELLO/WELCOME proof are used on either route.
 * Never send an invitation or network address through the relay.
 */
final class Nearby extends Mqtt {
    static final int PORT=39373;
    static final String PREFIX="PIJAR1E@";
    static boolean local(String value) {
        if(value==null||!value.matches("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}"))return false;
        String[] parts=value.split("\\.");
        for(String p:parts)if(Integer.parseInt(p)>255||p.length()>1&&p.startsWith("0"))return false;
        int a=Integer.parseInt(parts[0]),b=Integer.parseInt(parts[1]),end=Integer.parseInt(parts[3]);
        return end>0&&end<255&&(a==10||a==192&&b==168||a==172&&b>=16&&b<=31);
    }
    static String[] decode(String text){
        if(text==null||text.length()>45||!text.startsWith(PREFIX))return null;
        String[] values=text.substring(PREFIX.length()).split("#",-1);
        return values.length==2&&local(values[0])&&Online.valid(values[1])&&Relay.group(values[1])!=3?values:null;
    }
    static String invitation(String address,String pin){
        return local(address)&&Online.valid(pin)&&Relay.group(pin)!=3?PREFIX+address+"#"+pin:pin;
    }
    static String wifi(){
        try{
            for(NetworkInterface net:Collections.list(NetworkInterface.getNetworkInterfaces())){
                if(!net.isUp()||!net.getName().matches("(wlan|ap|swlan|wifi|softap|eth)[0-9_]+"))continue;
                for(InetAddress a:Collections.list(net.getInetAddresses()))if(a instanceof Inet4Address&&local(a.getHostAddress()))return a.getHostAddress();
            }
        }catch(Exception ignored){}
        return "";
    }
    Nearby(String address){super(address,PORT);}
    @Override Mqtt fresh(){return new Nearby(host);}
    @Override void connect(String id,String rx,String tx)throws IOException{
        incoming=rx;outgoing=tx;
        Socket peer=new Socket();socket=peer;
        if(closed||!(local(host)||"127.0.0.1".equals(host)))throw new IOException("local address");
        peer.connect(new InetSocketAddress(InetAddress.getByName(host),PORT),780);
        setup(peer);
    }
    void setup(Socket peer)throws IOException{
        socket=peer;peer.setTcpNoDelay(true);peer.setSoTimeout(5800);
        in=new DataInputStream(new BufferedInputStream(peer.getInputStream()));out=peer.getOutputStream();
    }
    @Override void publish(byte[] data)throws IOException{
        if(closed||data.length>7000)throw new EOFException();
        byte[] packet=new byte[data.length+2];
        packet[0]=(byte)(data.length>>8);packet[1]=(byte)data.length;
        System.arraycopy(data,0,packet,2,data.length);out.write(packet);out.flush();
    }
    @Override void ping(){}
    @Override byte[] receive()throws IOException{
        int n=in.readUnsignedShort();if(n<29||n>7000)throw new ProtocolException("size");
        byte[] b=new byte[n];in.readFully(b);return b;
    }
    static final class Hub implements Closeable{
        private final ServerSocket socket=new ServerSocket();
        private final Set<Nearby> peers=Collections.newSetFromMap(new ConcurrentHashMap<Nearby,Boolean>());
        private final Online owner;
        private final ExecutorService pool;
        Hub(Online o,ExecutorService workers,String ip)throws IOException{
            owner=o;pool=workers;
            try{socket.setReuseAddress(true);socket.bind(new InetSocketAddress(InetAddress.getByName(ip),PORT),8);}
            catch(IOException ex){close();throw ex;}
        }
        void accept(){
            try{
                while(!owner.closed&&!socket.isClosed()){
                    Socket s=socket.accept();
                    if(owner.closed||socket.isClosed()||peers.size()>=8||(!s.getInetAddress().isSiteLocalAddress()&&!s.getInetAddress().isLoopbackAddress())){
                        s.close();continue;
                    }
                    Nearby conn=new Nearby("");conn.socket=s;peers.add(conn);
                    if(owner.closed||socket.isClosed()){conn.close();break;}
                    pool.execute(()->serve(conn));
                }
            }catch(IOException|RejectedExecutionException stop){}finally{close();}
        }
        private void serve(Nearby conn){
            Online.Pipe pipe=null;Future<?> writer=null;
            try{
                conn.setup(conn.socket);conn.incoming=owner.box.topic+"/up";conn.outgoing=owner.box.topic+"/down";
                // Admit a client only after it has proved possession of this invitation.
                String hello=owner.box.open(conn.receive(),conn.incoming);
                if(hello==null||!hello.matches("HELLO [A-HJ-NP-Z2-9]{18}"))return;
                Online.Pipe p=owner.new Pipe(new Relay.Link(conn,owner.invite,5));
                pipe=p;owner.near.add(p);
                writer=pool.submit(()->owner.write(p));owner.receive(hello,p);
                while(!owner.closed&&!conn.closed){
                    String batch=owner.box.open(conn.receive(),conn.incoming);
                    if(batch==null)break;
                    for(String line:batch.split("\n"))owner.receive(line,p);
                }
            }catch(IOException|RejectedExecutionException ignored){}finally{
                if(pipe!=null)owner.near.remove(pipe);
                if(writer!=null)writer.cancel(true);
                peers.remove(conn);conn.close();
            }
        }
        public void close(){
            try{socket.close();}catch(IOException ignored){}
            for(Nearby peer:peers)peer.close();
        }
    }
}
